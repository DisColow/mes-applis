package com.discolow.jeveux.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Edit
import com.discolow.jeveux.ui.vm.TodayViewModel
import com.discolow.jeveux.ui.vm.repoViewModel
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.discolow.jeveux.ui.components.Confetti
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.discolow.jeveux.repo
import com.discolow.jeveux.ui.components.Tile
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
    val repo = LocalContext.current.repo
    val today = Days.today()
    val week = Program.week(s.programStart, today)
    val vm = repoViewModel { TodayViewModel(it) }
    val t by vm.today.collectAsStateWithLifecycle()
    val celebrate by vm.celebrate.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
    JvScaffold(
        "Je veux", back = false,
        actions = { IconButton(onClick = { a.navigate(Routes.SETTINGS) }) { Icon(Icons.Rounded.Settings, "Réglages") } },
    ) {
        Text(Days.label(today).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge, color = Jv.Coral)
        Text(greeting(s), style = MaterialTheme.typography.headlineMedium)
        t?.let { TodayCard(vm, it, s) }
        // Le soir (ou une fois le défi fait) : le bilan d'une ligne.
        if (t != null && (LocalTime.now().hour >= 17 || t?.record?.status == com.discolow.jeveux.data.DayStatus.FAIT)) {
            val note = t?.record?.note
            JvCard(color = Jv.VioletLight, border = null, onClick = { a.navigate(Routes.BILAN) }, padding = 16.dp) {
                Text("Qu'as-tu osé aujourd'hui ?", style = MaterialTheme.typography.titleMedium)
                Text(note ?: "Une ligne, quand tu veux. Touche ici.", style = MaterialTheme.typography.bodyMedium, color = if (note == null) Jv.InkSoft else Jv.Ink)
            }
        }
        // Chaque semaine s'ouvre sur sa fiche (mise en avant en mode approfondi).
        if (week in 1..Program.WEEKS && s.lastSheetWeek < week) {
            JvCard(color = Jv.SunLight, border = null, onClick = { a.navigate(Routes.sheet(week)) }, padding = 16.dp) {
                Text("Nouvelle semaine, nouvelle fiche", style = MaterialTheme.typography.labelLarge, color = Jv.CoralDark)
                Text("Semaine $week · ${Program.sheet(week).title}", style = MaterialTheme.typography.titleLarge)
                Text(if (s.mode == com.discolow.jeveux.data.Mode.APPROFONDI) "3 phrases et un geste. Une minute de lecture." else "3 phrases et un geste, si tu as une minute.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        WeekCard(week, s)
        val firsts by remember { repo.firsts() }.collectAsStateWithLifecycle(emptyList())
        val wishVm = repoViewModel { com.discolow.jeveux.ui.vm.WishesViewModel(it) }
        val wishes by wishVm.wishes.collectAsStateWithLifecycle()
        val nextStep = wishes.firstNotNullOfOrNull { it.next?.text }
        val ilFauts by remember { repo.ilFauts() }.collectAsStateWithLifecycle(emptyList())
        val toDismantle = ilFauts.count { !it.dismantled }
        Tiles(
            listOf(
                TileSpec(
                    Icons.Rounded.Edit, "Mes « il faut »",
                    when {
                        ilFauts.isEmpty() -> "Aucun attrapé pour l'instant"
                        toDismantle > 0 -> "$toDismantle à démonter"
                        else -> "${ilFauts.size} démontés"
                    },
                    Jv.Violet, Jv.VioletLight, Routes.ILFAUTS,
                ),
                TileSpec(
                    Icons.Rounded.AutoAwesome, "Premières fois",
                    if (firsts.isEmpty()) "Des idées pour casser la routine" else "${firsts.size} au compteur",
                    Jv.Turquoise, Jv.TurquoiseLight, Routes.FIRSTS,
                ),
                TileSpec(
                    Icons.Rounded.Stairs, "Grandes envies",
                    nextStep?.let { "Prochaine marche : $it" } ?: "Une envie, découpée en marches",
                    Jv.Violet, Jv.VioletLight, Routes.WISHES,
                ),
                TileSpec(Icons.Rounded.Style, "J'ai le droit", "Une carte pour retourner le cerveau", Jv.Coral, Jv.CoralLight, Routes.RIGHTS),
                TileSpec(Icons.Rounded.Map, "Carte des libertés", "Ce que tu as osé, sans note", Jv.Turquoise, Jv.TurquoiseLight, Routes.FREEDOM),
                TileSpec(
                    Icons.Rounded.Book, "Journal",
                    if (s.journalOn) "Peur prévue, peur réelle" else "Facultatif (coupé)",
                    Jv.Coral, Jv.CoralLight, Routes.JOURNAL,
                ),
            )
        )
    }
    if (celebrate) Confetti(onEnd = vm::celebrated)
    }
}

data class TileSpec(val icon: ImageVector, val title: String, val subtitle: String, val color: Color, val light: Color, val route: String)

/** Les tuiles de l'accueil, deux par ligne. */
@Composable
fun Tiles(tiles: List<TileSpec>) {
    val a = LocalActions.current
    for (row in tiles.chunked(2)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (t in row) Tile(t.icon, t.title, t.subtitle, t.color, t.light, Modifier.weight(1f)) { a.navigate(t.route) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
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
    val a = LocalActions.current
    JvCard(color = Jv.VioletLight, border = null, onClick = { a.navigate(Routes.PROGRAM) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(if (week in 1..Program.WEEKS) "Semaine $week sur ${Program.WEEKS}" else "Mode libre", Jv.Violet, textColor = androidx.compose.ui.graphics.Color.White)
            Chip(s.mode.label, androidx.compose.ui.graphics.Color.White)
        }
        Text(sheet.title, style = MaterialTheme.typography.titleLarge)
        Text(sheet.goal, style = MaterialTheme.typography.bodyMedium)
    }
}
