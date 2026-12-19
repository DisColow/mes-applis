package com.discolow.jeveux.notif

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.discolow.jeveux.R
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.repo
import com.discolow.jeveux.ui.MainActivity
import java.util.concurrent.TimeUnit

/**
 * Trois canaux séparés (matin, soir, relance) : chacun peut être coupé à part, dans l'appli ou dans
 * les réglages d'Android. Les rappels sont des tâches WorkManager qui se reprogramment chaque jour.
 */
object Notifs {
    const val MORNING = "matin"
    const val EVENING = "soir"
    const val NUDGE = "relance"
    const val EXTRA_ROUTE = "route"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(MORNING, "Défi du matin", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Le défi du jour, à l'heure choisie." },
                NotificationChannel(EVENING, "Bilan du soir", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "« Qu'as-tu osé aujourd'hui ? »" },
                NotificationChannel(NUDGE, "Relance douce", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Un petit signe après 3 jours sans ouvrir l'appli." },
            )
        )
    }

    /** (Re)programme les rappels selon les réglages. */
    fun schedule(context: Context, s: Settings) {
        val wm = WorkManager.getInstance(context)
        if (s.morningOn && s.onboarded) enqueueDaily<MorningWorker>(wm, MORNING, s.morningMinutes, ExistingWorkPolicy.REPLACE)
        else wm.cancelUniqueWork(MORNING)
        if (s.eveningOn && s.onboarded) enqueueDaily<EveningWorker>(wm, EVENING, s.eveningMinutes, ExistingWorkPolicy.REPLACE)
        else wm.cancelUniqueWork(EVENING)
        if (s.nudgeOn && s.onboarded) {
            wm.enqueueUniquePeriodicWork(
                NUDGE, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<NudgeWorker>(1, TimeUnit.DAYS).setInitialDelay(Days.delayUntil(14 * 60)).build(),
            )
        } else wm.cancelUniqueWork(NUDGE)
    }

    internal inline fun <reified W : CoroutineWorker> enqueueDaily(wm: WorkManager, name: String, minutes: Int, policy: ExistingWorkPolicy) {
        val req = OneTimeWorkRequestBuilder<W>().setInitialDelay(Days.delayUntil(minutes)).build()
        wm.enqueueUniqueWork(name, policy, req)
    }

    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun openIntent(context: Context, route: String, code: Int): PendingIntent {
        val i = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_ROUTE, route)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(context, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /** Sur l'écran verrouillé, seul un texte neutre apparaît : le contenu reste privé. */
    fun post(context: Context, channel: String, id: Int, title: String, text: String, route: String) {
        if (!canNotify(context)) return
        val public = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Je veux")
            .setContentText("Un petit mot t'attend dans l'appli.")
            .build()
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(0xFFFF6B5B.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setContentIntent(openIntent(context, route, id))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
        }
    }
}

/** Matin : le défi du jour. */
class MorningWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = applicationContext.repo
        val s = repo.currentSettings()
        if (s.morningOn) {
            postMorning(applicationContext)
            Notifs.enqueueDaily<MorningWorker>(WorkManager.getInstance(applicationContext), Notifs.MORNING, s.morningMinutes, ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
        return Result.success()
    }
}

/** Envoie la notification du matin (aussi utilisée par « Essayer » dans les réglages). */
suspend fun postMorning(context: Context) {
    val repo = context.repo
    val s = repo.currentSettings()
    val d = repo.ensureDay()
    val c = repo.content.challenge(d.challengeId) ?: return
    repo.refreshWidget()
    Notifs.post(context, Notifs.MORNING, 1, s.tone.pick("Ton défi du jour, si tu veux", "Défi du jour. On y va ?"), c.text(s.tone), "home")
}

fun postEvening(context: Context, s: Settings) = Notifs.post(
    context, Notifs.EVENING, 2,
    "Qu'as-tu osé aujourd'hui ?",
    s.tone.pick(
        "Une ligne suffit. Même « rien », c'est une réponse honnête.",
        "Une ligne. Même un tout petit truc compte. Surtout un petit truc.",
    ),
    "bilan",
)

/** Soir : « Qu'as-tu osé aujourd'hui ? » */
class EveningWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = applicationContext.repo
        val s = repo.currentSettings()
        if (s.eveningOn) {
            postEvening(applicationContext, s)
            Notifs.enqueueDaily<EveningWorker>(WorkManager.getInstance(applicationContext), Notifs.EVENING, s.eveningMinutes, ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
        return Result.success()
    }
}

/** Relance douce après 3 jours sans ouverture, une seule fois par absence. */
class NudgeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = applicationContext.repo
        val s = repo.currentSettings()
        val today = Days.today()
        if (shouldNudge(s, today)) {
            Notifs.post(
                applicationContext, Notifs.NUDGE, 3,
                s.tone.pick("Coucou", "Toujours là ?"),
                s.tone.pick(
                    "Aucune pression. Un défi minuscule t'attend, si l'envie te prend.",
                    "Trois jours de pause, c'est permis. Un défi de 2 minutes pour reprendre ?",
                ),
                "home",
            )
            repo.updateSettings { it.copy(lastNudgeDay = today) }
        }
        return Result.success()
    }

    companion object {
        fun shouldNudge(s: Settings, today: Long): Boolean =
            s.nudgeOn && s.onboarded && s.lastOpenDay > 0 && today - s.lastOpenDay >= 3 && s.lastNudgeDay <= s.lastOpenDay
    }
}
