// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast.data

import android.content.Context
import org.json.JSONObject
import java.io.DataInputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Why the game code could not be unpacked; each reason has its own message. */
class GameLibException(val reason: Reason, val detail: String = "") : Exception(detail) {
    enum class Reason { NO_ENGINE, NO_XEX, UNSUPPORTED_VERSION, IO }
}

/**
 * Per-game encrypted native library unpacker (RB2: libgame{,_v80}.zdat, RB1: libgame_rb1{,_v80}.zdat).
 * Each title is decrypted strictly with the SHA-256 of its own default.xex PE image.
 */
object GameLib {
    private fun assetName(title: GameTitle) = "${title.libAssetPrefix}${CpuSet.suffix}.zdat"
    private fun metaName(title: GameTitle) = "${title.libAssetPrefix}${CpuSet.suffix}.json"

    @JvmStatic
    fun file(context: Context): File = file(context, GameTitle.active(context))

    fun file(context: Context, title: GameTitle): File = File(context.filesDir, title.libSoName)

    private fun stamp(context: Context, title: GameTitle) = File(context.filesDir, title.libStampName)

    private class Meta(val titleId: String, val keySha256: String, val id: String, val size: Long)

    private fun meta(context: Context, title: GameTitle): Meta = context.assets.open(metaName(title)).use { s ->
        val j = JSONObject(s.readBytes().decodeToString())
        Meta(j.getString("title_id"), j.getString("key_sha256"), j.getString("id"), j.getLong("size"))
    }

    /** This APK carries the encrypted engine for [title] on this CPU. */
    fun inApk(context: Context, title: GameTitle = GameTitle.RB2): Boolean = try {
        context.assets.open(metaName(title)).close()
        true
    } catch (_: Exception) {
        false
    }

    /** The decrypted .so for the active game is ready and matches this APK. */
    @JvmStatic
    fun ready(context: Context): Boolean = ready(context, GameTitle.active(context))

    fun ready(context: Context, title: GameTitle): Boolean = try {
        val m = meta(context, title)
        val f = file(context, title)
        val ok = f.length() == m.size && stamp(context, title).readText() == m.id
        if (ok && f.canWrite()) {
            // Android 14-16 W^X policy: dlopen'd shared libraries in private storage must be read-only (0444).
            try {
                android.system.Os.chmod(f.absolutePath, 0b100_100_100)
            } catch (_: Throwable) {
                f.setReadOnly()
            }
        }
        ok
    } catch (_: Exception) {
        false
    }

    @JvmStatic
    private external fun nativeXexImage(path: String, titleOut: IntArray, errorOut: Array<String?>): ByteArray?

    fun install(context: Context, title: GameTitle = GameTitle.RB2, onProgress: (Long, Long) -> Unit = { _, _ -> }) {
        if (!inApk(context, title)) throw GameLibException(GameLibException.Reason.NO_ENGINE, title.id)
        val m = meta(context, title)
        if (ready(context, title)) return
        val xex = File(AppPaths.game(title), "default.xex")
        if (!xex.isFile) throw GameLibException(GameLibException.Reason.NO_XEX)
        System.loadLibrary("xeximage")
        val titleOut = IntArray(1)
        val error = arrayOfNulls<String>(1)
        val pe = nativeXexImage(xex.absolutePath, titleOut, error)
        val sha256 = { b: ByteArray -> MessageDigest.getInstance("SHA-256").digest(b) }
        val key = pe?.let(sha256)
        if (key == null || sha256(key).hex() != m.keySha256) {
            throw GameLibException(
                GameLibException.Reason.UNSUPPORTED_VERSION,
                "title ID %08X%s; expected %s".format(titleOut[0], error[0]?.let { " ($it)" } ?: "", m.titleId),
            )
        }

        val out = file(context, title)
        val part = File(out.parentFile, out.name + ".part")
        val started = System.currentTimeMillis()
        val asset = assetName(title)
        stamp(context, title).delete()
        try {
            context.assets.open(asset).use { raw ->
                val input = DataInputStream(raw.buffered(1 shl 20))
                val header = ByteArray(24).also { input.readFully(it) }
                val hb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                if (hb.getInt(0) != 0x3154445A) throw GameLibException(GameLibException.Reason.IO, asset)
                val chunk = hb.getInt(4)
                val size = hb.getLong(8)
                val nonce = ByteArray(12).also { System.arraycopy(header, 16, it, 0, 8) }
                val spec = SecretKeySpec(key, "AES")
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                val buf = ByteArray(chunk + 16)
                part.outputStream().buffered(1 shl 20).use { o ->
                    var done = 0L
                    var i = 0
                    while (done < size) {
                        val n = minOf(chunk.toLong(), size - done).toInt()
                        input.readFully(buf, 0, n + 16)
                        ByteBuffer.wrap(nonce, 8, 4).order(ByteOrder.BIG_ENDIAN).putInt(i)
                        cipher.init(Cipher.DECRYPT_MODE, spec, GCMParameterSpec(128, nonce))
                        cipher.updateAAD(header)
                        o.write(cipher.doFinal(buf, 0, n + 16))
                        done += n
                        i++
                        onProgress(done, size)
                    }
                }
            }
            if (out.exists()) {
                out.setWritable(true)
                out.delete()
            }
            if (!part.renameTo(out)) throw GameLibException(GameLibException.Reason.IO, out.name)
            // Android 14-16 W^X policy: dlopen'd code in private filesDir must be read-only (0444).
            try {
                android.system.Os.chmod(out.absolutePath, 0b100_100_100)
            } catch (_: Throwable) {
                out.setReadOnly()
            }
            stamp(context, title).writeText(m.id)
        } catch (e: javax.crypto.AEADBadTagException) {
            throw GameLibException(GameLibException.Reason.UNSUPPORTED_VERSION, "$asset: ${e.message}")
        } finally {
            part.delete()
        }
        val line = "${out.name} ready (${CpuSet.describe()}, ${out.length() / (1 shl 20)} MB, id ${m.id}, " +
            "title ${m.titleId}, ${System.currentTimeMillis() - started} ms)"
        android.util.Log.i("DragonBlast", line)
        try {
            File(AppPaths.logs(title).apply { mkdirs() }, "update.log").appendText(
                "${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.ROOT).format(java.util.Date())} $line\n",
            )
        } catch (_: Exception) {
        }
    }

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
}
