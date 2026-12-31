// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dfdx047.dragonblast.R
import com.dfdx047.dragonblast.data.GameTitle
import com.dfdx047.dragonblast.data.InstallState
import com.dfdx047.dragonblast.ui.components.ClashStage
import com.dfdx047.dragonblast.ui.components.Logo
import com.dfdx047.dragonblast.ui.components.Pill
import com.dfdx047.dragonblast.ui.theme.DbColors
import com.dfdx047.dragonblast.ui.theme.Rajdhani
import com.dfdx047.dragonblast.ui.theme.Rb1Palette
import com.dfdx047.dragonblast.ui.theme.Rb2Palette

/**
 * Initial Game Selector screen: clean, bold cards with dedicated procedural art for
 * **Dragon Ball: Raging Blast** (Solar Cobalt / Ki Storm) and **Dragon Ball: Raging Blast 2**
 * (Graphite / Ember Clash). Fully navigable by touch and physical gamepad (D-Pad / A).
 */
@Composable
fun GameSelectorScreen(
    rb1Install: InstallState?,
    rb2Install: InstallState?,
    initialGame: GameTitle,
    onSelect: (GameTitle) -> Unit,
) {
    val titles = listOf(GameTitle.RB1, GameTitle.RB2)
    var focusedIndex by rememberSaveable { mutableIntStateOf(if (initialGame == GameTitle.RB1) 0 else 1) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF070A11), Color(0xFF0E121B), Color(0xFF090B10)),
                ),
            )
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.DirectionLeft, Key.DirectionUp -> {
                        focusedIndex = 0
                        true
                    }
                    Key.DirectionRight, Key.DirectionDown -> {
                        focusedIndex = 1
                        true
                    }
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter, Key.ButtonA, Key.Spacebar -> {
                        onSelect(titles[focusedIndex])
                        true
                    }
                    else -> false
                }
            },
    ) {
        val wide = maxWidth >= 560.dp
        val compactSquare = maxWidth <= 560.dp && maxHeight <= 560.dp

        Column(
            Modifier
                .fillMaxSize()
                .then(if (!wide && !compactSquare) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = if (compactSquare) 12.dp else 20.dp, vertical = if (compactSquare) 10.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactSquare) 10.dp else 16.dp),
        ) {
            // Header
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Logo(if (compactSquare) 24 else 30)
                    Text(
                        stringResource(R.string.selector_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = DbColors.TextDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Pill(stringResource(R.string.selector_badge), DbColors.Steel)
            }

            // Two dedicated game cards
            if (wide || compactSquare) {
                Row(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(if (compactSquare) 10.dp else 16.dp),
                ) {
                    GameTitleCard(
                        title = GameTitle.RB1,
                        install = rb1Install,
                        focused = focusedIndex == 0,
                        compact = compactSquare,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { focusedIndex = 0; onSelect(GameTitle.RB1) },
                    )
                    GameTitleCard(
                        title = GameTitle.RB2,
                        install = rb2Install,
                        focused = focusedIndex == 1,
                        compact = compactSquare,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { focusedIndex = 1; onSelect(GameTitle.RB2) },
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    GameTitleCard(
                        title = GameTitle.RB1,
                        install = rb1Install,
                        focused = focusedIndex == 0,
                        compact = false,
                        modifier = Modifier.fillMaxWidth().height(270.dp),
                        onClick = { focusedIndex = 0; onSelect(GameTitle.RB1) },
                    )
                    GameTitleCard(
                        title = GameTitle.RB2,
                        install = rb2Install,
                        focused = focusedIndex == 1,
                        compact = false,
                        modifier = Modifier.fillMaxWidth().height(270.dp),
                        onClick = { focusedIndex = 1; onSelect(GameTitle.RB2) },
                    )
                }
            }

            // Bottom gamepad/touch hint
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Outlined.SportsEsports, null, tint = DbColors.TextFaint, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.selector_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = DbColors.TextFaint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun GameTitleCard(
    title: GameTitle,
    install: InstallState?,
    focused: Boolean,
    compact: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val isRb1 = title == GameTitle.RB1
    val palette = if (isRb1) Rb1Palette else Rb2Palette
    val ready = install?.playable == true
    val scale by animateFloatAsState(if (focused) 1.015f else 1f, tween(180), label = "cardScale")
    val shape = RoundedCornerShape(if (compact) 18.dp else 22.dp)

    Box(
        modifier
            .scale(scale)
            .clip(shape)
            .background(palette.slate)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) palette.accent else palette.line,
                shape = shape,
            )
            .clickable(onClick = onClick),
    ) {
        // Dedicated procedural game backdrop (Cobalt Ki Storm for RB1, Ember Beam Clash for RB2)
        ClashStage(ready = ready, game = title, modifier = Modifier.fillMaxSize())

        // Dedicated emblem overlay (bold geometric "I" / "II" aura insignia)
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.78f
            val cy = h * 0.36f
            val r = minOf(w, h) * 0.28f

            // Subtle energy halo behind the numeral
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.24f), palette.secondary.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.65f,
                ),
                radius = r * 1.65f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = palette.accent.copy(alpha = 0.35f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx()),
            )
            if (isRb1) {
                // RB1: sharp diagonal energy lightning bolt + single pillar
                val p = Path().apply {
                    moveTo(cx - r * 0.22f, cy - r * 0.55f)
                    lineTo(cx + r * 0.15f, cy - r * 0.55f)
                    lineTo(cx - r * 0.02f, cy + r * 0.55f)
                    lineTo(cx - r * 0.38f, cy + r * 0.55f)
                    close()
                }
                drawPath(p, palette.accent.copy(alpha = 0.22f))
                drawLine(palette.secondary.copy(alpha = 0.7f), Offset(cx - r * 0.75f, cy + r * 0.5f), Offset(cx + r * 0.75f, cy - r * 0.45f), 2.2.dp.toPx(), StrokeCap.Round)
            } else {
                // RB2: twin kinetic shock-arcs
                drawArc(
                    color = palette.accent.copy(alpha = 0.65f),
                    startAngle = -35f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.18f, cy - r * 1.18f),
                    size = androidx.compose.ui.geometry.Size(r * 2.36f, r * 2.36f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = palette.secondary.copy(alpha = 0.55f),
                    startAngle = 145f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.18f, cy - r * 1.18f),
                    size = androidx.compose.ui.geometry.Size(r * 2.36f, r * 2.36f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Dark readability scrim at top & bottom
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to palette.ink.copy(alpha = 0.72f),
                        0.45f to Color.Transparent,
                        1f to palette.ink.copy(alpha = 0.90f),
                    ),
                ),
        )

        // Content overlay
        Column(
            Modifier
                .fillMaxSize()
                .padding(if (compact) 12.dp else 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isRb1) "RAGING BLAST" else "RAGING BLAST 2",
                        fontFamily = Rajdhani,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 20.sp else 26.sp,
                        letterSpacing = 1.5.sp,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(if (isRb1) R.string.rb1_card_sub else R.string.rb2_card_sub),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    if (isRb1) "I" else "II",
                    fontFamily = Rajdhani,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 30.sp else 40.sp,
                    color = palette.accent.copy(alpha = 0.85f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(if (isRb1) R.string.rb1_card_desc else R.string.rb2_card_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textDim,
                    maxLines = if (compact) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val pillText = when {
                        install == null -> stringResource(R.string.status_checking)
                        ready -> stringResource(R.string.status_ready)
                        install.installed -> stringResource(R.string.status_incomplete)
                        else -> stringResource(R.string.status_no_iso)
                    }
                    val pillColor = when {
                        install == null -> palette.secondary
                        ready -> DbColors.Ok
                        else -> DbColors.Warn
                    }
                    Pill(pillText, pillColor)
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (focused) palette.accent else palette.slateHighest)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.selector_open),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (focused) palette.onAccent else palette.text,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            null,
                            tint = if (focused) palette.onAccent else palette.accent,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}
