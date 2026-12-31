// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.security.MessageDigest

/**
 * Storage layout under Android/data/<package>/files (no storage permission required, reachable over ADB).
 * RB2 keeps the original paths (`game/`, `saves/`, `cache/`, `logs/`, `perf/`); RB1 uses isolated
 * `*_rb1/` folders so saves, caches, controls and mods never leak between the two games.
 */
object AppPaths {
    lateinit var root: File
        private set
    lateinit var internal: File
        private set
    private var allRoots: List<File> = emptyList()

    fun init(context: Context) {
        val ext = context.getExternalFilesDirs(null)?.filterNotNull().orEmpty()
        allRoots = if (ext.isNotEmpty()) ext else listOf(context.filesDir)
        root = allRoots.first()
        internal = context.filesDir
    }

    fun game(title: GameTitle = GameTitle.RB2): File {
        val primary = File(root, title.gameDirName)
        if (File(primary, "default.xex").isFile) return primary
        for (alt in allRoots.drop(1)) {
            val cand = File(alt, title.gameDirName)
            if (File(cand, "default.xex").isFile) return cand
        }
        return primary
    }
    fun saves(title: GameTitle = GameTitle.RB2) = File(root, title.savesDirName)
    fun cache(title: GameTitle = GameTitle.RB2) = File(root, title.cacheDirName)
    fun logs(title: GameTitle = GameTitle.RB2) = File(root, title.logsDirName)
    fun perf(title: GameTitle = GameTitle.RB2) = File(root, title.perfDirName)
    fun mods(title: GameTitle = GameTitle.RB2) = File(root, title.modsDirName).also { it.mkdirs() }
    fun controls(title: GameTitle = GameTitle.RB2) = File(internal, title.controlsDirName)

    // Backwards-compatible properties (default to RB2)
    val game get() = game(GameTitle.RB2)
    val saves get() = saves(GameTitle.RB2)
    val cache get() = cache(GameTitle.RB2)
    val logs get() = logs(GameTitle.RB2)
    val perf get() = perf(GameTitle.RB2)
    val controls get() = controls(GameTitle.RB2)

    /** Downloaded / imported drivers, one folder each (meta.json + .so). */
    val driverStore get() = File(internal, "driver_store")
    /** Per-game active custom driver directory (RB2: drivers/custom, RB1: drivers/custom_rb1). */
    fun activeDriver(title: GameTitle = GameTitle.RB2) = File(internal, "drivers/${title.driverDirName}")
    /** Per-game last-driver status file written by custom_driver.cpp. */
    fun lastDriverFile(title: GameTitle = GameTitle.RB2) = File(internal, "drivers/${title.lastDriverFileName}")
    val activeDriver get() = activeDriver(GameTitle.RB2)
    val tmp get() = File(internal, "tmp").also { it.mkdirs() }
}

/** Legacy RB2 constants kept for references. */
object GameDisc {
    const val XEX_SIZE = 7_151_616L
    val ACCEPTED_XEX_SHA256 = GameTitle.RB2.acceptedXexSha256
    const val ORIGINAL_XEX_SHA256_PREFIX = "a7008a47c69d5620"
    val PACKS = listOf("data/X360/st_pack_x360.dir")
}

data class InstallState(
    val title: GameTitle,
    val installed: Boolean,
    val xexOk: Boolean,
    val packsOk: Boolean,
    val sizeBytes: Long,
    val fileCount: Int,
    val unverified: Boolean = false,
) {
    val playable get() = installed && xexOk && packsOk

    companion object {
        fun scan(title: GameTitle = GameTitle.RB2): InstallState {
            val dir = AppPaths.game(title)
            val xex = File(dir, "default.xex")
            if (!xex.isFile) return InstallState(title, false, false, false, 0, 0, false)
            var size = 0L
            var count = 0
            dir.walkTopDown().filter { it.isFile }.forEach { size += it.length(); count++ }
            val afsCount = File(dir, "data/X360").listFiles()
                ?.count { it.name.startsWith("st_pack_") && it.name.endsWith(".afs") } ?: 0
            val packs = GameDisc.PACKS.all { File(dir, it).isFile } && afsCount >= title.minAfsPacks
            val unverified = File(dir, ".unverified_iso").isFile
            // Accept exact expected size OR a non-empty valid XEX2 (> 1 MiB) when imported via "Continue anyway"
            val xexOk = xex.length() == title.expectedXexSize || (unverified && xex.length() >= (1L shl 20))
            return InstallState(title, true, xexOk, packs, size, count, unverified)
        }
    }
}

/**
 * Result of pre-import non-blocking ISO verification (reads XDVDFS + default.xex header & SHA-256 directly
 * from the ISO before extracting several GB).
 */
data class IsoInspection(
    val uri: Uri,
    val targetTitle: GameTitle,
    val verdict: Verdict,
    val detectedTitleId: String = "",
    val detectedMediaId: String = "",
    val detectedGame: GameTitle? = null,
    val xexSize: Long = 0L,
    val xexSha256: String = "",
    val fileCount: Int = 0,
    val totalBytes: Long = 0L,
    val detail: String = "",
) {
    enum class Verdict {
        /** Exact verified USA dump for the chosen game (RB1 USA or RB2 USA Rev 1). */
        VERIFIED,
        /** User picked RB1 ISO in the RB2 slot, or RB2 ISO in the RB1 slot. */
        WRONG_GAME,
        /** User picked RB2 USA Rev 0 (v1.0) instead of Rev 1 (v1.1). */
        RB2_REV0,
        /** Valid Xbox 360 ISO with default.xex, but different hash / region / mod / translation. */
        UNVERIFIED_VARIANT,
        /** Not an Xbox 360 ISO, missing default.xex, or damaged filesystem table. */
        INVALID,
    }

    val canContinueAnyway: Boolean
        get() = verdict == Verdict.WRONG_GAME || verdict == Verdict.RB2_REV0 || verdict == Verdict.UNVERIFIED_VARIANT
}

/** Why an ISO failed to open or extract. */
class IsoFailure(val reason: Reason, val detail: String = "") : Exception(detail) {
    enum class Reason {
        OPEN, NOT_XBOX, INCOMPLETE, NO_XEX, NO_SPACE, ZEROED, WRONG_VERSION, ORIGINAL_RELEASE, DAMAGED_TABLE, MOVE, IO,
    }
}

/**
 * Fast non-blocking verifier & XDVDFS extractor for both Raging Blast 1 and Raging Blast 2 ISOs.
 */
object IsoInstaller {
    private const val SECTOR = 2048
    private val PARTITIONS = longArrayOf(0L, 0x2080000L, 0xFD90000L, 0x18300000L)
    private val MAGIC = "MICROSOFT*XBOX*MEDIA".toByteArray(Charsets.US_ASCII)
    private const val SKIP_DIR = "\$SystemUpdate"

    private class Entry(val path: String, val sector: Long, val size: Long)

    /**
     * Fast pre-check (< 1s): inspects XDVDFS partition, parses XEX2 Title ID / Media ID, and hashes
     * `default.xex` without writing anything to disk. Never blocks translated or modded ISOs when the
     * caller offers "Continue anyway".
     */
    fun inspect(context: Context, uri: Uri, targetTitle: GameTitle): IsoInspection {
        val pfd = try {
            context.contentResolver.openFileDescriptor(uri, "r")
        } catch (_: Exception) {
            null
        } ?: return IsoInspection(uri, targetTitle, IsoInspection.Verdict.INVALID, detail = "OPEN")

        pfd.use { fd ->
            FileInputStream(fd.fileDescriptor).use { input ->
                val ch = input.channel
                try {
                    val imageSize = ch.size()
                    val (base, rootSector, rootSize) = findPartition(ch)
                        ?: return IsoInspection(uri, targetTitle, IsoInspection.Verdict.INVALID, detail = "NOT_XBOX")
                    val files = ArrayList<Entry>()
                    val dirs = ArrayList<String>()
                    walk(ch, base, rootSector, rootSize, "", files, dirs, 0)
                    var total = 0L
                    var xexEntry: Entry? = null
                    for (e in files) {
                        total += e.size
                        if (base + e.sector * SECTOR + e.size > imageSize) {
                            return IsoInspection(uri, targetTitle, IsoInspection.Verdict.INVALID, detail = "INCOMPLETE:${e.path}")
                        }
                        if (e.path.equals("default.xex", ignoreCase = true)) xexEntry = e
                    }
                    if (xexEntry == null) {
                        return IsoInspection(uri, targetTitle, IsoInspection.Verdict.INVALID, detail = "NO_XEX")
                    }

                    // Read XEX2 header (first 4096 bytes) + compute SHA-256 of default.xex
                    val xexPos = base + xexEntry.sector * SECTOR
                    val headLen = minOf(4096L, xexEntry.size).toInt()
                    val headBuf = read(ch, xexPos, headLen)
                        ?: return IsoInspection(uri, targetTitle, IsoInspection.Verdict.INVALID, detail = "INCOMPLETE:default.xex")
                    val headBytes = ByteArray(headLen).also { headBuf.get(it) }
                    val (titleId, mediaId) = parseXex2Ids(headBytes)

                    val sha = MessageDigest.getInstance("SHA-256")
                    val buf = ByteBuffer.allocateDirect(1 shl 20)
                    val heap = ByteArray(1 shl 20)
                    var pos = xexPos
                    var left = xexEntry.size
                    while (left > 0) {
                        buf.clear()
                        buf.limit(minOf(buf.capacity().toLong(), left).toInt())
                        val n = ch.read(buf, pos)
                        if (n <= 0) return IsoInspection(uri, targetTitle, IsoInspection.Verdict.INVALID, detail = "INCOMPLETE:default.xex")
                        buf.flip()
                        buf.get(heap, 0, n)
                        sha.update(heap, 0, n)
                        pos += n
                        left -= n
                    }
                    val xexSha = sha.digest().joinToString("") { "%02x".format(it) }
                    val detectedGame = GameTitle.fromTitleId(titleId)

                    val verdict = when {
                        xexSha in targetTitle.acceptedXexSha256 -> IsoInspection.Verdict.VERIFIED
                        detectedGame != null && detectedGame != targetTitle -> IsoInspection.Verdict.WRONG_GAME
                        targetTitle == GameTitle.RB2 &&
                            targetTitle.rev0XexPrefix != null &&
                            xexSha.startsWith(targetTitle.rev0XexPrefix) -> IsoInspection.Verdict.RB2_REV0
                        else -> IsoInspection.Verdict.UNVERIFIED_VARIANT
                    }

                    return IsoInspection(
                        uri = uri,
                        targetTitle = targetTitle,
                        verdict = verdict,
                        detectedTitleId = titleId,
                        detectedMediaId = mediaId,
                        detectedGame = detectedGame,
                        xexSize = xexEntry.size,
                        xexSha256 = xexSha,
                        fileCount = files.size,
                        totalBytes = total,
                    )
                } catch (f: IsoFailure) {
                    return IsoInspection(uri, targetTitle, IsoInspection.Verdict.INVALID, detail = "${f.reason.name}:${f.detail}")
                } catch (e: Exception) {
                    return IsoInspection(uri, targetTitle, IsoInspection.Verdict.INVALID, detail = "IO:${e.message ?: ""}")
                }
            }
        }
    }

    /** Parses Xbox 360 XEX2 optional headers to extract Title ID and Media ID (big-endian). */
    private fun parseXex2Ids(head: ByteArray): Pair<String, String> {
        if (head.size < 32) return "" to ""
        if (head[0] != 'X'.code.toByte() || head[1] != 'E'.code.toByte() ||
            head[2] != 'X'.code.toByte() || head[3] != '2'.code.toByte()
        ) return "" to ""
        val bb = ByteBuffer.wrap(head).order(ByteOrder.BIG_ENDIAN)
        val headerCount = bb.getInt(20)
        if (headerCount <= 0 || headerCount > 128) return "" to ""
        for (i in 0 until headerCount) {
            val off = 24 + i * 8
            if (off + 8 > head.size) break
            val key = bb.getInt(off)
            val value = bb.getInt(off + 4)
            if (key == 0x00040006 && value >= 0 && value + 16 <= head.size) {
                val mediaId = "%08X".format(bb.getInt(value))
                val titleId = "%08X".format(bb.getInt(value + 12))
                return titleId to mediaId
            }
        }
        return "" to ""
    }

    /** Runs on a worker thread. Returns (files, bytes). */
    fun install(
        context: Context,
        uri: Uri,
        targetTitle: GameTitle = GameTitle.RB2,
        allowUnverified: Boolean = false,
        progress: (done: Long, total: Long, file: String) -> Unit,
    ): Pair<Int, Long> {
        val pfd = try {
            context.contentResolver.openFileDescriptor(uri, "r")
        } catch (_: Exception) {
            null
        } ?: throw IsoFailure(IsoFailure.Reason.OPEN)
        pfd.use {
            FileInputStream(it.fileDescriptor).use { input ->
                try {
                    return extract(input.channel, AppPaths.game(targetTitle), targetTitle, allowUnverified, progress)
                } catch (e: IOException) {
                    throw IsoFailure(IsoFailure.Reason.IO, e.message ?: "")
                }
            }
        }
    }

    private fun findPartition(ch: FileChannel): Triple<Long, Long, Long>? {
        for (off in PARTITIONS) {
            val b = read(ch, off + 32L * SECTOR, 28) ?: continue
            val m = ByteArray(MAGIC.size)
            b.get(m)
            if (m.contentEquals(MAGIC)) {
                val rootSector = b.int.toLong() and 0xFFFFFFFFL
                val rootSize = b.int.toLong() and 0xFFFFFFFFL
                return Triple(off, rootSector, rootSize)
            }
        }
        return null
    }

    private fun extract(
        ch: FileChannel,
        dest: File,
        targetTitle: GameTitle,
        allowUnverified: Boolean,
        progress: (Long, Long, String) -> Unit,
    ): Pair<Int, Long> {
        val imageSize = ch.size()
        val (base, rootSector, rootSize) = findPartition(ch) ?: throw IsoFailure(IsoFailure.Reason.NOT_XBOX)

        val files = ArrayList<Entry>()
        val dirs = ArrayList<String>()
        walk(ch, base, rootSector, rootSize, "", files, dirs, 0)
        var total = 0L
        var hasXex = false
        for (e in files) {
            total += e.size
            if (base + e.sector * SECTOR + e.size > imageSize) throw IsoFailure(IsoFailure.Reason.INCOMPLETE, e.path)
            if (e.path == "default.xex") hasXex = true
        }
        if (!hasXex) throw IsoFailure(IsoFailure.Reason.NO_XEX)

        val parent = dest.parentFile!!
        parent.mkdirs()
        val free = parent.usableSpace
        if (free < total + (256L shl 20)) {
            throw IsoFailure(IsoFailure.Reason.NO_SPACE, String.format(java.util.Locale.ROOT, "%.1f|%.1f", total / 1e9, free / 1e9))
        }

        val tmp = File(dest.path + ".installing")
        tmp.deleteRecursively()
        tmp.mkdirs()
        dirs.forEach { File(tmp, it).mkdirs() }

        var xexSha: String? = null
        var done = 0L
        val buf = ByteBuffer.allocateDirect(4 shl 20)
        val heap = ByteArray(4 shl 20)
        try {
            for (e in files) {
                val out = File(tmp, e.path)
                val sha = if (e.path == "default.xex") MessageDigest.getInstance("SHA-256") else null
                var headZero = true
                var headChecked = false
                var tail = ByteArray(0)
                FileOutputStream(out).use { os ->
                    var pos = base + e.sector * SECTOR
                    var left = e.size
                    while (left > 0) {
                        buf.clear()
                        buf.limit(minOf(buf.capacity().toLong(), left).toInt())
                        val n = ch.read(buf, pos)
                        if (n <= 0) throw IsoFailure(IsoFailure.Reason.INCOMPLETE, e.path)
                        buf.flip()
                        buf.get(heap, 0, n)
                        os.write(heap, 0, n)
                        sha?.update(heap, 0, n)
                        if (!headChecked) {
                            headZero = allZero(heap, 0, minOf(n, SECTOR))
                            headChecked = true
                        }
                        if (left - n < SECTOR) {
                            val keep = minOf(n, SECTOR)
                            tail = heap.copyOfRange(n - keep, n)
                        }
                        pos += n
                        left -= n
                        done += n
                        progress(done, total, e.path)
                    }
                }
                if (e.size >= 65536 && (headZero || (e.size >= (16L shl 20) && allZero(tail, 0, tail.size)))) {
                    throw IsoFailure(IsoFailure.Reason.ZEROED, e.path)
                }
                if (sha != null) xexSha = sha.digest().joinToString("") { "%02x".format(it) }
            }
        } catch (f: Exception) {
            tmp.deleteRecursively()
            throw f
        }

        val got = xexSha ?: ""
        val verified = got in targetTitle.acceptedXexSha256
        if (!verified && !allowUnverified) {
            tmp.deleteRecursively()
            val isRev0 = targetTitle.rev0XexPrefix != null && got.startsWith(targetTitle.rev0XexPrefix)
            throw IsoFailure(if (isRev0) IsoFailure.Reason.ORIGINAL_RELEASE else IsoFailure.Reason.WRONG_VERSION, got)
        }
        if (!verified) {
            File(tmp, ".unverified_iso").writeText(got)
        }

        // Swap by renaming, so a failure never leaves the device without a working install.
        val old = File(dest.path + ".old")
        old.deleteRecursively()
        if (dest.exists() && !dest.renameTo(old)) {
            tmp.deleteRecursively()
            throw IsoFailure(IsoFailure.Reason.MOVE)
        }
        if (!tmp.renameTo(dest)) {
            if (old.exists()) old.renameTo(dest)
            tmp.deleteRecursively()
            throw IsoFailure(IsoFailure.Reason.MOVE)
        }
        old.deleteRecursively()
        return files.size to total
    }

    private fun walk(ch: FileChannel, base: Long, sector: Long, size: Long, path: String, files: MutableList<Entry>, dirs: MutableList<String>, depth: Int) {
        if (size == 0L) return
        if (depth > 32 || size > (64L shl 20)) throw IsoFailure(IsoFailure.Reason.DAMAGED_TABLE)
        val table = read(ch, base + sector * SECTOR, size.toInt()) ?: throw IsoFailure(IsoFailure.Reason.INCOMPLETE, path)
        node(ch, base, table, 0, path, files, dirs, depth, HashSet())
    }

    private fun node(ch: FileChannel, base: Long, t: ByteBuffer, o: Int, path: String, files: MutableList<Entry>, dirs: MutableList<String>, depth: Int, seen: MutableSet<Int>) {
        if (o in seen || o + 14 > t.limit()) return
        seen += o
        val left = t.getShort(o).toInt() and 0xFFFF
        val right = t.getShort(o + 2).toInt() and 0xFFFF
        val start = t.getInt(o + 4).toLong() and 0xFFFFFFFFL
        val length = t.getInt(o + 8).toLong() and 0xFFFFFFFFL
        val attr = t.get(o + 12).toInt() and 0xFF
        val nlen = t.get(o + 13).toInt() and 0xFF
        if (left == 0xFFFF && right == 0xFFFF && start == 0xFFFFFFFFL) return
        if (o + 14 + nlen > t.limit()) return
        val name = String(ByteArray(nlen) { t.get(o + 14 + it) }, Charsets.ISO_8859_1)
        if ('/' in name || '\\' in name || name == ".." || name == ".") throw IsoFailure(IsoFailure.Reason.DAMAGED_TABLE)
        if (left != 0) node(ch, base, t, left * 4, path, files, dirs, depth, seen)
        val rel = if (path.isEmpty()) name else "$path/$name"
        if (attr and 0x10 != 0) {
            if (!(path.isEmpty() && name.equals(SKIP_DIR, true))) {
                dirs += rel
                walk(ch, base, start, length, rel, files, dirs, depth + 1)
            }
        } else {
            files += Entry(rel, start, length)
        }
        if (right != 0) node(ch, base, t, right * 4, path, files, dirs, depth, seen)
    }

    private fun read(ch: FileChannel, pos: Long, len: Int): ByteBuffer? {
        val b = ByteBuffer.allocate(len).order(ByteOrder.LITTLE_ENDIAN)
        while (b.hasRemaining()) {
            if (ch.read(b, pos + b.position()) <= 0) return null
        }
        b.flip()
        return b
    }

    private fun allZero(b: ByteArray, from: Int, to: Int): Boolean {
        for (i in from until to) if (b[i].toInt() != 0) return false
        return true
    }
}
