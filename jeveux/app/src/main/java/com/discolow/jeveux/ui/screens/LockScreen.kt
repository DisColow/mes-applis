package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.discolow.jeveux.repo
import com.discolow.jeveux.security.Biometric
import com.discolow.jeveux.security.Pin
import com.discolow.jeveux.ui.components.Logo
import com.discolow.jeveux.ui.theme.Jv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Écran de verrouillage : l'empreinte d'abord, le code de secours sinon. */
@Composable
fun LockScreen(onUnlock: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val bioOk = remember { Biometric.state(context) == Biometric.State.OK }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var showPad by remember { mutableStateOf(!bioOk) }
    var talk by remember { mutableStateOf(false) }
    if (talk) { TalkOverlay { talk = false }; return }

    fun askFinger() {
        if (activity != null && bioOk) Biometric.prompt(activity, onSuccess = onUnlock, onFallback = { showPad = true })
    }
    LaunchedEffect(Unit) { askFinger() }

    fun type(d: String) {
        if (pin.length >= 8) return
        pin += d
        error = false
        if (pin.length >= 4) {
            val tried = pin
            scope.launch {
                val ok = withContext(Dispatchers.Default) { Pin.check(tried, context.repo.prefs.pinHash()) }
                if (ok) onUnlock() else if (tried.length == 8) { error = true; pin = "" }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Logo(Modifier.size(84.dp))
        Spacer(Modifier.height(16.dp))
        Text("Je veux", style = MaterialTheme.typography.headlineLarge)
        Text("C'est privé, alors c'est fermé.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        if (showPad) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(maxOf(4, pin.length)) { i ->
                    Box(Modifier.size(16.dp).clip(CircleShape).background(if (i < pin.length) Jv.Coral else MaterialTheme.colorScheme.outlineVariant))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (error) "Ce n'est pas le bon code." else "Code de secours",
                color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "<"))
            for (r in rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(vertical = 7.dp)) {
                    for (k in r) Key(k, onClick = {
                        when (k) {
                            "<" -> pin = pin.dropLast(1)
                            "" -> {}
                            else -> type(k)
                        }
                    })
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (bioOk) TextButton(onClick = { askFinger() }) {
            Icon(Icons.Rounded.Fingerprint, null, tint = Jv.Violet)
            Text("  Utiliser l'empreinte", color = Jv.Violet)
        }
        if (!showPad) TextButton(onClick = { showPad = true }) { Text("Code de secours") }
        TextButton(onClick = { talk = true }) { Text("Besoin d'en parler ?", color = Jv.Violet) }
    }
}

@Composable
private fun Key(k: String, onClick: () -> Unit) {
    Box(
        Modifier.size(72.dp).clip(CircleShape)
            .background(if (k.isEmpty()) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(enabled = k.isNotEmpty(), onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (k == "<") Icon(Icons.AutoMirrored.Rounded.Backspace, "Effacer")
        else Text(k, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    }
}

