package com.discolow.echo.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.discolow.echo.App
import com.discolow.echo.data.Lang
import com.discolow.echo.data.Langs
import java.text.Normalizer

val LocalSay = staticCompositionLocalOf<(String) -> Unit> { {} }

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Bar(title: String, nav: Nav, actions: @Composable RowScope.() -> Unit = {}) = TopAppBar(
    title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = if (nav.deep) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium) },
    navigationIcon = { if (nav.deep) IconButton({ nav.back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") } },
    actions = actions, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent))

/** Un appui rapetisse légèrement l'élément. */
@Composable fun Modifier.pressed(source: MutableInteractionSource): Modifier {
    val down by source.collectIsPressedAsState()
    val k by animateFloatAsState(if (down) 0.965f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "appui")
    return graphicsLayer { scaleX = k; scaleY = k }
}

@Composable fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, color: Color = MaterialTheme.colorScheme.surfaceContainer, content: @Composable ColumnScope.() -> Unit) {
    val s = remember { MutableInteractionSource() }
    if (onClick == null) Surface(modifier.fillMaxWidth(), MaterialTheme.shapes.large, color) { Column(Modifier.padding(18.dp), content = content) }
    else Surface(onClick, modifier.fillMaxWidth().pressed(s), shape = MaterialTheme.shapes.large, color = color, interactionSource = s) { Column(Modifier.padding(18.dp), content = content) }
}

@Composable fun Section(text: String) = Text(text, Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.titleMedium)
@Composable fun Muted(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) = Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = align)

@Composable fun GlowButton(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val s = remember { MutableInteractionSource() }
    Button(onClick, modifier.heightIn(min = 56.dp).pressed(s), enabled, interactionSource = s, colors = ButtonDefaults.buttonColors(containerColor = Glow, contentColor = OnGlow)) {
        if (icon != null) { Icon(icon, null); Spacer(Modifier.width(10.dp)) }
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable fun SoftButton(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val s = remember { MutableInteractionSource() }
    FilledTonalButton(onClick, modifier.heightIn(min = 48.dp).pressed(s), enabled, interactionSource = s) { if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }; Text(text, maxLines = 1) }
}

@Composable fun Meter(part: Float, modifier: Modifier = Modifier, color: Color = Glow) {
    val p by animateFloatAsState(part.coerceIn(0f, 1f), tween(350), label = "avancement")
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) { Box(Modifier.fillMaxHeight().fillMaxWidth(p).clip(CircleShape).background(color)) }
}

/** Fenêtre d'Écho : elle grandit en arrivant, avec une pastille en tête. */
@Composable fun Popup(icon: ImageVector, title: String, ok: String, onDismiss: () -> Unit, onOk: () -> Unit, danger: Boolean = false, enabled: Boolean = true, content: @Composable ColumnScope.() -> Unit) = Dialog(onDismiss) {
    // La taille ne change jamais : seuls l'échelle et la transparence sont animées.
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(0.68f, Spring.StiffnessMediumLow)) }
    val tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Box(Modifier.graphicsLayer { val k = 0.86f + 0.14f * grow.value; scaleX = k; scaleY = k; alpha = grow.value.coerceIn(0f, 1f) }) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(tint.copy(alpha = 0.15f)), Alignment.Center) { Icon(icon, null, tint = tint) }
                Spacer(Modifier.height(14.dp)); Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp)); content(); Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onDismiss, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Annuler") }
                    Button({ onOk(); onDismiss() }, Modifier.weight(1f).heightIn(min = 48.dp), enabled, colors = ButtonDefaults.buttonColors(containerColor = tint, contentColor = if (danger) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary)) { Text(ok) }
                }
            }
        }
    }
}

/** La forme d'un son ; la partie déjà entendue est colorée. Toucher ou glisser déplace l'écoute. */
@Composable fun Wave(shape: List<Float>, at: Float, modifier: Modifier = Modifier, color: Color = Glow, onSeek: ((Float) -> Unit)? = null) {
    val rest = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val touch = if (onSeek == null) Modifier else Modifier.pointerInput(shape) { detectTapGestures { onSeek((it.x / size.width).coerceIn(0f, 1f)) } }.pointerInput(shape) { detectHorizontalDragGestures { c, _ -> onSeek((c.position.x / size.width).coerceIn(0f, 1f)) } }
    Canvas(modifier.then(touch)) {
        val step = size.width / maxOf(1, shape.size); val w = step * 0.58f
        shape.forEachIndexed { i, v -> val h = maxOf(w, size.height * v); drawRoundRect(if ((i + 0.5f) / shape.size <= at) color else rest, Offset(i * step + (step - w) / 2, (size.height - h) / 2), Size(w, h), CornerRadius(w / 2)) }
    }
}

@Composable fun PlayButton(playing: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val s = remember { MutableInteractionSource() }
    FilledIconButton(onClick, modifier.size(52.dp).pressed(s), interactionSource = s, colors = IconButtonDefaults.filledIconButtonColors(containerColor = Glow, contentColor = OnGlow)) {
        AnimatedContent(playing, transitionSpec = { (scaleIn(initialScale = 0.5f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.5f) + fadeOut()) }, label = "lecture") { Icon(if (it) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (it) "Pause" else "Écouter", Modifier.size(28.dp)) }
    }
}

fun clock(s: Float): String { val n = s.toInt(); return "%d:%02d".format(n / 60, n % 60) }
fun duration(s: Float) = if (s < 60) "${Math.round(s)} s" else "${s.toInt() / 60} min ${(s.toInt() % 60).toString().padStart(2, '0')}"

private fun plain(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

/** Choix d'une langue, avec recherche ; les dernières utilisées sont en tête. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun LangSheet(title: String, chosen: String, onDismiss: () -> Unit, onPick: (Lang) -> Unit) = ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
    var q by remember { mutableStateOf("") }
    val recent = remember { App.settings.recent.map { Langs[it] } }
    val found = remember(q) { if (q.isBlank()) recent + Langs.ALL.filter { it !in recent } else plain(q.trim()).let { p -> Langs.ALL.filter { p in plain(it.name) || p in plain(it.own) || it.code == p } } }
    Column(Modifier.padding(horizontal = 20.dp).fillMaxHeight(0.9f)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(vertical = 12.dp), placeholder = { Text("Chercher une langue") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, singleLine = true, shape = CircleShape)
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            if (found.isEmpty()) item { Muted("Aucune langue de ce nom parmi les 43 disponibles.", Modifier.padding(16.dp)) }
            items(found, { it.code }) { l ->
                val on = l.code == chosen
                Surface({ onPick(l); onDismiss() }, Modifier.fillMaxWidth().animateItem(), shape = MaterialTheme.shapes.medium, color = if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tag(l); Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) { Text(l.name, fontWeight = FontWeight.Medium); if (l.own != l.name) Muted(l.own) }
                        if (on) Icon(Icons.Rounded.Check, "Choisie", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable fun Tag(l: Lang) = Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), Alignment.Center) { Text(l.code.uppercase(), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge) }
