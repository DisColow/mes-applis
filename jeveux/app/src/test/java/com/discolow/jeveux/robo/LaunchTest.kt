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
import androidx.compose.ui.test.onNodeWithContentDescription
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

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.tap() = performSemanticsAction(SemanticsActions.OnClick)

    /** Attend qu'une condition sur la base soit vraie, en laissant tourner le fil principal. */
    private fun waitDb(cond: suspend () -> Boolean) = rule.waitUntil(5_000) {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        runBlocking { cond() }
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
        waitDb { repo.db.ilFaut().list().isNotEmpty() }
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

    @Test
    fun dailyChallenge() {
        launch { it.copy(journalOn = true) }
        waitText("Défi du jour")
        val before = runBlocking { repo.db.days().list().single() }
        check(repo.content.challenge(before.challengeId)!!.niveau == 1) { "semaine 1 : niveau 1" }
        rule.onNodeWithText("Un autre").tap()
        try {
            waitDb { repo.db.days().list().single().challengeId != before.challengeId }
        } catch (e: Throwable) {
            throw AssertionError("avant $before, après ${runBlocking { repo.db.days().list() }}", e)
        }
        rule.onNodeWithText("Je le fais").tap()
        waitText("ta peur prévue, de 0 à 10")
        rule.onNodeWithText("7").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Enregistrer").performSemanticsAction(SemanticsActions.OnClick)
        waitText("C'est fait !")
        rule.onNodeWithText("C'est fait !").tap()
        waitText("la peur réelle, sur le moment")
        rule.onNodeWithText("2").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Enregistrer").performSemanticsAction(SemanticsActions.OnClick)
        waitText("surestimé de 5 points")
        val after = runBlocking { repo.db.days().list().single() }
        check(after.status == com.discolow.jeveux.data.DayStatus.FAIT && after.fearBefore == 7 && after.fearAfter == 2) { after.toString() }
    }

    @Test
    fun notTodayKeepsForTomorrow() {
        launch()
        waitText("Défi du jour")
        rule.onNodeWithText("Pas aujourd'hui").tap()
        waitText("Le garder pour demain")
        rule.onNodeWithText("Le garder pour demain").performSemanticsAction(SemanticsActions.OnClick)
        waitText("Gardé pour demain")
        val today = runBlocking { repo.db.days().list().single() }
        val tomorrow = runBlocking { repo.ensureDay(today.day + 1) }
        check(tomorrow.challengeId == today.challengeId)
    }

    @Test
    fun firstTimes() {
        launch()
        waitText("Premières fois")
        rule.onNodeWithText("Premières fois").tap()
        waitText("Besoin d'idées")
        rule.onNode(hasSetTextAction()).performTextInput("Goûté du durian")
        rule.onNodeWithText("Ajouter").tap()
        waitText("première fois notée")
        check(runBlocking { repo.db.firsts().list().single().text } == "Goûté du durian")
    }

    @Test
    fun eveningBilanAndJournal() {
        launch()
        waitText("Défi du jour")
        val day = Days.today()
        runBlocking { repo.accept(day, 8); repo.done(day, 3, "Moins pire que prévu") }
        rule.onNodeWithText("Journal").tap()
        waitText("sous ta peur prévue")
        waitText("Moins pire que prévu")
    }

    @Test
    fun programAndWeeklySheet() {
        launch { it.copy(programStart = Days.today() - 15) }
        waitText("Nouvelle semaine, nouvelle fiche")
        rule.onNodeWithText("Semaine 3 · Premières fois").tap()
        waitText("Le geste")
        waitText("la mémoire ne garde que ce qui est nouveau")
        rule.onNodeWithText("Ouvrir les premières fois").tap()
        waitText("Besoin d'idées")
        check(runBlocking { repo.currentSettings().lastSheetWeek } == 3)
    }

    @Test
    fun helpReachableEverywhere() {
        launch(onboarded = false)
        waitText("Règle ça comme tu veux")
        rule.onNodeWithText("Besoin d'en parler ? Cette appli n'est pas un soin.").tap()
        waitText("Appeler le 3114")
        rule.onNodeWithText("← Fermer").tap()
        waitText("Règle ça comme tu veux")
        rule.onNodeWithText("C'est parti").tap()
        waitText("Semaine 1")
        rule.onNodeWithContentDescription("Besoin d'en parler ?").tap()
        waitText("numéro national de prévention du suicide")
    }
}
