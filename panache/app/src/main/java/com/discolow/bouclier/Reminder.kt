package com.discolow.bouclier

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.discolow.bouclier.data.Memory
import com.discolow.bouclier.data.Store
import com.discolow.bouclier.ui.MainActivity
import java.time.LocalDate
import java.util.Calendar

/**
 * Le rappel quotidien du parcours mémoire (facultatif, désactivé au départ).
 * Une alarme « approximative » chaque jour à l'heure choisie : pas besoin d'autorisation d'alarme exacte.
 * La notification ne s'affiche que s'il y a des cartes à revoir.
 */
object Reminder {
    private const val CHANNEL = "revision"
    private const val ID = 7

    fun today(): Long = LocalDate.now().toEpochDay()

    /** Programme (ou annule, si l'heure vaut -1) le rappel. */
    fun schedule(ctx: Context, hour: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, ReminderReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.cancel(pi)
        if (hour < 0) return
        val at = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, at.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }

    /** Le texte du rappel pour [due] cartes. */
    fun text(due: Int) = "$due carte${if (due > 1) "s" else ""} à revoir, environ ${Memory.minutes(due)} min. Quelques minutes par jour suffisent pour retenir."

    /** Affiche la notification s'il y a des cartes à revoir. */
    fun notifyIfDue(ctx: Context) {
        val store = Store(ctx)
        if (store.reminderHour < 0) return
        val due = Memory.daily(store.cards, today(), store.memLimit).size
        if (due == 0) return
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Révision du jour", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Un rappel par jour, seulement s'il y a des cartes à revoir dans le parcours mémoire."
        })
        val open = PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java).setAction(MainActivity.ACTION_MEMOIRE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Révision du jour")
            .setContentText(text(due))
            .setStyle(Notification.BigTextStyle().bigText(text(due)))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(ID, n)
    }
}

/** Reçoit l'alarme quotidienne, et reprogramme le rappel après un redémarrage du téléphone. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminder.schedule(ctx, Store(ctx).reminderHour)
        else Reminder.notifyIfDue(ctx)
    }
}
