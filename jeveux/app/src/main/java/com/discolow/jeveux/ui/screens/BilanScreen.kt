package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.discolow.jeveux.data.DayStatus
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.LocalActions
import com.discolow.jeveux.ui.components.SectionTitle
import com.discolow.jeveux.ui.theme.Jv
import com.discolow.jeveux.ui.vm.BilanViewModel
import com.discolow.jeveux.ui.vm.repoViewModel

/** Le soir : « Qu'as-tu osé aujourd'hui ? », en une ligne. */
@Composable
fun BilanScreen(s: Settings) {
    val vm = repoViewModel { BilanViewModel(it) }
    val a = LocalActions.current
    val t by vm.today.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(t) { if (!loaded && t != null) { text = t?.record?.note.orEmpty(); loaded = true } }

    JvScaffold("Bilan du soir") {
        Text("Qu'as-tu osé aujourd'hui ?", style = MaterialTheme.typography.headlineMedium)
        Hint(
            s.tone.pick(
                "Une ligne suffit. Un petit truc compte, et « rien » est une réponse honnête.",
                "Une ligne. Le plus petit truc osé compte. Surtout le plus petit.",
            )
        )
        t?.let { today ->
            JvCard(color = today.challenge.categorie.light(), border = null, padding = 14.dp) {
                Text("Le défi du jour", style = MaterialTheme.typography.labelMedium, color = Jv.InkSoft)
                Text(today.challenge.text(s.tone), style = MaterialTheme.typography.bodyLarge)
                Text(
                    when (today.record.status) {
                        DayStatus.FAIT -> "Fait ✔"
                        DayStatus.ACCEPTE -> "En cours : il est encore temps, ou ce sera pour un autre jour."
                        DayStatus.PAS_AUJOURDHUI -> "Pas aujourd'hui, et c'est très bien."
                        DayStatus.PROPOSE -> "Pas touché aujourd'hui. Aucune importance pour le bilan."
                    },
                    style = MaterialTheme.typography.bodySmall, color = Jv.InkSoft,
                )
            }
        }
        OutlinedTextField(
            text, { text = it.replace("\n", " ").take(200) }, Modifier.fillMaxWidth(),
            placeholder = { Text("Aujourd'hui, j'ai osé…") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { vm.save(text) { a.back() } }),
            shape = MaterialTheme.shapes.medium,
        )
        BigButton("Enregistrer", color = Jv.Violet) { vm.save(text) { a.back() } }
        if (recent.isNotEmpty()) {
            SectionTitle("Les soirs précédents")
            for (r in recent) JvCard(padding = 14.dp) {
                Text(Days.label(r.day).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = Jv.InkSoft)
                Text(r.note.orEmpty(), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
