// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dfdx047.dragonblast.R
import com.dfdx047.dragonblast.data.GameTitle
import com.dfdx047.dragonblast.data.IsoInspection
import com.dfdx047.dragonblast.ui.components.InfoDialog
import com.dfdx047.dragonblast.ui.components.Logo
import com.dfdx047.dragonblast.ui.screens.AboutScreen
import com.dfdx047.dragonblast.ui.screens.ControlsScreen
import com.dfdx047.dragonblast.ui.screens.DebugScreen
import com.dfdx047.dragonblast.ui.screens.DriversScreen
import com.dfdx047.dragonblast.ui.screens.GameSelectorScreen
import com.dfdx047.dragonblast.ui.screens.GraphicsScreen
import com.dfdx047.dragonblast.ui.screens.HomeScreen
import com.dfdx047.dragonblast.ui.screens.ModsScreen
import com.dfdx047.dragonblast.ui.theme.DbColors
import com.dfdx047.dragonblast.ui.theme.DragonBlastTheme
import com.dfdx047.dragonblast.ui.theme.LocalGamePalette

enum class LauncherTab(
    @StringRes val title: Int,
    val icon: ImageVector,
    val primary: Boolean = true,
    @StringRes val subtitle: Int = 0,
) {
    HOME(R.string.tab_home, Icons.Outlined.Home),
    GRAPHICS(R.string.tab_graphics, Icons.Outlined.Tune),
    CONTROLS(R.string.tab_controls, Icons.Outlined.SportsEsports),
    MORE(R.string.tab_more, Icons.Outlined.MoreHoriz),
    MODS(R.string.tab_mods, Icons.Outlined.Extension, false, R.string.more_mods_sub),
    DRIVERS(R.string.tab_drivers, Icons.Outlined.Memory, false, R.string.more_drivers_sub),
    DEBUG(R.string.tab_debug, Icons.Outlined.BugReport, false, R.string.more_debug_sub),
    ABOUT(R.string.tab_about, Icons.Outlined.Info, false, R.string.more_about_sub),
    ;

    val barTab: LauncherTab get() = if (primary) this else MORE
}

@Composable
fun LauncherApp(vm: LauncherViewModel) {
    DragonBlastTheme(game = if (vm.showSelector) null else vm.selectedGame) {
        val p = LocalGamePalette.current
        var tab by rememberSaveable { mutableStateOf(LauncherTab.HOME) }
        val snackbar = remember { SnackbarHostState() }
        val context = LocalContext.current

        // System back: inside More -> More; on other tabs -> Home; on Home -> Game Selector.
        BackHandler(enabled = !vm.showSelector) {
            if (tab != LauncherTab.HOME) {
                tab = if (tab.primary) LauncherTab.HOME else LauncherTab.MORE
            } else {
                vm.returnToSelector()
            }
        }

        LaunchedEffect(vm.message) {
            val m = vm.message ?: return@LaunchedEffect
            snackbar.showSnackbar(context.getString(m.res, *m.args.toTypedArray()))
            vm.message = null
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            contentWindowInsets = WindowInsets(0),
            containerColor = p.graphite,
        ) { inner ->
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                if (vm.showSelector) {
                    GameSelectorScreen(
                        rb1Install = vm.rb1Install,
                        rb2Install = vm.rb2Install,
                        initialGame = vm.selectedGame,
                        onSelect = { chosen ->
                            tab = LauncherTab.HOME
                            vm.selectGame(chosen)
                        },
                    )
                } else {
                    val wide = maxWidth > maxHeight && maxWidth >= 600.dp
                    if (wide) {
                        Row(Modifier.fillMaxSize()) {
                            SideRail(tab, vm.selectedGame, onSwitchGame = { vm.returnToSelector() }) { tab = it }
                            Column(Modifier.weight(1f).fillMaxHeight()) {
                                BusyBar(vm.busy)
                                Page(tab, vm) { tab = it }
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            if (tab != LauncherTab.HOME) Header(vm.selectedGame) { vm.returnToSelector() }
                            BusyBar(vm.busy)
                            Box(Modifier.weight(1f).fillMaxWidth()) { Page(tab, vm) { tab = it } }
                            BottomTabs(tab) { tab = it }
                        }
                    }
                }
            }
        }

        // Non-blocking ISO Verifier warning dialog
        vm.pendingIsoWarning?.let { insp ->
            IsoWarningDialog(
                insp = insp,
                onCancel = { vm.dismissIsoWarning() },
                onContinueAnyway = { vm.confirmIsoWarningContinueAnyway() },
            )
        }

        if (vm.showNoEngine) {
            InfoDialog(stringResource(R.string.no_engine_title), stringResource(R.string.no_engine_text)) { vm.showNoEngine = false }
        }

        vm.update?.let { r ->
            AlertDialog(
                onDismissRequest = { vm.update = null },
                containerColor = p.slateHigh,
                title = { Text(stringResource(R.string.update_title, r.version)) },
                text = {
                    Text(
                        r.notes.ifBlank { stringResource(R.string.update_no_notes) },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textDim,
                        modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    )
                },
                confirmButton = {
                    TextButton(onClick = { vm.installUpdate(context, r) }) {
                        Text(stringResource(R.string.update_install), color = p.accent)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { vm.update = null }) {
                        Text(stringResource(R.string.update_later))
                    }
                },
            )
        }
    }
}

@Composable
private fun IsoWarningDialog(
    insp: IsoInspection,
    onCancel: () -> Unit,
    onContinueAnyway: () -> Unit,
) {
    val p = LocalGamePalette.current
    val targetName = if (insp.targetTitle == GameTitle.RB1) "Raging Blast 1" else "Raging Blast 2"
    val detectedName = when (insp.detectedGame) {
        GameTitle.RB1 -> "Raging Blast 1 (4E4D0803)"
        GameTitle.RB2 -> "Raging Blast 2 (4E4D0826)"
        null -> insp.detectedTitleId.ifBlank { "?" }
    }
    val (titleRes, body) = when (insp.verdict) {
        IsoInspection.Verdict.WRONG_GAME ->
            R.string.iso_warn_wrong_game_title to stringResource(R.string.iso_warn_wrong_game_body, detectedName, targetName)
        IsoInspection.Verdict.RB2_REV0 ->
            R.string.iso_warn_rev0_title to stringResource(R.string.iso_warn_rev0_body)
        else ->
            R.string.iso_warn_variant_title to stringResource(
                R.string.iso_warn_variant_body,
                targetName,
                insp.detectedTitleId.ifBlank { "?" },
                insp.xexSha256.take(12),
            )
    }
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = p.slateHigh,
        title = { Text(stringResource(titleRes), color = DbColors.Warn) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(body, style = MaterialTheme.typography.bodyMedium, color = p.textDim)
                Text(
                    stringResource(R.string.iso_warn_nonblocking_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textFaint,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onContinueAnyway) {
                Text(stringResource(R.string.iso_continue_anyway), color = p.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.cancel), color = p.textDim)
            }
        },
    )
}

@Composable
private fun Page(tab: LauncherTab, vm: LauncherViewModel, goTo: (LauncherTab) -> Unit) {
    AnimatedContent(tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "page") { t ->
        Box(Modifier.fillMaxSize()) {
            when (t) {
                LauncherTab.HOME -> HomeScreen(vm, goTo)
                LauncherTab.GRAPHICS -> GraphicsScreen(vm) { goTo(LauncherTab.DRIVERS) }
                LauncherTab.CONTROLS -> ControlsScreen(vm)
                LauncherTab.MORE -> MoreScreen(goTo)
                LauncherTab.MODS -> SubPage(LauncherTab.MODS, goTo) { ModsScreen(vm) }
                LauncherTab.DRIVERS -> SubPage(LauncherTab.DRIVERS, goTo) { DriversScreen(vm) }
                LauncherTab.DEBUG -> SubPage(LauncherTab.DEBUG, goTo) { DebugScreen(vm) }
                LauncherTab.ABOUT -> SubPage(LauncherTab.ABOUT, goTo) { AboutScreen(vm) }
            }
        }
    }
}

@Composable
private fun Header(game: GameTitle, onSwitchGame: () -> Unit) {
    val p = LocalGamePalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(p.ink, p.graphite)))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(R.drawable.app_logo),
            null,
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Logo(22, text = if (game == GameTitle.RB1) "RAGING BLAST" else "RAGING BLAST 2")
            Text(
                stringResource(if (game == GameTitle.RB1) R.string.header_subtitle_rb1 else R.string.header_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = p.textFaint,
            )
        }
        IconButton(onClick = onSwitchGame) {
            Icon(Icons.Outlined.SwapHoriz, stringResource(R.string.switch_game), tint = p.accent)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, p.accent.copy(alpha = 0.45f), Color.Transparent))))
}

@Composable
private fun BottomTabs(selected: LauncherTab, onSelect: (LauncherTab) -> Unit) {
    val p = LocalGamePalette.current
    Column(Modifier.fillMaxWidth().background(p.ink)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.lineSoft))
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            LauncherTab.entries.filter { it.primary }.forEach { t ->
                TabItem(t, t == selected.barTab, Modifier.weight(1f)) { onSelect(t) }
            }
        }
    }
}

@Composable
private fun MoreScreen(goTo: (LauncherTab) -> Unit) {
    val p = LocalGamePalette.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LauncherTab.entries.filter { !it.primary }.forEach { t ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.slate)
                    .border(1.dp, p.lineSoft, RoundedCornerShape(18.dp))
                    .clickable { goTo(t) }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(p.slateHigh),
                    contentAlignment = Alignment.Center,
                ) { Icon(t.icon, null, tint = p.accent, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(t.title), style = MaterialTheme.typography.titleMedium, color = p.text)
                    Text(stringResource(t.subtitle), style = MaterialTheme.typography.bodySmall, color = p.textFaint)
                }
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = p.textFaint)
            }
        }
    }
}

@Composable
private fun SubPage(tab: LauncherTab, goTo: (LauncherTab) -> Unit, content: @Composable () -> Unit) {
    val p = LocalGamePalette.current
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { goTo(LauncherTab.MORE) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back), tint = p.textDim, modifier = Modifier.padding(8.dp).size(20.dp))
            Text(stringResource(tab.title), style = MaterialTheme.typography.titleMedium, color = p.text)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

@Composable
private fun TabItem(tab: LauncherTab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalGamePalette.current
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            Modifier
                .width(18.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) p.accent else Color.Transparent),
        )
        Icon(tab.icon, null, tint = if (selected) p.accent else p.textFaint, modifier = Modifier.size(22.dp))
        Text(
            stringResource(tab.title),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = if (selected) p.text else p.textFaint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SideRail(selected: LauncherTab, game: GameTitle, onSwitchGame: () -> Unit, onSelect: (LauncherTab) -> Unit) {
    val p = LocalGamePalette.current
    Row(Modifier.fillMaxHeight()) {
        Column(
            Modifier.fillMaxHeight().width(84.dp).background(p.ink).padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.slateHigh)
                    .border(1.dp, p.accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onSwitchGame)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.SwapHoriz, stringResource(R.string.switch_game), tint = p.accent, modifier = Modifier.size(16.dp))
                    Text(
                        if (game == GameTitle.RB1) "RB1" else "RB2",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.text,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LauncherTab.entries.filter { it.primary }.forEach { t ->
                TabItem(t, t == selected.barTab, Modifier.fillMaxWidth().padding(horizontal = 6.dp)) { onSelect(t) }
            }
        }
        Box(Modifier.fillMaxHeight().width(1.dp).background(p.lineSoft))
    }
}

@Composable
private fun BusyBar(busy: Busy?) {
    if (busy == null) return
    val p = LocalGamePalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(p.slateHigh)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            stringResource(busy.label) + if (busy.detail.isNotEmpty()) " · ${busy.detail}" else "",
            style = MaterialTheme.typography.bodySmall,
            color = p.textDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(5.dp))
        if (busy.progress != null) {
            LinearProgressIndicator(
                progress = { busy.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(),
                color = p.accent, trackColor = p.slateHighest, drawStopIndicator = {},
            )
        } else {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = p.accent, trackColor = p.slateHighest)
        }
    }
}
