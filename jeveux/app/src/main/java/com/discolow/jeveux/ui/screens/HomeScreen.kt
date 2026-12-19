package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.domain.Program
import com.discolow.jeveux.ui.Routes
import com.discolow.jeveux.ui.components.Chip
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.LocalActions
import com.discolow.jeveux.ui.theme.Jv
import java.time.LocalTime

@Composable
fun HomeScreen(s: Settings) {
    val a = LocalActions.current
    val today = Days.today()
    val week = Program.week(s.programStart, today)
    JvScaffold(
        "Je veux", back = false,
        actions = { IconButton(onClick = { a.navigate(Routes.SETTINGS) }) { Icon(Icons.Rounded.Settings, "Réglages") } },
    ) {
        Text(Days.label(today).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge, color = Jv.Coral)
        Text(greeting(s), style = MaterialTheme.typography.headlineMedium)
        WeekCard(week, s)
    }
}

fun greeting(s: Settings): String {
    val h = LocalTime.now().hour
    return when {
        h < 12 -> s.tone.pick("Bonjour. Qu'est-ce qui te ferait envie, aujourd'hui ?", "Salut. Aujourd'hui, on fait au moins un truc parce que tu le veux.")
        h < 18 -> s.tone.pick("Il reste plein de journée pour un petit « je veux ».", "L'après-midi, c'est parfait pour oser un truc.")
        else -> s.tone.pick("Bonsoir. Même une toute petite chose compte.", "Ce soir, on fait le point. Sans juger.")
    }
}

@Composable
fun WeekCard(week: Int, s: Settings) {
    val sheet = Program.sheet(week.coerceAtLeast(1).let { if (week == 0) 9 else it })
    JvCard(color = Jv.VioletLight, border = null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(if (week in 1..Program.WEEKS) "Semaine $week sur ${Program.WEEKS}" else "Mode libre", Jv.Violet, textColor = androidx.compose.ui.graphics.Color.White)
            Chip(s.mode.label, androidx.compose.ui.graphics.Color.White)
        }
        Text(sheet.title, style = MaterialTheme.typography.titleLarge)
        Text(sheet.goal, style = MaterialTheme.typography.bodyMedium)
    }
}
