package com.discolow.jeveux.robo

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import com.discolow.jeveux.JeVeuxApp
import com.discolow.jeveux.widget.JeVeuxWidget
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** V2 : grandes envies en marches, cartes « J'ai le droit », carte des libertés, widget. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class V2Test {
    @get:Rule val rule = createEmptyComposeRule()

    private val repo get() = ApplicationProvider.getApplicationContext<JeVeuxApp>().repo

    private fun waitDb(cond: suspend () -> Boolean) = rule.waitUntil(5_000) {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        runBlocking { cond() }
    }

    private fun waitText(t: String) = try {
        rule.waitUntil(5_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: Throwable) {
        throw AssertionError("« $t » introuvable dans :\n" + rule.onAllNodes(androidx.compose.ui.test.isRoot(), true).printToString(Int.MAX_VALUE).lines().filter { "Text" in it }.joinToString("\n"), e)
    }

    private fun open(tile: String) {
        launch()
        waitText("Semaine 1")
        rule.onNodeWithText(tile).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    }

    @Test
    fun wishInSteps() {
        open("Grandes envies")
        waitText("Privé")
        rule.onNode(hasSetTextAction()).performTextInput("Chanter en public")
        rule.onNodeWithText("Poser cette envie").performClick()
        waitText("Marche 1 : la plus facile")
        for (st in listOf("Chanter seul·e sous la douche", "Chanter devant une personne", "Scène ouverte")) {
            rule.onNode(hasSetTextAction()).performTextInput(st)
            rule.onNodeWithText("Ajouter la marche").performScrollTo().performClick()
            waitDb { repo.db.wishes().listSteps().any { it.text == st } }
        }
        waitText("La prochaine marche")
        rule.onNodeWithText("Marche franchie").performClick()
        waitDb { repo.db.wishes().listSteps().count { it.doneAt != null } == 1 }
        waitText("Chanter devant une personne")
    }

    @Test
    fun rightsCards() {
        open("J'ai le droit")
        waitText("Tire une carte")
        rule.onNode(hasSetTextAction()).performTextInput("partir avant la fin")
        rule.onNodeWithText("Ajouter au paquet").performScrollTo().performClick()
        waitDb { repo.db.rights().list().isNotEmpty() }
        check(runBlocking { repo.db.rights().list() }.single().text == "J'ai le droit de partir avant la fin.")
        rule.onNodeWithText("Une autre carte").performClick()
    }

    @Test
    fun freedomMapAndWidget() {
        open("Carte des libertés")
        waitText("La carte est encore blanche")
        runBlocking { JeVeuxWidget.refresh(ApplicationProvider.getApplicationContext()) }
    }
}
