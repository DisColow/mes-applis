package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.Step
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.ui.Routes
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.LocalActions
import com.discolow.jeveux.ui.components.SectionTitle
import com.discolow.jeveux.ui.theme.Jv
import com.discolow.jeveux.ui.vm.WishWithSteps
import com.discolow.jeveux.ui.vm.WishesViewModel
import com.discolow.jeveux.ui.vm.repoViewModel

/** La liste des grandes envies. Privée : elle ne sort jamais du téléphone. */
@Composable
fun WishesScreen(s: Settings) {
    val vm = repoViewModel { WishesViewModel(it) }
    val a = LocalActions.current
    val wishes by vm.wishes.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }

    JvScaffold("Grandes envies") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lock, null, tint = Jv.Violet, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Hint("Privé. Personne ne le verra, à part toi.")
        }
        Text(
            s.tone.pick("Une envie qui te fait un peu peur ?", "Cette envie que tu t'interdis. Oui, celle-là."),
            style = MaterialTheme.typography.headlineSmall,
        )
        Hint("Petite ou énorme, c'est la tienne. On la découpe ensuite en marches, de la plus facile à la plus dure.")
        OutlinedTextField(
            title, { title = it }, Modifier.fillMaxWidth(),
            placeholder = { Text("J'aimerais…") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = MaterialTheme.shapes.medium,
        )
        BigButton("Poser cette envie", color = Jv.Violet, enabled = title.isNotBlank()) {
            vm.add(title) { id -> a.navigate(Routes.wish(id)) }; title = ""
        }
        if (wishes.isNotEmpty()) SectionTitle("Mes envies")
        for (w in wishes) WishCard(w) { a.navigate(Routes.wish(w.wish.id)) }
    }
}

@Composable
private fun WishCard(w: WishWithSteps, onClick: () -> Unit) {
    JvCard(onClick = onClick) {
        Text(w.wish.title, style = MaterialTheme.typography.titleMedium)
        Staircase(w.steps.size, w.done)
        Text(
            when {
                w.steps.isEmpty() -> "Pas encore de marches : touche pour la découper."
                w.next == null -> "Toutes les marches sont franchies."
                else -> "Prochaine marche : ${w.next!!.text}"
            },
            style = MaterialTheme.typography.bodyMedium, color = Jv.InkSoft,
        )
    }
}

/** Petit escalier : une marche par étape, colorée quand elle est franchie. */
@Composable
fun Staircase(total: Int, done: Int) {
    if (total == 0) return
    Row(Modifier.fillMaxWidth().height(36.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 0 until total) Box(
            Modifier.weight(1f).height((10 + 26 * (i + 1) / total).dp).clip(RoundedCornerShape(6.dp))
                .background(if (i < done) Jv.Violet else Jv.VioletLight)
        )
    }
}

/** Une envie et ses marches : on les ajoute, on les ordonne, on coche ; l'appli montre la suivante. */
@Composable
fun WishScreen(id: Long, s: Settings) {
    val vm = repoViewModel { WishesViewModel(it) }
    val a = LocalActions.current
    val wishes by vm.wishes.collectAsStateWithLifecycle()
    val w = wishes.firstOrNull { it.wish.id == id } ?: return
    var step by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    val next = w.next

    JvScaffold("Mon envie", actions = { IconButton(onClick = { deleting = true }) { Icon(Icons.Rounded.DeleteOutline, "Effacer l'envie") } }) {
        Text(w.wish.title, style = MaterialTheme.typography.headlineMedium)
        Staircase(w.steps.size, w.done)

        if (next != null) JvCard(color = Jv.VioletLight, border = null) {
            Text("La prochaine marche", style = MaterialTheme.typography.labelLarge, color = Jv.Violet)
            Text(next.text, style = MaterialTheme.typography.titleLarge)
            BigButton("Marche franchie", color = Jv.Violet, icon = Icons.Rounded.Check) { vm.toggle(next) }
        } else if (w.steps.isNotEmpty()) JvCard(color = Jv.TurquoiseLight, border = null) {
            Text(s.tone.pick("Toutes les marches sont franchies. Prends le temps de le remarquer.", "Escalier terminé. Tu viens de faire ce que tu t'interdisais."), style = MaterialTheme.typography.titleMedium)
        }

        SectionTitle("Les marches (${w.steps.size})")
        if (w.steps.size < 5) Hint(
            "Vise 5 à 10 marches, de la plus facile à la plus dure. Pour t'aider : quelle est la version minuscule, " +
                "faisable en 5 minutes ? La version à moitié ? Qu'est-ce qui se trouve juste avant le but ?"
        )
        w.steps.forEachIndexed { i, st -> StepRow(i, st, isNext = st == next, onToggle = { vm.toggle(st) }, onUp = { vm.move(w, st, -1) }, onDown = { vm.move(w, st, 1) }, onDelete = { vm.deleteStep(st) }) }
        if (w.steps.size < 10) {
            OutlinedTextField(
                step, { step = it }, Modifier.fillMaxWidth(),
                placeholder = { Text(if (w.steps.isEmpty()) "Marche 1 : la plus facile" else "Marche ${w.steps.size + 1}") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.addStep(w, step); step = "" }),
                shape = MaterialTheme.shapes.medium,
            )
            BigButton("Ajouter la marche", color = Jv.Violet, enabled = step.isNotBlank()) { vm.addStep(w, step); step = "" }
        } else Hint("10 marches, c'est le maximum : si une marche est trop haute, coupe-la plutôt en deux.")
    }

    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text("Effacer cette envie ?") },
        text = { Text("Elle et ses marches disparaîtront. Changer d'envie, c'est permis.") },
        confirmButton = { TextButton(onClick = { deleting = false; vm.delete(id); a.back() }) { Text("Effacer") } },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text("Garder") } },
    )
}

@Composable
private fun StepRow(i: Int, st: Step, isNext: Boolean, onToggle: () -> Unit, onUp: () -> Unit, onDown: () -> Unit, onDelete: () -> Unit) {
    val done = st.doneAt != null
    JvCard(color = if (isNext) Jv.VioletLight else MaterialTheme.colorScheme.surfaceContainerLowest, border = if (isNext) null else MaterialTheme.colorScheme.outlineVariant, padding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(if (done) Jv.Violet else Color.White),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onToggle) {
                    if (done) Icon(Icons.Rounded.Check, "Décocher", tint = Color.White)
                    else Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = Jv.Violet)
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                st.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (done) TextDecoration.LineThrough else null, color = if (done) Jv.InkSoft else Jv.Ink,
            )
            Column {
                IconButton(onClick = onUp, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.KeyboardArrowUp, "Monter") }
                IconButton(onClick = onDown, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.KeyboardArrowDown, "Descendre") }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "Effacer la marche", tint = Jv.InkSoft) }
        }
    }
}
