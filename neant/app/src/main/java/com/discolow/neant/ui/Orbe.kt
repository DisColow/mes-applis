package com.discolow.neant.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Le grand bouton. Éteint : des ondes sonores s'échappent. Actif : un trou noir aspire tout.
 */
@Composable
fun Orbe(actif: Boolean, occupe: Boolean, toucher: () -> Unit, modifier: Modifier = Modifier) {
    val fige = LocalInspectionMode.current
    var temps by remember { mutableFloatStateOf(3.2f) }
    if (!fige) {
        LaunchedEffect(Unit) {
            val debut = withFrameNanos { it }
            while (true) withFrameNanos { temps = (it - debut) / 1e9f }
        }
    }
    val trou by animateFloatAsState(if (actif) 1f else 0f, tween(1100), label = "trou")
    val gestes = remember { MutableInteractionSource() }
    val appuye by gestes.collectIsPressedAsState()
    val echelle by animateFloatAsState(
        if (appuye) 0.93f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "appui",
    )

    Box(
        modifier
            .aspectRatio(1f)
            .graphicsLayer { scaleX = echelle; scaleY = echelle }
            .clip(CircleShape)
            .clickable(gestes, indication = null, role = Role.Switch, onClick = toucher)
            .semantics {
                contentDescription = if (actif) "Rétablir le son" else "Envoyer le son dans le néant"
            },
    ) {
        Canvas(Modifier.fillMaxSize()) { dessiner(temps, trou, occupe) }
    }
}

/** Nombre entre 0 et 1, toujours le même pour une étincelle donnée. */
private fun hasard(i: Int, sel: Float): Float {
    val x = sin((i + 1) * sel) * 43758.547f
    return x - kotlin.math.floor(x)
}

private fun DrawScope.dessiner(t: Float, trou: Float, occupe: Boolean) {
    val r = size.minDimension / 2
    val c = center

    // Halo.
    drawCircle(
        Brush.radialGradient(
            0f to lerp(Couleurs.violet, Couleurs.orange, trou).copy(alpha = 0.42f),
            0.55f to Couleurs.violet.copy(alpha = 0.16f),
            1f to Color.Transparent,
            center = c, radius = r,
        ),
        r, c,
    )

    // Ondes qui s'échappent quand le son est normal.
    if (trou < 1f) {
        repeat(4) { i ->
            val p = (t * 0.22f + i / 4f) % 1f
            drawCircle(
                Couleurs.violetClair.copy(alpha = (1 - p) * minOf(1f, p * 6) * 0.6f * (1 - trou)),
                r * (0.42f + 0.56f * p), c, style = Stroke(r * 0.012f),
            )
        }
    }

    // Étincelles aspirées en spirale.
    if (trou > 0f) {
        repeat(70) { i ->
            val graine = hasard(i, 12.9898f)
            val vie = (t * (0.16f + 0.14f * hasard(i, 39.425f)) + hasard(i, 78.233f)) % 1f
            val rayon = r * (0.40f + 0.57f * (1 - vie).pow(1.4f))
            val angle = 2 * PI.toFloat() * graine + 5.5f * vie * vie + t * 0.15f
            val alpha = minOf(1f, vie * 5) * minOf(1f, (1 - vie) * 8) * trou
            repeat(3) { k ->
                val a = angle - k * 0.045f
                drawCircle(
                    lerp(Couleurs.violetClair, Couleurs.or, vie).copy(alpha = alpha * (1f - k * 0.3f)),
                    r * (0.012f - k * 0.0025f),
                    Offset(c.x + rayon * cos(a), c.y + rayon * sin(a)),
                )
            }
        }
    }

    // Disque central, puis anneau de feu.
    val coeur = r * (0.40f - 0.02f * trou)
    drawCircle(
        Brush.radialGradient(
            0f to lerp(Couleurs.violet, Color.Black, trou),
            0.8f to lerp(Color(0xFF3A2468), Color.Black, trou),
            1f to lerp(Color(0xFF2A1A50), Color(0xFF1A0B14), trou),
            center = c, radius = coeur,
        ),
        coeur, c,
    )
    val boite = Size(coeur * 2, coeur * 2)
    val coin = Offset(c.x - coeur, c.y - coeur)
    rotate(t * (if (occupe) 260f else 38f), c) {
        val feu = Brush.sweepGradient(
            listOf(Couleurs.or, Couleurs.orange, Couleurs.rose, Couleurs.violetClair, Couleurs.rose, Couleurs.or), c,
        )
        for ((largeur, alpha) in listOf(0.13f to 0.16f, 0.07f to 0.35f, 0.028f to 1f)) {
            drawCircle(feu, coeur, c, alpha = alpha * maxOf(trou, 0.12f), style = Stroke(r * largeur))
        }
        if (occupe) {
            drawArc(Color.White, 0f, 70f, false, coin, boite, style = Stroke(r * 0.03f, cap = StrokeCap.Round))
        }
    }

    // Barres de son : elles s'écrasent à l'approche du trou noir.
    val pas = coeur * 0.24f
    for (i in -2..2) {
        val h = coeur * (0.16f + 0.22f * (0.5f + 0.5f * sin(t * 4.2f + i * 1.7f))) * (1 - trou) * 2
        if (h < 1f) continue
        drawLine(
            Color.White.copy(alpha = 1 - trou),
            Offset(c.x + i * pas * (1 - trou), c.y - h / 2), Offset(c.x + i * pas * (1 - trou), c.y + h / 2),
            coeur * 0.1f, StrokeCap.Round,
        )
    }
}
