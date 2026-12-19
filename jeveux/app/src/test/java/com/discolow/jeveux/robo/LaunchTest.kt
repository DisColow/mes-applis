package com.discolow.jeveux.robo

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.discolow.jeveux.JeVeuxApp
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.ui.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** L'appli démarre : premier lancement, puis accueil. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class LaunchTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val repo get() = ApplicationProvider.getApplicationContext<JeVeuxApp>().repo

    @Test
    fun firstLaunchThenHome() {
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Règle ça comme tu veux").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("C'est parti").performScrollTo().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Semaine 1 sur 8").fetchSemanticsNodes().isNotEmpty() }
        runBlocking { check(repo.currentSettings().programStart == Days.today()) }
    }
}
