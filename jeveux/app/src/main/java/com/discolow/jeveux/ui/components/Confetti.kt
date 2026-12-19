package com.discolow.jeveux.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import com.discolow.jeveux.ui.theme.Jv
import kotlin.math.sin
import kotlin.random.Random

private data class Bit(val x: Float, val delay: Float, val speed: Float, val sway: Float, val spin: Float, val size: Float, val color: Int, val round: Boolean)

/** Petite pluie de confettis quand un défi est fait. */
@Composable
fun Confetti(onEnd: () -> Unit, modifier: Modifier = Modifier) {
    val bits = remember {
        val r = Random(System.nanoTime())
        List(90) { Bit(r.nextFloat(), r.nextFloat() * 0.35f, 0.7f + r.nextFloat() * 0.6f, r.nextFloat() * 6f, r.nextFloat() * 720f, 8f + r.nextFloat() * 10f, it % 4, r.nextBoolean()) }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(2600, easing = LinearEasing))
        onEnd()
    }
    val palette = listOf(Jv.Coral, Jv.Sun, Jv.Turquoise, Jv.Violet)
    Canvas(modifier.fillMaxSize()) {
        for (b in bits) {
            val p = ((t.value - b.delay) / (1f - b.delay)).coerceIn(0f, 1f)
            if (p <= 0f) continue
            val y = -40f + p * b.speed * (size.height + 80f)
            val x = b.x * size.width + sin((p * b.sway + b.x * 10f).toDouble()).toFloat() * 30f
            val c = palette[b.color].copy(alpha = (1.2f - p).coerceIn(0f, 1f))
            val s = b.size * density / 2.5f
            rotate(b.spin * p, Offset(x, y)) {
                if (b.round) drawCircle(c, s / 2, Offset(x, y))
                else drawRect(c, Offset(x - s / 2, y - s / 4), Size(s, s / 2))
            }
        }
    }
}
