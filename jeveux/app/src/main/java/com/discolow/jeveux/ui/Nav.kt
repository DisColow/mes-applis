package com.discolow.jeveux.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.discolow.jeveux.data.Settings
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.discolow.jeveux.ui.screens.BilanScreen
import com.discolow.jeveux.ui.screens.DismantleScreen
import com.discolow.jeveux.ui.screens.JournalScreen
import com.discolow.jeveux.ui.screens.ProgramScreen
import com.discolow.jeveux.ui.screens.FreedomScreen
import com.discolow.jeveux.ui.screens.RightsScreen
import com.discolow.jeveux.ui.screens.WishScreen
import com.discolow.jeveux.ui.screens.WishesScreen
import com.discolow.jeveux.ui.screens.SheetScreen
import com.discolow.jeveux.ui.screens.FirstsScreen
import com.discolow.jeveux.ui.screens.HomeScreen
import com.discolow.jeveux.ui.screens.IlFautsScreen
import com.discolow.jeveux.ui.screens.SettingsScreen
import com.discolow.jeveux.ui.screens.TalkScreen

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val TALK = "talk"
    const val CAPTURE = "capture"
    const val ILFAUTS = "ilfauts"
    const val FIRSTS = "firsts"
    const val BILAN = "bilan"
    const val JOURNAL = "journal"
    const val PROGRAM = "program"
    const val SHEET = "sheet/{week}"
    fun sheet(week: Int) = "sheet/$week"
    const val WISHES = "wishes"
    const val WISH = "wish/{id}"
    fun wish(id: Long) = "wish/$id"
    const val RIGHTS = "rights"
    const val FREEDOM = "freedom"
    const val DISMANTLE = "dismantle/{id}"
    fun dismantle(id: Long) = "dismantle/$id"
}

@Composable
fun JvNavHost(nav: NavHostController, s: Settings) {
    NavHost(
        nav, startDestination = Routes.HOME,
        enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
    ) {
        composable(Routes.HOME) { HomeScreen(s) }
        composable(Routes.SETTINGS) { SettingsScreen(s) }
        composable(Routes.TALK) { TalkScreen() }
        composable(Routes.ILFAUTS) { IlFautsScreen(s) }
        composable(Routes.FIRSTS) { FirstsScreen(s) }
        composable(Routes.BILAN) { BilanScreen(s) }
        composable(Routes.JOURNAL) { JournalScreen(s) }
        composable(Routes.PROGRAM) { ProgramScreen(s) }
        composable(Routes.WISHES) { WishesScreen(s) }
        composable(Routes.WISH, listOf(navArgument("id") { type = NavType.LongType })) { WishScreen(it.arguments?.getLong("id") ?: 0, s) }
        composable(Routes.RIGHTS) { RightsScreen(s) }
        composable(Routes.FREEDOM) { FreedomScreen(s) }
        composable(Routes.SHEET, listOf(navArgument("week") { type = NavType.IntType })) {
            SheetScreen(it.arguments?.getInt("week") ?: 1, s)
        }
        composable(Routes.DISMANTLE, listOf(navArgument("id") { type = NavType.LongType })) {
            DismantleScreen(it.arguments?.getLong("id") ?: 0, s)
        }
    }
}
