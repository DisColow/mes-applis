package com.discolow.jeveux.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.data.Category
import com.discolow.jeveux.data.DayStatus
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Chip
import com.discolow.jeveux.ui.components.FearScale
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.LevelDots
import com.discolow.jeveux.ui.components.SoftButton
import com.discolow.jeveux.ui.theme.Jv
import com.discolow.jeveux.ui.vm.Today
import com.discolow.jeveux.ui.vm.TodayViewModel

fun Category.color() = when (this) {
    Category.PREMIERE_FOIS -> Jv.Turquoise
    Category.ENVIE_SPONTANEE -> Jv.Sun
    Category.DROIT_IMPARFAIT -> Jv.Violet
    Category.OSER_AUTRES -> Jv.Coral
    Category.PLAISIR -> Color(0xFFFF8FB1)
}

fun Category.light() = when (this) {
    Category.PREMIERE_FOIS -> Jv.TurquoiseLight
    Category.ENVIE_SPONTANEE -> Jv.SunLight
    Category.DROIT_IMPARFAIT -> Jv.VioletLight
    Category.OSER_AUTRES -> Jv.CoralLight
    Category.PLAISIR -> Color(0xFFFFE3EC)
}

/**
 * La carte du défi du jour. « Je le fais », « Un autre », « Pas aujourd'hui » : aucun choix n'est puni.
 * Si le journal est activé, on note la peur prévue avant, la peur réelle après.
 */
@Composable
fun TodayCard(vm: TodayViewModel, t: Today, s: Settings) {
    var askFearBefore by remember { mutableStateOf(false) }
    var askDone by remember { mutableStateOf(false) }
    var askNotToday by remember { mutableStateOf(false) }
    val c = t.challenge
    val r = t.record

    JvCard(color = c.categorie.light(), border = null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Chip("Défi du jour", Color.White)
            Chip(c.categorie.label, c.categorie.color(), textColor = if (c.categorie == Category.ENVIE_SPONTANEE) Jv.Ink else Color.White)
        }
        LevelDots(c.niveau)
        Text(c.text(s.tone), style = MaterialTheme.typography.headlineSmall)
        AnimatedContent(r.status, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut() using null }, label = "défi") { st ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (st) {
                    DayStatus.PROPOSE -> if (askFearBefore) {
                        FearPrompt(
                            question = "Avant de te lancer : ta peur prévue, de 0 à 10 ?",
                            hint = "Facultatif. Tu compareras avec la peur réelle après.",
                            withFeeling = false,
                            onSkip = { askFearBefore = false; vm.accept(null) },
                            onSave = { v, _ -> askFearBefore = false; vm.accept(v) },
                        )
                    } else {
                        BigButton("Je le fais", color = Jv.Coral, icon = Icons.Rounded.Check) {
                            if (s.journalOn) askFearBefore = true else vm.accept(null)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SoftButton("Un autre", Modifier.weight(1f), icon = Icons.Rounded.Refresh) { vm.another() }
                            SoftButton("Pas aujourd'hui", Modifier.weight(1f)) { askNotToday = true }
                        }
                    }
                    DayStatus.ACCEPTE -> if (askDone) {
                        FearPrompt(
                            question = "Bravo ! Et la peur réelle, sur le moment ?",
                            hint = r.fearBefore?.let { "Tu avais prévu $it/10." } ?: "Facultatif.",
                            withFeeling = true,
                            onSkip = { askDone = false; vm.done(null, null) },
                            onSave = { v, f -> askDone = false; vm.done(v, f) },
                        )
                    } else {
                        Hint(s.tone.pick("C'est noté. Reviens ici quand c'est fait, même en version mini.", "Engagement pris. Reviens cocher quand c'est fait. Version mini acceptée."))
                        r.fearBefore?.let { Hint("Peur prévue : $it/10.") }
                        BigButton("C'est fait !", color = Jv.Turquoise, icon = Icons.Rounded.Celebration) {
                            if (s.journalOn) askDone = true else vm.done(null, null)
                        }
                        SoftButton("Finalement, pas aujourd'hui", Modifier.fillMaxWidth()) { askNotToday = true }
                    }
                    DayStatus.FAIT -> {
                        Text(
                            s.tone.pick("Fait. Bravo, vraiment.", "FAIT. Ton cerveau vient d'apprendre que c'était possible."),
                            style = MaterialTheme.typography.titleMedium, color = Jv.Turquoise,
                        )
                        FearGap(r.fearBefore, r.fearAfter)
                        r.feeling?.let { Hint("Ressenti : $it") }
                    }
                    DayStatus.PAS_AUJOURDHUI -> {
                        Text(
                            if (r.postponed) "Gardé pour demain. Aucun souci." else s.tone.pick("Pas aujourd'hui, et c'est très bien comme ça.", "Pause acceptée. Demain, nouveau défi."),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Hint("Pas de série cassée, pas de point perdu. Ça n'existe pas ici.")
                        SoftButton("Finalement, je le fais", Modifier.fillMaxWidth()) { vm.reopen() }
                    }
                }
            }
        }
    }

    if (askNotToday) AlertDialog(
        onDismissRequest = { askNotToday = false },
        title = { Text("Pas aujourd'hui") },
        text = { Text(s.tone.pick("Aucun problème. On le garde pour demain, ou demain on tire autre chose ?", "OK, pas de drame. Tu le gardes pour demain ou on passe à autre chose ?")) },
        confirmButton = { TextButton(onClick = { askNotToday = false; vm.notToday(true) }) { Text("Le garder pour demain") } },
        dismissButton = { TextButton(onClick = { askNotToday = false; vm.notToday(false) }) { Text("Autre chose demain") } },
    )
}

/** L'écart entre la peur prévue et la peur réelle : souvent le vrai déclic. */
@Composable
fun FearGap(before: Int?, after: Int?) {
    if (before == null || after == null) return
    val gap = before - after
    Text(
        when {
            gap > 0 -> "Peur prévue $before/10, peur réelle $after/10 : ton cerveau avait surestimé de $gap point${if (gap > 1) "s" else ""}."
            gap == 0 -> "Peur prévue $before/10, peur réelle $after/10 : bien vu."
            else -> "Peur prévue $before/10, peur réelle $after/10 : plus dur que prévu, et tu l'as fait quand même."
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Échelle de peur dans la carte (journal facultatif). */
@Composable
fun FearPrompt(question: String, hint: String, withFeeling: Boolean, onSkip: () -> Unit, onSave: (Int?, String?) -> Unit) {
    var value by remember { mutableStateOf<Int?>(null) }
    var feeling by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(question, style = MaterialTheme.typography.titleMedium)
        FearScale(value, { value = it })
        Hint(hint)
        if (withFeeling) OutlinedTextField(
            feeling, { feeling = it }, Modifier.fillMaxWidth().height(100.dp),
            placeholder = { Text("Ce que j'ai ressenti (facultatif)") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = MaterialTheme.shapes.medium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton("Passer", Modifier.weight(1f)) { onSkip() }
            BigButton("Enregistrer", color = Jv.Turquoise, modifier = Modifier.weight(1f)) { onSave(value, feeling) }
        }
    }
}
