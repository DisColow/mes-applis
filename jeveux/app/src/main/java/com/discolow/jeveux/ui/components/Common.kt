package com.discolow.jeveux.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.ui.theme.Jv

/** Actions accessibles depuis n'importe quel écran : capter un « il faut », ouvrir « Besoin d'en parler ? ». */
class GlobalActions(
    val capture: () -> Unit = {},
    val talk: () -> Unit = {},
    val navigate: (String) -> Unit = {},
    val back: () -> Unit = {},
)

val LocalActions = compositionLocalOf { GlobalActions() }

/**
 * La charpente de chaque écran : titre, retour, bouton « Besoin d'en parler ? » toujours visible,
 * et le bouton « Il faut… » pour capter une phrase en 2 taps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JvScaffold(
    title: String,
    back: Boolean = true,
    fab: Boolean = true,
    actions: @Composable () -> Unit = {},
    scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val a = LocalActions.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    if (back) IconButton(onClick = a.back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") }
                },
                actions = {
                    actions()
                    IconButton(onClick = a.talk) { Icon(Icons.Rounded.SupportAgent, "Besoin d'en parler ?", tint = Jv.Violet) }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            if (fab) ExtendedFloatingActionButton(
                onClick = a.capture,
                containerColor = Jv.Violet,
                contentColor = Color.White,
                icon = { Icon(Icons.Rounded.Edit, null) },
                text = { Text("Il faut…") },
            )
        },
    ) { inner ->
        val m = Modifier.fillMaxSize().padding(inner)
        Column(
            (if (scroll) m.verticalScroll(rememberScrollState()) else m).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            content()
            Spacer(Modifier.height(if (fab) 88.dp else 24.dp))
        }
    }
}

/** Carte arrondie, colorée. */
@Composable
fun JvCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border: Color? = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    var m = modifier.fillMaxWidth().clip(shape).background(color)
    if (border != null) m = m.border(1.dp, border, shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(padding), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

/** Une pastille de couleur avec un petit texte (catégorie, niveau…). */
@Composable
fun Chip(text: String, color: Color, textColor: Color = Jv.Ink, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 12.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelMedium,
        color = textColor,
    )
}

/** Tuile de l'accueil : une icône ronde, un titre, une ligne. */
@Composable
fun Tile(icon: ImageVector, title: String, subtitle: String, color: Color, light: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    JvCard(modifier, color = light, border = null, onClick = onClick, padding = 16.dp) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleLarge)
}

@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Les 5 niveaux sous forme de petits points. */
@Composable
fun LevelDots(level: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..5) Box(
            Modifier.size(10.dp).clip(CircleShape)
                .background(if (i <= level) Jv.level(level) else MaterialTheme.colorScheme.outlineVariant)
        )
        Spacer(Modifier.width(4.dp))
        Text(levelLabel(level), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

fun levelLabel(level: Int) = when (level) {
    1 -> "Niveau 1 · minuscule"
    2 -> "Niveau 2 · petit"
    3 -> "Niveau 3 · moyen"
    4 -> "Niveau 4 · costaud"
    else -> "Niveau 5 · ça fait peur"
}

/** Choix parmi quelques options, en grosses pastilles. */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, color: Color = Jv.Coral) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (o in options) {
            val on = o == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(50))
                    .background(if (on) color else Color.Transparent)
                    .clickable { onSelect(o) }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(o), style = MaterialTheme.typography.labelLarge,
                    color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Échelle de 0 à 10 (peur prévue, peur réelle). */
@Composable
fun FearScale(value: Int?, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (i in 0..10) {
                val on = value == i
                val c = lerpFear(i)
                Box(
                    Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (on) c else c.copy(alpha = 0.18f))
                        .clickable { onChange(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("$i", style = MaterialTheme.typography.labelMedium, color = if (on) Color.White else Jv.Ink, fontWeight = FontWeight.Black)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text("aucune", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text("panique", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

fun lerpFear(i: Int): Color = when {
    i <= 2 -> Jv.Turquoise
    i <= 4 -> Color(0xFF5BBF5F)
    i <= 6 -> Jv.Sun
    i <= 8 -> Color(0xFFFF9447)
    else -> Jv.Coral
}

/** Un gros bouton principal, plein largeur. */
@Composable
fun BigButton(text: String, color: Color = Jv.Coral, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    androidx.compose.material3.Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(50),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 18.dp),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, color: Color = Jv.Ink, icon: ImageVector? = null, onClick: () -> Unit) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Bandeau en bas des fiches pour rappeler que l'appli n'est pas un soin. */
@Composable
fun Banner(text: String, color: Color, textColor: Color = Jv.Ink, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), color = color, shape = RoundedCornerShape(20.dp)) {
        Text(text, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium, color = textColor)
    }
}

@Composable
fun BottomSpace() = Spacer(Modifier.navigationBarsPadding())

/** Le logo de l'appli (le même que l'icône). */
@Composable
fun Logo(modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(28)), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.discolow.jeveux.R.drawable.ic_launcher_background), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.discolow.jeveux.R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
    }
}
