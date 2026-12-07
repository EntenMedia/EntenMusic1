/*
 * EntenMusic
 * Copyright (C) 2026 EntenMusic contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package de.entenmusic.playback

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** The shape of the cover in [this] layout. */
fun PlayerLayout.coverShape(): Shape = when (this) {
    PlayerLayout.CLASSIC -> RoundedCornerShape(16.dp)
    PlayerLayout.VINYL -> CircleShape
    PlayerLayout.POSTER -> RoundedCornerShape(0.dp)
    PlayerLayout.COMPACT -> RoundedCornerShape(12.dp)
}

/** A turning angle in degrees that advances while [active] and stays where it is when it is not. */
@Composable
fun rememberSpin(active: Boolean): State<Float> {
    val angle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            angle.floatValue = (angle.floatValue + (now - last) / 1_000_000_000f * 24f) % 360f
            last = now
        }
    }
    return angle
}

/** Grooves and the hole in the middle: a cover that looks like a record. */
fun Modifier.vinylGrooves(): Modifier = drawWithContent {
    drawContent()
    val center = Offset(size.width / 2, size.height / 2)
    val radius = size.minDimension / 2
    for (step in 1..9) {
        drawCircle(Color.Black.copy(alpha = 0.18f), radius * (0.28f + step * 0.075f), center, style = Stroke(1.2f))
    }
    drawCircle(Color(0xFF0E0E10), radius * 0.14f, center)
    drawCircle(Color.White.copy(alpha = 0.35f), radius * 0.14f, center, style = Stroke(2f))
}

/**
 * The play and pause button, in a shape that fits the layout: a bare icon, a round disc, a
 * rounded square or a wide pill.
 */
@Composable
fun PlayButton(
    layout: PlayerLayout,
    playing: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.secondary
    val icon = if (playing) PlayerIcons.Pause else PlayerIcons.Play
    when (layout) {
        PlayerLayout.CLASSIC -> IconButton(onClick = onClick, modifier = modifier.size(80.dp)) {
            Icon(icon, description, Modifier.size(64.dp), tint = accent)
        }
        else -> {
            val shape: Shape = when (layout) {
                PlayerLayout.VINYL -> CircleShape
                PlayerLayout.POSTER -> RoundedCornerShape(22.dp)
                else -> RoundedCornerShape(50)
            }
            val size = if (layout == PlayerLayout.COMPACT) Modifier.width(120.dp).height(56.dp) else Modifier.size(76.dp)
            IconButton(onClick = onClick, modifier = modifier.then(size).clip(shape).background(accent)) {
                Icon(icon, description, Modifier.size(40.dp), tint = Color(0xFF0E0E10))
            }
        }
    }
}

/**
 * The progress of the song in one of four looks: a line with a knob, bars like the display of a
 * synthesizer, a wave and lit segments. [value] and [max] are in milliseconds; touching or
 * dragging reports the place through [onScrub] and lets go through [onSeek]. The bars follow a
 * pattern of the song's [seed], they are not an analysis of the sound.
 */
@Composable
fun PlayerProgress(
    style: ProgressStyle,
    value: Float,
    max: Float,
    seed: String,
    playing: Boolean,
    onScrub: (Float) -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fraction = if (max > 0f) (value / max).coerceIn(0f, 1f) else 0f
    val accent = MaterialTheme.colorScheme.secondary
    val rest = Color.White.copy(alpha = 0.28f)
    val transition = rememberInfiniteTransition(label = "progress")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "phase",
    )
    val bars = remember(seed) { PlayerStyle.barHeights(seed, 48) }
    val currentMax by rememberUpdatedState(max)
    val height = when (style) {
        ProgressStyle.LINE -> 36.dp
        ProgressStyle.BARS -> 56.dp
        ProgressStyle.WAVE -> 44.dp
        ProgressStyle.SEGMENTS -> 28.dp
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(Unit) {
                detectTapGestures { offset -> onSeek((offset.x / size.width).coerceIn(0f, 1f) * currentMax) }
            }
            .pointerInput(Unit) {
                var last = 0f
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        last = (offset.x / size.width).coerceIn(0f, 1f) * currentMax
                        onScrub(last)
                    },
                    onDragEnd = { onSeek(last) },
                    onDragCancel = { onSeek(last) },
                ) { change, _ ->
                    last = (change.position.x / size.width).coerceIn(0f, 1f) * currentMax
                    onScrub(last)
                }
            },
    ) {
        val w = size.width
        val h = size.height
        when (style) {
            ProgressStyle.LINE -> {
                val thick = 5.dp.toPx()
                val y = h / 2
                drawRoundRect(rest, Offset(0f, y - thick / 2), Size(w, thick), CornerRadius(thick / 2))
                drawRoundRect(accent, Offset(0f, y - thick / 2), Size(w * fraction, thick), CornerRadius(thick / 2))
                drawCircle(accent, 8.dp.toPx(), Offset(w * fraction, y))
            }

            ProgressStyle.BARS -> {
                val count = bars.size
                val slot = w / count
                val barWidth = slot * 0.62f
                val playhead = (fraction * count).toInt()
                bars.forEachIndexed { index, base ->
                    val near = playing && kotlin.math.abs(index - playhead) <= 2
                    val shown = if (near) (base * (0.7f + 0.3f * pulse)).coerceAtLeast(0.2f) else base
                    val barHeight = h * shown
                    drawRoundRect(
                        color = if (index < playhead) accent else rest,
                        topLeft = Offset(index * slot + (slot - barWidth) / 2, (h - barHeight) / 2),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2),
                    )
                }
            }

            ProgressStyle.WAVE -> {
                val y = h / 2
                val amplitude = h * 0.32f
                val stroke = 3.dp.toPx()
                val split = w * fraction
                val played = Path()
                var x = 0f
                played.moveTo(0f, y)
                while (x <= split) {
                    val shift = if (playing) phase else 0f
                    played.lineTo(x, y + amplitude * sin(x / w * 14f * PI.toFloat() - shift))
                    x += 3f
                }
                drawPath(played, accent, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawLine(rest, Offset(split, y), Offset(w, y), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(accent, 7.dp.toPx(), Offset(split, y))
            }

            ProgressStyle.SEGMENTS -> {
                val count = 28
                val gap = 3.dp.toPx()
                val segment = (w - gap * (count - 1)) / count
                val lit = (fraction * count).toInt()
                repeat(count) { index ->
                    drawRoundRect(
                        color = when {
                            index < lit -> accent
                            index == lit && playing -> accent.copy(alpha = 0.4f + 0.6f * pulse)
                            else -> rest
                        },
                        topLeft = Offset(index * (segment + gap), h * 0.15f),
                        size = Size(segment, h * 0.7f),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                }
            }
        }
    }
}
