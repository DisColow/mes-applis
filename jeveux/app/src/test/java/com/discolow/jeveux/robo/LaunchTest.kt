package com.discolow.jeveux.robo

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.discolow.jeveux.JeVeuxApp
import com.discolow.jeveux.domain.Days
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** L'appli démarre et ses parcours principaux fonctionnent (rendus sur PC par Robolectric). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class LaunchTest {
    @get:Rule val rule = createEmptyComposeRule()

    private val repo get() = ApplicationProvider.getApplicationContext<JeVeuxApp>().repo

    @Test
    fun firstLaunchThenHome() {
        launch(onboarded = false)
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Règle ça comme tu veux").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("C'est parti").performScrollTo().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Semaine 1 sur 8").fetchSemanticsNodes().isNotEmpty() }
        runBlocking { check(repo.currentSettings().programStart == Days.today()) }
    }

    private fun waitText(t: String) = try {
        rule.waitUntil(5_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: Throwable) {
        throw AssertionError("« $t » introuvable dans :\n" + rule.onAllNodes(androidx.compose.ui.test.isRoot(), true).printToString(Int.MAX_VALUE).lines().filter { "Text" in it || "Node" in it }.joinToString("\n"), e)
    }


    @Test
    fun captureAndDismantle() {
        launch()
        waitText("Semaine 1")
        rule.onNode(hasText("Il faut…"), true).performClick()
        waitText("vient de passer")
        rule.onNode(hasSetTextAction()).performTextInput("Il faut répondre tout de suite")
        rule.onNode(hasSetTextAction()).performImeAction()
        rule.waitUntil(5_000) { runBlocking { repo.db.ilFaut().list().isNotEmpty() } }
        waitText("Le démonter")
        rule.onNodeWithText("Le démonter").performSemanticsAction(SemanticsActions.OnClick)
        waitText("Qui a dit ça")
        rule.onNodeWithText("Le regard des autres").performClick()
        rule.onNodeWithText("Suivant").performClick()
        waitText("Que se passe-t-il")
        rule.onNodeWithText("Suivant").performClick()
        waitText("Qu'est-ce que je veux")
        rule.onNode(hasSetTextAction()).performTextInput("répondre quand je suis dispo")
        rule.onNodeWithText("Réécrire").performClick()
        waitText("Je choisis de répondre tout de suite.")
        rule.onNodeWithText("Je veux répondre quand je suis dispo.").performClick()
        rule.onNodeWithText("C'est ma phrase").performScrollTo().performClick()
        waitText("Maintenant")
        val saved = runBlocking { repo.db.ilFaut().list().single() }
        check(saved.source == "REGARD" && saved.rewrite == "Je veux répondre quand je suis dispo.") { saved.toString() }
    }
}
