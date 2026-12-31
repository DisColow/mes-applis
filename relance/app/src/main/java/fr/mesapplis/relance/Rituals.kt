package fr.mesapplis.relance

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Les rendez-vous réguliers avec soi-même :
 *  - le bilan du soir (ce qui a été fait, un geste par tâche restante, 3 priorités pour demain) ;
 *  - la revue du dimanche (les tâches sans date, une par une) ;
 *  - l'escalade : une tâche en retard depuis longtemps passe en plein écran, une fois par jour.
 */
object Rituals {
    const val CH_RITUAL = "rituels"
    const val ID_EVENING = 7
    const val ID_WEEKLY = 8
    const val ID_ESCALATE = 9

    /** On réinsiste toutes les 45 min sur le bilan du soir, pendant 2 h 15 au plus. */
    private const val EVENING_EVERY = 45 * 60_000L
    private const val EVENING_WINDOW = 135 * 60_000L
    /** Revue du dimanche : toutes les 2 h, pendant 6 h au plus. */
    private const val WEEKLY_EVERY = 2 * 3600_000L
    private const val WEEKLY_WINDOW = 6 * 3600_000L

    fun eveningAt(prefs: Prefs): LocalTime = Logic.parseTime(prefs.eveningAt, LocalTime.of(20, 30))
    fun weeklyAt(prefs: Prefs): LocalTime = Logic.parseTime(prefs.weeklyAt, LocalTime.of(18, 0))

    fun eveningDue(prefs: Prefs, now: LocalDateTime = LocalDateTime.now()) =
        prefs.eveningEnabled && Logic.eveningDue(now, eveningAt(prefs), prefs.eveningDoneDay)

    /** Bilan obligatoire et pas encore fait ce soir (jusqu'à minuit). */
    fun eveningPending(ctx: Context, now: LocalDateTime = LocalDateTime.now()): Boolean {
        val prefs = Prefs(ctx)
        return prefs.eveningForced && eveningDue(prefs, now)
    }

    /** Revue obligatoire et pas encore faite (le jour de la revue, jusqu'à minuit). */
    fun weeklyPending(ctx: Context, now: LocalDateTime = LocalDateTime.now()): Boolean {
        val prefs = Prefs(ctx)
        return prefs.weeklyForced && weeklyDue(prefs, now)
    }

    fun weeklyIntent(ctx: Context) = Intent(ctx, WeekActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION or
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)

    /** Comme [showEvening], pour la revue du dimanche. */
    fun showWeekly(ctx: Context, now: Long = System.currentTimeMillis()) {
        val prefs = Prefs(ctx)
        if (!weeklyPending(ctx) || Morning.inCall(ctx)) return
        if (CalendarRepo.busyWith(ctx, now, CalendarRepo.watchedIds(ctx, prefs)) != null) return
        prefs.weeklyLastNotif = now
        if (Morning.canOverlay(ctx) && runCatching { ctx.startActivity(weeklyIntent(ctx)) }.isSuccess) return
        val pi = PendingIntent.getActivity(ctx, ID_WEEKLY, weeklyIntent(ctx),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        ctx.getSystemService(NotificationManager::class.java).notify(ID_WEEKLY, Notification.Builder(ctx, CH_RITUAL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("🗓️ Ta revue du dimanche")
            .setContentText("Touche pour voir ta semaine à venir et trier tes tâches sans date.")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setOngoing(true)
            .build())
    }

    /** Le prochain rituel obligatoire à afficher (la revue passe avant le bilan du soir). */
    fun showPending(ctx: Context) {
        if (weeklyPending(ctx)) showWeekly(ctx) else showEvening(ctx)
    }

    fun eveningIntent(ctx: Context) = Intent(ctx, EveningActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION or
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)

    /**
     * Ouvre le bilan du soir en plein écran, comme le point du matin : directement avec l'autorisation
     * « par-dessus les autres applis », sinon par une notification plein écran.
     * Jamais pendant un appel ni pendant un événement de l'agenda.
     */
    fun showEvening(ctx: Context, now: Long = System.currentTimeMillis()) {
        val prefs = Prefs(ctx)
        if (!eveningPending(ctx) || Morning.inCall(ctx)) return
        if (CalendarRepo.busyWith(ctx, now, CalendarRepo.watchedIds(ctx, prefs)) != null) return
        prefs.eveningLastNotif = now
        if (Morning.canOverlay(ctx) && runCatching { ctx.startActivity(eveningIntent(ctx)) }.isSuccess) return
        val pi = PendingIntent.getActivity(ctx, ID_EVENING, eveningIntent(ctx),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        ctx.getSystemService(NotificationManager::class.java).notify(ID_EVENING, Notification.Builder(ctx, CH_RITUAL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("🌙 Ton bilan du soir")
            .setContentText("Touche pour boucler ta journée et choisir tes priorités de demain.")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setOngoing(true)
            .build())
    }

    fun weeklyDue(prefs: Prefs, now: LocalDateTime = LocalDateTime.now()) =
        prefs.weeklyEnabled && Logic.weeklyDue(now, prefs.weeklyDay, weeklyAt(prefs), prefs.weeklyDoneWeek)

    fun createChannel(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CH_RITUAL, "Bilan du soir, revue du dimanche, escalade",
                NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Tes rendez-vous avec toi-même, et les tâches en retard depuis longtemps"
            })
    }

    private fun millis(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Prévient pour le bilan du soir et la revue du dimanche quand c'est l'heure et que l'agenda est libre. */
    fun check(ctx: Context, now: Long = System.currentTimeMillis()) {
        val prefs = Prefs(ctx)
        val local = java.time.Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDateTime()
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!eveningDue(prefs, local)) nm.cancel(ID_EVENING)
        if (!weeklyDue(prefs, local)) nm.cancel(ID_WEEKLY)
        if (Morning.inCall(ctx)) return
        if (CalendarRepo.busyWith(ctx, now, CalendarRepo.watchedIds(ctx, prefs)) != null) return

        if (weeklyPending(ctx, local)) {
            // Obligatoire : elle s'ouvre à l'heure, puis revient toutes les 45 min (et à chaque déverrouillage).
            // Le bilan du soir attend qu'elle soit faite.
            val last = prefs.weeklyLastNotif
            val start = millis(local.toLocalDate().atTime(weeklyAt(prefs)))
            if (last < start || now - last >= EVENING_EVERY) showWeekly(ctx, now)
        } else if (eveningPending(ctx, local)) {
            // Obligatoire : il s'ouvre à l'heure, puis revient toutes les 45 min (et à chaque déverrouillage).
            val last = prefs.eveningLastNotif
            val start = millis(local.toLocalDate().atTime(eveningAt(prefs)))
            if (last < start || now - last >= EVENING_EVERY) showEvening(ctx, now)
        } else if (eveningDue(prefs, local)) {
            val start = millis(local.toLocalDate().atTime(eveningAt(prefs)))
            val last = prefs.eveningLastNotif
            if ((last < start || now - last >= EVENING_EVERY) && now - start <= EVENING_WINDOW) {
                notify(ctx, ID_EVENING, "🌙 Ton bilan du soir",
                    "2 minutes pour boucler ta journée et choisir tes 3 priorités de demain.",
                    Intent(ctx, EveningActivity::class.java))
                prefs.eveningLastNotif = now
            }
        }
        if (weeklyDue(prefs, local) && !weeklyPending(ctx, local)) {
            val start = millis(local.toLocalDate().atTime(weeklyAt(prefs)))
            val last = prefs.weeklyLastNotif
            if ((last < start || now - last >= WEEKLY_EVERY) && now - start <= WEEKLY_WINDOW) {
                val tasks = Checks.inChosenLists(prefs, prefs.cachedTasks())
                val n = tasks.count { it.due == null }
                val today = local.toLocalDate()
                val week = tasks.count { it.due != null && it.due.isAfter(today) && !it.due.isAfter(today.plusDays(7)) }
                notify(ctx, ID_WEEKLY, "🗓️ Ta revue du dimanche",
                    "Ta semaine à venir ($week tâche${if (week > 1) "s" else ""}) d'un coup d'œil" +
                        (if (n > 0) ", puis $n tâche${if (n > 1) "s" else ""} sans date à trier." else "."),
                    Intent(ctx, WeekActivity::class.java))
                prefs.weeklyLastNotif = now
            }
        }
    }

    /** Prochains moments où un rituel peut sonner (pour le réveil programmé). */
    fun nextTimes(ctx: Context, now: Long): List<Long> {
        val prefs = Prefs(ctx)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val out = mutableListOf<Long>()
        if (prefs.eveningEnabled) {
            val t = millis(today.atTime(eveningAt(prefs)))
            out += if (t > now) t else millis(today.plusDays(1).atTime(eveningAt(prefs)))
            if (prefs.eveningLastNotif >= t) out += prefs.eveningLastNotif + EVENING_EVERY
        }
        if (prefs.weeklyEnabled) {
            var d = today
            while (d.dayOfWeek.value != prefs.weeklyDay || millis(d.atTime(weeklyAt(prefs))) <= now) {
                if (d == today && d.dayOfWeek.value == prefs.weeklyDay &&
                    prefs.weeklyLastNotif >= millis(d.atTime(weeklyAt(prefs)))) out += prefs.weeklyLastNotif + (if (prefs.weeklyForced) EVENING_EVERY else WEEKLY_EVERY)
                d = d.plusDays(1)
            }
            out += millis(d.atTime(weeklyAt(prefs)))
        }
        return out.filter { it > now }
    }

    private fun notify(ctx: Context, id: Int, title: String, text: String, open: Intent) {
        val pi = PendingIntent.getActivity(ctx, id, open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        ctx.getSystemService(NotificationManager::class.java).notify(id, Notification.Builder(ctx, CH_RITUAL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(pi)
            .addAction(Notification.Action.Builder(null, "Ouvrir", pi).build())
            .build())
    }

    // ---------------------------------------------------------------- Escalade

    /** Tâches en retard depuis assez longtemps pour passer en plein écran (hors tâches calées dans l'agenda). */
    fun escalationCandidates(prefs: Prefs, tasks: List<GTask>, today: LocalDate = LocalDate.now()): List<GTask> =
        Checks.inChosenLists(prefs, tasks)
            .filter { it.due != null && Logic.daysLate(it.due, today) >= prefs.escalateDays && prefs.plannedSlot(it.id) == null }
            .sortedBy { it.due }

    /**
     * Au plus une fois par jour, à une heure de relance : les vieilles tâches en retard en plein écran.
     * Comme le point du matin : ouvert avec FLAG_ACTIVITY_NO_USER_ACTION, jamais pendant un appel,
     * et il ne revient pas tout seul si on le quitte (pas de bras de fer avec Impulsions).
     */
    fun escalate(ctx: Context, tasks: List<GTask>) {
        val prefs = Prefs(ctx)
        val today = LocalDate.now()
        if (!prefs.escalateEnabled || prefs.escalateShownDay == today.toEpochDay()) return
        if (escalationCandidates(prefs, tasks, today).isEmpty() || Morning.inCall(ctx)) return
        prefs.escalateShownDay = today.toEpochDay()
        val intent = Intent(ctx, EscalationActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        if (Morning.canOverlay(ctx) && runCatching { ctx.startActivity(intent) }.isSuccess) return
        val pi = PendingIntent.getActivity(ctx, ID_ESCALATE, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        ctx.getSystemService(NotificationManager::class.java).notify(ID_ESCALATE, Notification.Builder(ctx, CH_RITUAL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("⏰ Des tâches traînent depuis plus de ${prefs.escalateDays} jours")
            .setContentText("Touche pour les régler une par une.")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build())
    }
}
