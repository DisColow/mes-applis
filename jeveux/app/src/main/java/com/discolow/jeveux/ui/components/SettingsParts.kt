package com.discolow.jeveux.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.data.Mode
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.Tone
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.security.Pin
import com.discolow.jeveux.ui.theme.Jv

@Composable
fun ToneChooser(tone: Tone, onChange: (Tone) -> Unit) {
    JvCard {
        Text("Le ton", style = MaterialTheme.typography.titleMedium)
        Segmented(Tone.entries, tone, { it.label }, onChange, color = Jv.Coral)
        Hint(tone.pitch)
    }
}

@Composable
fun ModeChooser(mode: Mode, onChange: (Mode) -> Unit) {
    JvCard {
        Text("Le temps par jour", style = MaterialTheme.typography.titleMedium)
        Segmented(Mode.entries, mode, { it.label }, onChange, color = Jv.Turquoise)
        Hint(mode.pitch)
    }
}

@Composable
fun SwitchRow(title: String, subtitle: String?, checked: Boolean, icon: ImageVector? = null, color: Color = Jv.Coral, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, tint = color); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = color))
    }
}

/** Heures des notifications : matin et soir, chacune désactivable, plus la relance douce. */
@Composable
fun NotificationTimes(s: Settings, onChange: ((Settings) -> Settings) -> Unit) {
    var editing by remember { mutableStateOf<String?>(null) }
    JvCard {
        Text("Les rappels", style = MaterialTheme.typography.titleMedium)
        SwitchRow("Le matin : le défi du jour", "à ${Days.hhmm(s.morningMinutes)}", s.morningOn, Icons.Rounded.WbSunny, Jv.Sun) { v -> onChange { it.copy(morningOn = v) } }
        if (s.morningOn) TextButton(onClick = { editing = "matin" }) { Text("Changer l'heure du matin (${Days.hhmm(s.morningMinutes)})") }
        SwitchRow("Le soir : « Qu'as-tu osé aujourd'hui ? »", "à ${Days.hhmm(s.eveningMinutes)}", s.eveningOn, Icons.Rounded.NightsStay, Jv.Violet) { v -> onChange { it.copy(eveningOn = v) } }
        if (s.eveningOn) TextButton(onClick = { editing = "soir" }) { Text("Changer l'heure du soir (${Days.hhmm(s.eveningMinutes)})") }
        SwitchRow("Relance douce", "Un seul petit mot après 3 jours sans ouvrir l'appli.", s.nudgeOn, color = Jv.Turquoise) { v -> onChange { it.copy(nudgeOn = v) } }
    }
    when (editing) {
        "matin" -> TimeDialog(s.morningMinutes, { editing = null }) { m -> onChange { it.copy(morningMinutes = m) }; editing = null }
        "soir" -> TimeDialog(s.eveningMinutes, { editing = null }) { m -> onChange { it.copy(eveningMinutes = m) }; editing = null }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(minutes: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val state = rememberTimePickerState(minutes / 60, minutes % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
        text = { TimePicker(state) },
    )
}

/**
 * Verrouillage par empreinte. L'activer demande d'abord un code de secours (4 à 8 chiffres),
 * utile si le capteur ne répond pas ou si aucune empreinte n'est enregistrée.
 */
@Composable
fun LockSetting(on: Boolean, biometricOk: Boolean, onEnable: (pinHash: String) -> Unit, onDisable: () -> Unit) {
    var asking by remember { mutableStateOf(false) }
    JvCard {
        SwitchRow(
            "Verrouiller par empreinte",
            if (biometricOk) "Avec un code de secours si le doigt ne passe pas."
            else "Aucune empreinte enregistrée sur ce téléphone : seul le code de secours servira.",
            on, Icons.Rounded.Fingerprint, Jv.Violet,
        ) { v -> if (v) asking = true else onDisable() }
    }
    if (asking) PinDialog(onDismiss = { asking = false }) { pin -> asking = false; onEnable(Pin.hash(pin)) }
}

@Composable
fun PinDialog(onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ton code de secours") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("4 à 8 chiffres. Il sert si l'empreinte ne passe pas. Note-le quelque part : on ne peut pas le retrouver.")
                OutlinedTextField(
                    first, { first = it.filter(Char::isDigit).take(8); error = null }, label = { Text("Code") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
                OutlinedTextField(
                    second, { second = it.filter(Char::isDigit).take(8); error = null }, label = { Text("Encore une fois") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    !Pin.valid(first) -> "Il faut entre 4 et 8 chiffres. (Oui, ce « il faut »-là, on le garde.)"
                    first != second -> "Les deux codes ne sont pas pareils."
                    else -> null
                }
                if (error == null) onDone(first)
            }) { Text("Activer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
        modifier = Modifier.padding(8.dp),
    )
}
