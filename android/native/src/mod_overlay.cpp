// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

#include "mod_overlay.h"

#include <algorithm>
#include <cctype>
#include <cstdio>
#include <cstring>
#include <fcntl.h>
#include <fstream>
#include <map>
#include <memory>
#include <span>
#include <string>
#include <string_view>
#include <unistd.h>
#include <unordered_map>
#include <vector>

#include <rex/cvar.h>
#include <rex/filesystem/device.h>
#include <rex/filesystem/devices/host_path_device.h>
#include <rex/filesystem/devices/null_device.h>
#include <rex/filesystem/entry.h>
#include <rex/filesystem/file.h>
#include <rex/filesystem/vfs.h>
#include <rex/logging.h>
#include <rex/runtime.h>

REXCVAR_DEFINE_BOOL(db_mods_enabled, false, "DragonBlast",
                    "Enable offline mod VFS overlay (active_mods.txt) without modifying extracted disc files")
    .lifecycle(rex::cvar::Lifecycle::kInitOnly);

REXCVAR_DEFINE_STRING(db_mods_manifest, "", "DragonBlast",
                      "Path to active_mods.txt listing enabled mod folders (one per line)")
    .lifecycle(rex::cvar::Lifecycle::kInitOnly);

namespace dragonblast::mods {
namespace {

using rex::X_STATUS;

std::string NormalizeGuestPath(std::string_view p) {
  std::string out;
  out.reserve(p.size());
  bool prev_sep = true;
  for (unsigned char c : p) {
    if (c == '/' || c == '\\') {
      if (!prev_sep) out.push_back('\\');
      prev_sep = true;
      continue;
    }
    out.push_back(static_cast<char>(std::tolower(c)));
    prev_sep = false;
  }
  while (!out.empty() && out.back() == '\\') out.pop_back();
  return out;
}

uint32_t ReadLE32(const uint8_t* p) {
  return uint32_t(p[0]) | (uint32_t(p[1]) << 8) | (uint32_t(p[2]) << 16) | (uint32_t(p[3]) << 24);
}

void WriteLE32(uint8_t* p, uint32_t v) {
  p[0] = uint8_t(v & 0xFF);
  p[1] = uint8_t((v >> 8) & 0xFF);
  p[2] = uint8_t((v >> 16) & 0xFF);
  p[3] = uint8_t((v >> 24) & 0xFF);
}

uint64_t Align2048(uint64_t v) { return (v + 2047ull) & ~2047ull; }

// Read-only host file override (used for loose file replacements under game:\).
class HostOverrideFile final : public rex::filesystem::File {
 public:
  HostOverrideFile(uint32_t access, rex::filesystem::Entry* entry, int fd, size_t size)
      : File(access, entry), fd_(fd), size_(size) {}
  ~HostOverrideFile() override {
    if (fd_ >= 0) ::close(fd_);
  }

  void Destroy() override { delete this; }

  X_STATUS ReadSync(std::span<uint8_t> buffer, size_t byte_offset, size_t* out_bytes_read) override {
    if (!(file_access_ &
          (rex::filesystem::FileAccess::kGenericRead | rex::filesystem::FileAccess::kFileReadData))) {
      return X_STATUS_ACCESS_DENIED;
    }
    if (byte_offset >= size_) {
      *out_bytes_read = 0;
      return X_STATUS_END_OF_FILE;
    }
    const size_t to_read = std::min(buffer.size(), size_ - byte_offset);
    size_t done = 0;
    while (done < to_read) {
      const ssize_t r = ::pread(fd_, buffer.data() + done, to_read - done,
                                static_cast<off_t>(byte_offset + done));
      if (r <= 0) break;
      done += static_cast<size_t>(r);
    }
    *out_bytes_read = done;
    return done == buffer.size() ? X_STATUS_SUCCESS : X_STATUS_END_OF_FILE;
  }

  X_STATUS WriteSync(std::span<const uint8_t>, size_t, size_t*) override { return X_STATUS_ACCESS_DENIED; }
  X_STATUS SetLength(size_t) override { return X_STATUS_ACCESS_DENIED; }

 private:
  int fd_ = -1;
  size_t size_ = 0;
};

class HostOverrideEntry final : public rex::filesystem::Entry {
 public:
  HostOverrideEntry(rex::filesystem::Device* device, rex::filesystem::Entry* parent,
                    std::string_view guest_path, std::filesystem::path host_file, size_t file_size)
      : Entry(device, parent, guest_path), host_file_(std::move(host_file)) {
    attributes_ = rex::filesystem::kFileAttributeNormal;
    size_ = file_size;
    allocation_size_ = file_size;
  }

  X_STATUS Open(uint32_t desired_access, rex::filesystem::File** out_file) override {
    if (!(desired_access &
          (rex::filesystem::FileAccess::kGenericRead | rex::filesystem::FileAccess::kFileReadData))) {
      return X_STATUS_ACCESS_DENIED;
    }
    const int fd = ::open(host_file_.c_str(), O_RDONLY);
    if (fd < 0) return X_STATUS_UNSUCCESSFUL;
    *out_file = new HostOverrideFile(desired_access, this, fd, size_);
    return X_STATUS_SUCCESS;
  }

 private:
  std::filesystem::path host_file_;
};

// Virtual patched CRI AFS archive: serves untouched entries directly from the
// original .afs on disk and overlays replaced entries from mod files, updating
// the AFS header offset/size table in memory. Original .afs is never modified.
struct PatchedAfsSpan {
  uint64_t virtual_offset = 0;
  uint64_t size = 0;
  bool is_override = false;
  uint64_t base_offset = 0;  // when !is_override
  std::filesystem::path override_path;
};

class PatchedAfs {
 public:
  static std::shared_ptr<PatchedAfs> Build(const std::filesystem::path& base_afs,
                                           const std::map<uint32_t, std::filesystem::path>& index_overrides) {
    if (index_overrides.empty()) return nullptr;
    std::error_code ec;
    const uint64_t base_size = std::filesystem::file_size(base_afs, ec);
    if (ec || base_size < 16) return nullptr;

    int fd = ::open(base_afs.c_str(), O_RDONLY);
    if (fd < 0) return nullptr;

    uint8_t head8[8];
    if (::pread(fd, head8, 8, 0) != 8 || std::memcmp(head8, "AFS\0", 4) != 0) {
      ::close(fd);
      return nullptr;
    }
    const uint32_t count = ReadLE32(head8 + 4);
    if (count == 0 || count > 200000) {
      ::close(fd);
      return nullptr;
    }

    const size_t table_bytes = size_t(count + 1) * 8;
    const size_t header_end_min = 8 + table_bytes;
    std::vector<uint8_t> table(table_bytes);
    if (::pread(fd, table.data(), table_bytes, 8) != static_cast<ssize_t>(table_bytes)) {
      ::close(fd);
      return nullptr;
    }

    uint64_t first_data = Align2048(header_end_min);
    for (uint32_t i = 0; i < count; ++i) {
      const uint32_t off = ReadLE32(table.data() + i * 8);
      if (off >= header_end_min && off < first_data) first_data = off;
    }
    first_data = std::max<uint64_t>(first_data, Align2048(header_end_min));

    auto afs = std::make_shared<PatchedAfs>();
    afs->base_path_ = base_afs;
    afs->header_.assign(static_cast<size_t>(first_data), 0);
    if (::pread(fd, afs->header_.data(), afs->header_.size(), 0) < 8) {
      ::close(fd);
      return nullptr;
    }

    uint64_t cursor = first_data;
    uint32_t applied = 0;
    for (uint32_t i = 0; i < count; ++i) {
      const uint32_t orig_off = ReadLE32(table.data() + i * 8);
      const uint32_t orig_sz = ReadLE32(table.data() + i * 8 + 4);
      auto ov = index_overrides.find(i);
      if (ov != index_overrides.end()) {
        const uint64_t ov_sz = std::filesystem::file_size(ov->second, ec);
        if (!ec && ov_sz <= UINT32_MAX) {
          PatchedAfsSpan sp;
          sp.virtual_offset = cursor;
          sp.size = ov_sz;
          sp.is_override = true;
          sp.override_path = ov->second;
          WriteLE32(afs->header_.data() + 8 + i * 8, static_cast<uint32_t>(cursor));
          WriteLE32(afs->header_.data() + 8 + i * 8 + 4, static_cast<uint32_t>(ov_sz));
          afs->spans_.push_back(std::move(sp));
          cursor = Align2048(cursor + ov_sz);
          ++applied;
          continue;
        }
      }
      if (orig_off > 0 && orig_sz > 0 && uint64_t(orig_off) + orig_sz <= base_size) {
        PatchedAfsSpan sp;
        sp.virtual_offset = cursor;
        sp.size = orig_sz;
        sp.is_override = false;
        sp.base_offset = orig_off;
        WriteLE32(afs->header_.data() + 8 + i * 8, static_cast<uint32_t>(cursor));
        WriteLE32(afs->header_.data() + 8 + i * 8 + 4, orig_sz);
        afs->spans_.push_back(std::move(sp));
        cursor = Align2048(cursor + orig_sz);
      } else {
        WriteLE32(afs->header_.data() + 8 + i * 8, 0);
        WriteLE32(afs->header_.data() + 8 + i * 8 + 4, 0);
      }
    }

    // Preserve footer filename directory if present.
    const uint32_t footer_off = ReadLE32(table.data() + count * 8);
    const uint32_t footer_sz = ReadLE32(table.data() + count * 8 + 4);
    if (footer_off > 0 && footer_sz > 0 && uint64_t(footer_off) + footer_sz <= base_size) {
      PatchedAfsSpan sp;
      sp.virtual_offset = cursor;
      sp.size = footer_sz;
      sp.is_override = false;
      sp.base_offset = footer_off;
      WriteLE32(afs->header_.data() + 8 + count * 8, static_cast<uint32_t>(cursor));
      WriteLE32(afs->header_.data() + 8 + count * 8 + 4, footer_sz);
      afs->spans_.push_back(std::move(sp));
      cursor = Align2048(cursor + footer_sz);
    }

    ::close(fd);
    if (applied == 0) return nullptr;
    afs->total_size_ = cursor;
    REXLOG_INFO("mods: virtual AFS '{}' built ({} entry overrides, {} bytes)",
                base_afs.filename().string(), applied, afs->total_size_);
    return afs;
  }

  uint64_t size() const { return total_size_; }

  bool Read(int base_fd, uint64_t offset, uint8_t* dst, size_t len) const {
    if (offset > total_size_ || len > total_size_ - offset) return false;
    std::memset(dst, 0, len);
    const uint64_t end = offset + len;

    if (offset < header_.size()) {
      const size_t n = static_cast<size_t>(std::min<uint64_t>(len, header_.size() - offset));
      std::memcpy(dst, header_.data() + offset, n);
    }

    auto it = std::lower_bound(spans_.begin(), spans_.end(), offset,
                               [](const PatchedAfsSpan& s, uint64_t pos) {
                                 return s.virtual_offset + s.size <= pos;
                               });
    for (; it != spans_.end() && it->virtual_offset < end; ++it) {
      const uint64_t r0 = std::max(offset, it->virtual_offset);
      const uint64_t r1 = std::min(end, it->virtual_offset + it->size);
      if (r0 >= r1) continue;
      const size_t chunk = static_cast<size_t>(r1 - r0);
      uint8_t* out = dst + (r0 - offset);
      const uint64_t local_off = r0 - it->virtual_offset;
      if (it->is_override) {
        int ofd = ::open(it->override_path.c_str(), O_RDONLY);
        if (ofd < 0) return false;
        size_t done = 0;
        while (done < chunk) {
          const ssize_t r = ::pread(ofd, out + done, chunk - done, static_cast<off_t>(local_off + done));
          if (r <= 0) break;
          done += static_cast<size_t>(r);
        }
        ::close(ofd);
        if (done != chunk) return false;
      } else {
        size_t done = 0;
        while (done < chunk) {
          const ssize_t r = ::pread(base_fd, out + done, chunk - done,
                                    static_cast<off_t>(it->base_offset + local_off + done));
          if (r <= 0) break;
          done += static_cast<size_t>(r);
        }
        if (done != chunk) return false;
      }
    }
    return true;
  }

  const std::filesystem::path& base_path() const { return base_path_; }

 private:
  std::filesystem::path base_path_;
  std::vector<uint8_t> header_;
  std::vector<PatchedAfsSpan> spans_;
  uint64_t total_size_ = 0;
};

class PatchedAfsFile final : public rex::filesystem::File {
 public:
  PatchedAfsFile(uint32_t access, rex::filesystem::Entry* entry, std::shared_ptr<PatchedAfs> afs, int base_fd)
      : File(access, entry), afs_(std::move(afs)), base_fd_(base_fd) {}
  ~PatchedAfsFile() override {
    if (base_fd_ >= 0) ::close(base_fd_);
  }

  void Destroy() override { delete this; }

  X_STATUS ReadSync(std::span<uint8_t> buffer, size_t byte_offset, size_t* out_bytes_read) override {
    if (!(file_access_ &
          (rex::filesystem::FileAccess::kGenericRead | rex::filesystem::FileAccess::kFileReadData))) {
      return X_STATUS_ACCESS_DENIED;
    }
    if (byte_offset >= afs_->size()) {
      *out_bytes_read = 0;
      return X_STATUS_END_OF_FILE;
    }
    const size_t readable = static_cast<size_t>(std::min<uint64_t>(buffer.size(), afs_->size() - byte_offset));
    if (!afs_->Read(base_fd_, byte_offset, buffer.data(), readable)) {
      *out_bytes_read = 0;
      return X_STATUS_UNSUCCESSFUL;
    }
    *out_bytes_read = readable;
    return readable == buffer.size() ? X_STATUS_SUCCESS : X_STATUS_END_OF_FILE;
  }

  X_STATUS WriteSync(std::span<const uint8_t>, size_t, size_t*) override { return X_STATUS_ACCESS_DENIED; }
  X_STATUS SetLength(size_t) override { return X_STATUS_ACCESS_DENIED; }

 private:
  std::shared_ptr<PatchedAfs> afs_;
  int base_fd_ = -1;
};

class PatchedAfsEntry final : public rex::filesystem::Entry {
 public:
  PatchedAfsEntry(rex::filesystem::Device* device, rex::filesystem::Entry* parent,
                  std::string_view guest_path, std::shared_ptr<PatchedAfs> afs)
      : Entry(device, parent, guest_path), afs_(std::move(afs)) {
    attributes_ = rex::filesystem::kFileAttributeNormal;
    size_ = static_cast<size_t>(afs_->size());
    allocation_size_ = size_;
  }

  X_STATUS Open(uint32_t desired_access, rex::filesystem::File** out_file) override {
    if (!(desired_access &
          (rex::filesystem::FileAccess::kGenericRead | rex::filesystem::FileAccess::kFileReadData))) {
      return X_STATUS_ACCESS_DENIED;
    }
    const int fd = ::open(afs_->base_path().c_str(), O_RDONLY);
    if (fd < 0) return X_STATUS_UNSUCCESSFUL;
    *out_file = new PatchedAfsFile(desired_access, this, afs_, fd);
    return X_STATUS_SUCCESS;
  }

 private:
  std::shared_ptr<PatchedAfs> afs_;
};

struct ModCatalog {
  // Normalized guest relative path (e.g. "data\\x360\\...") -> host override file.
  std::unordered_map<std::string, std::filesystem::path> loose_files;
  // Normalized guest .afs path -> (AFS entry index -> host override file).
  std::unordered_map<std::string, std::map<uint32_t, std::filesystem::path>> afs_entries;
  size_t mod_dirs_loaded = 0;
  size_t character_assets_seen = 0;
};

bool ParseLeadingIndex(std::string_view filename, uint32_t* out_idx) {
  // Accept "000123__name.zpak" or "123.bin" or "000123.zpak"
  size_t digits = 0;
  while (digits < filename.size() && std::isdigit(static_cast<unsigned char>(filename[digits]))) {
    ++digits;
  }
  if (digits == 0 || digits > 7) return false;
  if (digits < filename.size() && filename[digits] != '_' && filename[digits] != '.') return false;
  try {
    *out_idx = static_cast<uint32_t>(std::stoul(std::string(filename.substr(0, digits))));
    return true;
  } catch (...) {
    return false;
  }
}

void ScanModFolder(const std::filesystem::path& mod_dir, const std::filesystem::path& game_root,
                   ModCatalog& cat) {
  std::error_code ec;
  if (!std::filesystem::is_directory(mod_dir, ec)) return;
  ++cat.mod_dirs_loaded;

  for (const auto& entry : std::filesystem::recursive_directory_iterator(mod_dir, ec)) {
    if (ec || !entry.is_regular_file(ec)) continue;
    const auto fname = entry.path().filename().string();
    if (fname == ".dbmod_meta.json" || fname == "rb2mod.json" || fname == "preview.png") continue;

    const auto rel = std::filesystem::relative(entry.path(), mod_dir, ec);
    if (ec || rel.empty()) continue;
    std::string rel_norm = NormalizeGuestPath(rel.generic_string());

    // 1. Explicit AFS index patch folder: afs_patch\<pack_name>\<index>.*
    if (rel_norm.rfind("afs_patch\\", 0) == 0) {
      std::string rest = rel_norm.substr(10);
      const size_t sep = rest.find('\\');
      if (sep != std::string::npos) {
        std::string pack = rest.substr(0, sep);
        std::string item = rest.substr(sep + 1);
        if (pack.find(".afs") == std::string::npos) pack += ".afs";
        uint32_t idx = 0;
        if (ParseLeadingIndex(item, &idx)) {
          std::string guest_afs = "data\\x360\\" + pack;
          cat.afs_entries[guest_afs][idx] = entry.path();
          continue;
        }
      }
    }

    // 2. Explicit Overrides\... or data\... loose file override mirroring game:\ layout.
    std::string candidate = rel_norm;
    if (candidate.rfind("overrides\\", 0) == 0) {
      candidate = candidate.substr(10);
    }
    if (candidate.rfind("data\\", 0) == 0 || candidate == "nxeart") {
      cat.loose_files[candidate] = entry.path();
      continue;
    }

    // 3. Replacement .zpak/.pak files under Characters/ or Maps/ (indexed or named).
    std::string low_name = fname;
    std::transform(low_name.begin(), low_name.end(), low_name.begin(),
                   [](unsigned char c) { return static_cast<char>(std::tolower(c)); });
    if (low_name.ends_with(".zpak") || low_name.ends_with(".pak")) {
      ++cat.character_assets_seen;
      // 6-digit prefix ("000123__...") targets st_pack_game_pt_x360.afs directly.
      if (low_name.size() > 8 && low_name[6] == '_' && low_name[7] == '_') {
        uint32_t idx = 0;
        if (ParseLeadingIndex(low_name, &idx)) {
          cat.afs_entries["data\\x360\\st_pack_game_pt_x360.afs"][idx] = entry.path();
        }
      }
      continue;
    }

    // 4. Fallback: if relative path exists inside game_root, override it transparently.
    if (std::filesystem::is_regular_file(game_root / rel, ec)) {
      cat.loose_files[rel_norm] = entry.path();
    }
  }
}

class ModOverlayDevice final : public rex::filesystem::HostPathDevice {
 public:
  ModOverlayDevice(std::string_view mount_path, const std::filesystem::path& host_path, ModCatalog catalog)
      : HostPathDevice(mount_path, host_path, true), catalog_(std::move(catalog)) {}

  bool Initialize() override {
    if (!HostPathDevice::Initialize()) return false;
    std::error_code ec;
    // Build patched AFS entries for any .afs pack with entry overrides.
    for (const auto& [guest_afs, overrides] : catalog_.afs_entries) {
      auto* orig = HostPathDevice::ResolvePath(guest_afs);
      if (!orig) {
        REXLOG_WARN("mods: AFS target '{}' not found in game folder", guest_afs);
        continue;
      }
      // Locate host path matching guest_afs (case-insensitive under data/X360).
      std::filesystem::path host_afs = FindHostCaseInsensitive(host_path(), guest_afs);
      if (host_afs.empty()) continue;
      auto patched = PatchedAfs::Build(host_afs, overrides);
      if (!patched) continue;
      patched_afs_.emplace(guest_afs, std::make_unique<PatchedAfsEntry>(
                                          this, orig->parent(), guest_afs, std::move(patched)));
    }
    // Pre-build loose override entries.
    for (const auto& [guest_path, host_file] : catalog_.loose_files) {
      const uint64_t fsz = std::filesystem::file_size(host_file, ec);
      if (ec) continue;
      auto* orig = HostPathDevice::ResolvePath(guest_path);
      rex::filesystem::Entry* parent = orig ? orig->parent() : nullptr;
      loose_entries_.emplace(
          guest_path, std::make_unique<HostOverrideEntry>(this, parent, guest_path, host_file,
                                                          static_cast<size_t>(fsz)));
    }
    REXLOG_INFO("mods: overlay active ({} mod folder(s), {} loose file override(s), {} virtual AFS pack(s), "
                "{} character/map package asset(s))",
                catalog_.mod_dirs_loaded, loose_entries_.size(), patched_afs_.size(),
                catalog_.character_assets_seen);
    return true;
  }

  rex::filesystem::Entry* ResolvePath(std::string_view path) override {
    const std::string norm = NormalizeGuestPath(path);
    if (auto it = loose_entries_.find(norm); it != loose_entries_.end()) {
      REXLOG_INFO("mods: serving loose override '{}'", norm);
      return it->second.get();
    }
    if (auto it = patched_afs_.find(norm); it != patched_afs_.end()) {
      REXLOG_INFO("mods: serving virtual patched AFS '{}'", norm);
      return it->second.get();
    }
    return HostPathDevice::ResolvePath(path);
  }

 private:
  static std::filesystem::path FindHostCaseInsensitive(const std::filesystem::path& root,
                                                       std::string_view guest_rel) {
    std::filesystem::path cur = root;
    std::error_code ec;
    size_t start = 0;
    while (start < guest_rel.size()) {
      size_t sep = guest_rel.find('\\', start);
      std::string part = std::string(
          sep == std::string::npos ? guest_rel.substr(start) : guest_rel.substr(start, sep - start));
      start = sep == std::string::npos ? guest_rel.size() : sep + 1;
      if (part.empty()) continue;
      if (std::filesystem::exists(cur / part, ec)) {
        cur /= part;
        continue;
      }
      bool matched = false;
      for (const auto& e : std::filesystem::directory_iterator(cur, ec)) {
        std::string name = e.path().filename().string();
        std::string low = name;
        std::transform(low.begin(), low.end(), low.begin(),
                       [](unsigned char c) { return static_cast<char>(std::tolower(c)); });
        if (low == part) {
          cur = e.path();
          matched = true;
          break;
        }
      }
      if (!matched) return {};
    }
    return std::filesystem::is_regular_file(cur, ec) ? cur : std::filesystem::path{};
  }

  ModCatalog catalog_;
  std::unordered_map<std::string, std::unique_ptr<HostOverrideEntry>> loose_entries_;
  std::unordered_map<std::string, std::unique_ptr<PatchedAfsEntry>> patched_afs_;
};

}  // namespace

bool InstallOverlay(rex::Runtime& runtime, const std::filesystem::path& game_root) {
  if (!REXCVAR_GET(db_mods_enabled)) return false;
  const std::string manifest_path = REXCVAR_GET(db_mods_manifest);
  if (manifest_path.empty()) return false;

  std::ifstream in(manifest_path);
  if (!in) {
    REXLOG_INFO("mods: manifest '{}' not found; running unmodified disc", manifest_path);
    return false;
  }

  ModCatalog catalog;
  std::string line;
  while (std::getline(in, line)) {
    while (!line.empty() && (line.back() == '\r' || line.back() == '\n' || line.back() == ' ')) {
      line.pop_back();
    }
    if (line.empty() || line[0] == '#') continue;
    ScanModFolder(std::filesystem::path(line), game_root, catalog);
  }

  if (catalog.mod_dirs_loaded == 0) {
    REXLOG_INFO("mods: manifest active but 0 enabled mod folders");
    return false;
  }
  if (catalog.loose_files.empty() && catalog.afs_entries.empty()) {
    REXLOG_INFO("mods: {} enabled mod folder(s) indexed ({} package asset(s), no direct VFS overrides needed)",
                catalog.mod_dirs_loaded, catalog.character_assets_seen);
    return false;
  }

  constexpr std::string_view kGameMount = "\\Device\\Harddisk0\\Partition1";
  constexpr std::string_view kDiskMount = "\\Device\\Harddisk0";
  auto* vfs = runtime.file_system();
  if (!vfs || !vfs->UnregisterDevice(kGameMount)) {
    REXLOG_WARN("mods: could not replace VFS mount {}", kGameMount);
    return false;
  }
  vfs->UnregisterDevice(kDiskMount);
  auto device = std::make_unique<ModOverlayDevice>(kGameMount, game_root, std::move(catalog));
  if (!device->Initialize() || !vfs->RegisterDevice(std::move(device))) {
    REXLOG_ERROR("mods: overlay device init failed, restoring standard HostPathDevice");
    auto fallback = std::make_unique<rex::filesystem::HostPathDevice>(kGameMount, game_root, true);
    if (fallback->Initialize()) vfs->RegisterDevice(std::move(fallback));
  }
  auto null_dev = std::make_unique<rex::filesystem::NullDevice>(
      std::string(kDiskMount), std::initializer_list<std::string>{"\\Partition0", "\\Cache0", "\\Cache1"});
  if (null_dev->Initialize()) vfs->RegisterDevice(std::move(null_dev));
  return true;
}

}  // namespace dragonblast::mods
