package com.discolow.jeveux.robo

import androidx.test.core.app.ApplicationProvider
import com.discolow.jeveux.JeVeuxApp
import com.discolow.jeveux.data.DayStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Le dépôt sur une vraie base Room (en mémoire). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepoTest {
    private val repo get() = ApplicationProvider.getApplicationContext<JeVeuxApp>().repo

    @Test
    fun swapPostponeDone() = runBlocking {
        withContext(Dispatchers.IO) { repo.db.clearAllTables() }
        repo.updateSettings { it.copy(onboarded = true, programStart = 20_000) }
        val d = repo.ensureDay(20_000)
        repo.swap(20_000)
        val s = repo.ensureDay(20_000)
        check(s.challengeId != d.challengeId && s.swaps == 1) { "$d -> $s" }
        repo.notToday(20_000, postpone = true)
        check(repo.ensureDay(20_001).challengeId == s.challengeId)
        repo.accept(20_001, 6)
        repo.done(20_001, 3, "ok")
        val done = repo.ensureDay(20_001)
        check(done.status == DayStatus.FAIT && done.fearBefore == 6 && done.fearAfter == 3) { done.toString() }
        check(repo.ensureDay(20_002).challengeId != done.challengeId)
    }
}
