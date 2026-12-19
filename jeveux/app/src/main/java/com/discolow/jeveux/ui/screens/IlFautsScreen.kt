package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.discolow.jeveux.data.IlFaut
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.Source
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.repo
import com.discolow.jeveux.ui.Routes
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Chip
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.LocalActions
import com.discolow.jeveux.ui.components.SectionTitle
import com.discolow.jeveux.ui.theme.Jv
import kotlinx.coroutines.launch

/** Tous les « il faut » captés : à démonter, puis démontés (avec leur réécriture). */
@Composable
fun IlFautsScreen(s: Settings) {
    val repo = LocalContext.current.repo
    val a = LocalActions.current
    val scope = rememberCoroutineScope()
    val all by remember { repo.ilFauts() }.collectAsStateWithLifecycle(emptyList())
    var deleting by remember { mutableStateOf<IlFaut?>(null) }
    val todo = all.filter { !it.dismantled }
    val done = all.filter { it.dismantled }

    JvScaffold("Mes « il faut »") {
        if (all.isEmpty()) {
            JvCard(color = Jv.VioletLight, border = null) {
                Text("Rien d'attrapé pour l'instant.", style = MaterialTheme.typography.titleMedium)
                Text(
                    s.tone.pick(
                        "La prochaine fois qu'une phrase en « il faut », « je dois » ou « je devrais » passe, touche « Il faut… » et note-la.",
                        "Ils sont là, pourtant. Guette les « il faut », « je dois », « je devrais » et chope-les avec le bouton « Il faut… ».",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            BigButton("Noter un « il faut »", color = Jv.Violet) { a.capture() }
        }
        if (todo.isNotEmpty()) {
            SectionTitle("À démonter (${todo.size})")
            Hint("Touche une phrase pour lui poser les 3 questions.")
            for (i in todo) Item(i, onOpen = { a.navigate(Routes.dismantle(i.id)) }, onDelete = { deleting = i })
        }
        if (done.isNotEmpty()) {
            SectionTitle("Démontés (${done.size})")
            for (i in done) Item(i, onOpen = { a.navigate(Routes.dismantle(i.id)) }, onDelete = { deleting = i })
        }
    }

    deleting?.let { d ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Effacer cette phrase ?") },
            text = { Text("« ${d.text} »") },
            confirmButton = { TextButton(onClick = { scope.launch { repo.deleteIlFaut(d.id) }; deleting = null }) { Text("Effacer") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Garder") } },
        )
    }
}

@Composable
private fun Item(i: IlFaut, onOpen: () -> Unit, onDelete: () -> Unit) {
    JvCard(onClick = onOpen, padding = 14.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Text("« ${i.text} »", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontStyle = FontStyle.Italic)
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "Effacer", tint = Jv.InkSoft) }
        }
        if (i.dismantled) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                i.source?.let { s -> runCatching { Source.valueOf(s) }.getOrNull() }?.let { Chip(it.label, Jv.VioletLight) }
            }
            i.rewrite?.let { Text("→ $it", style = MaterialTheme.typography.bodyLarge, color = Jv.Turquoise) }
        }
    }
}
