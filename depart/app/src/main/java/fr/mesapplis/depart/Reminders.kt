package fr.mesapplis.depart

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Rappels du trajet :
 * - « prépare-toi bientôt » (quelques minutes avant) ;
 * - « commence à te préparer » ;
 * - « pars maintenant, marche jusqu'à la voiture » (avec le bouton Guider) ;
 * - deux vérifications du trafic avant le départ : si la route s'allonge ou raccourcit,
 *   les horaires, les rappels et l'agenda sont décalés, et une notification prévient.
 */
object Reminders {
    const val EARLY = 1
    const val PREP = 2
    const val WALK = 3
    const val CHECK1 = 4
    const val CHECK2 = 5

    const val CH_REMIND = "rappels"
    const val CH_TRAFFIC = "trafic"

    fun channels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_REMIND, "Rappels de départ", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Quand commencer à se préparer et quand partir"
        })
        nm.createNotificationChannel(NotificationChannel(CH_TRAFFIC, "Changements de trafic", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Quand l'heure de départ change à cause du trafic"
        })
    }

    /** Heures des rappels d'un trajet (seulement celles à venir). */
    fun times(trip: Trip, s: Settings, now: Long): Map<Int, Long> {
        val p = trip.plan ?: return emptyMap()
        val m = LinkedHashMap<Int, Long>()
        if (s.earlyMin > 0 && trip.prepMin > 0) m[EARLY] = p.prepStart - s.earlyMin * 60_000L
        if (trip.prepMin > 0) m[PREP] = p.prepStart
        m[WALK] = p.walkStart
        if (s.recheck) {
            m[CHECK1] = (m[EARLY] ?: p.prepStart) - 15 * 60_000L
            m[CHECK2] = p.walkStart - 8 * 60_000L
        }
        return m.filterValues { it > now }
    }

    private fun pi(ctx: Context, trip: Trip, type: Int, flags: Int): PendingIntent? {
        val i = Intent(ctx, AlarmReceiver::class.java).setAction("depart.alarm.$type")
            .putExtra("trip", trip.id).putExtra("type", type)
        return PendingIntent.getBroadcast(ctx, (trip.id * 10 + type).toInt(), i, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(ctx: Context, trip: Trip, now: Long = System.currentTimeMillis()) {
        cancel(ctx, trip)
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        for ((type, at) in times(trip, Store(ctx).settings, now)) {
            val p = pi(ctx, trip, type, PendingIntent.FLAG_UPDATE_CURRENT) ?: continue
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
        }
    }

    fun cancel(ctx: Context, trip: Trip) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        for (type in EARLY..CHECK2) pi(ctx, trip, type, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
    }

    fun rescheduleAll(ctx: Context) {
        Trips.cleanup(ctx)
        Store(ctx).trips.forEach { schedule(ctx, it) }
    }

    private fun openTrip(ctx: Context, trip: Trip): PendingIntent = PendingIntent.getActivity(
        ctx, trip.id.toInt(),
        Intent(ctx, MainActivity::class.java).putExtra("trip", trip.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun guide(ctx: Context, trip: Trip): PendingIntent = PendingIntent.getActivity(
        ctx, 100_000 + trip.id.toInt(),
        Intent(ctx, NavActivity::class.java).putExtra("trip", trip.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Texte des notifications (sans Android, pour les tests et les captures). */
    fun text(type: Int, trip: Trip, s: Settings): Pair<String, String> {
        val p = trip.plan!!
        val dest = trip.dest.name.substringBefore(",")
        val traffic = if (p.trafficDelayS >= 60) " (bouchons : +${Planner.duration(p.trafficDelayS)})" else ""
        val costs = buildList {
            if (p.tollCost > 0) add("péages ${Planner.money(p.tollCost)}")
        }.joinToString(", ").let { if (it.isBlank()) "" else " · $it" }
        return when (type) {
            EARLY -> "Dans ${s.earlyMin} min : prépare-toi" to
                "Préparation à ${Planner.time(p.prepStart)}, départ à ${Planner.time(p.walkStart)} pour $dest."
            PREP -> "Commence à te préparer" to
                "Tu pars à ${Planner.time(p.walkStart)} pour $dest : ${trip.prepMin} min pour te préparer."
            else -> (if (trip.walkMin > 0) "C'est l'heure : va à la voiture" else "C'est l'heure de partir") to
                "${if (trip.walkMin > 0) "${trip.walkMin} min de marche, puis " else ""}" +
                "${Planner.duration(p.driveS)} de route$traffic. Arrivée vers ${Planner.time(p.arrival)} à $dest$costs."
        }
    }

    fun notify(ctx: Context, type: Int, trip: Trip) {
        val (title, body) = text(type, trip, Store(ctx).settings)
        val b = Notification.Builder(ctx, CH_REMIND)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(openTrip(ctx, trip))
            .setAutoCancel(true)
        if (type == WALK) b.addAction(Notification.Action.Builder(null, "Guider", guide(ctx, trip)).build())
        ctx.getSystemService(NotificationManager::class.java).notify((trip.id * 10).toInt(), b.build())
    }

    /** Écart (en minutes) entre l'ancien et le nouveau départ, et le texte à afficher. */
    fun trafficChange(old: Plan, new: Plan, dest: String): Pair<Int, String>? {
        val diff = ((old.walkStart - new.walkStart) / 60_000.0).roundToInt()
        if (abs(diff) < 3) return null
        val text = if (diff > 0) "Pars $diff min plus tôt : départ à ${Planner.time(new.walkStart)} pour $dest (route ${Planner.duration(new.driveS)})."
        else "Tu peux partir ${-diff} min plus tard : départ à ${Planner.time(new.walkStart)} pour $dest (route ${Planner.duration(new.driveS)})."
        return diff to text
    }

    fun notifyTraffic(ctx: Context, trip: Trip, text: String, earlier: Boolean) {
        val b = Notification.Builder(ctx, CH_TRAFFIC)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(if (earlier) "Trafic : départ avancé" else "Trafic : départ retardé")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openTrip(ctx, trip))
            .setAutoCancel(true)
        ctx.getSystemService(NotificationManager::class.java).notify((trip.id * 10 + 1).toInt(), b.build())
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Reminders.channels(ctx)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" -> {
                Reminders.rescheduleAll(ctx); return
            }
        }
        val trip = Store(ctx).trip(intent.getLongExtra("trip", -1)) ?: return
        val type = intent.getIntExtra("type", 0)
        if (type == Reminders.CHECK1 || type == Reminders.CHECK2) {
            val pending = goAsync()
            Thread {
                try {
                    val old = trip.plan ?: return@Thread
                    val updated = Trips.compute(ctx, trip)
                    val change = Reminders.trafficChange(old, updated.plan!!, trip.dest.name.substringBefore(","))
                    if (change != null) {
                        val saved = Trips.apply(ctx, updated)
                        Reminders.notifyTraffic(ctx, saved, change.second, change.first > 0)
                    } else {
                        // Petits écarts : on garde les horaires annoncés, sans déranger.
                        Store(ctx).save(updated.copy(plan = updated.plan.copy(
                            prepStart = old.prepStart, walkStart = old.walkStart, driveStart = old.driveStart,
                            arrival = old.arrival), calendarIds = trip.calendarIds))
                    }
                } catch (_: Exception) {
                    // Pas de réseau : les horaires prévus restent valables.
                } finally {
                    pending.finish()
                }
            }.start()
        } else if (trip.plan != null) {
            Reminders.notify(ctx, type, trip)
        }
    }
}
