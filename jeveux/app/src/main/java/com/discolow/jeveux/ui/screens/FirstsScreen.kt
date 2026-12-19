package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.discolow.jeveux.data.FirstIdea
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.domain.Program
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Chip
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.SectionTitle
import com.discolow.jeveux.ui.components.SoftButton
import com.discolow.jeveux.ui.theme.Jv
import com.discolow.jeveux.ui.vm.FirstsViewModel
import com.discolow.jeveux.ui.vm.repoViewModel

/** Banque d'idées pour casser la routine, et compteur de premières fois. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstsScreen(s: Settings) {
    val vm = repoViewModel { FirstsViewModel(it) }
    val firsts by vm.firsts.collectAsStateWithLifecycle()
    var kind by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    var newKind by remember { mutableStateOf("autre") }
    var random by remember { mutableStateOf<FirstIdea?>(null) }
    val today = Days.today()
    val week = Program.week(s.programStart, today)
    val thisWeek = firsts.count { it.day > today - 7 }
    fun label(id: String) = vm.kinds.firstOrNull { it.id == id }?.label ?: "Défi"

    JvScaffold("Premières fois") {
        JvCard(color = Jv.TurquoiseLight, border = null) {
            Text("${firsts.size}", style = MaterialTheme.typography.displaySmall, color = Jv.Turquoise)
            Text(if (firsts.size <= 1) "première fois notée" else "premières fois notées", style = MaterialTheme.typography.titleMedium)
            Text(
                if (week == 3 || week == 4) "Cette semaine : $thisWeek sur 3 visées. ${if (thisWeek >= 3) "Objectif atteint, le reste est du bonus." else "Aucune pression, chaque nouveauté compte."}"
                else "Ces 7 derniers jours : $thisWeek.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        SectionTitle("J'ai fait un truc pour la première fois")
        OutlinedTextField(
            text, { text = it }, Modifier.fillMaxWidth(),
            placeholder = { Text("Ex. : goûté un plat, pris une autre rue…") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = MaterialTheme.shapes.medium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in vm.kinds) Choice(k.label, newKind == k.id, Jv.Turquoise) { newKind = k.id }
        }
        BigButton("Ajouter", color = Jv.Turquoise, enabled = text.isNotBlank()) { vm.add(text, newKind); text = "" }

        SectionTitle("Besoin d'idées ?")
        Hint("Des pistes pour casser la routine. Prends, adapte, ou ignore.")
        SoftButton("Une idée au hasard", Modifier.fillMaxWidth(), icon = Icons.Rounded.Casino) {
            random = vm.ideas.filter { kind == null || it.type == kind }.randomOrNull()
        }
        random?.let { idea ->
            JvCard(color = Jv.SunLight, border = null) {
                Chip(label(idea.type), Jv.Sun)
                Text(idea.texte, style = MaterialTheme.typography.titleLarge)
                Text(s.tone.pick("Ça te tente ?", "Alors, chiche ?"), style = MaterialTheme.typography.bodyMedium)
                BigButton("Je l'ai fait", color = Jv.Turquoise, icon = Icons.Rounded.Check) { vm.add(idea.texte, idea.type); random = null }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Choice("Tout", kind == null, Jv.Turquoise) { kind = null }
            for (k in vm.kinds.filter { k -> vm.ideas.any { it.type == k.id } }) Choice(k.label, kind == k.id, Jv.Turquoise) { kind = k.id }
        }
        for (idea in vm.ideas.filter { kind == null || it.type == kind }) {
            JvCard(padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(idea.texte, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    IconButton(onClick = { vm.add(idea.texte, idea.type) }) { Icon(Icons.Rounded.Check, "Je l'ai fait", tint = Jv.Turquoise) }
                }
            }
        }

        if (firsts.isNotEmpty()) {
            SectionTitle("Mes premières fois")
            for (f in firsts) JvCard(padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text(f.text, style = MaterialTheme.typography.bodyLarge)
                        Text("${label(f.kind)} · ${Days.shortLabel(f.day)}", style = MaterialTheme.typography.bodySmall, color = Jv.InkSoft)
                    }
                    IconButton(onClick = { vm.delete(f.id) }) { Icon(Icons.Rounded.DeleteOutline, "Effacer", tint = Jv.InkSoft) }
                }
            }
        }
    }
}
