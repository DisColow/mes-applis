package com.discolow.conteur.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.discolow.conteur.App
import com.discolow.conteur.ai.ScanService
import com.discolow.conteur.data.Library
import com.discolow.conteur.data.Book

/** Où on en est dans le livre, de 0 à 1. */
fun readPart(b: Book): Float {
    val p = b.pages; val pos = App.settings.position(b.id) ?: return 0f
    val i = p.indexOfFirst { it.id == pos.first }
    if (i < 0 || p.isEmpty()) return 0f
    return (i + pos.second / maxOf(1f, p[i].paras.size.toFloat())) / p.size
}

@Composable fun LibraryScreen(nav: Nav) {
    val books by Library.books.collectAsState()
    val progress by ScanService.progress.collectAsState()
    var adding by rememberSaveable { mutableStateOf(false) }
    Scaffold(topBar = { Bar("Conteur", nav) { IconButton({ nav.open("settings") }) { Icon(Icons.Rounded.Settings, "Réglages") } } },
        floatingActionButton = { if (books.isNotEmpty()) ExtendedFloatingActionButton(onClick = { adding = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("Nouveau livre") }) }) { pad ->
        if (books.isEmpty()) Column(Modifier.padding(pad).fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center) {
            Text("Quel livre veux-tu écouter ?", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(20.dp))
            for ((n, t) in listOf("Filme" to "Pose le livre ouvert, filme d'en haut et tourne les pages en marquant un temps sur chacune. Tu as un PDF ? Importe-le.", "Laisse lire" to "L'appli retrouve chaque page, corrige les mots difficiles et cherche qui parle.", "Écoute" to "Un narrateur, et une voix différente pour chaque personnage. Tu ajoutes la suite quand tu veux.")) {
                Text(n, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Muted(t, Modifier.padding(bottom = 14.dp))
            }
            LampButton({ adding = true }, Modifier.padding(top = 8.dp).fillMaxWidth()) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Ajouter mon premier livre") }
        } else LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(books, key = { it.id }) { b ->
                Surface(onClick = { nav.open("book:${b.id}") }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.padding(12.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Cover(b, 84.dp)
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                            Text(b.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                            if (b.author.isNotBlank()) Muted(b.author)
                            val run = b.sessions.firstOrNull { it.id == progress?.session }
                            Spacer(Modifier.height(8.dp))
                            if (run != null) {
                                Muted(ScanService.label(progress!!.stage, progress!!.pages))
                                Progress({ progress!!.part }, Modifier.padding(top = 6.dp).fillMaxWidth())
                            } else if (b.pages.isEmpty()) Muted("Aucune page pour l'instant")
                            else {
                                val part = readPart(b)
                                Muted(plural(b.pages.size, "page") + if (part > 0) " · ${(part * 100).toInt()} % écouté" else "")
                                if (part > 0) Progress({ part }, Modifier.padding(top = 6.dp).fillMaxWidth(), color = Lamp, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                            }
                        }
                        if (b.pages.isNotEmpty()) FilledIconButton({ nav.open("book:${b.id}"); nav.open("read:${b.id}") }, Modifier.align(Alignment.CenterVertically).size(48.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Lamp, contentColor = OnLamp)) { Icon(Icons.Rounded.PlayArrow, "Écouter ${b.title}") }
                    }
                }
            }
        }
    }
    if (adding) BookDialog(null, { adding = false }) { t, a, l ->
        val b = Book(Library.newId(), t, a, l, System.currentTimeMillis()); Library.add(b); nav.open("book:${b.id}")
    }
}

@Composable fun BookDialog(b: Book?, onDismiss: () -> Unit, suggested: String = "", onOk: (String, String, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf(b?.title ?: suggested) }
    var author by rememberSaveable { mutableStateOf(b?.author ?: "") }
    var lang by rememberSaveable { mutableStateOf(b?.lang ?: "fr") }
    AlertDialog(onDismiss, title = { Text(if (b == null) "Nouveau livre" else "Modifier le livre") },
        confirmButton = { TextButton({ onOk(title.trim(), author.trim(), lang); onDismiss() }, enabled = title.isNotBlank()) { Text(if (b == null) "Ajouter" else "Enregistrer") } },
        dismissButton = { TextButton(onDismiss) { Text("Annuler") } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Titre") }, singleLine = true, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences))
                OutlinedTextField(author, { author = it }, label = { Text("Auteur (facultatif)") }, singleLine = true, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words))
                Muted("Langue du livre")
                Chips(listOf("fr" to "Français", "en" to "Anglais"), lang) { lang = it }
            }
        })
}

/** Une vidéo ou un PDF vient d'être partagé : à quel livre l'ajouter ? */
@Composable fun SharedFiles(nav: Nav) {
    val uris by shared.collectAsState()
    if (uris.isEmpty()) return
    val books by Library.books.collectAsState()
    val c = LocalContext.current
    val notif = rememberNotificationAsk()
    var creating by remember { mutableStateOf(books.isEmpty()) }
    fun put(id: String) { notif(); addFiles(c, id, uris); shared.value = emptyList(); nav.home("book:$id") }
    // « Le_tour-du-monde.pdf » : un titre tout prêt.
    val name = remember(uris) { fileName(c, uris[0])?.takeIf { it.endsWith(".pdf", true) }?.dropLast(4)?.replace('_', ' ')?.trim() ?: "" }
    if (creating) BookDialog(null, { shared.value = emptyList() }, name) { t, a, l -> val b = Book(Library.newId(), t, a, l, System.currentTimeMillis()); Library.add(b); put(b.id) }
    else AlertDialog({ shared.value = emptyList() }, title = { Text("Ajouter à quel livre ?") }, confirmButton = { TextButton({ creating = true }) { Text("Nouveau livre") } },
        dismissButton = { TextButton({ shared.value = emptyList() }) { Text("Annuler") } },
        text = { LazyColumn { items(books) { b -> Text(b.title, Modifier.fillMaxWidth().clickable { put(b.id) }.padding(vertical = 14.dp), style = MaterialTheme.typography.bodyLarge) } } })
}
