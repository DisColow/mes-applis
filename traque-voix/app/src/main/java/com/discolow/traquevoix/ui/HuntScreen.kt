package com.discolow.traquevoix.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.discolow.traquevoix.*
import com.discolow.traquevoix.audio.*
import com.discolow.traquevoix.data.*
import com.discolow.traquevoix.ia.*
import com.discolow.traquevoix.work.*
import kotlinx.coroutines.*
import java.io.File

/** Les fichiers choisis pour la prochaine traque. */
object Draft {
    val files = mutableStateListOf<Pair<Uri, String>>()
    fun add(c: Context, uris: List<Uri>) { for (u in uris) if (files.none { it.first == u }) {
        // Garde l'accès au fichier après un redémarrage, quand Android le permet.
        runCatching { c.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        files += u to Files.name(c, u)
    } }
}

@Composable fun HuntsScreen(nav: Nav) {
    val hunts by Store.hunts.collectAsState(); val people by Store.people.collectAsState(); val now by HuntService.now.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Bar("Traque-voix", nav) { IconButton({ nav.open("infos") }) { Icon(Icons.Rounded.Info, "À propos") } }
        if (people.isEmpty() && hunts.isEmpty()) Welcome(nav)
        else if (hunts.isEmpty()) Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Emblem(120.dp); Spacer(Modifier.height(24.dp)); Text("Où la chercher ?", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp))
            Muted("Choisis les vidéos et les sons à fouiller. Tu peux aussi les partager vers Traque-voix depuis ta galerie.", align = TextAlign.Center); Spacer(Modifier.height(22.dp)); MainButton("Nouvelle traque", Icons.Rounded.TravelExplore, Modifier.fillMaxWidth()) { nav.open("nouvelle") }
        } else Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(hunts, { it.id }) { h -> val p = people.firstOrNull { it.id == h.person }
                    val all = remember(h, p) { h.medias.flatMap { Judge.judge(h, it, p) } }; val run = now?.takeIf { it.hunt == h.id }
                    Panel(Modifier.animateItem(), { nav.open("traque:${h.id}") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Face(p?.name ?: "?", 48.dp); Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) { Text(h.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis); val yes = all.filter { it.level == Level.YES }
                                Muted(if (run != null) "Écoute ${h.medias.count { it.done || it.error != null } + 1} sur ${h.medias.size}" else if (h.medias.none { it.done }) "${h.medias.size} fichier${s(h.medias.size)}, pas encore écouté${s(h.medias.size)}" else "${duration(yes.sumOf { it.turn.seconds.toDouble() }.toFloat())} de voix, ${h.medias.size} fichier${s(h.medias.size)}") }
                            val ask = all.count { it.level == Level.MAYBE }; if (ask > 0) Badge(containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) { Text("$ask à vérifier", Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) }
                        }
                        if (run != null) { Spacer(Modifier.height(12.dp)); Meter((h.medias.count { it.done || it.error != null } + run.part) / h.medias.size) }
                    }
                }
            }
            MainButton("Nouvelle traque", Icons.Rounded.Add, Modifier.align(Alignment.BottomCenter).padding(20.dp)) { nav.open("nouvelle") }
        }
    }
}

@Composable fun NewHuntScreen(nav: Nav, person: String?) {
    val c = LocalContext.current; val people by Store.people.collectAsState(); var who by remember { mutableStateOf(person ?: people.singleOrNull()?.id ?: people.firstOrNull()?.id) }; var name by remember { mutableStateOf("") }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { Draft.add(c, it) }
    fun start() { val p = Store.person(who) ?: return
        val h = Hunt(Store.newId(), name.trim().ifEmpty { "${p.name}, ${java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date())}" }, p.id, System.currentTimeMillis(), Draft.files.map { (u, n) -> Media(Store.newId(), u.toString(), n) })
        Store.add(h); Draft.files.clear(); HuntService.start(c, h.id); nav.swap("traque:${h.id}") }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { start() }
    Column(Modifier.fillMaxSize().imePadding()) {
        Bar("Nouvelle traque", nav)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Section("Qui chercher ?")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (p in people) { val on = p.id == who; val back by animateColorAsState(if (on) Signal else MaterialTheme.colorScheme.surfaceContainer, label = "personne")
                    Surface({ who = p.id }, shape = MaterialTheme.shapes.large, color = back, contentColor = if (on) OnSignal else MaterialTheme.colorScheme.onSurface) { Column(Modifier.width(96.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Face(p.name, 48.dp); Spacer(Modifier.height(6.dp)); Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge) } } }
                Surface({ nav.open("extrait") }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) { Column(Modifier.width(96.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(48.dp), Alignment.Center) { Icon(Icons.Rounded.Add, null) }; Spacer(Modifier.height(6.dp)); Text("Autre voix", maxLines = 1, style = MaterialTheme.typography.labelLarge) } }
            }
            Section("Dans quels fichiers ?")
            Panel(Modifier.animateContentSize()) {
                for ((u, n) in Draft.files.toList()) key(u) { Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.GraphicEq, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp)); Text(n, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis); IconButton({ Draft.files.removeAll { it.first == u } }) { Icon(Icons.Rounded.Close, "Retirer $n") } } }
                if (Draft.files.isEmpty()) { Muted("Vidéos, musiques, enregistrements, messages vocaux… Autant que tu veux."); Spacer(Modifier.height(12.dp)) }
                SoftButton(if (Draft.files.isEmpty()) "Choisir des fichiers" else "En ajouter", Icons.Rounded.VideoLibrary, Modifier.fillMaxWidth()) { files.launch(arrayOf("audio/*", "video/*", "application/ogg")) }
            }
            Section("Nom de la traque"); OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Facultatif") }, shape = MaterialTheme.shapes.medium)
            Spacer(Modifier.height(22.dp))
            val missing = when { who == null -> "Ajoute d'abord la voix à chercher"; Draft.files.isEmpty() -> "Choisis au moins un fichier"; else -> null }
            MainButton("Lancer la traque", Icons.Rounded.TravelExplore, Modifier.fillMaxWidth(), missing == null) { if (Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else start() }
            Muted(missing ?: "L'écoute est longue pour de grosses vidéos. Tu peux quitter l'appli, elle continue.", Modifier.fillMaxWidth().padding(top = 8.dp), TextAlign.Center); Spacer(Modifier.height(32.dp))
        }
    }
}

/** L'assemblage du fichier final, en cours. */
object Mix {
    val part = mutableStateMapOf<String, Float>()
    fun start(h: Hunt, fail: (String) -> Unit) { if (h.id in part) return; part[h.id] = 0f
        App.scope.launch(Dispatchers.Main) {
            try { val r = Engine.assemble(h, Store.person(h.person)) { p -> launch(Dispatchers.Main) { if (h.id in part) part[h.id] = p } }; withContext(Dispatchers.IO) { Store.edit(h.id) { it.copy(result = r) } } }
            catch (e: Throwable) { fail("Échec : ${e.message ?: e}") } finally { part.remove(h.id) }
        } }
}

@Composable fun HuntScreen(nav: Nav, id: String) {
    val c = LocalContext.current; val say = LocalSay.current; val hunts by Store.hunts.collectAsState(); val people by Store.people.collectAsState(); val now by HuntService.now.collectAsState(); val play by Player.now.collectAsState()
    var kept by remember { mutableStateOf(Store.hunt(id)) }; hunts.firstOrNull { it.id == id }?.let { kept = it }; val h = kept ?: return
    val p = people.firstOrNull { it.id == h.person }; val judged = remember(h, p) { h.medias.associate { it.id to Judge.judge(h, it, p) } }; val key = remember(h, p) { Judge.key(h, p) }
    val all = judged.values.flatten(); val yes = all.filter { it.level == Level.YES }; val ask = all.count { it.level == Level.MAYBE }
    val run = now?.takeIf { it.hunt == id }; val waiting = h.medias.filter { !it.done && it.error == null }
    var tune by remember { mutableStateOf(false) }; var rename by remember { mutableStateOf(false) }; var delete by remember { mutableStateOf(false) }; var drop by remember { mutableStateOf<Media?>(null) }; var menu by remember { mutableStateOf(false) }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { l -> if (l.isNotEmpty()) { val new = l.map { u -> runCatching { c.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }; Media(Store.newId(), u.toString(), Files.name(c, u)) }; Store.edit(id) { it.copy(medias = it.medias + new) }; HuntService.start(c, id) } }

    Column(Modifier.fillMaxSize()) {
        Bar(h.name, nav) { IconButton({ tune = true }) { Icon(Icons.Rounded.Tune, "Réglages") }; IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "Plus") }
            DropdownMenu(menu, { menu = false }) { DropdownMenuItem({ Text("Ajouter des fichiers") }, { menu = false; files.launch(arrayOf("audio/*", "video/*", "application/ogg")) }); DropdownMenuItem({ Text("Renommer") }, { menu = false; rename = true }); DropdownMenuItem({ Text("Supprimer") }, { menu = false; delete = true }) } }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item("bilan") { Panel(Modifier.animateItem().animateContentSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) { Face(p?.name ?: "?", 56.dp); Spacer(Modifier.width(16.dp)); Column {
                    Text(if (yes.isEmpty() && waiting.isNotEmpty()) "Recherche de ${p?.name ?: "la voix"}" else if (yes.isEmpty()) "Rien de sûr pour l'instant" else duration(yes.sumOf { it.turn.seconds.toDouble() }.toFloat()), style = MaterialTheme.typography.headlineSmall)
                    Muted(if (p == null) "Cette voix a été supprimée" else if (yes.isEmpty()) "${h.medias.size} fichier${s(h.medias.size)}" else "${p.name} : ${yes.size} passage${s(yes.size)} dans ${h.medias.count { m -> judged[m.id].orEmpty().any { it.level == Level.YES } }} fichier${s(h.medias.count { m -> judged[m.id].orEmpty().any { it.level == Level.YES } })}") } }
                if (waiting.isNotEmpty() && run == null) { Spacer(Modifier.height(14.dp)); SoftButton("Reprendre l'écoute", Icons.Rounded.PlayArrow, Modifier.fillMaxWidth()) { HuntService.start(c, id) } }
                if (ask > 0) { Spacer(Modifier.height(14.dp))
                    val first = h.medias.first { m -> judged[m.id].orEmpty().any { it.level == Level.MAYBE } }
                    Surface({ nav.open("piste:$id/${first.id}") }, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) { Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.HelpOutline, null); Spacer(Modifier.width(12.dp)); Text("$ask passage${s(ask)} à vérifier", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); Icon(Icons.Rounded.ChevronRight, null) } } }
                if (yes.isNotEmpty() && waiting.isEmpty()) { val part = Mix.part[id]; val r = h.result; val fresh = r != null && r.key == key
                    Spacer(Modifier.height(14.dp))
                    AnimatedContent(if (part != null) 1 else if (fresh) 2 else 0, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "résultat") { st -> when (st) {
                        1 -> Column { Muted("Assemblage…"); Spacer(Modifier.height(8.dp)); Meter(part ?: 1f) }
                        2 -> if (r != null) Column { val k = "resultat:${r.file}"; val on = play?.id == k
                            Row(verticalAlignment = Alignment.CenterVertically) { PlayButton(on && play?.playing == true) { Player.toggle(k, Store.result(h, r)) }; Spacer(Modifier.width(12.dp)); Wave(r.shape, if (on) play?.at ?: 0f else 0f, Modifier.weight(1f).height(48.dp)) { Player.seek(k, it) }; Spacer(Modifier.width(12.dp)); Text(clock(r.seconds), style = MaterialTheme.typography.labelLarge) }
                            Spacer(Modifier.height(12.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                val nice = h.name.replace(Regex("[^\\p{L}\\p{N} ,.'-]"), " ").trim().ifEmpty { "Voix" } + "." + r.file.substringAfterLast('.'); val scope = rememberCoroutineScope()
                                SoftButton("Enregistrer", Icons.Rounded.Download, Modifier.weight(1f)) { scope.launch { say(try { withContext(Dispatchers.IO) { Files.publish(c, Store.result(h, r), nice) }; "Enregistré dans Musique/Traque-voix" } catch (e: Exception) { "Échec : ${e.message}" }) } }
                                SoftButton("Partager", Icons.Rounded.Share, Modifier.weight(1f)) { scope.launch { try { val f = Store.temp("partage/$nice"); withContext(Dispatchers.IO) { f.parentFile?.listFiles()?.forEach { it.delete() }; Store.result(h, r).copyTo(f, true) }
                                    c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(if (h.wav) "audio/x-wav" else "audio/mp4").putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(c, "com.discolow.traquevoix.sons", f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null)) } catch (e: Exception) { say("Échec : ${e.message}") } } }
                            } }
                        else -> MainButton(if (r == null) "Créer le fichier audio" else "Mettre à jour le fichier audio", Icons.Rounded.AutoAwesome, Modifier.fillMaxWidth()) { Player.stop(); Mix.start(h, say) }
                    } } }
            } }
            item("titre") { Section("Fichiers") }
            items(h.medias, { it.id }) { m -> val j = judged[m.id].orEmpty(); val live = run?.media == m.id
                Panel(Modifier.animateItem().animateContentSize(), if (m.done) ({ nav.open("piste:$id/${m.id}") }) else null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(m.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                            val t = j.filter { it.level == Level.YES }; val q = j.count { it.level == Level.MAYBE }
                            Muted(when { m.error != null -> m.error.replaceFirstChar { it.uppercase() }; live -> "${((run?.part ?: 0f) * 100).toInt()} %" + (run?.left?.let { ", encore ${HuntService.span(it)}" } ?: ""); !m.done -> "En attente"; m.turns.isEmpty() -> "Aucune voix dans ce fichier"; t.isEmpty() && q == 0 -> "${p?.name ?: "La voix"} n'y est pas"
                                else -> listOfNotNull(if (t.isNotEmpty()) "${duration(t.sumOf { it.turn.seconds.toDouble() }.toFloat())} sur ${clock(m.seconds)}" else null, if (q > 0) "$q à vérifier" else null).joinToString(", ") }) }
                        if (m.error != null) IconButton({ Store.edit(id, m.id) { it.copy(error = null) }; HuntService.start(c, id) }) { Icon(Icons.Rounded.Refresh, "Réessayer") }
                        if (!live) IconButton({ drop = m }) { Icon(Icons.Rounded.Close, "Retirer ${m.name}") }
                    }
                    if (live) { Spacer(Modifier.height(10.dp)); Scan(run?.part ?: 0f, Modifier.fillMaxWidth().height(56.dp)) }
                    else if (m.done && m.turns.isNotEmpty()) { Spacer(Modifier.height(10.dp)); Track(m.shape, m.seconds, j.map { Zone(it.turn.start, it.turn.end, it.level) }, Modifier.fillMaxWidth().height(48.dp)) }
                } }
            item("place") { val w = remember(h) { Store.weight(h) }; Muted("Cette traque occupe ${w / 1_000_000} Mo sur le téléphone. La supprimer libère la place, sans toucher à tes fichiers ni aux sons enregistrés.", Modifier.padding(4.dp)) }
        }
    }
    if (tune) { var strict by remember { mutableFloatStateOf(h.strict) }; var gap by remember { mutableFloatStateOf(h.gap) }; var even by remember { mutableStateOf(h.even) }; var wav by remember { mutableStateOf(h.wav) }
        Popup(Icons.Rounded.Tune, "Réglages de la traque", "Appliquer", { tune = false }, { Store.edit(id) { it.copy(strict = strict, gap = gap, even = even, wav = wav) } }) { Column {
            val n = remember(strict) { val t = h.copy(strict = strict); t.medias.flatMap { Judge.judge(t, it, p) } }
            Text("Exigence", style = MaterialTheme.typography.titleMedium); Slider(strict, { strict = it }, valueRange = 0.3f..0.75f)
            Muted("${n.count { it.level == Level.YES }} retenus, ${n.count { it.level == Level.MAYBE }} à vérifier. Vers la gauche : plus de passages, mais plus d'erreurs."); Spacer(Modifier.height(14.dp))
            Text("Silence entre les passages : ${"%.1f".format(gap)} s", style = MaterialTheme.typography.titleMedium); Slider(gap, { gap = Math.round(it * 10) / 10f }, valueRange = 0f..3f, steps = 29)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Même volume partout", Modifier.weight(1f)); Switch(even, { even = it }) }
            Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Fichier WAV"); Muted("Sans perte, mais bien plus gros que le M4A") }; Switch(wav, { wav = it }) }
        } } }
    if (rename) { var n by remember { mutableStateOf(h.name) }; Popup(Icons.Rounded.Edit, "Renommer la traque", "Renommer", { rename = false }, { Store.edit(id) { it.copy(name = n.trim()) } }, enabled = n.isNotBlank()) { OutlinedTextField(n, { n = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.medium) } }
    if (delete) Popup(Icons.Rounded.Delete, "Supprimer cette traque ?", "Supprimer", { delete = false }, { Player.stop(); if (run != null) HuntService.stop(c); Store.delete(h); nav.back() }, danger = true) { Muted("Les passages trouvés et le fichier audio seront effacés. Tes fichiers d'origine et les sons déjà enregistrés restent.", align = TextAlign.Center) }
    drop?.let { m -> Popup(Icons.Rounded.Close, "Retirer ce fichier ?", "Retirer", { drop = null }, { Player.stop(); Store.edit(id) { x -> x.copy(medias = x.medias.filter { it.id != m.id }) }; Store.vocals(id, m.id).delete() }, danger = true) { Muted("Les passages trouvés dans « ${m.name} » sortiront de la traque. Le fichier d'origine reste.", align = TextAlign.Center) } }
}
