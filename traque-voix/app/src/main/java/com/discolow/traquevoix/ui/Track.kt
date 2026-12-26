package com.discolow.traquevoix.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.discolow.traquevoix.data.Level
import kotlin.math.abs
import kotlin.math.sin

/** Une zone colorée d'une piste, en secondes. */
class Zone(val start: Float, val end: Float, val level: Level)

/** La piste d'un fichier : son volume en gris, et la voix cherchée passée au surligneur. */
@Composable fun Track(shape: List<Float>, seconds: Float, zones: List<Zone>, modifier: Modifier = Modifier, at: Float = -1f) {
    val rest = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f); val ink = MaterialTheme.colorScheme.onSurface
    val open = remember { Animatable(0f) }; LaunchedEffect(Unit) { open.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    val mark = MaterialTheme.colorScheme.tertiary
    Canvas(modifier) {
        if (seconds <= 0) return@Canvas
        val r = CornerRadius(3.dp.toPx())
        for (z in zones) if (z.level != Level.NO) {
            val x = z.start / seconds * size.width; val w = maxOf(3.dp.toPx(), (z.end - z.start) / seconds * size.width) * open.value
            if (z.level == Level.YES) drawRoundRect(Signal, Offset(x, 0f), Size(w, size.height), r)
            else drawRoundRect(mark.copy(alpha = 0.28f), Offset(x, 0f), Size(w, size.height), r)
        }
        val step = size.width / maxOf(1, shape.size); val w = step * 0.56f
        shape.forEachIndexed { i, v ->
            val t = (i + 0.5f) / shape.size * seconds; val on = zones.any { it.level == Level.YES && t >= it.start && t <= it.end }
            val h = maxOf(w, size.height * 0.78f * v * open.value); drawRoundRect(if (on) OnSignal.copy(alpha = 0.75f) else rest, Offset(i * step + (step - w) / 2, (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
        }
        if (at >= 0) { val x = at / seconds * size.width; drawLine(ink, Offset(x, -4f), Offset(x, size.height + 4f), 2.dp.toPx()) }
    }
}

/** Pendant l'écoute : un faisceau balaie la piste. */
@Composable fun Scan(part: Float, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "faisceau").animateFloat(0f, 1f, infiniteRepeatable(tween(1900, easing = LinearEasing)), label = "faisceau")
    val p by animateFloatAsState(part, tween(500), label = "avancement"); val rest = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f); val done = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val n = 56; val step = size.width / n; val w = step * 0.52f
        for (i in 0 until n) {
            val x = (i + 0.5f) / n; val near = (1 - abs(x - t) * 9).coerceIn(0f, 1f)
            val v = 0.18f + 0.3f * abs(sin(i * 0.9f) * sin(i * 0.37f + 1)) + 0.45f * near * abs(sin(i * 1.7f + t * 14)); val h = size.height * v
            drawRoundRect(if (x <= p) done.copy(alpha = 0.55f + 0.45f * near) else rest, Offset(i * step + (step - w) / 2, (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
        }
        val c = t * size.width; val wide = 34.dp.toPx()
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Signal.copy(alpha = 0.35f), Color.Transparent), c - wide, c + wide), Offset(c - wide, 0f), Size(2 * wide, size.height))
    }
}

/** L'emblème : un son dont un passage est surligné. */
@Composable fun Emblem(size: Dp, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "emblème").animateFloat(0f, 6.2832f, infiniteRepeatable(tween(5200, easing = LinearEasing)), label = "emblème")
    val ink = MaterialTheme.colorScheme.primary
    Canvas(modifier.size(size * 1.6f, size)) {
        val n = 23; val step = this.size.width / n; val w = step * 0.54f; val a = 8 + 1.5f * sin(t).coerceIn(-1f, 1f); val b = a + 6
        drawRoundRect(Signal, Offset(a * step, this.size.height * 0.06f), Size((b - a) * step, this.size.height * 0.88f), CornerRadius(step * 0.7f))
        for (i in 0 until n) { val on = i + 0.5f > a && i + 0.5f < b; val v = 0.12f + 0.5f * abs(sin(i * 0.75f + 0.4f) * sin(i * 0.31f + 0.8f)) * (1 + 0.25f * sin(2 * t + i)); val h = this.size.height * v
            drawRoundRect(if (on) OnSignal else ink.copy(alpha = 0.55f), Offset(i * step + (step - w) / 2, (this.size.height - h) / 2), Size(w, h), CornerRadius(w / 2)) }
    }
}

/** La pastille d'une personne : son initiale sur une couleur à elle. */
@Composable fun Face(name: String, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val hue = (abs(name.lowercase().hashCode()) % 12) * 30f; val dark = MaterialTheme.colorScheme.background.red < 0.5f
    Box(modifier.size(size).clip(CircleShape).background(Color.hsl(hue, 0.35f, if (dark) 0.32f else 0.82f)), Alignment.Center) {
        Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = Color.hsl(hue, 0.5f, if (dark) 0.88f else 0.22f), style = if (size > 60.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge)
    }
}
