package com.discolow.conteur.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.discolow.conteur.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Les coulisses d'une page : l'image donnée à lire, ce que l'OCR y a lu, les échanges avec l'IA et le texte obtenu. */
@Composable fun DecodeScreen(id: String, nav: Nav) {
    val books by Library.books.collectAsState()
    val b = books.firstOrNull { it.id == id.substringBefore('|') } ?: return
    val p = b.pages.firstOrNull { it.id == id.substringAfter('|') } ?: return
    val dir = remember(b.id) { Library.dir(b.id) }
    val d by produceState<Decode?>(null, p) { value = withContext(Dispatchers.IO) { p.image?.let { Decode.load(dir, it) } } }
    val file = remember(p) { p.image?.let { i -> Decode.flat(dir, i).takeIf { it.exists() } ?: File(dir, i).takeIf { it.exists() } } }
    val img by produceState<Bitmap?>(null, file) { value = withContext(Dispatchers.IO) { file?.let { BitmapFactory.decodeFile(it.path) } } }
    var full by remember { mutableStateOf(false) }

    Scaffold(topBar = { Bar(p.number?.let { "Décodage de la page $it" } ?: "Décodage de la page", nav) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (d == null) item { Muted("Cette page a été lue avec une version plus ancienne de l'appli, qui ne gardait pas ces détails. Relis la vidéo ou le PDF depuis l'écran du livre pour les obtenir.", Modifier.padding(top = 8.dp)) }
            val typed = d?.engine == Decode.TYPED
            item {
                Section("1. L'image")
                Muted(if (typed) "Cette page vient d'un PDF qui contient déjà son texte. L'image n'a pas eu besoin d'être lue." else "L'image exacte donnée à lire, découpée et remise à plat. Touche-la pour l'agrandir.")
                img?.let { Image(it.asImageBitmap(), "Image donnée à lire", Modifier.padding(top = 10.dp).fillMaxWidth().heightIn(max = 460.dp).clip(MaterialTheme.shapes.medium).clickable { full = true }, contentScale = ContentScale.Fit) }
            }
            d?.takeIf { it.lines.isNotEmpty() }?.let { x ->
                item {
                    Section("2. Le texte brut")
                    Muted(if (typed) "Repris tel quel du PDF." else "Lu par ${x.engine}, ligne par ligne, avant toute correction. Les mots en rouge souligné sont ceux dont il doute.", Modifier.padding(bottom = 10.dp))
                    Panel { SelectionContainer { Raw(x.lines) } }
                }
            }
            if (!typed) {
                val asks = d?.asks.orEmpty()
                item {
                    Section("3. Les échanges avec l'IA")
                    Muted(if (asks.isEmpty()) "Rien n'a été envoyé à l'IA pour cette page." else "${plural(asks.size, "demande")}, traitées dans ton téléphone. Une correction qui ne ressemble pas à ce qui a été lu est refusée, même si l'IA l'a proposée.")
                }
                items(asks) { Ask(it, img) }
            }
            item {
                Section(if (typed) "3. Le texte affiché" else "4. Le texte affiché")
                Panel { SelectionContainer { Text(p.paras.joinToString("\n") { it.text }, fontFamily = Serif) } }
            }
        }
    }
    if (full && file != null) PhotoDialog(file) { full = false }
}

@Composable private fun Raw(lines: List<List<RawWord>>) {
    val doubt = MaterialTheme.colorScheme.error
    Text(buildAnnotatedString {
        lines.forEachIndexed { i, l ->
            if (i > 0) append('\n')
            l.forEachIndexed { k, w -> if (k > 0) append(' '); if (w.c < 0.8f) withStyle(SpanStyle(color = doubt, textDecoration = TextDecoration.Underline)) { append(w.t) } else append(w.t) }
        }
    }, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
}

@Composable private fun Ask(x: Exchange, page: Bitmap?) {
    var open by remember { mutableStateOf(false) }
    Panel {
        Text(x.step, style = MaterialTheme.typography.titleMedium)
        val strip = remember(page, x) { if (page == null || x.top == null || x.bottom == null) null else strip(page, x.top, x.bottom) }
        if (strip != null) { Muted("Image envoyée", Modifier.padding(top = 8.dp, bottom = 4.dp)); Image(strip, "Bande de la page envoyée à l'IA", Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small), contentScale = ContentScale.FillWidth) }
        else if (!open) {
            // Les consignes sont toujours les mêmes : on montre d'abord le passage envoyé.
            Muted("Texte envoyé", Modifier.padding(top = 8.dp, bottom = 4.dp))
            SelectionContainer { Text(x.prompt.substringAfter("\nPASSAGE :\n", x.prompt.substringAfter("\nTEXTE :\n").substringBefore("\n\nRéponds avec")), style = MaterialTheme.typography.bodyMedium) }
        }
        if (open) { Muted("Demande complète", Modifier.padding(top = 8.dp, bottom = 4.dp)); SelectionContainer { Text(x.prompt, style = MaterialTheme.typography.bodyMedium) } }
        Muted("Réponse de l'IA", Modifier.padding(top = 12.dp, bottom = 4.dp))
        SelectionContainer { Text(x.answer?.trim() ?: "Pas de réponse.", style = MaterialTheme.typography.bodyMedium) }
        TextButton({ open = !open }, contentPadding = PaddingValues(0.dp)) { Text(if (open) "Masquer les consignes" else "Voir les consignes") }
    }
}

private fun strip(b: Bitmap, top: Float, bottom: Float): ImageBitmap {
    val y = (top * b.height).toInt().coerceIn(0, b.height - 1)
    return Bitmap.createBitmap(b, 0, y, b.width, ((bottom * b.height).toInt() - y).coerceIn(1, b.height - y)).asImageBitmap()
}
