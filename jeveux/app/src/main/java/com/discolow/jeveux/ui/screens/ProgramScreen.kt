package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.data.Mode
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.domain.Program
import com.discolow.jeveux.domain.Sheet
import com.discolow.jeveux.repo
import com.discolow.jeveux.ui.Routes
import com.discolow.jeveux.ui.components.Banner
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Chip
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.LocalActions
import com.discolow.jeveux.ui.components.levelLabel
import com.discolow.jeveux.ui.theme.Jv

/** Les 8 semaines : observer, agir petit, puis viser les vraies envies. */
@Composable
fun ProgramScreen(s: Settings) {
    val a = LocalActions.current
    val week = Program.week(s.programStart, Days.today())
    JvScaffold("Programme") {
        Text("8 semaines, du plus petit au plus grand", style = MaterialTheme.typography.headlineSmall)
        Hint("On observe d'abord, on agit petit, puis on vise les vraies envies. Chaque semaine s'ouvre sur une fiche de 3 phrases et un geste.")
        Hint(if (s.mode == Mode.EXPRESS) "Mode express : le défi et un bilan d'une ligne, 5 minutes par jour." else "Mode approfondi : en plus, la fiche, le journal et le démontage d'un « il faut ».")
        for (sh in Program.sheets) WeekRow(sh, week) { a.navigate(Routes.sheet(sh.week)) }
        WeekRow(Program.free, week) { a.navigate(Routes.sheet(9)) }
        if (week == 0) Banner("Le programme est en pause : les défis s'adaptent à ce que tu fais. Tu peux le relancer dans les réglages.", Jv.SunLight)
    }
}

@Composable
private fun WeekRow(sh: Sheet, current: Int, onClick: () -> Unit) {
    val now = sh.week == current
    val past = current in 1..9 && sh.week < current
    JvCard(
        color = if (now) Jv.VioletLight else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = if (now) null else MaterialTheme.colorScheme.outlineVariant,
        onClick = onClick, padding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(if (now) Jv.Violet else if (past) Jv.Turquoise else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (past) Icon(Icons.Rounded.Check, null, tint = Color.White)
                else Text(if (sh.week > Program.WEEKS) "∞" else "${sh.week}", style = MaterialTheme.typography.titleMedium, color = if (now) Color.White else Jv.Ink)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (sh.week > Program.WEEKS) sh.title else "Semaine ${sh.week} · ${sh.title}", style = MaterialTheme.typography.titleSmall)
                Text(sh.goal, style = MaterialTheme.typography.bodySmall, color = Jv.InkSoft)
            }
            if (now) Chip("En cours", Jv.Violet, Color.White)
        }
    }
}

/** La fiche d'une semaine : 3 phrases, puis un geste concret. */
@Composable
fun SheetScreen(weekNumber: Int, s: Settings) {
    val a = LocalActions.current
    val repo = LocalContext.current.repo
    val sh = Program.sheet(weekNumber)
    val current = Program.week(s.programStart, Days.today())
    LaunchedEffect(weekNumber) {
        if (weekNumber == current && s.lastSheetWeek < weekNumber) repo.updateSettings { it.copy(lastSheetWeek = weekNumber) }
    }
    JvScaffold(if (sh.week > Program.WEEKS) "Mode libre" else "Semaine ${sh.week}") {
        Text(sh.title, style = MaterialTheme.typography.headlineLarge)
        Text(sh.goal, style = MaterialTheme.typography.titleMedium, color = Jv.Violet)
        JvCard {
            sh.sentences.forEachIndexed { i, t ->
                Row {
                    Text("${i + 1}", Modifier.width(26.dp), style = MaterialTheme.typography.titleMedium, color = Jv.Coral)
                    Text(t, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        JvCard(color = Jv.SunLight, border = null) {
            Text("Le geste", style = MaterialTheme.typography.labelLarge, color = Jv.CoralDark)
            Text(sh.gesture, style = MaterialTheme.typography.titleLarge)
            val (label, act) = gestureAction(sh.week)
            BigButton(label, color = Jv.Coral) {
                when (act) {
                    "capture" -> a.capture()
                    "home" -> a.navigate(Routes.HOME)
                    else -> a.navigate(act)
                }
            }
        }
        Hint(
            "Défis de la semaine : " + sh.levels.sorted().joinToString(", ") { levelLabel(it).substringAfter("· ") } +
                (if (sh.categories.isEmpty()) "" else ", surtout « " + sh.categories.joinToString(" », « ") { it.label } + " »") + "."
        )
    }
}

fun gestureAction(week: Int): Pair<String, String> = when (week) {
    1 -> "Noter un « il faut »" to "capture"
    3, 4 -> "Ouvrir les premières fois" to Routes.FIRSTS
    7, 8 -> "Ouvrir mes grandes envies" to Routes.WISHES
    else -> "Voir le défi du jour" to "home"
}
