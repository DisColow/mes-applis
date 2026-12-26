package com.discolow.traquevoix.ui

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

/** La piste d'un fichier : tous les passages où l'on parle ou chante, et ceux qu'on garde. */
@Composable fun TrackScreen(nav: Nav, hunt: String, media: String) {
    val hunts by Store.hunts.collectAsState(); val people by Store.people.collectAsState(); val now by Player.now.collectAsState(); val say = LocalSay.current
    val h = hunts.firstOrNull { it.id == hunt } ?: return; val m = h.medias.firstOrNull { it.id == media } ?: return; val p = people.firstOrNull { it.id == h.person }; val name = p?.name ?: "cette personne"
    val list = remember(h, p) { Judge.judge(h, m, p) }; val raw = remember { Store.vocals(hunt, media) }; var only by remember { mutableStateOf<Level?>(null) }
    val doubts = list.filter { it.level == Level.MAYBE }.groupBy { it.turn.voice }.toList().sortedByDescending { (_, l) -> l.sumOf { it.turn.seconds.toDouble() } }
    val next = h.medias.firstOrNull { x -> x.id != media && Judge.judge(h, x, p).any { it.level == Level.MAYBE } }
    fun set(of: List<Int>, keep: Boolean) = Store.edit(hunt, media) { it.copy(choices = it.choices + of.associateWith { keep }) }
    fun learn(v: Int) {
        val g = m.voices.getOrNull(v) ?: return; val who = Store.person(h.person) ?: return; val best = list.filter { it.turn.voice == v }.maxBy { minOf(8f, it.turn.seconds) - it.turn.shared * 4 }.turn
        if (g.seconds < 2 || who.samples.any { Models.likeness(it.print, g.print) > 0.9f }) return
        val x = Sample(Store.newId(), m.name, g.seconds, g.print, true); App.scope.launch(Dispatchers.IO) { runCatching { Engine.clip(raw, best.start, best.end, x); Store.save(who.copy(samples = who.samples + x)) } }
    }
    val playing = now?.id?.removePrefix("$media:")?.toIntOrNull()?.let { i -> m.turns.getOrNull(i) }

    Column(Modifier.fillMaxSize()) {
        Bar(m.name, nav)
        Track(m.shape, m.seconds, list.map { Zone(it.turn.start, it.turn.end, it.level) }, Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(76.dp), playing?.let { it.start + (now?.at ?: 0f) * it.seconds } ?: -1f)
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), Arrangement.SpaceBetween) { Muted("0:00"); Muted(clock(m.seconds)) }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((l, t) in listOf(null to "Tout", Level.YES to "Retenus", Level.MAYBE to "À vérifier", Level.NO to "Écartés")) FilterChip(only == l, { only = l }, { Text("$t ${if (l == null) list.size else list.count { it.level == l }}") })
        }
        val shown = list.filter { only == null || it.level == only }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 10.dp, 20.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Une seule question par voix : la réponse vaut pour tous ses passages douteux.
            if (only == null || only == Level.MAYBE) items(doubts, { "doute${it.first}" }) { (v, l) -> val best = l.maxBy { minOf(8f, it.turn.seconds) - it.turn.shared * 4 }; val k = "$media:${best.index}"
                Panel(Modifier.animateItem(), color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) { PlayButton(now?.id == k && now?.playing == true) { Player.toggle(k, raw, best.turn.start, best.turn.end) }; Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text("Est-ce $name ?", style = MaterialTheme.typography.titleLarge); Muted("${l.size} passage${s(l.size)} avec cette voix, ${duration(l.sumOf { it.turn.seconds.toDouble() }.toFloat())}") } }
                    Spacer(Modifier.height(12.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton({ set(l.map { it.index }, false) }, Modifier.weight(1f).heightIn(min = 48.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.5f)), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onTertiaryContainer)) { Text("Non") }
                        Button({ learn(v); set(l.map { it.index }, true); say("Noté, je reconnaîtrai mieux $name") }, Modifier.weight(1f).heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = Signal, contentColor = OnSignal)) { Text("Oui, c'est sa voix") }
                    }
                } }
            if (doubts.isEmpty() && next != null) item("suite") { SoftButton("Fichier suivant à vérifier", Icons.AutoMirrored.Rounded.ArrowForward, Modifier.fillMaxWidth().animateItem()) { Player.stop(); nav.swap("piste:$hunt/${next.id}") } }
            if (shown.isEmpty()) item("vide") { Muted("Aucun passage ici.", Modifier.fillMaxWidth().padding(24.dp), TextAlign.Center) }
            items(shown, { it.index }) { j -> val k = "$media:${j.index}"; val on = now?.id == k; val yes = j.level == Level.YES
                val edge by animateColorAsState(when (j.level) { Level.YES -> Signal; Level.MAYBE -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f); else -> Color.Transparent }, label = "niveau")
                Surface(Modifier.fillMaxWidth().animateItem(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainer) { Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(6.dp).fillMaxHeight().background(edge))
                    IconButton({ Player.toggle(k, raw, j.turn.start, j.turn.end) }, Modifier.padding(4.dp)) { AnimatedContent(on && now?.playing == true, transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "lecture") { Icon(if (it) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (it) "Pause" else "Écouter ${clock(j.turn.start)}") } }
                    Column(Modifier.weight(1f).padding(vertical = 10.dp)) { Text("${clock(j.turn.start)}, ${if (j.turn.seconds < 10) "%.1f s".format(j.turn.seconds) else duration(j.turn.seconds)}", style = MaterialTheme.typography.titleMedium)
                        Muted((if (j.chosen) (if (yes) "Gardé par toi" else "Écarté par toi") else if (j.level == Level.NO) "Une autre voix" else if (j.level == Level.MAYBE) "Peut-être $name" else if (j.score > h.strict + 0.15f) "$name" else "$name, probablement") + if (j.turn.shared > 0.4f) ", avec une autre voix" else "") }
                    Switch(yes, { set(listOf(j.index), it) }, Modifier.padding(horizontal = 12.dp))
                } } }
        }
    }
}
