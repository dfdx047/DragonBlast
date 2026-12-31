// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast.data

import android.content.Context
import java.io.File

/**
 * The two supported titles in the unified Dragon Blast launcher:
 * - [RB1]: Dragon Ball: Raging Blast (2009, Xbox 360 USA, Title ID 4E4D0803)
 * - [RB2]: Dragon Ball: Raging Blast 2 (2010, Xbox 360 USA Rev 1, Title ID 4E4D0826)
 *
 * RB2 keeps the exact folder names, SharedPreferences ("options") and libgame asset name
 * ("libgame") used by v0.3.x so upgrading over an existing installation preserves everything.
 * RB1 has completely isolated directories, saves, controls, mods and SharedPreferences.
 */
enum class GameTitle(
    val id: String,
    val titleId: String,
    val expectedMediaId: String,
    val expectedXexSize: Long,
    val acceptedXexSha256: Set<String>,
    val rev0XexPrefix: String?,
    val minAfsPacks: Int,
    val gameDirName: String,
    val savesDirName: String,
    val cacheDirName: String,
    val logsDirName: String,
    val perfDirName: String,
    val modsDirName: String,
    val controlsDirName: String,
    val prefsName: String,
    val logFileName: String,
    val libAssetPrefix: String,
    val libSoName: String,
    val libStampName: String,
    val driverDirName: String,
    val lastDriverFileName: String,
) {
    RB1(
        id = "rb1",
        titleId = "4E4D0803",
        expectedMediaId = "27BD6978",
        expectedXexSize = 7_512_064L,
        acceptedXexSha256 = setOf("b013ce4a2671ec0c852af93fa6c99888893bb1c009127b521aff122bb7c6e6a1"),
        rev0XexPrefix = null,
        minAfsPacks = 3,
        gameDirName = "game_rb1",
        savesDirName = "saves_rb1",
        cacheDirName = "cache_rb1",
        logsDirName = "logs_rb1",
        perfDirName = "perf_rb1",
        modsDirName = "mods_rb1",
        controlsDirName = "controls_rb1",
        prefsName = "options_rb1",
        logFileName = "rb1.log",
        libAssetPrefix = "libgame_rb1",
        libSoName = "libgame_rb1.so",
        libStampName = "libgame_rb1.id",
        driverDirName = "custom_rb1",
        lastDriverFileName = "last_driver_rb1.txt",
    ),
    RB2(
        id = "rb2",
        titleId = "4E4D0826",
        expectedMediaId = "45ACA4A0",
        expectedXexSize = 7_151_616L,
        acceptedXexSha256 = setOf("d0291e647c33a5837a5d3521198ecb67a4e8d9bee80bbf691254a234e3ee989c"),
        rev0XexPrefix = "a7008a47c69d5620",
        minAfsPacks = 6,
        gameDirName = "game",
        savesDirName = "saves",
        cacheDirName = "cache",
        logsDirName = "logs",
        perfDirName = "perf",
        modsDirName = "mods_rb2",
        controlsDirName = "controls",
        prefsName = "options",
        logFileName = "rb2.log",
        libAssetPrefix = "libgame",
        libSoName = "libgame.so",
        libStampName = "libgame.id",
        driverDirName = "custom",
        lastDriverFileName = "last_driver.txt",
    ),
    ;

    fun other(): GameTitle = if (this == RB1) RB2 else RB1

    companion object {
        private const val STATE_PREFS = "dragonblast_active_game"
        private const val KEY_ACTIVE = "active_game_id"

        @JvmStatic
        fun fromId(id: String?): GameTitle = entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: RB2

        @JvmStatic
        fun fromTitleId(titleId: String?): GameTitle? =
            entries.firstOrNull { it.titleId.equals(titleId, ignoreCase = true) }

        @JvmStatic
        fun active(context: Context): GameTitle {
            val id = context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE).getString(KEY_ACTIVE, RB2.id)
            return fromId(id)
        }

        @JvmStatic
        fun setActive(context: Context, title: GameTitle) {
            context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE, title.id)
                .commit()
        }

        @JvmStatic
        fun activePrefsName(context: Context): String = active(context).prefsName

        @JvmStatic
        fun activeGameDirName(context: Context): String = active(context).gameDirName

        @JvmStatic
        fun activeSavesDirName(context: Context): String = active(context).savesDirName

        @JvmStatic
        fun activeCacheDirName(context: Context): String = active(context).cacheDirName

        @JvmStatic
        fun activeLogsDirName(context: Context): String = active(context).logsDirName

        @JvmStatic
        fun activePerfDirName(context: Context): String = active(context).perfDirName

        @JvmStatic
        fun activeModsDirName(context: Context): String = active(context).modsDirName

        @JvmStatic
        fun activeControlsDirName(context: Context): String = active(context).controlsDirName

        @JvmStatic
        fun activeLogFileName(context: Context): String = active(context).logFileName

        @JvmStatic
        fun activeDriverDirName(context: Context): String = active(context).driverDirName

        @JvmStatic
        fun activeLastDriverFileName(context: Context): String = active(context).lastDriverFileName

        @JvmStatic
        fun activeLibSoFile(context: Context): File = File(context.filesDir, active(context).libSoName)
    }
}
