// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dfdx047.dragonblast.R
import com.dfdx047.dragonblast.data.GameTitle
import com.dfdx047.dragonblast.data.ModStore
import com.dfdx047.dragonblast.ui.LauncherViewModel
import com.dfdx047.dragonblast.ui.components.CardsPage
import com.dfdx047.dragonblast.ui.components.Divider
import com.dfdx047.dragonblast.ui.components.Level
import com.dfdx047.dragonblast.ui.components.SectionCard
import com.dfdx047.dragonblast.ui.components.SettingSwitch
import com.dfdx047.dragonblast.ui.components.StatusLine
import com.dfdx047.dragonblast.ui.components.formatBytes
import com.dfdx047.dragonblast.ui.components.help
import com.dfdx047.dragonblast.ui.theme.LocalGamePalette

@Composable
fun ModsScreen(vm: LauncherViewModel) {
    val p = LocalGamePalette.current
    val s = vm.settings
    val game = vm.selectedGame
    val mods = vm.installedMods
    val conflicts = ModStore.conflicts(mods)

    val pickMod = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) vm.importMod(uri)
    }

    CardsPage {
        SectionCard(
            stringResource(R.string.mods_title),
            Icons.Outlined.Extension,
            subtitle = stringResource(if (game == GameTitle.RB1) R.string.mods_sub_rb1 else R.string.mods_sub_rb2),
        ) {
            SettingSwitch(
                stringResource(R.string.mods_enable_master),
                help(R.string.mods_enable_master_short, R.string.mods_enable_master_long),
                s.modsEnabled,
            ) { v -> vm.setModsEnabled(v) }

            OutlinedButton(
                onClick = { pickMod.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                enabled = vm.busy == null,
                border = BorderStroke(1.dp, p.line),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Outlined.Add, null, tint = p.accent)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.mods_import_btn), color = p.text)
            }

            if (mods.isEmpty()) {
                Text(stringResource(R.string.mods_empty), style = MaterialTheme.typography.bodySmall, color = p.textDim)
            } else {
                Divider()
                mods.forEach { mod ->
                    val clashes = conflicts[mod.id]
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.slateHigh)
                            .border(1.dp, p.lineSoft, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(mod.name, style = MaterialTheme.typography.bodyLarge, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = buildString {
                                    if (mod.author.isNotBlank()) append(mod.author).append(" · ")
                                    append(mod.kind.uppercase())
                                    append(" · ").append(mod.fileCount).append(" · ").append(formatBytes(mod.sizeBytes))
                                }
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = p.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Switch(
                                checked = mod.enabled,
                                onCheckedChange = { vm.toggleMod(mod, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = p.graphite,
                                    checkedTrackColor = p.accent,
                                    uncheckedThumbColor = p.textDim,
                                    uncheckedTrackColor = p.slateHighest,
                                ),
                            )
                            IconButton(onClick = { vm.deleteMod(mod) }) {
                                Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.files_delete), tint = p.textDim, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (!clashes.isNullOrEmpty()) {
                            StatusLine(stringResource(R.string.mods_conflict, clashes.joinToString(", ")), Level.WARN)
                        }
                    }
                }
            }
        }

        if (game == GameTitle.RB2) {
            SectionCard(
                stringResource(R.string.rb2_extras_title),
                Icons.Outlined.Groups,
                subtitle = stringResource(R.string.rb2_extras_sub),
            ) {
                SettingSwitch(
                    stringResource(R.string.rb2_tag_team),
                    help(R.string.rb2_tag_team_short, R.string.rb2_tag_team_long),
                    s.tagTeamEnhanced,
                ) { v -> vm.update { it.copy(tagTeamEnhanced = v) } }
            }
        }
    }
}
