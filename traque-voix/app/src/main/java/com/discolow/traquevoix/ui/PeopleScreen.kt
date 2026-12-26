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

@Composable fun PeopleScreen(nav: Nav) {
    val people by Store.people.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Bar("Voix", nav)
        if (people.isEmpty()) Welcome(nav) else Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(people, { it.id }) { p -> Panel(Modifier.animateItem(), { nav.open("personne:${p.id}") }) { Row(verticalAlignment = Alignment.CenterVertically) {
                    Face(p.name, 52.dp); Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) { Text(p.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis); Muted("${p.samples.size} extrait${s(p.samples.size)}, ${duration(p.samples.sumOf { it.seconds.toDouble() }.toFloat())} de voix") }
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                } } }
            }
            MainButton("Nouvelle voix", Icons.Rounded.Add, Modifier.align(Alignment.BottomCenter).padding(20.dp)) { nav.open("extrait") }
        }
    }
}

/** Au premier lancement. */
@Composable fun Welcome(nav: Nav) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Spacer(Modifier.height(20.dp)); Emblem(140.dp); Spacer(Modifier.height(26.dp))
    Text("Une voix, dans tous tes fichiers", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center); Spacer(Modifier.height(8.dp))
    Muted("Traque-voix retrouve chaque moment où une personne parle ou chante, retire la musique, et met tout bout à bout dans un seul fichier audio.", align = TextAlign.Center)
    Spacer(Modifier.height(22.dp))
    Panel {
        for ((i, t) in listOf("Un extrait" to "Tu montres sa voix dans un son ou une vidéo.", "Tes fichiers" to "Tu donnes les vidéos et les sons où la chercher.", "Le résultat" to "Tu vérifies les passages douteux, puis tu récupères l'audio.").withIndex()) Row(Modifier.padding(vertical = 7.dp)) {
            Box(Modifier.size(28.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Signal), Alignment.Center) { Text("${i + 1}", color = OnSignal, style = MaterialTheme.typography.labelLarge) }
            Spacer(Modifier.width(14.dp)); Column { Text(t.first, style = MaterialTheme.typography.titleMedium); Muted(t.second) }
        }
    }
    Spacer(Modifier.height(22.dp)); MainButton("Commencer par un extrait", Icons.Rounded.RecordVoiceOver, Modifier.fillMaxWidth()) { nav.open("extrait") }; Spacer(Modifier.height(24.dp))
}

@Composable fun PersonScreen(nav: Nav, id: String) {
    val people by Store.people.collectAsState(); val now by Player.now.collectAsState()
    // La fiche reste dessinée pendant qu'elle se ferme, même si la voix vient d'être supprimée.
    var kept by remember { mutableStateOf(Store.person(id)) }; people.firstOrNull { it.id == id }?.let { kept = it }; val p = kept ?: return
    var rename by remember { mutableStateOf(false) }; var delete by remember { mutableStateOf(false) }; var drop by remember { mutableStateOf<Sample?>(null) }
    Column(Modifier.fillMaxSize()) {
        Bar("", nav) { IconButton({ rename = true }) { Icon(Icons.Rounded.Edit, "Renommer") }; IconButton({ delete = true }) { Icon(Icons.Rounded.Delete, "Supprimer") } }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Face(p.name, 92.dp); Spacer(Modifier.height(12.dp)); Text(p.name, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp)); MainButton("Chercher sa voix dans des fichiers", Icons.Rounded.TravelExplore, Modifier.fillMaxWidth()) { nav.open("nouvelle:$id") }
            Column(Modifier.fillMaxWidth()) {
                Section("Extraits")
                Panel(Modifier.animateContentSize()) {
                    for (x in p.samples) key(x.id) { val k = "extrait:${x.id}"
                        Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            PlayButton(now?.id == k && now?.playing == true, Modifier.size(44.dp)) { Player.toggle(k, Store.clip(x)) }; Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) { Text(x.name, maxLines = 1, overflow = TextOverflow.Ellipsis); Muted(duration(x.seconds) + if (x.learned) ", confirmé pendant une traque" else "") }
                            if (p.samples.size > 1) IconButton({ drop = x }) { Icon(Icons.Rounded.Close, "Retirer ${x.name}") }
                        }
                    }
                    SoftButton("Ajouter un extrait", Icons.Rounded.Add, Modifier.fillMaxWidth()) { nav.open("extrait:$id") }
                }
                Spacer(Modifier.height(12.dp))
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) { Row(Modifier.padding(16.dp)) {
                    Icon(Icons.Rounded.MusicNote, null); Spacer(Modifier.width(12.dp)); Text("Pour retrouver aussi ses chansons, ajoute un extrait où ${p.name} chante. Une voix chantée ressemble peu à la même voix parlée.", style = MaterialTheme.typography.bodyMedium)
                } }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
    if (rename) { var n by remember { mutableStateOf(p.name) }
        Popup(Icons.Rounded.Edit, "Renommer", "Renommer", { rename = false }, { Store.save(p.copy(name = n.trim())) }, enabled = n.isNotBlank()) { OutlinedTextField(n, { n = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.medium) } }
    if (delete) Popup(Icons.Rounded.Delete, "Supprimer « ${p.name} » ?", "Supprimer", { delete = false }, { Player.stop(); Store.delete(p); nav.back() }, danger = true) { Muted("Ses extraits seront effacés, et ses traques ne pourront plus reconnaître sa voix.", align = TextAlign.Center) }
    drop?.let { x -> Popup(Icons.Rounded.Close, "Retirer cet extrait ?", "Retirer", { drop = null }, { Player.stop(); Store.save(p.copy(samples = p.samples.filter { it.id != x.id })); Store.clip(x).delete() }, danger = true) { Muted("La voix sera reconnue sans « ${x.name} ».", align = TextAlign.Center) } }
}

@Composable private fun Info(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, text: String) = Row(Modifier.padding(vertical = 8.dp)) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(14.dp)); Column { Text(title, style = MaterialTheme.typography.titleMedium); Muted(text) } }

@Composable fun InfoScreen(nav: Nav) { val c = LocalContext.current
    Column(Modifier.fillMaxSize()) { Bar("À propos", nav)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Section("Bon à savoir")
            Panel {
                Info(Icons.Rounded.Lock, "Tout reste dans le téléphone", "L'appli n'a même pas accès à internet. Tes fichiers d'origine ne sont jamais modifiés.")
                Info(Icons.Rounded.MusicNote, "Parler et chanter", "Donne un extrait de chaque : la reconnaissance du chant est bien plus sûre avec un extrait chanté.")
                Info(Icons.Rounded.HelpOutline, "Passages à vérifier", "Quand l'appli hésite, elle demande. Chaque « oui » lui apprend une nouvelle façon de parler de la personne.")
                Info(Icons.Rounded.Groups, "Voix superposées", "La musique est retirée, mais si deux personnes parlent en même temps, on entend les deux.")
                Info(Icons.Rounded.VerifiedUser, "Avec respect", "Demande son accord à la personne avant de partager un montage de sa voix.")
            }
            Section("Modèles")
            Panel { Text("Traque-voix ${remember { runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull().orEmpty() }}", style = MaterialTheme.typography.titleMedium)
                Muted("Séparation de la voix : UVR MDX-Net, d'Anjok07 et aufr33 (Ultimate Vocal Remover, MIT). Qui parle : pyannote segmentation 3.0, d'Hervé Bredin / CNRS (MIT). Empreinte de voix : WeSpeaker ResNet34-LM (CC BY 4.0). Moteur : ONNX Runtime (MIT).") }
            Spacer(Modifier.height(32.dp))
        } } }
