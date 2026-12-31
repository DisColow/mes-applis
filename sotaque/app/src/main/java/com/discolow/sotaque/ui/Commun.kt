package com.discolow.sotaque.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.discolow.sotaque.coeur.Humeur
import com.discolow.sotaque.coeur.Parole
import kotlin.math.sin
import kotlin.random.Random

/** Réduit légèrement sous le doigt. */
@Composable private fun Modifier.enfonce(source: MutableInteractionSource): Modifier {
    val appui by source.collectIsPressedAsState()
    val e by animateFloatAsState(if (appui) .96f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "appui")
    return graphicsLayer { scaleX = e; scaleY = e }
}

enum class Genre { PLEIN, DOUX, SIMPLE }

@Composable fun Bouton(texte: String, modifier: Modifier = Modifier, genre: Genre = Genre.PLEIN, icone: ImageVector? = null, actif: Boolean = true, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val c = MaterialTheme.colorScheme
    val (fond, encre) = when (genre) { Genre.PLEIN -> c.primary to c.onPrimary; Genre.DOUX -> c.primaryContainer to c.onPrimaryContainer; Genre.SIMPLE -> Color.Transparent to c.primary }
    Button(onClick, modifier.enfonce(source).heightIn(min = 54.dp), actif, MaterialTheme.shapes.medium,
        ButtonDefaults.buttonColors(fond, encre), interactionSource = source, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)) {
        if (icone != null) { Icon(icone, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(texte, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable fun Carton(
    modifier: Modifier = Modifier, fond: Color = MaterialTheme.colorScheme.surfaceContainer, bord: Color? = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null, marge: Dp = 18.dp, contenu: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val b = bord?.let { BorderStroke(1.dp, it) }
    val dedans: @Composable () -> Unit = { Column(Modifier.animateContentSize().padding(marge), content = contenu) }
    if (onClick == null) Surface(modifier.fillMaxWidth(), MaterialTheme.shapes.large, fond, border = b, content = dedans)
    else Surface(onClick, modifier.fillMaxWidth().enfonce(source), shape = MaterialTheme.shapes.large, color = fond, border = b, interactionSource = source, content = dedans)
}

@Composable fun Titre(texte: String, modifier: Modifier = Modifier) =
    Text(texte, modifier.padding(top = 10.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)

@Composable fun Discret(texte: String, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Text(texte, modifier, MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = align)

/** Zé et sa bulle. Les mots apparaissent en fondu quand la parole change. */
@Composable fun BulleZe(p: Parole, modifier: Modifier = Modifier, taille: Dp = 84.dp, onPourquoi: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Coq(taille, humeur = p.humeur)
        Spacer(Modifier.width(6.dp))
        val fige = LocalInspectionMode.current
        val a = remember(p.texte) { Animatable(if (fige) 1f else 0f) }
        LaunchedEffect(p.texte) { a.animateTo(1f, tween(380)) }
        Surface(Modifier.weight(1f).graphicsLayer { alpha = a.value; translationX = (1 - a.value) * -24f }, RoundedCornerShape(22.dp, 22.dp, 22.dp, 5.dp),
            MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(16.dp, 14.dp, 16.dp, if (onPourquoi == null) 14.dp else 2.dp)) {
                Text(p.texte, style = MaterialTheme.typography.bodyLarge)
                if (onPourquoi != null) TextButton(onPourquoi, contentPadding = PaddingValues(0.dp)) { Text("Pourquoi ?", style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}

@Composable fun Puce(texte: String, fond: Color = MaterialTheme.colorScheme.secondaryContainer, encre: Color = MaterialTheme.colorScheme.onSecondaryContainer) =
    Text(texte, Modifier.clip(CircleShape).background(fond).padding(horizontal = 11.dp, vertical = 5.dp), encre, style = MaterialTheme.typography.labelMedium)

@Composable fun Pastille(icone: ImageVector, fond: Color, encre: Color, taille: Dp = 46.dp) =
    Box(Modifier.size(taille).clip(RoundedCornerShape(taille / 3)).background(fond), Alignment.Center) { Icon(icone, null, Modifier.size(taille * .52f), encre) }

@Composable fun Choix(texte: String, choisi: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val fond by animateColorAsState(if (choisi) c.primary else c.surfaceContainer, label = "choix")
    val encre by animateColorAsState(if (choisi) c.onPrimary else c.onSurface, label = "encre")
    Surface(choisi, onClick, modifier.enfonce(source).heightIn(min = 50.dp), shape = MaterialTheme.shapes.medium, color = fond, contentColor = encre,
        border = BorderStroke(1.dp, if (choisi) c.primary else c.outlineVariant), interactionSource = source) {
        Box(Modifier.padding(16.dp, 13.dp), Alignment.CenterStart) { Text(texte, style = MaterialTheme.typography.titleSmall) }
    }
}

@Composable fun Barre(part: Float, modifier: Modifier = Modifier, couleur: Color = MaterialTheme.colorScheme.primary, hauteur: Dp = 8.dp) {
    val p by animateFloatAsState(part.coerceIn(0f, 1f), spring(Spring.DampingRatioNoBouncy, Spring.StiffnessLow), label = "barre")
    val rail = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier.fillMaxWidth().height(hauteur)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(rail, cornerRadius = r)
        if (p > 0f) drawRoundRect(couleur, size = Size(maxOf(size.height, size.width * p), size.height), cornerRadius = r)
    }
}

@Composable fun Anneau(part: Float, taille: Dp, couleur: Color = MaterialTheme.colorScheme.primary, dedans: @Composable () -> Unit) {
    val p by animateFloatAsState(part.coerceIn(0f, 1f), tween(700), label = "anneau")
    val rail = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.size(taille).drawBehind {
        val e = androidx.compose.ui.graphics.drawscope.Stroke(size.width / 11, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val o = Offset(e.width / 2, e.width / 2)
        val s = Size(size.width - e.width, size.height - e.width)
        drawArc(rail, 0f, 360f, false, o, s, style = e)
        if (p > 0f) drawArc(couleur, -90f, 360f * p, false, o, s, style = e)
    }, Alignment.Center) { dedans() }
}

/** Page avec retour et contenu qui défile. */
@Composable fun Page(titre: String, onRetour: () -> Unit, croix: Boolean = false, bas: (@Composable ColumnScope.() -> Unit)? = null, contenu: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(6.dp, 6.dp, 18.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onRetour) { Icon(if (croix) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack, if (croix) "Quitter" else "Retour") }
            Text(titre, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp, 10.dp, 20.dp, 28.dp), Arrangement.spacedBy(14.dp), content = contenu)
        if (bas != null) Column(Modifier.fillMaxWidth().padding(20.dp, 8.dp, 20.dp, 16.dp), Arrangement.spacedBy(8.dp), content = bas)
    }
}

@Composable fun Depliant(ouvert: Boolean, contenu: @Composable ColumnScope.() -> Unit) =
    AnimatedVisibility(ouvert, enter = fadeIn(tween(220)) + expandVertically(tween(260)), exit = fadeOut(tween(120)) + shrinkVertically(tween(200))) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { contenu() }
    }

/** Fenêtre surgissante, avec Zé perché dessus. */
@Composable fun Popup(titre: String, texte: String, oui: String, onOui: () -> Unit, onFermer: () -> Unit, non: String? = null, humeur: Humeur = Humeur.CALME, contenu: (@Composable ColumnScope.() -> Unit)? = null) =
    Dialog(onFermer, DialogProperties(usePlatformDefaultWidth = false)) { ContenuPopup(titre, texte, oui, onOui, onFermer, non, humeur, contenu) }

@Composable fun ContenuPopup(titre: String, texte: String, oui: String, onOui: () -> Unit, onFermer: () -> Unit, non: String?, humeur: Humeur, contenu: (@Composable ColumnScope.() -> Unit)?) {
    val fige = LocalInspectionMode.current
    val a = remember { Animatable(if (fige) 1f else 0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, spring(.68f, Spring.StiffnessMediumLow)) }
    Box(Modifier.widthIn(max = 460.dp).padding(24.dp).graphicsLayer { val e = .82f + .18f * a.value; scaleX = e; scaleY = e; alpha = a.value.coerceIn(0f, 1f) }) {
        Surface(Modifier.fillMaxWidth().padding(top = 62.dp), MaterialTheme.shapes.extraLarge, MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 12.dp) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp, 38.dp, 24.dp, 18.dp), Arrangement.spacedBy(12.dp)) {
                Text(titre, style = MaterialTheme.typography.headlineSmall)
                if (texte.isNotEmpty()) Text(texte, style = MaterialTheme.typography.bodyLarge)
                contenu?.invoke(this)
                Spacer(Modifier.height(2.dp))
                Bouton(oui, Modifier.fillMaxWidth(), onClick = onOui)
                if (non != null) Bouton(non, Modifier.fillMaxWidth(), Genre.SIMPLE, onClick = onFermer)
            }
        }
        Coq(92.dp, Modifier.padding(start = 14.dp), humeur)
    }
}

/** Confettis aux couleurs du coq : une seule pluie, puis plus rien. */
@Composable fun Confettis(modifier: Modifier = Modifier) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val k = LocalTeintes.current
    val grains = remember { val r = Random(7); List(70) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()) } }
    if (t.value < 1f) Canvas(modifier.fillMaxSize()) {
        val teintes = listOf(k.azulejo, k.ocre, k.rouge, k.vert)
        grains.forEachIndexed { i, g ->
            val y = (t.value * (1.1f + g[1]) - g[2] * .45f) * size.height
            val x = g[0] * size.width + sin(t.value * 9 + i) * 26
            val w = 14f + 14f * g[3]
            drawRoundRect(teintes[i % 4], Offset(x, y), Size(w, w * (.35f + .6f * kotlin.math.abs(sin(t.value * 14 + i)))), CornerRadius(4f), alpha = (1 - t.value).coerceIn(0f, .4f) / .4f)
        }
    }
}

/** Gros bouton rond pour écouter. Il ondule pendant que la voix parle. */
@Composable fun BoutonSon(enCours: Boolean, taille: Dp = 84.dp, icone: ImageVector = Icones.Son, description: String = "Écouter", couleur: Color = LocalTeintes.current.azulejo, onClick: () -> Unit) {
    val onde = remember { Animatable(0f) }
    LaunchedEffect(enCours) { if (enCours) repeat(40) { onde.snapTo(0f); onde.animateTo(1f, tween(900)) } else onde.snapTo(0f) }
    Box(Modifier.size(taille * 1.4f).drawBehind {
        if (enCours) drawCircle(couleur.copy(alpha = .28f * (1 - onde.value)), size.minDimension / 2 * (.72f + .28f * onde.value))
    }, Alignment.Center) {
        val source = remember { MutableInteractionSource() }
        Box(Modifier.enfonce(source).size(taille).clip(CircleShape).background(couleur).clickable(source, LocalIndication, role = Role.Button, onClick = onClick), Alignment.Center) {
            Icon(icone, description, Modifier.size(taille * .45f), Color.White)
        }
    }
}
private val LocalIndication @Composable get() = androidx.compose.foundation.LocalIndication.current
