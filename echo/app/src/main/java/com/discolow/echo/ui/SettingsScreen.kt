package com.discolow.echo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.discolow.echo.work.Pack
import com.discolow.echo.work.Studio

@Composable private fun Info(icon: ImageVector, title: String, text: String) = Row(Modifier.padding(vertical = 8.dp)) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(14.dp)); Column { Text(title, style = MaterialTheme.typography.titleMedium); Muted(text) } }

@Composable fun SettingsScreen(nav: Nav) {
    val c = LocalContext.current; val ready by Pack.ready.collectAsState(); val job by Studio.job.collectAsState(); var delete by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Bar("Réglages", nav)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Section("Moteur de voix")
            EngineCard()
            if (ready) Panel { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text("Installé"); Muted("${Pack.size(Pack.SIZE)} sur le téléphone") }; TextButton({ delete = true }, enabled = job == null) { Text("Supprimer") } } }
            Section("Bon à savoir")
            Panel {
                Info(Icons.Rounded.Lock, "Ta voix reste ici", "Enregistrements, fichiers et créations ne quittent pas le téléphone, sauf si tu les partages. Internet ne sert qu'à télécharger le moteur et les langues.")
                Info(Icons.Rounded.Translate, "Traduction", "Environ 30 Mo par langue, au premier usage, puis hors ligne. Elle est faite par ML Kit, de Google, qui reçoit des statistiques d'utilisation, sans tes textes. Relis-la quand c'est important.")
                Info(Icons.Rounded.VerifiedUser, "Avec accord", "Ne clone que ta voix, ou celle de quelqu'un qui est d'accord, et dis à ceux qui écoutent que c'est une voix de synthèse.")
            }
            Section("À propos")
            Panel { Text("Écho ${remember { runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull().orEmpty() }}", style = MaterialTheme.typography.titleMedium); Muted("Voix : ZONOS3-Mini et ZAC-1, de Zyphra (licence Apache 2.0), avec ses réglages de ton, exécutés par ONNX Runtime (MIT). Nombres : ICU (licence Unicode).") }
            Spacer(Modifier.height(32.dp))
        }
    }
    if (delete) Popup(Icons.Rounded.Delete, "Supprimer le moteur ?", "Supprimer", { delete = false }, { Pack.delete(c) }, danger = true) { Muted("Tes voix et créations restent, mais il faudra le télécharger de nouveau pour les faire parler.", align = TextAlign.Center) }
}
