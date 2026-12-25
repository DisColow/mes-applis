package com.discolow.echo.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val PAIRS = listOf(0xFFFF9C6B to 0xFFD0487E, 0xFFFFC26B to 0xFFE0653A, 0xFFB78BFF to 0xFF5B3FC4, 0xFF7ED6C4 to 0xFF1F7F8C, 0xFFFF8FA8 to 0xFF9A3BA0, 0xFF8FB8FF to 0xFF3E4FC2, 0xFFC7DB74 to 0xFF4C8A4B, 0xFFF3A6E0 to 0xFF7E3FB0)
fun orbColors(print: List<Float>): Pair<Color, Color> { val k = if (print.isEmpty()) 0 else (abs(print[7] * 131 + print[90] * 57 + print[150] * 311) * 10).toInt() % PAIRS.size; return Color(PAIRS[k].first) to Color(PAIRS[k].second) }

/**
 * Le portrait d'une voix : une forme dessinée à partir de son empreinte, donc unique. [alive] : elle ondule ;
 * [energy], de 0 à 1 : elle s'agite, quand la voix parle ou s'enregistre.
 */
@Composable fun Orb(print: List<Float>, size: Dp, modifier: Modifier = Modifier, alive: Boolean = false, energy: Float = 0f) {
    val (a, b) = remember(print) { orbColors(print) }
    val push by animateFloatAsState(energy, spring(stiffness = Spring.StiffnessMediumLow), label = "énergie")
    // Sans animation demandée, rien n'est redessiné à chaque image.
    val turn = if (alive) rememberInfiniteTransition(label = "onde").animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "tour") else remember { mutableFloatStateOf(0f) }
    val waves = remember(print) { List(3) { layer -> List(6) { k -> val i = layer * 12 + k * 2; if (print.size < 40) Triple(k + 2, 0.5f / (k + 2), k * 1.7f + layer) else Triple(k + 2, print[i].coerceIn(-0.8f, 0.8f) * 1.5f / (k + 1.6f), print[i + 1] * 8) } } }
    val path = remember { Path() }
    Canvas(modifier.size(size)) {
        val c = Offset(this.size.width / 2, this.size.height / 2); val r = this.size.minDimension / 2; val t = turn.value
        for (layer in 0..2) {
            val base = r * (0.80f - 0.17f * layer) * (1 + 0.08f * push)
            path.reset()
            val n = 72
            for (i in 0..n) {
                val angle = 2 * PI * i / n; var d = 0.0
                for ((k, amp, phase) in waves[layer]) d += amp * (1 + 1.4f * push) * sin(k * angle + phase + t * (if (k % 2 == 0) 1 else -1) * (1 + layer % 2))
                val q = base * (1 + (0.17 * d).coerceIn(-0.22, 0.22)).toFloat()
                val x = c.x + q * cos(angle).toFloat(); val y = c.y + q * sin(angle).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, Brush.linearGradient(listOf(a, b), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)), alpha = listOf(0.28f, 0.5f, 1f)[layer])
        }
        if (size > 90.dp) drawCircle(Color.White, r * 0.16f, Offset(c.x - r * 0.16f, c.y - r * 0.18f), alpha = 0.16f)
    }
}

/** Des ondes qui s'éloignent, derrière la forme d'une voix. */
@Composable fun Ripples(size: Dp, color: Color, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "ondes").animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "ondes")
    Canvas(modifier.size(size)) { for (i in 0..2) { val p = (t + i / 3f) % 1f; drawCircle(color, this.size.minDimension / 2 * (0.5f + 0.5f * p), alpha = (1 - p) * 0.45f, style = Stroke(2.dp.toPx())) } }
}
