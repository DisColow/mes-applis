package com.discolow.priorite.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

val Fond = Color(0xFF14161D)
val Carte = Color(0xFF20232E)
val CarteHaute = Color(0xFF2C303D)
val Rouge = Color(0xFFE2232A)
val Creme = Color(0xFFFFFAF0)
val Ambre = Color(0xFFFFBE46)
val Gris = Color(0xFFB0B5C4)
val Vert = Color(0xFF6FD08C)

@Composable
fun Theme(contenu: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Rouge, onPrimary = Creme, background = Fond, onBackground = Creme,
        surface = Carte, onSurface = Creme, secondary = Ambre, onSecondary = Fond,
        surfaceVariant = CarteHaute, onSurfaceVariant = Gris, outline = Color(0xFF6A7080),
    ),
    content = contenu,
)

enum class Style { PLEIN, DOUX, DISCRET }

@Composable
fun Bouton(
    texte: String,
    modifier: Modifier = Modifier,
    style: Style = Style.PLEIN,
    grand: Boolean = false,
    action: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val appuye by source.collectIsPressedAsState()
    val echelle by animateFloatAsState(if (appuye) 0.95f else 1f, spring(dampingRatio = 0.5f), label = "appui")
    Box(
        modifier.graphicsLayer { scaleX = echelle; scaleY = echelle }
            .clip(RoundedCornerShape(if (grand) 26.dp else 18.dp))
            .background(
                when (style) {
                    Style.PLEIN -> Rouge
                    Style.DOUX -> CarteHaute
                    Style.DISCRET -> Color.Transparent
                },
            )
            .clickable(source, androidx.compose.material3.ripple(), role = Role.Button, onClick = action)
            .heightIn(min = if (grand) 72.dp else 48.dp)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texte, color = if (style == Style.DISCRET) Gris else Creme, textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold, fontSize = if (grand) 22.sp else 16.sp,
        )
    }
}

@Composable
fun Bloc(modifier: Modifier = Modifier, action: (() -> Unit)? = null, contenu: @Composable ColumnScope.() -> Unit) =
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Carte)
            .then(if (action != null) Modifier.clickable(role = Role.Button, onClick = action) else Modifier)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = contenu,
    )

@Composable
fun Titre(texte: String) = Text(
    texte, color = Creme, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() },
)

@Composable
fun Corps(texte: String, couleur: Color = Gris) = Text(texte, color = couleur, fontSize = 15.sp, lineHeight = 21.sp)

/** Une page secondaire : retour, grand titre, contenu défilant. */
@Composable
fun Page(titre: String, retour: () -> Unit, contenu: @Composable ColumnScope.() -> Unit) =
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(retour, Modifier.graphicsLayer { translationX = -12.dp.toPx() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Creme)
                }
                Text(
                    titre, color = Creme, fontSize = 28.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.semantics { heading() },
                )
            }
            contenu()
            Spacer(Modifier.height(20.dp))
        }
    }

/** Un choix parmi plusieurs, en pastilles. */
@Composable
fun <T> Choix(options: List<Pair<T, String>>, choisi: T, choisir: (T) -> Unit) =
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Fond).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for ((valeur, nom) in options) {
            val actif = valeur == choisi
            val fond by animateColorAsState(if (actif) Creme else Color.Transparent, label = "choix")
            val texte by animateColorAsState(if (actif) Fond else Gris, label = "texte")
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(fond)
                    .clickable(role = Role.RadioButton) { choisir(valeur) }
                    .semantics { this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = actif }
                    .heightIn(min = 48.dp).padding(6.dp),
                contentAlignment = Alignment.Center,
            ) { Text(nom, color = texte, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, textAlign = TextAlign.Center) }
        }
    }

@Composable
fun Popup(
    titre: String,
    texte: String,
    oui: String,
    agir: () -> Unit,
    fermer: () -> Unit,
    non: String? = null,
    panneau: Boolean = false,
) = Dialog(onDismissRequest = fermer) { ContenuPopup(titre, texte, oui, agir, fermer, non, panneau) }

@Composable
fun ContenuPopup(
    titre: String,
    texte: String,
    oui: String,
    agir: () -> Unit,
    fermer: () -> Unit,
    non: String?,
    panneau: Boolean,
) {
    val apercu = LocalInspectionMode.current // une image fixe montre le popup déjà ouvert
    val entree = remember { Animatable(if (apercu) 1f else 0f) }
    LaunchedEffect(Unit) { entree.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) }
    Column(
        Modifier.graphicsLayer {
            alpha = entree.value.coerceIn(0f, 1f)
            scaleX = 0.85f + 0.15f * entree.value
            scaleY = scaleX
        }.widthIn(max = 420.dp).clip(RoundedCornerShape(30.dp)).background(Carte)
            .verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (panneau) PanneauAB1(Modifier.padding(4.dp), 92.dp)
        Text(titre, color = Creme, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Corps(texte)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Bouton(oui, Modifier.fillMaxWidth(), action = agir)
            if (non != null) Bouton(non, Modifier.fillMaxWidth(), Style.DISCRET, action = fermer)
        }
    }
}
