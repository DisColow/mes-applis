package com.discolow.echo.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.discolow.echo.App
import com.discolow.echo.audio.Player
import com.discolow.echo.data.*
import com.discolow.echo.voice.Prints
import com.discolow.echo.work.Pack
import com.discolow.echo.work.Studio

/** Le téléchargement du moteur : proposé partout où il manque. */
@Composable fun EngineCard(modifier: Modifier = Modifier) {
    val c = LocalContext.current
    val ready by Pack.ready.collectAsState(); val progress by Pack.progress.collectAsState(); val error by Pack.error.collectAsState()
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { Pack.download(c) }
    AnimatedVisibility(!ready, modifier, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Panel(color = MaterialTheme.colorScheme.primaryContainer) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.CloudDownload, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp)); Text("Moteur de voix à télécharger", style = MaterialTheme.typography.titleMedium) }
            Spacer(Modifier.height(6.dp))
            val p = progress
            if (p == null) {
                Muted("${Pack.size(Pack.SIZE)}, une seule fois, de préférence en Wi-Fi. Ensuite, le clonage marche hors ligne et ta voix ne quitte pas le téléphone.")
                error?.let { Spacer(Modifier.height(6.dp)); Text("Échec : $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                Spacer(Modifier.height(12.dp))
                val started = remember(error) { Pack.done(c) > 0 }
                GlowButton(if (started) "Reprendre" else "Télécharger", Icons.Rounded.Download, Modifier.fillMaxWidth()) { if (Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else Pack.download(c) }
            } else {
                Muted(p.note ?: "${Pack.size(p.done)} sur ${Pack.size(Pack.SIZE)}. Tu peux quitter l'appli, ça continue.")
                Spacer(Modifier.height(12.dp)); Meter(p.done / Pack.SIZE.toFloat())
                TextButton({ Pack.pause(c) }, Modifier.align(Alignment.End)) { Text("Mettre en pause") }
            }
        }
    }
}

@Composable fun VoicesScreen(nav: Nav) {
    val voices by Store.voices.collectAsState(); val now by Player.now.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Bar("Écho", nav) { IconButton({ nav.open("reglages") }) { Icon(Icons.Rounded.Settings, "Réglages") } }
        if (voices.isEmpty()) Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 12.dp).size(250.dp), Alignment.Center) { Ripples(250.dp, MaterialTheme.colorScheme.primary); Orb(emptyList(), 170.dp, alive = true, energy = 0.25f) }
            Text("Ta voix, dans 43 langues", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Muted("Lis un texte à voix haute, 20 secondes ou plus, ou choisis des fichiers où tu parles. Écho en tire une voix qui te ressemble.", align = TextAlign.Center)
            Spacer(Modifier.height(20.dp)); GlowButton("Cloner ma voix", Icons.Rounded.Mic, Modifier.fillMaxWidth()) { nav.open("cloner") }
            Spacer(Modifier.height(16.dp)); EngineCard(); Spacer(Modifier.height(24.dp))
        } else Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item("moteur") { EngineCard() }
                items(voices, { it.id }) { v ->
                    val on = now?.id == "original:${v.id}" && now?.playing == true
                    Panel(Modifier.animateItem(), { nav.open("fiche:${v.id}") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Orb(v.print, 68.dp, alive = on, energy = if (on) 0.7f else 0f); Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(v.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Muted("${duration(v.sources.sumOf { it.seconds.toDouble() }.toFloat())} de voix, ${v.sources.size} source${if (v.sources.size > 1) "s" else ""}")
                            }
                            IconButton({ nav.open("cloner:${v.id}") }, Modifier.size(48.dp)) { Icon(Icons.Rounded.AddCircleOutline, "Compléter ${v.name}") }
                            FilledTonalIconButton({ App.settings.voice = v.id; nav.tab("parler") }, Modifier.size(48.dp)) { Icon(Icons.Rounded.RecordVoiceOver, "Faire parler ${v.name}") }
                        }
                    }
                }
            }
            GlowButton("Nouvelle voix", Icons.Rounded.Add, Modifier.align(Alignment.BottomCenter).padding(20.dp)) { nav.open("cloner") }
        }
    }
}

@Composable fun VoiceScreen(nav: Nav, id: String) {
    val voices by Store.voices.collectAsState()
    // La fiche reste dessinée pendant qu'elle se ferme, même si la voix vient d'être supprimée.
    var kept by remember { mutableStateOf(Store.voice(id)) }
    voices.firstOrNull { it.id == id }?.let { kept = it }
    val v = kept ?: return
    val now by Player.now.collectAsState(); val key = "original:$id"; val on = now?.id == key && now?.playing == true
    var rename by remember { mutableStateOf(false) }; var delete by remember { mutableStateOf(false) }; var drop by remember { mutableStateOf<Source?>(null) }
    // Un passage joué ou chanté s'éloigne de la voix ordinaire sans venir de quelqu'un d'autre : seuls les autres sont jugés.
    val shares = remember(v.sources) { val plain = v.sources.filter { it.tone == null }; val s = if (plain.isEmpty()) emptyList() else Prints.blend(plain).shares; v.sources.map { x -> val i = plain.indexOfFirst { it === x }; if (i < 0) 1f else s[i] } }
    Column(Modifier.fillMaxSize()) {
        Bar("", nav) { IconButton({ rename = true }) { Icon(Icons.Rounded.Edit, "Renommer") }; IconButton({ delete = true }) { Icon(Icons.Rounded.Delete, "Supprimer") } }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(220.dp), Alignment.Center) { if (on) Ripples(220.dp, orbColors(v.print).first); Orb(v.print, 160.dp, alive = true, energy = if (on) 0.8f else 0.1f) }
            Text(v.name, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Muted("Cette forme est dessinée à partir de l'empreinte de la voix", align = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            GlowButton("La faire parler", Icons.Rounded.RecordVoiceOver, Modifier.fillMaxWidth()) { App.settings.voice = id; nav.tab("parler") }
            Spacer(Modifier.height(10.dp)); SoftButton("Ajouter des enregistrements ou des fichiers", Icons.Rounded.Add, Modifier.fillMaxWidth()) { nav.open("cloner:$id") }
            if (remember(id) { Store.original(id).exists() }) { Spacer(Modifier.height(10.dp)); SoftButton(if (on) "Pause" else "Écouter l'original", if (on) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, Modifier.fillMaxWidth()) { Player.toggle(key, Store.original(id)) } }
            Column(Modifier.fillMaxWidth()) {
                val known = v.sources.map { it.tone }.toSet()
                Section("Ses tons, d'après toi")
                Panel { Muted(if (READING.all { it.tone in known }) "Tout est enregistré. Tu peux toujours en refaire un." else "Elle sait déjà tous les prendre. Ceux que tu enregistres toi-même te ressemblent plus."); Spacer(Modifier.height(12.dp))
                    READING.chunked(4).forEachIndexed { row, four -> if (row > 0) Spacer(Modifier.height(12.dp))
                        Row { for (p in four) { val done = p.tone in known
                            Column(Modifier.weight(1f).clip(MaterialTheme.shapes.medium).clickable { nav.open("cloner:$id/${p.tone ?: "neutre"}") }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box { ToneBadge(p.tone, 48.dp, done); Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircle, if (done) "Enregistré" else "À enregistrer", Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(20.dp).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.surfaceContainer), tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                                Spacer(Modifier.height(6.dp)); Text(look(p.tone).label, style = MaterialTheme.typography.labelMedium, maxLines = 1) } } }
                    } }
                Section("Sources")
                Panel(Modifier.animateContentSize()) {
                    v.sources.forEachIndexed { i, s ->
                        if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ToneBadge(s.tone, 32.dp); Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Muted(duration(s.seconds) + " de voix" + if (shares.getOrElse(i) { 1f } == 0f) ", ignorée : c'est une autre voix" else if (shares.getOrElse(i) { 1f } < 1f) ", dont une partie d'une autre voix, ignorée" else "")
                            }
                            if (v.sources.size > 1) IconButton({ drop = s }) { Icon(Icons.Rounded.Close, "Retirer ${s.name}") }
                        }
                    }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
    if (rename) { var n by remember { mutableStateOf(v.name) }
        Popup(Icons.Rounded.Edit, "Renommer la voix", "Renommer", { rename = false }, { Store.save(v.copy(name = n.trim())) }, enabled = n.isNotBlank()) { OutlinedTextField(n, { n = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.medium) } }
    if (delete) Popup(Icons.Rounded.Delete, "Supprimer « ${v.name} » ?", "Supprimer", { delete = false }, { Player.stop(); Store.delete(v); nav.back() }, danger = true) { Muted("Son empreinte et l'extrait de l'original seront effacés. Tes créations restent.", align = TextAlign.Center) }
    drop?.let { s -> Popup(Icons.Rounded.Close, "Retirer cette source ?", "Retirer", { drop = null }, { Studio.without(v, s) }, danger = true) { Muted("La voix sera recalculée sans « ${s.name} ».", align = TextAlign.Center) } }
}
