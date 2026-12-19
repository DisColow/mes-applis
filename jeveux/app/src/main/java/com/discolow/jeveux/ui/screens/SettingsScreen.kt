package com.discolow.jeveux.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.domain.Program
import com.discolow.jeveux.notif.Notifs
import com.discolow.jeveux.notif.postEvening
import com.discolow.jeveux.notif.postMorning
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.repo
import com.discolow.jeveux.security.Biometric
import com.discolow.jeveux.ui.LockState
import com.discolow.jeveux.ui.components.Banner
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.LockSetting
import com.discolow.jeveux.ui.components.ModeChooser
import com.discolow.jeveux.ui.components.NotificationTimes
import com.discolow.jeveux.ui.components.SectionTitle
import com.discolow.jeveux.ui.components.SoftButton
import com.discolow.jeveux.ui.components.SwitchRow
import com.discolow.jeveux.ui.components.ToneChooser
import com.discolow.jeveux.ui.theme.Jv
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(s: Settings) {
    val context = LocalContext.current
    val repo = context.repo
    val scope = rememberCoroutineScope()
    val bioOk = remember { Biometric.state(context) == Biometric.State.OK }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var confirmRestart by remember { mutableStateOf(false) }

    fun update(f: (Settings) -> Settings) {
        scope.launch { repo.updateSettings(f) }
        val n = f(s)
        if (Build.VERSION.SDK_INT >= 33 && (n.morningOn || n.eveningOn || n.nudgeOn) && !Notifs.canNotify(context)) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    JvScaffold("Réglages", fab = false) {
        ToneChooser(s.tone) { t -> update { it.copy(tone = t) } }
        ModeChooser(s.mode) { m -> update { it.copy(mode = m) } }
        JvCard {
            SwitchRow(
                "Journal de peur", "Avant un défi : la peur prévue. Après : la peur réelle. Facultatif.",
                s.journalOn, Icons.Rounded.Book, Jv.Turquoise,
            ) { v -> update { it.copy(journalOn = v) } }
        }
        NotificationTimes(s) { f -> update(f) }
        if ((s.morningOn || s.eveningOn || s.nudgeOn) && !Notifs.canNotify(context)) {
            Banner("Les notifications sont coupées pour l'appli dans les réglages d'Android : les rappels ne s'afficheront pas.", Jv.SunLight)
        } else {
            androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                SoftButton("Essayer le matin", androidx.compose.ui.Modifier.weight(1f)) { scope.launch { postMorning(context) } }
                SoftButton("Essayer le soir", androidx.compose.ui.Modifier.weight(1f)) { postEvening(context, s) }
            }
        }
        LockSetting(
            s.lockOn, bioOk,
            onEnable = { h -> scope.launch { repo.prefs.setPinHash(h); LockState.unlocked = true; repo.updateSettings { it.copy(lockOn = true) } } },
            onDisable = { scope.launch { repo.updateSettings { it.copy(lockOn = false) }; repo.prefs.setPinHash(null) } },
        )

        SectionTitle("Programme")
        JvCard {
            val week = Program.week(s.programStart, Days.today())
            Text(
                when {
                    week == 0 -> "Le programme est en pause : défis en mode libre."
                    week > Program.WEEKS -> "Programme terminé : tu es en mode libre."
                    else -> "Semaine $week sur ${Program.WEEKS}, commencé le ${Days.label(s.programStart)}."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            SoftButton("Recommencer le programme aujourd'hui") { confirmRestart = true }
            if (week in 1..Program.WEEKS) SoftButton("Passer en mode libre") { update { it.copy(programStart = 0) } }
        }

        com.discolow.jeveux.ui.components.BackupSection()

        SectionTitle("Confidentialité")
        Hint(
            "Tes données sont dans une base chiffrée (SQLCipher) dont la clé est protégée par le téléphone. " +
                "L'appli n'a pas accès à internet : rien ne sort, sauf si tu exportes toi-même une sauvegarde."
        )
    }

    if (confirmRestart) AlertDialog(
        onDismissRequest = { confirmRestart = false },
        title = { Text("Recommencer ?") },
        text = { Text("La semaine 1 repart d'aujourd'hui. Tes « il faut », défis et premières fois restent là.") },
        confirmButton = { TextButton(onClick = { confirmRestart = false; update { it.copy(programStart = Days.today(), lastSheetWeek = 0) } }) { Text("Recommencer") } },
        dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text("Annuler") } },
    )
}
