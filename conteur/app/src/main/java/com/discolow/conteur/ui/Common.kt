package com.discolow.conteur.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discolow.conteur.data.Book

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Bar(title: String, nav: Nav, actions: @Composable RowScope.() -> Unit = {}) = TopAppBar(
    title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge) },
    navigationIcon = { if (nav.deep) IconButton({ nav.back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") } },
    actions = actions,
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.background))

private val COVERS = listOf(0xFF1D4E5F to 0xFFF4E3B8, 0xFF7A2E3A to 0xFFF6DFD3, 0xFF33553B to 0xFFE9EFCB, 0xFF3E3A6B to 0xFFE4DDF7, 0xFF8A5A17 to 0xFFFFF0CF, 0xFF2B3A44 to 0xFFDCE7EA)

/** Une couverture simple, dont la couleur dépend du titre. */
@Composable fun Cover(b: Book, width: Dp, modifier: Modifier = Modifier) {
    val (bg, fg) = COVERS[Math.floorMod(b.title.lowercase().hashCode(), COVERS.size)]
    Row(modifier.width(width).aspectRatio(0.68f).clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 8.dp, bottomEnd = 8.dp)).background(Color(bg))) {
        Box(Modifier.fillMaxHeight().width(width * 0.06f).background(Color.Black.copy(alpha = 0.22f)))
        Column(Modifier.fillMaxSize().padding(horizontal = width * 0.08f, vertical = width * 0.12f), verticalArrangement = Arrangement.SpaceBetween) {
            // Le mot le plus long doit tenir sur une ligne.
            val longest = b.title.split(' ').maxOf { it.length }
            val s = (width.value * minOf(when { b.title.length > 34 -> 0.105f; b.title.length > 16 -> 0.125f; else -> 0.15f }, 1.22f / longest)).sp
            Text(b.title, color = Color(fg), fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = s, lineHeight = s * 1.18f, maxLines = 5, overflow = TextOverflow.Ellipsis)
            if (b.author.isNotBlank()) Text(b.author, color = Color(fg).copy(alpha = 0.85f), fontSize = (width.value * 0.085f).sp, lineHeight = (width.value * 0.1f).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) { Column(Modifier.padding(16.dp), content = content) }

@Composable fun Section(text: String, action: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp).heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); action()
    }

@Composable fun Muted(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = align)

@Composable fun LampButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    Button(onClick, modifier.heightIn(min = 52.dp), enabled, colors = ButtonDefaults.buttonColors(containerColor = Lamp, contentColor = OnLamp), content = content)

@Composable fun Confirm(title: String, text: String, ok: String, onDismiss: () -> Unit, onOk: () -> Unit) = AlertDialog(onDismiss,
    confirmButton = { TextButton({ onOk(); onDismiss() }) { Text(ok, color = MaterialTheme.colorScheme.error) } },
    dismissButton = { TextButton(onDismiss) { Text("Annuler") } }, title = { Text(title) }, text = { Text(text) })

@Composable fun <T> Chips(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) =
    @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((v, label) in options) FilterChip(v == selected, { onSelect(v) }, { Text(label) })
    }

fun plural(n: Int, one: String, many: String = one + "s") = if (n > 1) "$n $many" else "$n $one"

/** « 12 à 15, 18 et 22 à 23 ». */
fun ranges(r: List<IntRange>): String {
    val s = r.map { if (it.first == it.last) "${it.first}" else "${it.first} à ${it.last}" }
    return if (s.size < 2) s.joinToString() else s.dropLast(1).joinToString(", ") + " et " + s.last()
}

/** Barre de progression pleine, sans la coupure ni le point final de Material. */
@Composable fun Progress(part: () -> Float, modifier: Modifier = Modifier, color: Color = ProgressIndicatorDefaults.linearColor, trackColor: Color = ProgressIndicatorDefaults.linearTrackColor) =
    LinearProgressIndicator(part, modifier, color, trackColor, androidx.compose.ui.graphics.StrokeCap.Butt, 0.dp) {}
