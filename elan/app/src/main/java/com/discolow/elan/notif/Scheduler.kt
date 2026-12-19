package com.discolow.elan.notif

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.discolow.elan.R
import com.discolow.elan.data.Pools
import com.discolow.elan.data.Program
import com.discolow.elan.data.Store
import com.discolow.elan.ui.MainActivity
import java.util.Calendar
import kotlin.random.Random

/** Calcul des heures des rappels (sans Android, pour pouvoir le tester). */
object Times {
    /** Début de la fenêtre des questions surprises : 10 h ; fin : 20 h 30. */
    const val NUDGE_START = 10 * 60
    const val NUDGE_END = 20 * 60 + 30

    /** L'instant [minutes] après minuit, le jour [day] (jours depuis 1970, heure locale). */
    fun at(day: Long, minutes: Int): Long {
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { timeInMillis = day * 86_400_000L }
        return Calendar.getInstance().apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), minutes / 60, minutes % 60, 0)
        }.timeInMillis
    }

    /** Prochain rappel quotidien à [minutes] après minuit, strictement après [now]. */
    fun nextDaily(now: Long, minutes: Int): Long {
        val today = Store.today(now)
        val t = at(today, minutes)
        return if (t > now) t else at(today + 1, minutes)
    }

    /**
     * Heures des questions surprises d'un jour : la fenêtre est coupée en [count] parts égales,
     * une heure tirée au hasard dans chacune (toujours la même pour un jour donné).
     */
    fun nudgeMinutes(day: Long, count: Int): List<Int> {
        if (count <= 0) return emptyList()
        val len = (NUDGE_END - NUDGE_START) / count
        return (0 until count).map { i ->
            NUDGE_START + i * len + Random(day * 31 + i).nextInt(len.coerceAtLeast(1))
        }
    }

    /** Prochaine question surprise après [now], ou null s'il n'y en a pas. */
    fun nextNudge(now: Long, count: Int): Long? {
        if (count <= 0) return null
        val today = Store.today(now)
        for (d in today..today + 1) for (m in nudgeMinutes(d, count)) {
            val t = at(d, m)
            if (t > now) return t
        }
        return null
    }
}

/** Programme les rappels et affiche les notifications. */
object Scheduler {
    const val DAILY = "com.discolow.elan.DAILY"
    const val NUDGE = "com.discolow.elan.NUDGE"
    const val CH_DAY = "defi"
    const val CH_NUDGE = "questions"
    const val EXTRA_OPEN = "open"

    fun channels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_DAY, "Défi du jour", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Le matin, le défi du jour du programme."
        })
        nm.createNotificationChannel(NotificationChannel(CH_NUDGE, "Questions surprises", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Quelques questions dans la journée, à des heures imprévues, pour sortir du pilote automatique."
        })
    }

    private fun pending(ctx: Context, action: String, code: Int) = PendingIntent.getBroadcast(
        ctx, code, Intent(ctx, AlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** (Re)programme les deux rappels selon les réglages. */
    fun schedule(ctx: Context, now: Long = System.currentTimeMillis()) {
        val store = Store(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val daily = pending(ctx, DAILY, 1)
        val nudge = pending(ctx, NUDGE, 2)
        am.cancel(daily)
        am.cancel(nudge)
        if (!store.onboarded) return
        if (store.reminderOn) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Times.nextDaily(now, store.reminderMinutes), daily)
        Times.nextNudge(now, store.nudges)?.let { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, it, nudge) }
    }

    private fun open(ctx: Context, what: String, code: Int) = PendingIntent.getActivity(
        ctx, code, Intent(ctx, MainActivity::class.java).putExtra(EXTRA_OPEN, what).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Notification du défi du jour (null s'il n'y a pas de jour ouvert). */
    fun dailyNotification(ctx: Context): Notification? {
        val n = Program.current(Store(ctx).states()) ?: return null
        val d = Program.day(n)
        return Notification.Builder(ctx, CH_DAY)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(0xFFF0645A.toInt())
            .setContentTitle("Jour $n · ${d.title}")
            .setContentText(d.defi)
            .setStyle(Notification.BigTextStyle().bigText(d.defi + "\n\nRien d'obligatoire : c'est toi qui choisis."))
            .setContentIntent(open(ctx, "day", 10))
            .setAutoCancel(true)
            .build()
    }

    fun nudgeNotification(ctx: Context, text: String): Notification = Notification.Builder(ctx, CH_NUDGE)
        .setSmallIcon(R.drawable.ic_notif)
        .setColor(0xFF8B5CF6.toInt())
        .setContentTitle("Élan")
        .setContentText(text)
        .setStyle(Notification.BigTextStyle().bigText(text))
        .setContentIntent(open(ctx, if ("dé" in text) "dice" else "home", 11))
        .setAutoCancel(true)
        .build()

    fun canNotify(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Scheduler.channels(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val store = Store(ctx)
        if (Scheduler.canNotify(ctx) && store.onboarded) when (intent.action) {
            Scheduler.DAILY -> if (store.reminderOn) Scheduler.dailyNotification(ctx)?.let { nm.notify(1, it) }
            Scheduler.NUDGE -> if (store.nudges > 0) nm.notify(2, Scheduler.nudgeNotification(ctx, Pools.nudges.random()))
        }
        // Prochain rappel (et après un redémarrage, une mise à jour ou un changement d'heure).
        Scheduler.schedule(ctx)
    }
}
