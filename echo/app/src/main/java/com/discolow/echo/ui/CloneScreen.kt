package com.discolow.echo.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discolow.echo.App
import com.discolow.echo.audio.Files
import com.discolow.echo.audio.Player
import com.discolow.echo.audio.Recorder
import com.discolow.echo.data.Store
import com.discolow.echo.work.Pack
import com.discolow.echo.work.Studio
import com.discolow.echo.work.Take
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Les sources rassemblées pour la prochaine voix. Elles restent là si on change d'écran. */
object Draft {
    val takes = mutableStateListOf<Take>()
    private val one = Mutex()

    fun add(c: Context, uris: List<Uri>) { for (u in uris) {
        val id = Store.newId(); val name = Files.name(c, u)
        takes += Take(id, name, 0f, FloatArray(0), 0f, false, loading = true)
        App.scope.launch {
            // Un fichier à la fois : une vidéo ouverte prend de la mémoire.
            val t = one.withLock { try { withContext(Dispatchers.IO) { Studio.listen(id, name, Files.open(c.applicationContext, u)) } } catch (e: Throwable) { Take(id, name, 0f, FloatArray(0), 0f, false, if (e is OutOfMemoryError) "Fichier trop gros" else (e.message ?: "illisible").replaceFirstChar { it.uppercase() }) } }
            withContext(Dispatchers.Main) { val i = takes.indexOfFirst { it.id == id }; if (i >= 0) takes[i] = t }
        }
    } }
    val good get() = takes.filter { it.error == null && !it.loading }
}

@Composable fun CloneScreen(nav: Nav, id: String?) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val say = LocalSay.current
    val old = remember { Store.voice(id) }
    val ready by Pack.ready.collectAsState()
    val recorder = remember { Recorder() }
    var recording by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(if (Store.voices.value.isEmpty()) "Ma voix" else "") }
    var agreed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<Float?>(null) }

    fun finish() { if (!recording) return
        recording = false; val a = recorder.stop(); val n = "Enregistrement ${Draft.takes.count { it.name.startsWith("Enregistrement") } + 1}"
        scope.launch { val t = withContext(Dispatchers.Default) { Studio.listen(Store.newId(), n, a) }; if (t.error == null) Draft.takes += t else say(t.error) } }
    fun begin() { Player.stop(); if (recorder.start()) recording = true else say("Le micro est déjà utilisé par une autre appli.") }
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) begin() else say("Sans le micro, choisis des fichiers à la place.") }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { Draft.add(c, it) }
    DisposableEffect(Unit) { onDispose { recorder.stop() } }
    val view = LocalView.current
    DisposableEffect(recording) { view.keepScreenOn = recording; onDispose { view.keepScreenOn = false } }
    BackHandler(recording) { finish() }
    BackHandler(busy != null) {}

    Column(Modifier.fillMaxSize().imePadding()) {
        Bar(if (old == null) "Nouvelle voix" else "Compléter « ${old.name} »", nav)
        AnimatedContent(if (busy != null) 2 else if (recording) 1 else 0, Modifier.weight(1f), transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut() }, label = "étape") { stage -> when (stage) {
            2 -> Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Box(Modifier.size(260.dp), Alignment.Center) { Ripples(260.dp, Glow); Orb(old?.print.orEmpty(), 180.dp, alive = true, energy = 0.4f + 0.5f * (busy ?: 1f)) }
                Text("Écoute de ta voix…", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(18.dp)); Meter(busy ?: 1f)
            }
            1 -> RecordStage(recorder) { finish() }
            else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BigChoice(Icons.Rounded.Mic, "M'enregistrer", "4 minutes de texte à lire, ou moins", Glow, OnGlow, Modifier.weight(1f)) { if (c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) begin() else mic.launch(Manifest.permission.RECORD_AUDIO) }
                    BigChoice(Icons.Rounded.AudioFile, "Des fichiers", "Audio, vidéo, messages vocaux", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, Modifier.weight(1f)) { files.launch(arrayOf("audio/*", "video/*", "application/ogg")) }
                }
                AnimatedVisibility(Draft.takes.isNotEmpty(), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) { Column { Section("Sources"); Panel(Modifier.animateContentSize()) {
                    val total = Draft.good.sumOf { it.seconds.toDouble() }.toFloat() + (old?.sources?.sumOf { it.seconds.toDouble() }?.toFloat() ?: 0f)
                    Row { Text("${duration(total)} de voix", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); Text(when { total < 8 -> "Il en faut un peu plus"; total < 20 -> "Un peu court"; total < 60 -> "Suffisant"; else -> "Idéal" }, color = if (total < 8) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge) }
                    Spacer(Modifier.height(8.dp)); Meter(total / 60f)
                    for (t in Draft.takes) key(t.id) { TakeRow(t) { Draft.takes.remove(t) } }
                } } }
                if (Draft.takes.isEmpty()) Muted("Le mieux : une minute ou plus (20 secondes suffisent), une seule personne, sans musique ni bruit. Tu peux mélanger enregistrements et fichiers, ou partager un message vocal vers Écho depuis une autre appli.", Modifier.padding(top = 14.dp, start = 4.dp, end = 4.dp))
                if (old == null) { Section("Nom"); OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Ma voix, Voix douce…") }, shape = MaterialTheme.shapes.medium) }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { agreed = !agreed }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Checkbox(agreed, { agreed = it }); Text("C'est ma voix, ou j'ai l'accord de la personne", Modifier.weight(1f)) }
                Spacer(Modifier.height(8.dp)); EngineCard(); Spacer(Modifier.height(12.dp))
                val good = Draft.good
                val missing = when { Draft.takes.any { it.loading } -> "Lecture des fichiers…"; good.isEmpty() -> "Ajoute au moins une source"; old == null && name.isBlank() -> "Donne un nom à la voix"; !agreed -> "Coche la case ci-dessus"; !ready -> "Télécharge d'abord le moteur de voix"; else -> null }
                GlowButton(if (old == null) "Créer la voix" else "Ajouter à la voix", Icons.Rounded.AutoAwesome, Modifier.fillMaxWidth(), missing == null) {
                    busy = 0f
                    scope.launch { try { val v = Studio.clone(c, old, old?.name ?: name.trim(), good) { busy = it }; Draft.takes.clear(); App.settings.voice = v.id; nav.swap("fiche:${v.id}") } catch (e: CancellationException) { throw e } catch (e: Throwable) { busy = null; say("Échec : ${e.message ?: e}") } }
                }
                AnimatedVisibility(missing != null) { Muted(missing.orEmpty(), Modifier.fillMaxWidth().padding(top = 8.dp), TextAlign.Center) }
                Spacer(Modifier.height(32.dp))
            }
        } }
    }
}

@Composable private fun BigChoice(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, about: String, color: Color, on: Color, modifier: Modifier, onClick: () -> Unit) {
    val s = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(onClick, modifier.height(156.dp).pressed(s), shape = MaterialTheme.shapes.large, color = color, contentColor = on, interactionSource = s) {
        Column(Modifier.padding(16.dp)) { Icon(icon, null, Modifier.size(34.dp)); Spacer(Modifier.weight(1f)); Text(title, style = MaterialTheme.typography.titleMedium); Text(about, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable private fun TakeRow(t: Take, onDrop: () -> Unit) = Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
    val bad = t.error != null; val warn = t.clipped || t.clean < 18
    if (t.loading) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
    else Icon(if (bad) Icons.Rounded.ErrorOutline else if (warn) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle, null, tint = if (bad) MaterialTheme.colorScheme.error else if (warn) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
    Spacer(Modifier.width(12.dp))
    Column(Modifier.weight(1f)) {
        Text(t.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Muted(when { t.loading -> "Lecture…"; bad -> t.error!!; t.clipped -> "${duration(t.seconds)}, son saturé : éloigne un peu le micro"; t.clean < 18 -> "${duration(t.seconds)}, avec du bruit de fond"; else -> "${duration(t.seconds)}, son propre" })
    }
    IconButton(onDrop) { Icon(Icons.Rounded.Close, "Retirer ${t.name}") }
}

/** Le texte à lire, à faire défiler à son rythme. */
@Composable private fun Reading(modifier: Modifier) = Surface(modifier.fillMaxWidth(), MaterialTheme.shapes.large, MaterialTheme.colorScheme.surfaceContainer) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp)) {
        READING.forEachIndexed { i, (title, text) ->
            if (i > 0) Spacer(Modifier.height(30.dp))
            Text("${i + 1}/${READING.size} · $title", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge); Spacer(Modifier.height(8.dp))
            Text(text, fontSize = 22.sp, lineHeight = 33.sp)
        }
    }
}

@Composable internal fun RecordStage(r: Recorder, onStop: () -> Unit) {
    val levels by r.levels.collectAsState(); val s by r.seconds.collectAsState()
    LaunchedEffect(s >= Recorder.MOST - 0.1f) { if (s >= Recorder.MOST - 0.1f) onStop() }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Muted("Lis comme tu le raconterais à quelqu'un. Le texte dure 4 minutes, arrête-toi quand tu veux.", align = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Reading(Modifier.weight(1f))
        Spacer(Modifier.height(16.dp))
        Wave(List(Recorder.BARS) { levels.getOrElse(levels.size - Recorder.BARS + it) { 0f } }, 1f, Modifier.fillMaxWidth().height(56.dp))
        Text(clock(s), Modifier.padding(top = 10.dp), style = MaterialTheme.typography.headlineMedium)
        Muted(when { s < 20 -> "Vise 20 secondes au moins"; s < 60 -> "C'est suffisant. À partir d'une minute, c'est mieux."; else -> "C'est idéal. Continue si tu veux, ou termine." })
        Spacer(Modifier.height(14.dp)); GlowButton("Terminer", Icons.Rounded.Stop, Modifier.fillMaxWidth(), s > 2) { onStop() }; Spacer(Modifier.height(28.dp))
    }
}
