package com.discolow.conteur.ui

import android.app.ActivityManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.discolow.conteur.App
import com.discolow.conteur.ai.*

@Composable fun SettingsScreen(nav: Nav) {
    val c = LocalContext.current
    val set = App.settings
    val ram = remember { ActivityManager.MemoryInfo().also { c.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }.totalMem / 1e9 }
    val packs by Packs.version.collectAsState()
    val have = remember(packs) { Packs.model(c, set.model) != null }
    Scaffold(topBar = { Bar("Réglages", nav) }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            Section("Voix")
            val best = remember(packs) { Packs.ready(c, Packs.NATURAL) }; val light = remember(packs) { Packs.ready(c, Packs.VOICES) }
            Muted("Une seule des deux suffit. Chaque personnage garde une voix du même genre et du même âge si tu changes.", Modifier.padding(bottom = 10.dp))
            PackPanel(Packs.NATURAL, set.natural || !light) { set.natural = true }
            Spacer(Modifier.height(10.dp))
            PackPanel(Packs.VOICES, !set.natural || !best) { set.natural = false }
            if (light && !(best && set.natural)) Toggle("Voix soignées", "Plus naturelles, un peu plus longues à préparer. Allégées d'elles-mêmes si le téléphone ne suit pas.", set.fine) { set.fine = it }
            Toggle("Jouer les répliques", "Le ton suit le texte : « soupira Taylor », « cria-t-il », « à voix basse »… Bien plus marqué avec les voix naturelles.", set.act) { set.act = it }
            Section("IA locale")
            Muted("Un modèle d'IA qui tourne dans ton téléphone, sans internet. Il corrige les mots mal lus et cherche qui prononce chaque réplique. Un seul des deux suffit.", Modifier.padding(bottom = 10.dp))
            Toggle("Utiliser l'IA locale", "Pendant la lecture d'une vidéo ou d'un PDF, si un modèle est installé.", set.useAi) { set.useAi = it }
            Text("Lecture des pages", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleMedium)
            Chips(listOf(false to "PaddleOCR", true to "Tout par l'IA"), set.aiEyes) { set.aiEyes = it }
            Muted(if (!set.aiEyes) "Un lecteur de texte rapide lit les pages, puis l'IA relit le résultat." else if (!set.useAi || !have) "L'IA regardera elle-même les photos des pages. Il lui faut un modèle installé et l'IA activée : d'ici là, c'est PaddleOCR qui lit."
                else "L'IA regarde elle-même les photos des pages, bande par bande. Mieux près de la reliure, mais bien plus long. PaddleOCR garde la mise en page et l'empêche d'inventer.", Modifier.padding(bottom = 10.dp))
            if (ram < 5) Text("Ce téléphone a peu de mémoire : l'IA risque de ne pas démarrer. L'appli marche quand même sans elle.", Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            for (m in Packs.MODELS) { Spacer(Modifier.height(10.dp)); PackPanel(m, set.model == m.id) { set.model = m.id } }
            Section("Vie privée")
            Muted("Les vidéos, les PDF, les photos des pages et les textes restent dans ton téléphone. Internet ne sert qu'à télécharger les voix et l'IA.")
            Muted("Voix naturelles : ZONOS3-Mini et ZAC-1 (Zyphra, Apache 2.0), timbres tirés de CML-TTS (CC BY 4.0) et mélangés : ce ne sont les voix de personne. Tons tirés de CREMA-D (ODbL). Voix légères : Supertonic 3 (Supertone). Lecture : PP-OCRv5 (PaddleOCR, Apache 2.0) et ML Kit. IA : Gemma 4 (Google). Dictionnaire : Grammalecte (MPL 2.0), listes de mots libres et FrequencyWords (CC BY-SA 4.0).", Modifier.padding(top = 16.dp))
        }
    }
}

@Composable private fun Toggle(title: String, sub: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f).padding(end = 12.dp)) { Text(title, style = MaterialTheme.typography.titleMedium); Muted(sub) }
    Switch(on, set)
}

@Composable private fun PackPanel(p: Pack, chosen: Boolean? = null, onChoose: () -> Unit = {}) {
    val c = LocalContext.current
    val v by Packs.version.collectAsState()
    val run by Packs.progress.collectAsState()
    val err by Packs.error.collectAsState()
    val ready = remember(v, run) { Packs.ready(c, p) }
    val done = remember(v, run) { Packs.done(c, p) }
    val notif = rememberNotificationAsk()
    var del by remember { mutableStateOf(false) }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Muted(if (ready) "Installé" else DownloadService.mo(p.size))
        }
        Muted(p.about, Modifier.padding(top = 4.dp, bottom = 8.dp))
        val now = run?.takeIf { it.pack == p.id }
        when {
            now != null -> {
                Progress({ now.done / now.total.toFloat() }, Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) { Muted(now.note ?: "${DownloadService.mo(now.done)} sur ${DownloadService.mo(now.total)}", Modifier.weight(1f)); TextButton({ Packs.pause(c) }) { Text("Pause") } }
            }
            ready -> Row {
                if (chosen != null) FilterChip(chosen, onChoose, { Text(if (chosen) "Utilisé" else "Utiliser celui-ci") })
                Spacer(Modifier.weight(1f)); TextButton({ del = true }) { Text("Supprimer") }
            }
            else -> {
                err?.takeIf { it.first == p.id }?.let { Text("Échec : ${it.second}.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                FilledTonalButton({ notif(); onChoose(); Packs.download(c, p) }) { Text(if (done > 0) "Reprendre le téléchargement" else "Télécharger") }
            }
        }
    }
    if (del) Confirm("Supprimer « ${p.name} » ?", "Tu libères ${DownloadService.mo(p.size)}. Il faudra le télécharger de nouveau pour s'en resservir.", "Supprimer", { del = false }) { Packs.delete(c, p) }
}
