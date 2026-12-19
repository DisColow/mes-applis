package com.discolow.jeveux.robo

import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.discolow.jeveux.JeVeuxApp
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.ui.LockState
import com.discolow.jeveux.ui.MainActivity
import kotlinx.coroutines.runBlocking

/** Remet l'appli à zéro (réglages et base), puis l'ouvre. */
fun launch(onboarded: Boolean = true, settings: (Settings) -> Settings = { it }): ActivityScenario<MainActivity> {
    val repo = ApplicationProvider.getApplicationContext<JeVeuxApp>().repo
    runBlocking {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { repo.db.clearAllTables() }
        repo.prefs.setPinHash(null)
        repo.updateSettings {
            settings(Settings(onboarded = onboarded, programStart = if (onboarded) Days.today() else 0, lastOpenDay = Days.today()))
        }
    }
    LockState.unlocked = false
    return ActivityScenario.launch(MainActivity::class.java)
}
