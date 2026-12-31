package com.discolow.sotaque.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.discolow.sotaque.coeur.Humeur
import kotlinx.coroutines.delay

private val PlumeJour = Color(0xFF20242F)
private val PlumeNuit = Color(0xFF46506B) // sinon il se perd sur le fond sombre
private val Rouge = Color(0xFFD6402F)
private val Ocre = Color(0xFFF2B134)
private val Bleu = Color(0xFF3F7FDB)
private val Vert = Color(0xFF3FA067)
private val Creme = Color(0xFFFFF8E8)

/** Zé, le coq de Barcelos. Il cligne des yeux, ouvre le bec quand il [parle], et change selon son [humeur]. */
@Composable fun Coq(taille: Dp, modifier: Modifier = Modifier, humeur: Humeur = Humeur.CALME, parle: Boolean = false, vivant: Boolean = true) {
    val oeil = remember { Animatable(1f) }
    val bec = remember { Animatable(0f) }
    val saut = remember { Animatable(0f) }
    val tete by animateFloatAsState(when (humeur) { Humeur.PENSE -> -9f; Humeur.FIERTE -> 5f; else -> 0f }, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "tête")
    if (vivant) LaunchedEffect(Unit) {
        while (true) {
            delay(2600L + (0..1800).random())
            oeil.animateTo(0.08f, tween(70)); oeil.animateTo(1f, tween(110))
        }
    }
    LaunchedEffect(parle) {
        // Un nombre fini de battements : le coq ne redessine pas l'écran quand il se tait.
        if (parle) repeat(40) { bec.animateTo(1f, tween(110)); bec.animateTo(0.15f, tween(130)) }
        bec.animateTo(0f, tween(100))
    }
    LaunchedEffect(humeur) {
        if (humeur == Humeur.JOIE || humeur == Humeur.FIERTE) repeat(2) {
            saut.animateTo(1f, tween(170, easing = FastOutSlowInEasing)); saut.animateTo(0f, tween(210))
        }
    }
    val plume = if (LocalTeintes.current.sombre) PlumeNuit else PlumeJour
    Canvas(modifier.size(taille).semantics { contentDescription = "Zé, le coach" }) {
        val u = size.minDimension / 100f
        scale(u, u, Offset.Zero) { translate(top = -5f * saut.value) { dessiner(oeil.value, bec.value, tete, humeur, plume) } }
    }
}

private fun chemin(f: Path.() -> Unit) = Path().apply(f)
private fun coeur(x: Float, y: Float, r: Float) = chemin {
    moveTo(x, y + r)
    cubicTo(x - 1.7f * r, y - 0.2f * r, x - 0.9f * r, y - 1.3f * r, x, y - 0.4f * r)
    cubicTo(x + 0.9f * r, y - 1.3f * r, x + 1.7f * r, y - 0.2f * r, x, y + r)
    close()
}

/** Dessin sur une grille de 100 × 100. */
private fun DrawScope.dessiner(oeil: Float, bec: Float, angle: Float, humeur: Humeur, plume: Color) {
    // Pattes
    for (x in listOf(43f, 55f)) {
        drawLine(Ocre, Offset(x, 80f), Offset(x, 93f), 3.4f, StrokeCap.Round)
        drawLine(Ocre, Offset(x - 5f, 94.5f), Offset(x + 6f, 94.5f), 3.4f, StrokeCap.Round)
    }
    // Queue : trois plumes de couleur
    listOf(Triple(Rouge, 0f, 0f), Triple(Ocre, 5f, 7f), Triple(Bleu, 11f, 13f)).forEach { (c, dx, dy) ->
        drawPath(chemin {
            moveTo(36f, 70f)
            cubicTo(14f + dx, 70f, 3f + dx, 46f + dy, 13f + dx, 30f + dy)
            cubicTo(20f + dx, 26f + dy, 25f + dx, 34f + dy, 22f + dx, 41f + dy)
            cubicTo(22f + dx, 52f + dy, 32f, 56f, 42f, 56f)
            close()
        }, c)
    }
    // Corps, d'une seule courbe avec le cou
    drawPath(chemin {
        moveTo(56f, 24f)
        cubicTo(48f, 38f, 34f, 42f, 28f, 56f)
        cubicTo(22f, 74f, 36f, 85f, 51f, 85f)
        cubicTo(70f, 85f, 79f, 71f, 77f, 54f)
        cubicTo(76f, 44f, 78f, 34f, 76f, 25f)
        close()
    }, plume)
    // Décor peint : cœurs et points, comme sur les coqs de Barcelos
    drawPath(coeur(61f, 64f, 6.5f), Rouge)
    drawPath(coeur(61f, 63.6f, 2.6f), Ocre)
    val points = listOf(47f to 73f, 53f to 77f, 61f to 78.5f, 69f to 75.5f, 73f to 69f)
    points.forEachIndexed { i, (x, y) -> drawCircle(if (i % 2 == 0) Creme else Ocre, 1.5f, Offset(x, y)) }
    // Aile
    drawPath(chemin {
        moveTo(33f, 58f); cubicTo(38f, 50f, 50f, 51f, 52f, 59f); cubicTo(52f, 68f, 40f, 72f, 33f, 58f); close()
    }, Vert)
    drawPath(chemin { moveTo(38f, 59f); cubicTo(41f, 63f, 45f, 63f, 48f, 60f) }, Creme, style = Stroke(1.6f, cap = StrokeCap.Round))

    rotate(angle, Offset(66f, 36f)) {
        // Crête
        drawPath(chemin {
            moveTo(54f, 20f)
            cubicTo(48f, 10f, 56f, 5f, 60f, 11f)
            cubicTo(60f, 1f, 70f, 1f, 70f, 10f)
            cubicTo(75f, 4f, 83f, 9f, 77f, 19f)
            close()
        }, Rouge)
        // Barbillons
        drawOval(Rouge, Offset(74f, 34f), Size(7.5f, 13f))
        // Tête
        drawCircle(plume, 14.5f, Offset(65.5f, 27f))
        // Bec : la partie basse descend quand il parle
        rotate(16f * bec, Offset(77f, 29f)) {
            drawPath(chemin { moveTo(77f, 28.5f); lineTo(89f, 30.5f); lineTo(77.5f, 34f); close() }, Color(0xFFD99216))
        }
        rotate(-8f * bec, Offset(77f, 27f)) {
            drawPath(chemin { moveTo(77f, 22.5f); quadraticTo(86f, 23f, 92f, 30f); lineTo(77.5f, 30f); close() }, Ocre)
        }
        // Joue peinte
        drawCircle(Rouge.copy(alpha = .75f), 2.8f, Offset(62f, 34f))
        // Œil
        val c = Offset(69f, 24f)
        if (humeur == Humeur.FIERTE) {
            drawArc(Creme, 200f, 140f, false, Offset(c.x - 5f, c.y - 3.5f), Size(10f, 9f), style = Stroke(2.4f, cap = StrokeCap.Round))
        } else scale(1f, oeil, c) {
            drawCircle(Creme, 5.4f, c)
            val regard = if (humeur == Humeur.PENSE) Offset(0.6f, -2f) else Offset(1.2f, 0.3f)
            drawCircle(plume, 2.8f, c + regard)
            drawCircle(Creme, 0.9f, c + regard + Offset(0.9f, -1f))
        }
        if (humeur == Humeur.PENSE) drawLine(Creme, Offset(64f, 15.5f), Offset(72f, 14f), 1.8f, StrokeCap.Round)
    }
}

/** Un carreau d'azulejo, répété en frise discrète derrière les en-têtes. */
fun DrawScope.azulejos(cote: Float, trait: Color) {
    val lignes = (size.height / cote).toInt() + 1
    val colonnes = (size.width / cote).toInt() + 1
    val e = Stroke(cote / 38f)
    for (i in 0..lignes) for (j in 0..colonnes) {
        val o = Offset(j * cote, i * cote)
        val c = o + Offset(cote / 2, cote / 2)
        for (q in 0..3) rotate(90f * q, c) {
            drawArc(trait, 0f, 90f, false, Offset(o.x - cote * .3f, o.y - cote * .3f), Size(cote * .6f, cote * .6f), style = e)
            drawPath(chemin {
                moveTo(c.x, c.y)
                quadraticTo(c.x + cote * .15f, c.y - cote * .16f, c.x, c.y - cote * .36f)
                quadraticTo(c.x - cote * .15f, c.y - cote * .16f, c.x, c.y)
            }, trait, style = e)
        }
        drawOval(trait, Rect(c, cote * .05f).topLeft, Size(cote * .1f, cote * .1f))
    }
}
