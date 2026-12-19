package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.data.Mode
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.repo
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.SoftButton
import com.discolow.jeveux.ui.theme.Jv
import kotlinx.coroutines.launch

/**
 * Capteur de « il faut » : tap sur le bouton, on tape la phrase, tap sur « Noter ». Deux taps.
 * Le démontage (3 questions) peut se faire tout de suite ou plus tard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureSheet(s: Settings, onDismiss: () -> Unit, onDismantle: (Long) -> Unit) {
    val repo = LocalContext.current.repo
    val scope = rememberCoroutineScope()
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf<Long?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    fun save(then: (Long) -> Unit) {
        if (text.isBlank()) return
        scope.launch { val id = repo.capture(text); saved = id; then(id) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (saved == null) {
                Text("Un « il faut » vient de passer ?", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    text, { text = it },
                    Modifier.fillMaxWidth().focusRequester(focus),
                    placeholder = { Text("Il faut que…, je dois…, je devrais…") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save {} }),
                    shape = MaterialTheme.shapes.medium,
                )
                BigButton("Noter", color = Jv.Violet, enabled = text.isNotBlank()) { save {} }
                Hint("Pas besoin de réfléchir maintenant : on l'attrape, c'est tout.")
            } else {
                Text(s.tone.pick("Noté. C'est déjà un premier pas.", "Attrapé ! Un de moins qui passe incognito."), style = MaterialTheme.typography.titleLarge)
                Hint(
                    if (s.mode == Mode.APPROFONDI) "Tu as 2 minutes pour le démonter ? Trois questions, pas plus."
                    else "Tu pourras le démonter plus tard, dans « Mes il faut »."
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoftButton("Plus tard", Modifier.weight(1f)) { onDismiss() }
                    BigButton("Le démonter", color = Jv.Violet, modifier = Modifier.weight(1f)) { saved?.let(onDismantle) }
                }
            }
        }
    }
}
