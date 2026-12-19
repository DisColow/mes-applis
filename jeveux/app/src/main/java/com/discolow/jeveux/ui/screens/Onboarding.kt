package com.discolow.jeveux.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.repo
import com.discolow.jeveux.security.Biometric
import com.discolow.jeveux.ui.LockState
import com.discolow.jeveux.ui.components.Banner
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.LockSetting
import com.discolow.jeveux.ui.components.Logo
import com.discolow.jeveux.ui.components.ModeChooser
import com.discolow.jeveux.ui.components.NotificationTimes
import com.discolow.jeveux.ui.components.ToneChooser
import com.discolow.jeveux.ui.theme.Jv
import kotlinx.coroutines.launch

/** Premier lancement : ce que fait l'appli, puis les 4 réglages. Tout reste modifiable ensuite. */
@Composable
fun OnboardingScreen() {
    val context = LocalContext.current
    val repo = context.repo
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(Settings()) }
    var pinHash by remember { mutableStateOf<String?>(null) }
    val bioOk = remember { Biometric.state(context) == Biometric.State.OK }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var talk by remember { mutableStateOf(false) }
    if (talk) { TalkOverlay { talk = false }; return }

    fun finish() {
        scope.launch {
            pinHash?.let { repo.prefs.setPinHash(it) }
            LockState.unlocked = true
            repo.updateSettings {
                draft.copy(onboarded = true, programStart = Days.today(), lastOpenDay = Days.today(), lockOn = pinHash != null)
            }
        }
        if (Build.VERSION.SDK_INT >= 33 && (draft.morningOn || draft.eveningOn || draft.nudgeOn)) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Logo(Modifier.size(72.dp))
        Text("Moins de « il faut ».\nPlus de « je veux ».", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Chaque jour, un petit acte concret pour sortir des règles qu'on s'impose. " +
                "Pas de théorie à rallonge, pas de série à tenir, pas de note. Tu fais, tu constates.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Banner(
            "Tout reste sur ce téléphone, dans une base chiffrée. Pas de compte, pas d'internet, pas de pistage.",
            Jv.TurquoiseLight,
        )
        Spacer(Modifier.height(4.dp))
        Text("Règle ça comme tu veux", style = MaterialTheme.typography.titleLarge)
        Hint("Tout se change plus tard dans les réglages.")
        ToneChooser(draft.tone) { draft = draft.copy(tone = it) }
        ModeChooser(draft.mode) { draft = draft.copy(mode = it, journalOn = it == com.discolow.jeveux.data.Mode.APPROFONDI) }
        NotificationTimes(draft) { f -> draft = f(draft) }
        LockSetting(pinHash != null, bioOk, onEnable = { pinHash = it }, onDisable = { pinHash = null })
        Spacer(Modifier.height(4.dp))
        BigButton("C'est parti", onClick = ::finish)
        Hint("Le programme de 8 semaines démarre aujourd'hui. Tu peux le mettre en pause ou passer en mode libre quand tu veux.")
        androidx.compose.material3.TextButton(onClick = { talk = true }) { Text("Besoin d'en parler ? Cette appli n'est pas un soin.", color = Jv.Violet) }
        Spacer(Modifier.height(20.dp))
    }
}
