package com.discolow.jeveux.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.data.IlFaut
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.Source
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.domain.Reframe
import com.discolow.jeveux.repo
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.LocalActions
import com.discolow.jeveux.ui.components.SoftButton
import com.discolow.jeveux.ui.theme.Jv
import kotlinx.coroutines.launch

/**
 * Démontage d'un « il faut » : qui a dit ça, que se passe-t-il vraiment si je ne le fais pas,
 * qu'est-ce que je veux, moi. Puis réécriture en « je veux » ou « je choisis ».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DismantleScreen(id: Long, s: Settings) {
    val repo = LocalContext.current.repo
    val a = LocalActions.current
    val scope = rememberCoroutineScope()
    var item by remember { mutableStateOf<IlFaut?>(null) }
    var step by remember { mutableIntStateOf(0) }
    var source by remember { mutableStateOf<Source?>(null) }
    var consequence by remember { mutableStateOf("") }
    var want by remember { mutableStateOf("") }
    var rewrite by remember { mutableStateOf("") }

    LaunchedEffect(id) {
        repo.ilFaut(id)?.let {
            item = it
            source = it.source?.let { s -> runCatching { Source.valueOf(s) }.getOrNull() }
            consequence = it.consequence.orEmpty()
            want = it.want.orEmpty()
            rewrite = it.rewrite.orEmpty()
        }
    }
    val i = item ?: return

    fun save() = scope.launch {
        repo.saveIlFaut(
            i.copy(
                source = source?.name, consequence = consequence.trim().ifEmpty { null }, want = want.trim().ifEmpty { null },
                rewrite = rewrite.trim().ifEmpty { null }, dismantledAt = i.dismantledAt ?: System.currentTimeMillis(),
            )
        )
        step = 4
    }

    JvScaffold("Démonter un « il faut »", fab = false) {
        JvCard(color = Jv.VioletLight, border = null) {
            Text("La phrase", style = MaterialTheme.typography.labelMedium, color = Jv.Violet)
            Text("« ${i.text} »", style = MaterialTheme.typography.titleLarge, fontStyle = FontStyle.Italic)
        }
        StepDots(step.coerceAtMost(3))

        AnimatedContent(step, label = "étape") { st ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (st) {
                    0 -> {
                        Question("1. Qui a dit ça ?", s.tone.pick("Pas besoin d'être sûr, une intuition suffit.", "Premier réflexe, pas de dissertation."))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (src in Source.entries) Choice(src.label, source == src) { source = src }
                        }
                        BigButton("Suivant", color = Jv.Violet, enabled = source != null) { step = 1 }
                    }
                    1 -> {
                        Question(
                            "2. Que se passe-t-il vraiment si je ne le fais pas ?",
                            s.tone.pick(
                                "Vraiment, concrètement. Pas le film catastrophe : ce qui arriverait le plus probablement.",
                                "Le vrai scénario, pas la bande-annonce catastrophe.",
                            ),
                        )
                        Field(consequence, { consequence = it }, "Concrètement, il se passe…")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SoftButton("Retour", Modifier.weight(1f)) { step = 0 }
                            BigButton("Suivant", color = Jv.Violet, modifier = Modifier.weight(1f)) { step = 2 }
                        }
                    }
                    2 -> {
                        Question(
                            "3. Qu'est-ce que je veux, moi ?",
                            s.tone.pick("Ta réponse à toi. Elle peut être « la même chose » : c'est permis.", "Pas ce qu'on attend de toi. Ce que TU veux."),
                        )
                        Field(want, { want = it }, "Moi, je veux…")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SoftButton("Retour", Modifier.weight(1f)) { step = 1 }
                            BigButton("Réécrire", color = Jv.Violet, modifier = Modifier.weight(1f)) { step = 3 }
                        }
                    }
                    3 -> {
                        Question("Et si on la réécrivait ?", "Touche une proposition pour la reprendre, puis ajuste-la à ta façon.")
                        val ideas = remember(want) { Reframe.suggestions(i.text, want) }
                        for (idea in ideas) {
                            JvCard(color = if (rewrite == idea) Jv.TurquoiseLight else MaterialTheme.colorScheme.surfaceContainerLowest, onClick = { rewrite = idea }, padding = 14.dp) {
                                Text(idea, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        Field(rewrite, { rewrite = it }, "Je veux… / Je choisis…")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SoftButton("Retour", Modifier.weight(1f)) { step = 2 }
                            BigButton("C'est ma phrase", color = Jv.Turquoise, modifier = Modifier.weight(1f)) { save() }
                        }
                    }
                    else -> {
                        JvCard(color = Jv.TurquoiseLight, border = null) {
                            Text("Avant", style = MaterialTheme.typography.labelMedium, color = Jv.InkSoft)
                            Text("« ${i.text} »", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic, color = Jv.InkSoft)
                            Text("Maintenant", style = MaterialTheme.typography.labelMedium, color = Jv.Turquoise)
                            Text(rewrite.ifBlank { "(pas de réécriture : c'est permis aussi)" }, style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            s.tone.pick(
                                "Démonté. La règle n'a pas disparu, mais c'est toi qui décides de la suivre ou non.",
                                "Et un « il faut » démonté. Il peut revenir, tu sais maintenant comment il est fait.",
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        BigButton("Terminé", color = Jv.Turquoise) { a.back() }
                    }
                }
            }
        }
    }
}

@Composable
private fun Question(title: String, hint: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall)
    Hint(hint)
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth().height(130.dp),
        placeholder = { Text(placeholder) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = MaterialTheme.shapes.medium,
    )
}

@Composable
fun Choice(label: String, on: Boolean, color: Color = Jv.Violet, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(if (on) color else MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (on) androidx.compose.material3.Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp).padding(end = 4.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (on) Color.White else Jv.Ink)
    }
}

@Composable
private fun StepDots(step: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (k in 0..3) Box(
            Modifier.height(6.dp).weight(1f).clip(RoundedCornerShape(50))
                .background(if (k <= step) Jv.Violet else MaterialTheme.colorScheme.outlineVariant)
        )
    }
}
