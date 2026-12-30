package com.discolow.priorite.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.discolow.priorite.coeur.Branche
import com.discolow.priorite.conduite.Panneau
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PanneauAB1(modifier: Modifier = Modifier, taille: Dp, echelle: () -> Float = { 1f }) {
    val panneau = remember { Panneau() }
    Canvas(modifier.size(taille)) {
        drawIntoCanvas {
            panneau.dessiner(it.nativeCanvas, size.width / 2, size.height / 2, size.width * 0.95f * echelle())
        }
    }
}

private val Bitume = Color(0xFF3A3F4E)
private val Marquage = Color(0xFF8A90A2)

/**
 * Le carrefour vu du dessus, dans le sens de la marche. [branches] vide : route droite sans carrefour.
 * [distance] en mètres jusqu'au carrefour.
 */
@Composable
fun Schema(branches: List<Branche>, distance: Double, alerte: Boolean, modifier: Modifier = Modifier, fond: Color = Fond) {
    val boucle = rememberInfiniteTransition(label = "schema")
    val defile by boucle.animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "defile",
    )
    val arrivee by boucle.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "arrivee",
    )
    val pouls by boucle.animateFloat(
        0f, 1f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "pouls",
    )
    val approche by animateFloatAsState(
        (distance / 150).coerceIn(0.0, 1.0).toFloat(), tween(1000, easing = LinearEasing), label = "approche",
    )
    Canvas(modifier) {
        clipRect {
            val u = size.minDimension
            val centre = Offset(size.width / 2, size.height * if (branches.isEmpty()) 0.5f else 0.42f)
            val l = u * 0.2f
            val loin = size.maxDimension
            fun bout(angle: Float, d: Float): Offset {
                val a = Math.toRadians(angle.toDouble())
                return centre + Offset((sin(a) * d).toFloat(), (-cos(a) * d).toFloat())
            }

            val rues = if (branches.isEmpty()) listOf(Branche(0f, false)) else branches
            val danger = if (alerte) lerp(Rouge, Color(0xFFFF6A5E), pouls) else lerp(Bitume, Rouge, 0.55f)
            drawLine(Bitume, centre, bout(180f, loin), l, StrokeCap.Round)
            rues.filter { !it.prioritaire }.forEach { drawLine(Bitume, centre, bout(it.angle, loin), l, StrokeCap.Round) }
            rues.filter { it.prioritaire }.forEach { drawLine(danger, bout(it.angle, l * 0.5f), bout(it.angle, loin), l) }

            // Les pointillés défilent quand on roule sans carrefour en vue.
            val tiret = u * 0.06f
            val phase = if (branches.isEmpty()) -defile * tiret * 2 else 0f
            val points = PathEffect.dashPathEffect(floatArrayOf(tiret, tiret), phase)
            val marge = if (branches.isEmpty()) 0f else l * 0.75f
            (rues.map { it.angle } + 180f).forEach { a ->
                val (d, f) = if (branches.isEmpty() && a == 0f) return@forEach else bout(a, marge) to bout(a, loin)
                drawLine(
                    Marquage, if (branches.isEmpty()) bout(0f, loin) else d, f, u * 0.008f, pathEffect = points,
                )
            }

            // Celui qui arrive de droite, sur sa propre moitié de chaussée.
            branches.firstOrNull { it.prioritaire }?.let { b ->
                val d = l * 0.8f + (1 - arrivee) * u * 0.38f
                val cote = bout(b.angle + 90f, l * 0.24f) - centre
                vehicule(bout(b.angle, d) + cote, b.angle + 180f, u * 0.075f, Ambre, (arrivee * 4).coerceAtMost(1f))
            }
            val y = if (branches.isEmpty()) 0f else l * 0.85f + approche * u * 0.42f
            vehicule(centre + Offset(l * 0.24f, y), 0f, u * 0.075f, Creme, 1f)

            // La route se perd dans le fond, en haut et en bas.
            val h = size.height * 0.14f
            drawRect(Brush.verticalGradient(listOf(fond, Color.Transparent), 0f, h), size = Size(size.width, h))
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, fond), size.height - h, size.height),
                Offset(0f, size.height - h), Size(size.width, h),
            )
        }
    }
}

private fun DrawScope.vehicule(p: Offset, angle: Float, l: Float, couleur: Color, alpha: Float) = rotate(angle, p) {
    val h = l * 1.9f
    drawRoundRect(couleur, p - Offset(l / 2, h / 2), Size(l, h), CornerRadius(l * 0.32f), alpha = alpha)
    drawRoundRect(
        Fond, p - Offset(l * 0.36f, h * 0.24f), Size(l * 0.72f, h * 0.17f), CornerRadius(l * 0.1f), alpha = alpha * 0.8f,
    )
    drawRoundRect(
        Fond, p + Offset(-l * 0.33f, h * 0.24f), Size(l * 0.66f, h * 0.11f), CornerRadius(l * 0.1f), alpha = alpha * 0.8f,
    )
}
