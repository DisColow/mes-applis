package com.discolow.echo.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.discolow.echo.App
import com.discolow.echo.audio.Files
import com.discolow.echo.audio.Player
import com.discolow.echo.data.*
import com.discolow.echo.voice.Song
import com.discolow.echo.voice.Tone
import com.discolow.echo.work.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val MOST = 5000

@Composable private fun Field(text: String, onText: (String) -> Unit, hint: String, lines: Int) = OutlinedTextField(text, { onText(it.take(MOST)) }, Modifier.fillMaxWidth(), minLines = lines, maxLines = 9, placeholder = { Text(hint) }, shape = MaterialTheme.shapes.medium,
    textStyle = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, textDirection = TextDirection.Content), colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.Transparent, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f), focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.3f)))

@Composable private fun LangButton(l: Lang, about: String, modifier: Modifier, onClick: () -> Unit) = Surface(onClick, modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) { Text(about, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        AnimatedContent(l.name, transitionSpec = { (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut()) }, label = "langue") { Text(it, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun SpeakScreen(nav: Nav) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val focus = LocalFocusManager.current; val set = App.settings
    val voices by Store.voices.collectAsState(); val ready by Pack.ready.collectAsState()
    val job by Studio.job.collectAsState(); val error by Studio.error.collectAsState(); val last by Studio.last.collectAsState(); val clips by Store.clips.collectAsState()
    var chosen by remember { mutableStateOf(set.voice) }
    val voice = voices.firstOrNull { it.id == chosen } ?: voices.firstOrNull()
    var from by remember { mutableStateOf(Langs[set.from]) }; var to by remember { mutableStateOf(Langs[set.to]) }
    var text by remember { mutableStateOf(set.text) }
    var done by remember { mutableStateOf<String?>(null) }  // la traduction, modifiable
    var speed by remember { mutableFloatStateOf(set.speed) }; var strong by remember { mutableStateOf(set.strong) }
    var tone by remember { mutableStateOf(Tone[set.tone]) }; var force by remember { mutableFloatStateOf(set.force) }
    var sings by remember { mutableStateOf(set.sings) }; var song by remember { mutableStateOf(Song[set.song]) }
    var lang by remember(song) { mutableStateOf(if (from.code in song.langs) from.code else if (to.code in song.langs) to.code else song.langs.first()) }
    var words by remember(song, lang) { mutableStateOf(set.lyrics(song.id, lang) ?: song.lyrics(lang).orEmpty()) }
    var pick by remember { mutableStateOf(0) }; var busy by remember { mutableStateOf(false) }; var oops by remember { mutableStateOf<String?>(null) }; var more by remember { mutableStateOf(false) }
    val same = from.code == to.code; val can = from.translates && to.translates
    fun changed() { done = null; oops = null }
    fun languages(a: Lang, b: Lang) { from = a; to = b; set.from = a.code; set.to = b.code; set.recent = (listOf(b.code, a.code) + set.recent).distinct(); changed() }

    fun go(speak: Boolean) { val v = voice ?: return; focus.clearFocus(); oops = null
        scope.launch {
            var said = if (same) text else done
            if (said == null) { busy = true; try { said = Translate.run(text, from, to); done = said } catch (e: CancellationException) { throw e } catch (e: Exception) { oops = e.message ?: "$e" } finally { busy = false } }
            if (speak && !said.isNullOrBlank()) { Studio.last.value = null; Studio.speak(c, v, to, said, speed, strong, tone, force) }
        }
    }

    fun sing() { val v = voice ?: return; focus.clearFocus(); oops = null; Studio.last.value = null; Studio.speak(c, v, Langs[lang], words, speed, strong, song = song) }

    Column(Modifier.fillMaxSize().imePadding()) {
        Bar(if (sings) "Chanter" else "Parler", nav)
        if (voice == null) { Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Orb(emptyList(), 130.dp, alive = true); Spacer(Modifier.height(18.dp)); Text("Il faut d'abord une voix", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(18.dp)); GlowButton("Cloner ma voix", Icons.Rounded.Mic) { nav.open("cloner") } }
            return@Column }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(voices, { it.id }) { v ->
                val on = v.id == voice.id; val size by animateFloatAsState(if (on) 1f else 0.82f, label = "voix")
                val bg by animateColorAsState(if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent, label = "fond")
                Column(Modifier.widthIn(min = 84.dp, max = 110.dp).clip(MaterialTheme.shapes.medium).background(bg).clickable { chosen = v.id; set.voice = v.id }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(58.dp), Alignment.Center) { Orb(v.print, 58.dp * size, alive = on && job != null, energy = if (on && job != null) 0.6f else 0f) }
                    Text(v.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                }
            } }
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) { listOf(Triple(false, "Parler", Icons.Rounded.RecordVoiceOver), Triple(true, "Chanter", Icons.Rounded.MusicNote)).forEachIndexed { i, (s, name, icon) -> SegmentedButton(sings == s, { sings = s; set.sings = s; focus.clearFocus() }, SegmentedButtonDefaults.itemShape(i, 2), icon = { Icon(icon, null, Modifier.size(18.dp)) }) { Text(name) } } }
            Spacer(Modifier.height(14.dp))
            AnimatedContent(sings, transitionSpec = { val way = if (targetState) 1 else -1; (slideInHorizontally { way * it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -way * it / 4 } + fadeOut()) using SizeTransform(false) }, label = "mode") { singing -> Column {
            if (singing) {
                SongPicker(song) { song = it; set.song = it.id }
                if (song.langs.size > 1) { Spacer(Modifier.height(8.dp)); LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(song.langs.toList()) { l -> FilterChip(l == lang, { lang = l }, { Text(Langs[l].name) }, shape = MaterialTheme.shapes.medium) } } }
                Spacer(Modifier.height(12.dp))
                Field(words, { words = it; set.lyrics(song.id, lang, it.takeIf { it != song.lyrics(lang) }) }, "Les paroles, une ligne par ligne de musique", 4)
                val own = words != song.lyrics(lang)
                Row(verticalAlignment = Alignment.CenterVertically) { Muted(if (own) "Tes paroles, sur le même air. Garde à peu près autant de syllabes par ligne." else "Tu peux changer les paroles : une ligne de texte par ligne de musique.", Modifier.weight(1f).padding(start = 4.dp, top = 6.dp)); AnimatedVisibility(own) { TextButton({ words = song.lyrics(lang).orEmpty(); set.lyrics(song.id, lang, null) }) { Text("Rétablir") } } }
                if (voice.sources.none { it.tone == SUNG }) Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(MaterialTheme.shapes.medium).clickable { nav.open("cloner:${voice.id}/$SUNG") }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { ToneBadge(SUNG, 40.dp, false); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text("Chante un peu toi-même"); Muted("Écho prendra ton timbre et ta hauteur de chant") }; Icon(Icons.Rounded.Mic, null) }
            } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LangButton(from, "J'écris en", Modifier.weight(1f)) { pick = 1 }
                var turns by remember { mutableIntStateOf(0) }; val angle by animateFloatAsState(turns * 180f, label = "échange")
                IconButton({ turns++; val t = done; languages(to, from); if (t != null) text = t.also { set.text = it } }) { Icon(Icons.Rounded.SwapHoriz, "Échanger les langues", Modifier.rotate(angle)) }
                LangButton(to, "Elle parle en", Modifier.weight(1f)) { pick = 2 }
            }
            Spacer(Modifier.height(12.dp))
            Field(text, { text = it; set.text = it; changed() }, if (same) "Ce que la voix doit dire" else "Écris en ${from.name.lowercase()}, ce sera traduit", 4)
            if (text.isBlank()) TextButton({ text = from.sample; set.text = text; oops = null; done = if (same) null else to.sample }) { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Essayer avec une phrase toute prête") }
            AnimatedVisibility(!same && (text.isNotBlank() || !can), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) { Column {
                Spacer(Modifier.height(10.dp))
                AnimatedContent(done != null || !can, transitionSpec = { (fadeIn() + expandVertically()) togetherWith (fadeOut() + shrinkVertically()) }, label = "traduction") { shown ->
                    if (shown) Column { Text(if (can) "Ce qu'elle dira, à corriger si besoin" else "Pas de traduction entre ces langues : écris ici en ${to.name.lowercase()}", Modifier.padding(start = 4.dp, bottom = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge); Field(done.orEmpty(), { done = it }, to.own, 2) }
                    else TextButton({ go(false) }, enabled = text.isNotBlank() && !busy) { Icon(Icons.Rounded.Translate, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(if (busy) "Traduction…" else "Voir la traduction d'abord") }
                }
            } }
            Text("Intonation", Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp), style = MaterialTheme.typography.titleMedium)
            TonePicker(tone, force, voice.sources, { tone = it; set.tone = it.id }) { force = it; set.force = it }
            } } }
            Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { more = !more }.padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, null, Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text("Vitesse ×%.2f".format(java.util.Locale.FRANCE, speed) + if (strong) ", ressemblance renforcée" else "", Modifier.weight(1f))
                val a by animateFloatAsState(if (more) 180f else 0f, label = "flèche"); Icon(Icons.Rounded.ExpandMore, if (more) "Replier" else "Déplier", Modifier.rotate(a))
            }
            AnimatedVisibility(more) { Panel(Modifier.padding(bottom = 12.dp)) {
                Text("Vitesse"); Slider(speed, { speed = Math.round(it * 20) / 20f }, onValueChangeFinished = { set.speed = speed }, valueRange = 0.7f..1.4f)
                Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Renforcer la ressemblance"); Muted("Un peu plus proche de l'original, mais parfois moins bien articulé, et deux fois plus long") }; Spacer(Modifier.width(12.dp)); Switch(strong, { strong = it; set.strong = it }) }
            } }
            EngineCard(Modifier.padding(bottom = 12.dp))
            val j = job
            AnimatedContent(j != null, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.95f)) togetherWith fadeOut() }, label = "action") { working ->
                if (working) Panel { Row(verticalAlignment = Alignment.CenterVertically) { Text(if ((j?.part ?: 0f) == 0f) "Réveil de la voix…" else "Préparation de la voix, ${((j?.part ?: 1f) * 100).toInt()} %", Modifier.weight(1f)); TextButton({ Studio.cancel(c) }) { Text("Annuler") } }; Spacer(Modifier.height(4.dp)); Meter(j?.part ?: 1f) }
                else if (sings) GlowButton("Faire chanter", Icons.Rounded.MusicNote, Modifier.fillMaxWidth(), ready && words.isNotBlank()) { sing() }
                else GlowButton(if (busy) "Traduction…" else "Faire parler", Icons.Rounded.RecordVoiceOver, Modifier.fillMaxWidth(), ready && !busy && (if (same || can) text.isNotBlank() else !done.isNullOrBlank())) { go(true) }
            }
            (oops ?: error)?.let { Text("Échec : $it", Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.error) }
            val clip = clips.firstOrNull { it.id == last }
            AnimatedVisibility(clip != null, enter = expandVertically() + fadeIn() + scaleIn(initialScale = 0.9f), exit = shrinkVertically() + fadeOut()) { if (clip != null) ClipCard(clip, Modifier.padding(top = 14.dp)) }
            Spacer(Modifier.height(28.dp))
        }
    }
    if (pick == 1) LangSheet("J'écris en…", from.code, { pick = 0 }) { languages(it, to) }
    if (pick == 2) LangSheet("Elle parle en…", to.code, { pick = 0 }) { languages(from, it) }
}

/** Le fichier à partager : du M4A, au nom clair. */
private suspend fun export(c: Context, k: Clip): File = withContext(Dispatchers.IO) {
    val dir = File(c.cacheDir, "partage").apply { mkdirs() }
    val name = "${k.voiceName} (${Langs[k.lang].name.lowercase()}) ${k.id}".replace(Regex("[^\\p{L}\\p{N} ()-]"), "")
    File(dir, "$name.m4a").also { if (!it.exists()) Files.m4a(Store.sound(k), it, Studio.RATE, name) }
}

@Composable fun ClipCard(k: Clip, modifier: Modifier = Modifier) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val say = LocalSay.current
    val now by Player.now.collectAsState(); val mine = now?.id == k.id; var delete by remember { mutableStateOf(false) }; var open by remember { mutableStateOf(false) }
    fun with(what: suspend (File) -> Unit) = scope.launch { try { what(export(c, k)) } catch (e: CancellationException) { throw e } catch (e: Exception) { say("Échec : ${e.message ?: e}") } }
    Panel(modifier.animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayButton(mine && now!!.playing) { Player.toggle(k.id, Store.sound(k)) }
            Spacer(Modifier.width(14.dp))
            Wave(k.shape, if (mine) now!!.at else 0f, Modifier.weight(1f).height(44.dp)) { if (!mine) Player.play(k.id, Store.sound(k)); Player.seek(k.id, it) }
        }
        Spacer(Modifier.height(10.dp))
        Text(k.text, Modifier.fillMaxWidth().clickable { open = !open }, maxLines = if (open) 60 else 2, overflow = TextOverflow.Ellipsis, style = LocalTextStyle.current.copy(textDirection = TextDirection.Content, textAlign = TextAlign.Start))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Muted(listOfNotNull(k.voiceName, k.song?.let { "chante « $it »" } ?: Langs[k.lang].name.lowercase(), k.tone?.let { Tone[it].label.lowercase() }, clock(k.seconds)).joinToString(", "), Modifier.weight(1f))
            IconButton({ with { f -> c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("audio/mp4").putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(c, "com.discolow.echo.sons", f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Partager")) } }) { Icon(Icons.Rounded.Share, "Partager") }
            IconButton({ with { f -> withContext(Dispatchers.IO) { Files.publish(c, f, f.name) }; say("Enregistré dans Musique/Écho") } }) { Icon(Icons.Rounded.Download, "Enregistrer dans le téléphone") }
            IconButton({ delete = true }) { Icon(Icons.Rounded.Delete, "Supprimer") }
        }
    }
    if (delete) Popup(Icons.Rounded.Delete, "Supprimer cette création ?", "Supprimer", { delete = false }, { if (mine) Player.stop(); Store.delete(k) }, danger = true) { Muted("Elle sera effacée de l'appli. Les copies déjà enregistrées ou partagées restent.", align = TextAlign.Center) }
}

@Composable fun ClipsScreen(nav: Nav) {
    val clips by Store.clips.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Bar("Créations", nav)
        if (clips.isEmpty()) Column(Modifier.fillMaxSize().padding(40.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.LibraryMusic, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline); Spacer(Modifier.height(14.dp))
            Text("Rien pour l'instant", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(6.dp)); Muted("Tout ce que tes voix disent se range ici, prêt à être partagé.", align = TextAlign.Center)
        } else LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { items(clips, { it.id }) { ClipCard(it, Modifier.animateItem()) } }
    }
}
