// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast.data

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

/**
 * Offline mod manager isolated per game (RB1 in files/mods_rb1, RB2 in files/mods_rb2).
 *
 * Supports:
 * - `.rb2mod` packages (ZIP containing `rb2mod.json` + `Characters/` / `Maps/` / `Overrides/`).
 * - Standard replacement archives (`.zip` containing `.zpak`, `.pak`, `.afs` or loose asset files).
 *
 * All mods live outside the extracted disc folder (`game/` or `game_rb1/`), so original disc files
 * are never modified and mods can be toggled on/off or removed cleanly.
 */
data class InstalledMod(
    val id: String,
    val name: String,
    val author: String,
    val version: String,
    val kind: String,
    val enabled: Boolean,
    val sizeBytes: Long,
    val fileCount: Int,
    val assetKeys: List<String>,
    val dir: File,
)

class ModImportException(val code: Code, message: String = "") : Exception(message) {
    enum class Code { OPEN, EMPTY, UNSAFE, SEALED, IO }
}

object ModStore {
    private val REFUSED_EXT = setOf(".exe", ".dll", ".bat", ".cmd", ".ps1", ".vbs", ".msi", ".com", ".scr", ".sh")
    private val ASSET_EXT = setOf(".zpak", ".pak", ".afs", ".dds", ".png", ".bin", ".dat", ".xma", ".adx", ".json", ".toml")
    private val SEAL_MAGIC = "RB2MSEAL".toByteArray(Charsets.US_ASCII)

    private fun enabledRoot(title: GameTitle) = File(AppPaths.mods(title), "enabled").also { it.mkdirs() }
    private fun disabledRoot(title: GameTitle) = File(AppPaths.mods(title), "disabled").also { it.mkdirs() }

    fun list(title: GameTitle): List<InstalledMod> {
        val out = ArrayList<InstalledMod>()
        fun readDir(root: File, enabled: Boolean) {
            root.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name.lowercase() }?.forEach { dir ->
                val meta = readMeta(dir)
                var size = 0L
                var count = 0
                val keys = LinkedHashSet<String>()
                dir.walkTopDown().filter { it.isFile && it.name != ".dbmod_meta.json" }.forEach { f ->
                    size += f.length()
                    count++
                    val low = f.name.lowercase()
                    if (low.endsWith(".zpak") || low.endsWith(".pak") || low.endsWith(".afs")) {
                        keys += normalizeKey(f.name)
                    }
                }
                out += InstalledMod(
                    id = dir.name,
                    name = meta.optString("name").ifBlank { dir.name },
                    author = meta.optString("author"),
                    version = meta.optString("version"),
                    kind = meta.optString("kind").ifBlank { "override" },
                    enabled = enabled,
                    sizeBytes = size,
                    fileCount = count,
                    assetKeys = keys.toList(),
                    dir = dir,
                )
            }
        }
        readDir(enabledRoot(title), true)
        readDir(disabledRoot(title), false)
        return out
    }

    /** Returns map of mod ID -> list of conflicting enabled mod names sharing the same asset key. */
    fun conflicts(mods: List<InstalledMod>): Map<String, List<String>> {
        val enabled = mods.filter { it.enabled && it.assetKeys.isNotEmpty() }
        val result = HashMap<String, MutableList<String>>()
        for (m in enabled) {
            val mSet = m.assetKeys.toSet()
            for (o in enabled) {
                if (o.id == m.id) continue
                if (o.assetKeys.any { it in mSet }) {
                    result.getOrPut(m.id) { ArrayList() }.add(o.name)
                }
            }
        }
        return result
    }

    fun importMod(context: Context, title: GameTitle, uri: Uri, displayName: String): InstalledMod {
        val rawName = displayName.substringBeforeLast('.').ifBlank { "Mod" }
        val safeFolder = sanitizeFolder(rawName)
        val tmp = File(AppPaths.tmp, "mod_${System.currentTimeMillis()}").also { it.mkdirs() }
        try {
            // Check sealed header first (.rb2mod encrypted for PC-only key)
            context.contentResolver.openInputStream(uri)?.use { head ->
                val magic = ByteArray(8)
                val n = head.read(magic)
                if (n == 8 && magic.contentEquals(SEAL_MAGIC)) {
                    throw ModImportException(ModImportException.Code.SEALED, displayName)
                }
            } ?: throw ModImportException(ModImportException.Code.OPEN)

            var extracted = 0
            var manifestJson: JSONObject? = null
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream.buffered(1 shl 16)).use { zis ->
                    val buf = ByteArray(1 shl 16)
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (entry.isDirectory) {
                            zis.closeEntry()
                            continue
                        }
                        val rel = entry.name.replace('\\', '/').trimStart('/')
                        if (rel.isEmpty() || rel.contains(':') || rel.split('/').any { it == ".." }) {
                            throw ModImportException(ModImportException.Code.UNSAFE, rel)
                        }
                        val low = rel.lowercase()
                        if (REFUSED_EXT.any { low.endsWith(it) }) {
                            throw ModImportException(ModImportException.Code.UNSAFE, rel)
                        }
                        val outFile = File(tmp, rel)
                        if (!outFile.canonicalPath.startsWith(tmp.canonicalPath + File.separator)) {
                            throw ModImportException(ModImportException.Code.UNSAFE, rel)
                        }
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val r = zis.read(buf)
                                if (r <= 0) break
                                fos.write(buf, 0, r)
                            }
                        }
                        if (low == "rb2mod.json" || low.endsWith("/rb2mod.json")) {
                            runCatching { manifestJson = JSONObject(outFile.readText()) }
                        }
                        if (ASSET_EXT.any { low.endsWith(it) }) extracted++
                        zis.closeEntry()
                    }
                }
            } ?: throw ModImportException(ModImportException.Code.OPEN)

            if (extracted == 0) throw ModImportException(ModImportException.Code.EMPTY)

            val meta = JSONObject().apply {
                put("name", manifestJson?.optString("name").orEmpty().ifBlank { rawName })
                put("author", manifestJson?.optString("author").orEmpty())
                put("version", manifestJson?.optString("version").orEmpty())
                put("kind", if (manifestJson != null) "rb2mod" else "override")
            }
            File(tmp, ".dbmod_meta.json").writeText(meta.toString(2))

            var folderName = safeFolder
            var idx = 2
            while (File(enabledRoot(title), folderName).exists() || File(disabledRoot(title), folderName).exists()) {
                folderName = "${safeFolder}_$idx"
                idx++
            }
            val dest = File(enabledRoot(title), folderName)
            if (!tmp.renameTo(dest)) {
                tmp.copyRecursively(dest, overwrite = true)
                tmp.deleteRecursively()
            }
            return list(title).first { it.id == folderName }
        } catch (e: ModImportException) {
            tmp.deleteRecursively()
            throw e
        } catch (e: Exception) {
            tmp.deleteRecursively()
            throw ModImportException(ModImportException.Code.IO, e.message ?: e.javaClass.simpleName)
        }
    }

    fun setEnabled(title: GameTitle, mod: InstalledMod, enabled: Boolean) {
        val target = File(if (enabled) enabledRoot(title) else disabledRoot(title), mod.id)
        if (target.canonicalPath == mod.dir.canonicalPath) return
        target.deleteRecursively()
        if (!mod.dir.renameTo(target)) {
            mod.dir.copyRecursively(target, overwrite = true)
            mod.dir.deleteRecursively()
        }
    }

    fun delete(mod: InstalledMod) {
        mod.dir.deleteRecursively()
    }

    /** Writes an active mod manifest (`active_mods.txt`) read by the native override layer on launch. */
    fun syncManifest(title: GameTitle, masterEnabled: Boolean) {
        val out = File(AppPaths.mods(title), "active_mods.txt")
        if (!masterEnabled) {
            out.writeText("")
            return
        }
        val lines = list(title).filter { it.enabled }.map { it.dir.absolutePath }
        out.writeText(lines.joinToString("\n"))
    }

    private fun readMeta(dir: File): JSONObject {
        val f = File(dir, ".dbmod_meta.json")
        if (f.isFile) runCatching { return JSONObject(f.readText()) }
        val rb2m = File(dir, "rb2mod.json")
        if (rb2m.isFile) runCatching { return JSONObject(rb2m.readText()) }
        return JSONObject()
    }

    private fun normalizeKey(fileName: String): String {
        var n = fileName.replace(Regex("^\\d{6}__"), "").lowercase()
        for (p in arrayOf("_ps3_", "_x360_", "_pc_")) n = n.replace(p, "_")
        return n
    }

    private fun sanitizeFolder(name: String): String =
        name.replace(Regex("[^A-Za-z0-9._\\- ]"), " ").trim().replace(Regex("\\s+"), "_").take(64).ifBlank { "Mod" }
}
