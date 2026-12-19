package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.SectionTitle
import com.discolow.jeveux.ui.components.lerpFear
import com.discolow.jeveux.ui.theme.Jv
import com.discolow.jeveux.ui.vm.JournalViewModel
import com.discolow.jeveux.ui.vm.repoViewModel
import java.util.Locale

/** Journal : la peur prévue face à la peur réelle. L'écart est souvent le vrai déclic. */
@Composable
fun JournalScreen(s: Settings) {
    val vm = repoViewModel { JournalViewModel(it) }
    val entries by vm.entries.collectAsStateWithLifecycle()
    val pairs = entries.mapNotNull { e -> e.record.fearBefore?.let { b -> e.record.fearAfter?.let { b to it } } }

    JvScaffold("Journal") {
        Hint(
            "Avant un défi, tu notes ta peur prévue ; après, la peur réelle et ce que tu as ressenti. " +
                "Le journal est facultatif : il s'active ou se coupe dans les réglages."
        )
        if (pairs.isNotEmpty()) {
            val before = pairs.map { it.first }.average()
            val after = pairs.map { it.second }.average()
            JvCard(color = Jv.TurquoiseLight, border = null) {
                Text("En moyenne, sur ${pairs.size} défi${if (pairs.size > 1) "s" else ""}", style = MaterialTheme.typography.labelLarge, color = Jv.Turquoise)
                Bars(before, after, big = true)
                Text(
                    if (before > after) "Ta peur réelle est en moyenne ${fmt(before - after)} point${if (before - after >= 2) "s" else ""} sous ta peur prévue. " +
                        s.tone.pick("Ton imagination en fait souvent plus que la réalité.", "Ton cerveau surjoue. Maintenant, tu as les chiffres.")
                    else "Pour l'instant, ta peur réelle est proche de ta peur prévue. Les prochains défis diront la suite.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            JvCard(color = Jv.SunLight, border = null) {
                Text("Pas encore de comparaison.", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (s.journalOn) "Au prochain « Je le fais », note ta peur prévue, puis la peur réelle quand c'est fait."
                    else "Le journal est coupé. Active-le dans les réglages pour noter tes peurs avant et après.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (entries.isNotEmpty()) SectionTitle("Jour par jour")
        for (e in entries) JvCard(padding = 14.dp) {
            Text(Days.label(e.record.day).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = Jv.InkSoft)
            e.challenge?.let { Text(it.text(s.tone), style = MaterialTheme.typography.titleSmall) }
            if (e.record.fearBefore != null || e.record.fearAfter != null) Bars(e.record.fearBefore?.toDouble(), e.record.fearAfter?.toDouble())
            e.record.feeling?.let { Text("Ressenti : $it", style = MaterialTheme.typography.bodyMedium) }
            e.record.note?.let { Text("Le soir : $it", style = MaterialTheme.typography.bodyMedium, color = Jv.Violet) }
        }
    }
}

private fun fmt(d: Double) = if (d % 1.0 == 0.0) "%.0f".format(d) else String.format(Locale.FRANCE, "%.1f", d)

@Composable
private fun Bars(before: Double?, after: Double?, big: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Bar("Prévue", before, big)
        Bar("Réelle", after, big)
    }
}

@Composable
private fun Bar(label: String, v: Double?, big: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(64.dp), style = MaterialTheme.typography.labelMedium)
        Box(Modifier.weight(1f).height(if (big) 18.dp else 12.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.outlineVariant)) {
            if (v != null) Box(
                Modifier.fillMaxWidth((v / 10.0).toFloat().coerceIn(0.02f, 1f)).height(if (big) 18.dp else 12.dp)
                    .clip(RoundedCornerShape(50)).background(lerpFear(v.toInt()))
            )
        }
        Text(if (v == null) " –" else " ${fmt(v)}/10", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium, color = if (v == null) Color.Gray else Jv.Ink)
    }
}
