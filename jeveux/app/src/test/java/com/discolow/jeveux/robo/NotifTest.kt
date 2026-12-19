package com.discolow.jeveux.robo

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.discolow.jeveux.JeVeuxApp
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.notif.Notifs
import com.discolow.jeveux.notif.postEvening
import com.discolow.jeveux.notif.postMorning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotifTest {
    private val app get() = ApplicationProvider.getApplicationContext<JeVeuxApp>()

    @Test
    fun morningAndEveningNotifications() = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        withContext(Dispatchers.IO) { app.repo.db.clearAllTables() }
        app.repo.updateSettings { Settings(onboarded = true, programStart = Days.today()) }
        postMorning(app)
        postEvening(app, app.repo.currentSettings())
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = shadowOf(nm).allNotifications
        assertEquals(2, posted.size)
        val morning = posted.first { it.channelId == Notifs.MORNING }
        val challenge = app.repo.content.challenge(app.repo.ensureDay().challengeId)!!
        assertEquals(challenge.doux, shadowOf(morning).contentText)
        assertTrue(posted.any { it.channelId == Notifs.EVENING && shadowOf(it).contentTitle == "Qu'as-tu osé aujourd'hui ?" })
        // Trois canaux séparés, réglables à part dans Android.
        assertEquals(setOf("matin", "soir", "relance"), nm.notificationChannels.map { it.id }.toSet())
    }

    @Test
    fun schedulingFollowsSettings() {
        val wm = WorkManager.getInstance(app)
        Notifs.schedule(app, Settings(onboarded = true, morningOn = true, eveningOn = false))
        fun state(n: String) = wm.getWorkInfosForUniqueWork(n).get().firstOrNull()?.state
        assertEquals(WorkInfo.State.ENQUEUED, state(Notifs.MORNING))
        assertTrue(state(Notifs.EVENING) == null || state(Notifs.EVENING) == WorkInfo.State.CANCELLED)
        assertEquals(WorkInfo.State.ENQUEUED, state(Notifs.NUDGE))
    }
}
