package com.discolow.traquevoix.ui

import android.content.Context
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

/** L'extrait en cours d'écoute. Il reste là si on change d'écran. */
object Extract {
    class State(val name: String, val part: Float = 0f, val heard: Heard? = null, val raw: File? = null, val error: String? = null) { val seconds get() = (raw?.length() ?: 0) / 2f / Sound.RATE }
    var state by mutableStateOf<State?>(null)
    private var job: Job? = null

    fun load(c: Context, uri: Uri) {
        clear(); val app = c.applicationContext; val raw = Store.temp("extraits/${Store.newId()}.pcm")
        state = State("…")
        job = App.scope.launch {
            val name = Files.name(app, uri); fun show(s: State) = launch(Dispatchers.Main) { state = s }
            show(State(name))
            try {
                val h = Engine.listen(app, uri, raw, Engine.EXTRACT) { p -> show(State(name, p)) }
                show(if (h.voices.isEmpty()) State(name, error = "Aucune voix entendue dans ce fichier.") else State(name, 1f, h, raw))
            } catch (e: CancellationException) { throw e
            } catch (e: Throwable) { show(State(name, error = if (e is OutOfMemoryError) "Pas assez de mémoire libre. Ferme d'autres applis et réessaie." else "Lecture impossible : ${e.message ?: e}")) }
        }
    }
    fun clear() { job?.cancel(); job = null; state?.raw?.delete(); state = null }
}

@Composable fun ExtractScreen(nav: Nav, id: String?) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val say = LocalSay.current; val old = remember { Store.person(id) }
    val state = Extract.state; val now by Player.now.collectAsState()
    var name by remember { mutableStateOf("") }; var picked by remember(state?.heard) { mutableStateOf(if (state?.heard?.voices?.size == 1) setOf(0) else emptySet()) }
    var manual by remember(state?.heard) { mutableStateOf(false) }; var range by remember(state?.heard) { mutableStateOf(0f..minOf(10f, state?.seconds ?: 0f)) }; var busy by remember { mutableStateOf(false) }
    val file = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) Extract.load(c, it) }
    val pick = { file.launch(arrayOf("audio/*", "video/*", "application/ogg")) }
    fun close() { Player.stop(); Extract.clear() }
    androidx.activity.compose.BackHandler { close(); nav.back() }

    fun save() { val s = Extract.state ?: return; val h = s.heard ?: return; val raw = s.raw ?: return
        busy = true; Player.stop()
        scope.launch { try {
            val add = if (manual) listOf(Sample(Store.newId(), s.name, range.endInclusive - range.start, Engine.print(c, raw, range.start, range.endInclusive)).also { withContext(Dispatchers.IO) { Engine.clip(raw, range.start, range.endInclusive, it) } })
            else withContext(Dispatchers.IO) { picked.sorted().map { v -> Sample(Store.newId(), s.name, h.voices[v].seconds, h.voices[v].print).also { x -> val p = h.passages.filter { it.voice == v }.maxBy { minOf(8f, it.end - it.start) - it.shared * 4 }; Engine.clip(raw, p.start, p.end, x) } } }
            val before = old?.let { Store.person(it.id) }
            val p = before?.copy(samples = before.samples + add) ?: Person(Store.newId(), name.trim(), System.currentTimeMillis(), add)
            withContext(Dispatchers.IO) { Store.save(p) }; Extract.clear()
            if (before != null) nav.back() else nav.swap("personne:${p.id}")
        } catch (e: CancellationException) { throw e } catch (e: Throwable) { busy = false; say("Échec : ${e.message ?: e}") } }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopAppBarBack(if (old == null) "Nouvelle voix" else "Extrait de ${old.name}") { close(); nav.back() }
        val stage = when { state == null || state.error != null -> 0; state.heard == null -> 1; else -> 2 }
        AnimatedContent(stage, Modifier.weight(1f), transitionSpec = { (fadeIn(tween(260)) + scaleIn(tween(260), 0.95f)) togetherWith fadeOut(tween(140)) }, label = "étape") { st -> when (st) {
            0 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(20.dp)); Emblem(130.dp); Spacer(Modifier.height(22.dp))
                Text("Fais-moi entendre la personne", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center); Spacer(Modifier.height(8.dp))
                Muted("Choisis un son ou une vidéo où elle parle ou chante, avec 10 secondes de sa voix ou plus. S'il y a d'autres gens ou de la musique, ce n'est pas grave : tu montreras laquelle est la bonne.", align = TextAlign.Center)
                state?.error?.let { Spacer(Modifier.height(16.dp)); Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer) { Text(it, Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer) } }
                Spacer(Modifier.height(22.dp)); MainButton("Choisir un extrait", Icons.Rounded.AudioFile, Modifier.fillMaxWidth()) { pick() }
                Spacer(Modifier.height(10.dp)); Muted("Seules les 5 premières minutes sont écoutées.", align = TextAlign.Center); Spacer(Modifier.height(24.dp))
            }
            1 -> Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Scan(state?.part ?: 0f, Modifier.fillMaxWidth().height(120.dp)); Spacer(Modifier.height(24.dp))
                Text(if ((state?.part ?: 0f) < 0.9f) "La voix est séparée de la musique" else "Je compte les personnes", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Muted(state?.name.orEmpty(), Modifier.padding(top = 4.dp, bottom = 18.dp), TextAlign.Center); Meter(state?.part ?: 0f)
                TextButton({ close() }, Modifier.padding(top = 12.dp)) { Text("Annuler") }
            }
            else -> { val h = state?.heard ?: return@AnimatedContent; val raw = state.raw ?: return@AnimatedContent
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                    if (old == null) { OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Qui est-ce ?") }, placeholder = { Text("Prénom de la personne") }, shape = MaterialTheme.shapes.medium); Spacer(Modifier.height(16.dp)) }
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SegmentedButton(!manual, { manual = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Choisir sa voix") }
                        SegmentedButton(manual, { manual = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Montrer un passage") }
                    }
                    Spacer(Modifier.height(16.dp))
                    val shape = remember(h) { Sound.shape(h.volume, 160) }
                    val zones = if (manual) listOf(Zone(range.start, range.endInclusive, Level.YES)) else h.passages.filter { it.voice in picked }.map { Zone(it.start, it.end, Level.YES) }
                    Track(shape, state.seconds, zones, Modifier.fillMaxWidth().height(72.dp))
                    AnimatedContent(manual, transitionSpec = { fadeIn() togetherWith fadeOut() using SizeTransform(false) }, label = "mode") { m ->
                        if (m) Column {
                            RangeSlider(range, { range = it }, valueRange = 0f..maxOf(0.1f, state.seconds))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PlayButton(now?.id == "zone" && now?.playing == true) { if (now?.id == "zone") Player.stop() else Player.toggle("zone", raw, range.start, range.endInclusive) }
                                Spacer(Modifier.width(14.dp)); Column { Text("De ${clock(range.start)} à ${clock(range.endInclusive)}", style = MaterialTheme.typography.titleMedium); Muted("Un passage où on n'entend que cette personne, 5 secondes ou plus.") }
                            }
                        } else Column {
                            Spacer(Modifier.height(14.dp))
                            Muted(if (h.voices.size == 1) "Une seule voix entendue. Écoute-la pour vérifier." else "${h.voices.size} voix entendues. Écoute-les et coche la bonne. La même personne peut apparaître deux fois, par exemple quand elle parle et quand elle chante : coche les deux.")
                            Spacer(Modifier.height(10.dp))
                            for ((rank, v) in h.voices.indices.sortedByDescending { h.voices[it].seconds }.withIndex()) { val on = v in picked; val key = "voix$v"; val best = remember(h) { h.passages.filter { it.voice == v }.maxBy { minOf(8f, it.end - it.start) - it.shared * 4 } }
                                val back by animateColorAsState(if (on) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainer, label = "choix")
                                Panel(Modifier.padding(bottom = 10.dp), { picked = if (on) picked - v else picked + v }, back) { Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlayButton(now?.id == key && now?.playing == true) { Player.toggle(key, raw, best.start, best.end) }; Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) { Text("Voix ${'A' + rank % 26}", style = MaterialTheme.typography.titleMedium); Muted("${duration(h.voices[v].seconds)}, à partir de ${clock(h.passages.first { it.voice == v }.start)}") }
                                    Checkbox(on, { picked = if (it) picked + v else picked - v })
                                } }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    val missing = when { old == null && name.isBlank() -> "Écris le prénom de la personne"; !manual && picked.isEmpty() -> "Coche sa voix"; manual && range.endInclusive - range.start < 2 -> "Choisis au moins 2 secondes"; else -> null }
                    MainButton(if (old == null) "Suivre cette voix" else "Ajouter l'extrait", Icons.Rounded.Check, Modifier.fillMaxWidth(), missing == null && !busy) { save() }
                    AnimatedVisibility(missing != null) { Muted(missing.orEmpty(), Modifier.fillMaxWidth().padding(top = 8.dp), TextAlign.Center) }
                    TextButton({ close(); pick() }, Modifier.align(Alignment.CenterHorizontally)) { Text("Prendre un autre fichier") }; Spacer(Modifier.height(24.dp))
                } }
        } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TopAppBarBack(title: String, onBack: () -> Unit) = TopAppBar({ Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent))
