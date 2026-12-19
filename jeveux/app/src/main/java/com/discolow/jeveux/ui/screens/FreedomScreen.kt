package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.discolow.jeveux.data.Category
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.SectionTitle
import com.discolow.jeveux.ui.theme.Jv
import com.discolow.jeveux.ui.vm.FreedomViewModel
import com.discolow.jeveux.ui.vm.repoViewModel
import java.util.Locale

/** Vue de progression : ce qui a été fait, d'où venaient les « il faut ». Aucun classement, aucune note. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreedomScreen(s: Settings) {
    val vm = repoViewModel { FreedomViewModel(it) }
    val f by vm.freedom.collectAsStateWithLifecycle()
    val total = f.challengesDone + f.firsts + f.ilFautDismantled + f.stepsDone

    JvScaffold("Ma carte des libertés") {
        Hint("Chaque point est une liberté prise. Pas de score, pas de niveau à atteindre : juste ce qui a eu lieu.")
        JvCard {
            if (total == 0) Text(
                s.tone.pick("La carte est encore blanche. Le premier point arrive avec le premier défi fait.", "Carte vierge. Elle attend ton premier point. Pas de pression. Enfin, un peu."),
                style = MaterialTheme.typography.bodyLarge,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(f.challengesDone) { Dot(Jv.Coral) }
                repeat(f.firsts) { Dot(Jv.Turquoise) }
                repeat(f.ilFautDismantled) { Dot(Jv.Violet) }
                repeat(f.stepsDone) { Dot(Jv.Sun) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("${f.challengesDone}", if (f.challengesDone > 1) "défis faits" else "défi fait", Jv.Coral, Jv.CoralLight, Modifier.weight(1f))
            Stat("${f.firsts}", if (f.firsts > 1) "premières fois" else "première fois", Jv.Turquoise, Jv.TurquoiseLight, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("${f.ilFautDismantled}", "« il faut » démontés sur ${f.ilFautCaught}", Jv.Violet, Jv.VioletLight, Modifier.weight(1f))
            Stat("${f.stepsDone}", if (f.stepsDone > 1) "marches franchies" else "marche franchie", Color(0xFFB98500), Jv.SunLight, Modifier.weight(1f))
        }

        if (f.sources.isNotEmpty()) {
            SectionTitle("D'où viennent tes « il faut »")
            val max = f.sources.maxOf { it.second }
            JvCard {
                for ((src, n) in f.sources) BarLine(src.label, n, max, Jv.Violet)
                Hint("Savoir qui parle aide à décider si on l'écoute.")
            }
        }
        if (f.byCategory.isNotEmpty()) {
            SectionTitle("Ce que tu as osé")
            val max = f.byCategory.values.max()
            JvCard { for (c in Category.entries) f.byCategory[c]?.let { BarLine(c.label, it, max, c.color()) } }
        }
        if (f.fearPairs > 0) {
            SectionTitle("Peur prévue, peur réelle")
            JvCard {
                Text(
                    "Sur ${f.fearPairs} défi${if (f.fearPairs > 1) "s" else ""} : ${fmt(f.fearBefore)}/10 prévu, ${fmt(f.fearAfter)}/10 vécu.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

private fun fmt(d: Double) = String.format(Locale.FRANCE, "%.1f", d).removeSuffix(",0")

@Composable
private fun Dot(c: Color) = Box(Modifier.size(18.dp).clip(CircleShape).background(c))

@Composable
private fun Stat(value: String, label: String, color: Color, light: Color, modifier: Modifier) {
    JvCard(modifier, color = light, border = null, padding = 14.dp) {
        Text(value, style = MaterialTheme.typography.headlineLarge, color = color)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun BarLine(label: String, n: Int, max: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(130.dp), style = MaterialTheme.typography.bodySmall)
        Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.15f))) {
            Box(Modifier.fillMaxWidth(n.toFloat() / max).height(14.dp).clip(RoundedCornerShape(50)).background(color))
        }
        Spacer(Modifier.width(8.dp))
        Text("$n", style = MaterialTheme.typography.labelMedium)
    }
}
