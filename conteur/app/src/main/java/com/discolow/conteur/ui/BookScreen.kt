package com.discolow.conteur.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.discolow.conteur.App
import com.discolow.conteur.ai.Packs
import com.discolow.conteur.ai.ScanService
import com.discolow.conteur.data.*
import com.discolow.conteur.tts.Player
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable fun BookScreen(id: String, nav: Nav) {
    val books by Library.books.collectAsState()
    val b = books.firstOrNull { it.id == id } ?: return
    val c = LocalContext.current
    val progress by ScanService.progress.collectAsState()
    val packs by Packs.version.collectAsState()
    val ai = remember(packs) { Packs.model(c, App.settings.model) != null }
    val notif = rememberNotificationAsk()
    var editing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    var again by rememberSaveable { mutableStateOf<String?>(null) }
    var tips by rememberSaveable { mutableStateOf(b.sessions.isEmpty()) }
    var film by rememberSaveable { mutableStateOf<String?>(null) }
    var noCamera by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { if (it.isNotEmpty()) addFiles(c, id, it) }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { if (it.isNotEmpty()) addFiles(c, id, it) }
    val shoot = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok -> film?.let { if (ok) addFiles(c, id, listOf(Uri.parse(it))) else c.contentResolver.runCatching { delete(Uri.parse(it), null, null) } } }
    fun shoot() {
        notif()
        val f = File(File(c.cacheDir, "films").apply { mkdirs() }, "film-${System.currentTimeMillis()}.mp4")
        val u = FileProvider.getUriForFile(c, "com.discolow.conteur.films", f); film = u.toString()
        try { shoot.launch(u) } catch (e: ActivityNotFoundException) { noCamera = true }
    }
    var menu by remember { mutableStateOf(false) }

    Scaffold(topBar = { Bar("", nav) {
        IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "Plus d'options") }
        DropdownMenu(menu, { menu = false }) {
            DropdownMenuItem({ Text("Modifier le titre") }, { menu = false; editing = true }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
            DropdownMenuItem({ Text("Supprimer le livre") }, { menu = false; deleting = true }, leadingIcon = { Icon(Icons.Rounded.Delete, null) })
        }
    } }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Cover(b, 104.dp)
                Column(Modifier.weight(1f)) {
                    Text(b.title, style = MaterialTheme.typography.headlineSmall)
                    if (b.author.isNotBlank()) Muted(b.author)
                    if (b.pages.isNotEmpty()) Muted(plural(b.pages.size, "page") + b.pages.mapNotNull { it.number }.let { if (it.isEmpty()) "" else " (${it.min()} à ${it.max()})" }, Modifier.padding(top = 6.dp))
                }
            }
            if (b.pages.isNotEmpty()) {
                val part = readPart(b)
                LampButton({ nav.open("read:$id"); Player.open(b); notif(); Player.play() }, Modifier.padding(top = 18.dp).fillMaxWidth()) { Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text(if (part > 0) "Reprendre l'écoute" else "Écouter") }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ nav.open("read:$id") }, Modifier.weight(1f)) { Text("Ouvrir le texte") }
                    OutlinedButton({ nav.open("cast:$id") }, Modifier.weight(1f)) { Text("Personnages (${b.characters.size})") }
                }
            }
            val ready = remember(packs) { Packs.ready(c, Packs.VOICES) || Packs.ready(c, Packs.NATURAL) }
            if (!ready || !ai) Panel(Modifier.padding(top = 16.dp)) {
                Text(if (!ready) "Il manque les voix de Conteur" else "L'IA locale n'est pas installée", style = MaterialTheme.typography.titleMedium)
                Muted(if (!ready) "Sans elles, c'est la voix du téléphone qui lit, et les personnages se ressemblent. À télécharger une seule fois : les naturelles (820 Mo) ou les légères (145 Mo)."
                    else "Elle relit le texte, corrige les mots mal lus et trouve mieux qui parle. Sans elle, l'appli se débrouille avec des règles et l'auteur de certaines répliques reste inconnu.", Modifier.padding(top = 4.dp, bottom = 8.dp))
                FilledTonalButton({ nav.open("settings") }) { Text("Voir les téléchargements") }
            }

            Section("Vidéos et PDF")
            for (s in b.sessions) SessionRow(b, s, progress?.takeIf { it.session == s.id }, ai && !s.aiDone, { removing = s.id }, { again = s.id }, { notif(); ScanService.start(c, id, s.id) })
            val missing = b.missing()
            if (missing.isNotEmpty()) Panel(Modifier.padding(bottom = 10.dp)) {
                Text("Pages sautées : ${ranges(missing)}", style = MaterialTheme.typography.titleMedium)
                Muted("Filme-les à part : elles se rangeront toutes seules à leur place si leur numéro est visible.", Modifier.padding(top = 4.dp))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ shoot() }) { Icon(Icons.Rounded.Videocam, null); Spacer(Modifier.width(8.dp)); Text(if (b.sessions.isEmpty()) "Filmer" else "Filmer la suite") }
                FilledTonalButton({ notif(); pick.launch(arrayOf("video/*")) }) { Icon(Icons.Rounded.VideoLibrary, null); Spacer(Modifier.width(8.dp)); Text("Choisir une vidéo") }
                FilledTonalButton({ notif(); import.launch(arrayOf("application/pdf")) }) { Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(8.dp)); Text("Importer un PDF") }
            }
            TextButton({ tips = !tips }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text(if (tips) "Masquer les conseils" else "Comment bien filmer ?") }
            if (tips) Panel {
                for (t in listOf("Pose le livre à plat, dans une lumière vive et sans reflet.", "Tiens le téléphone au-dessus, en largeur, pour que les deux pages remplissent l'image.", "Garde l'objectif normal (1x), pas le grand angle, et filme en 4K si ton téléphone le propose : des lettres trop petites sont mal lues.", "Reste une à deux secondes sur chaque double page, doigts hors du texte, puis tourne.", "Garde les numéros de page visibles : ils servent à ranger les pages et à repérer les oublis.", "Tu peux t'arrêter quand tu veux et filmer la suite un autre jour."))
                    Row(Modifier.padding(vertical = 4.dp)) { Text("•", Modifier.width(16.dp), color = MaterialTheme.colorScheme.primary); Text(t, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
    if (editing) BookDialog(b, { editing = false }) { t, a, l -> Library.update(id) { it.copy(title = t, author = a, lang = l) } }
    if (deleting) Confirm("Supprimer ce livre ?", "Ses pages, ses personnages et tes corrections seront effacés. Tes vidéos et tes PDF restent sur le téléphone.", "Supprimer", { deleting = false }) {
        b.sessions.forEach { ScanService.stop(c, it.id) }; if (Player.state.value.book == id) Player.close(); nav.back(); App.settings.forget(id); Library.delete(id)
    }
    removing?.let { sid -> val pdf = b.sessions.any { it.id == sid && it.pdf }; Confirm(if (pdf) "Retirer ce PDF ?" else "Retirer cette vidéo ?", "Les pages lues dans ${if (pdf) "ce PDF" else "cette vidéo"} seront retirées du livre.", "Retirer", { removing = null }) {
        ScanService.stop(c, sid); Library.deleteSession(id, sid); Library.get(id)?.let { Player.refresh(it) }
    } }
    again?.let { sid -> Confirm("Relire depuis le début ?", "Le texte sera refait avec les réglages actuels (${if (App.settings.useAi && App.settings.aiEyes && ai) "l'IA lit les photos" else "PaddleOCR"}). Tes corrections sur ces pages seront perdues.", "Relire", { again = null }) { notif(); ScanService.again(c, id, sid) } }
    if (noCamera) AlertDialog({ noCamera = false }, confirmButton = { TextButton({ noCamera = false }) { Text("OK") } }, title = { Text("Pas d'appareil photo") }, text = { Text("Filme avec l'appli de ton choix, puis reviens ici avec « Choisir une vidéo ».") })
}

@Composable private fun SessionRow(b: Book, s: Session, run: ScanService.Progress?, refine: Boolean, onRemove: () -> Unit, onAgain: () -> Unit, onStart: () -> Unit) {
    val c = LocalContext.current
    Panel(Modifier.padding(bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val nums = s.pages.mapNotNull { it.number }
                Text(when { nums.size > 1 -> "Pages ${nums.min()} à ${nums.max()}"; nums.size == 1 -> "Page ${nums[0]}"; s.pages.isNotEmpty() -> plural(s.pages.size, "page"); else -> s.videoName ?: if (s.pdf) "Nouveau PDF" else "Nouvelle vidéo" }, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Muted((if (!s.pdf) "Filmé le " else if (s.pages.isNotEmpty() && s.videoName != null) "${s.videoName} · importé le " else "Importé le ") + SimpleDateFormat("d MMMM", Locale.FRANCE).format(Date(s.created)) + s.pages.sumOf { p -> p.paras.sumOf { it.doubts.count { d -> !d.solved } } }.let { if (it > 0 && run == null) " · " + plural(it, "mot à vérifier", "mots à vérifier") else "" })
            }
            if (run != null) IconButton({ ScanService.stop(c, s.id) }) { Icon(Icons.Rounded.Close, "Arrêter") }
            else IconButton(onRemove) { Icon(Icons.Rounded.Delete, if (s.pdf) "Retirer ce PDF" else "Retirer cette vidéo", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        when {
            run != null -> { Text(ScanService.label(run.stage, run.pages), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium); Progress({ run.part }, Modifier.padding(top = 8.dp).fillMaxWidth()) }
            s.stage == Stage.WAITING -> Muted("En attente", Modifier.padding(top = 6.dp))
            s.stage == Stage.FAILED -> { Text(s.error ?: "La lecture a échoué.", Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium); if (s.video != null) TextButton(onStart, contentPadding = PaddingValues(0.dp)) { Text("Réessayer") } }
            else -> { s.error?.let { Muted(it, Modifier.padding(top = 6.dp)) }; Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { if (refine && App.settings.useAi) TextButton(onStart, contentPadding = PaddingValues(0.dp)) { Text("Affiner avec l'IA") }; if (s.video != null && s.pages.any { !it.exact }) TextButton(onAgain, contentPadding = PaddingValues(0.dp)) { Text(if (s.pdf) "Relire le PDF" else "Relire la vidéo") } } }
        }
    }
}
