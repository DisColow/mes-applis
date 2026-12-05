package fr.mesapplis.relance

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Toutes les notifications de l'appli. */
object Notifier {
    const val CH_EVENTS = "events"
    const val CH_TASKS = "tasks_v2"
    const val CH_INFO = "info"
    private const val GROUP_TASKS = "fr.mesapplis.relance.TASKS"
    private const val GROUP_EVENTS = "fr.mesapplis.relance.EVENTS"
    private const val ID_EVENTS_SUMMARY = 5
    private const val ID_TASKS_SUMMARY = 1
    private const val ID_AUTH = 3
    private const val ID_INFO = 4

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_EVENTS, "Bilan après un événement",
            NotificationManager.IMPORTANCE_HIGH).apply {
            description = "« As-tu fait ce que tu avais à faire ? » à la fin de chaque événement"
        })
        nm.deleteNotificationChannel("tasks")
        nm.createNotificationChannel(NotificationChannel(CH_TASKS, "Relances de tâches",
            NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Une notification par tâche : en retard, du jour, à venir et sans date"
        })
        nm.createNotificationChannel(NotificationChannel(CH_INFO, "Informations",
            NotificationManager.IMPORTANCE_LOW))
    }

    private fun nm(ctx: Context) = ctx.getSystemService(NotificationManager::class.java)

    fun eventNotifId(key: String) = 1000 + (key.hashCode() and 0x3fffffff)
    fun taskNotifId(taskId: String) = 1000 + ("t:$taskId".hashCode() and 0x3fffffff)

    private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(ctx: Context, label: String, intent: Intent, notifId: Int): Notification.Action {
        intent.setClass(ctx, ActionReceiver::class.java).putExtra(ActionReceiver.EXTRA_NOTIF_ID, notifId)
        val requestCode = (intent.action + notifId).hashCode()
        val pi = PendingIntent.getBroadcast(ctx, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return Notification.Action.Builder(null, label, pi).build()
    }

    // ---------- Après un événement ----------

    /**
     * Pose une ou plusieurs questions. Dès qu'il y en a plusieurs à l'écran, elles sont rangées
     * dans un seul paquet qui ne sonne qu'une fois.
     */
    fun askEvents(ctx: Context, questions: List<Question>) {
        if (questions.isEmpty()) return
        val nm = nm(ctx)
        val newIds = questions.map { eventNotifId(it.key) }.toSet()
        val others = nm.activeNotifications.filter {
            it.notification.channelId == CH_EVENTS && it.id != ID_EVENTS_SUMMARY && it.id !in newIds
        }
        val grouped = others.size + questions.size >= 2
        if (grouped) {
            // Les questions déjà affichées rejoignent le paquet, sans sonner à nouveau.
            others.forEach {
                val b = Notification.Builder.recoverBuilder(ctx, it.notification)
                    .setGroup(GROUP_EVENTS).setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
                    .setOnlyAlertOnce(true)
                nm.notify(it.id, b.build())
            }
        }
        questions.forEach { nm.notify(eventNotifId(it.key), eventNotif(ctx, it, grouped)) }
        if (grouped) {
            val titles = others.mapNotNull { it.notification.extras.getCharSequence(Notification.EXTRA_TITLE) } +
                questions.map { "✔︎ ${it.title} ?" }
            val count = titles.size
            val style = Notification.InboxStyle().setBigContentTitle("$count bilans à faire")
            titles.take(6).forEach { style.addLine(it) }
            nm.notify(ID_EVENTS_SUMMARY, Notification.Builder(ctx, CH_EVENTS)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle("$count bilans à faire")
                .setContentText("As-tu fait ce que tu avais à faire ?")
                .setStyle(style)
                .setGroup(GROUP_EVENTS).setGroupSummary(true)
                .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
                .setContentIntent(openApp(ctx))
                .setAutoCancel(true)
                .build())
        }
    }

    /** Notifications posées depuis [since]. */
    fun recentIds(ctx: Context, since: Long): Set<Int> =
        nm(ctx).activeNotifications.filter { it.postTime >= since }.map { it.id }.toSet()

    /** Repose des questions déjà affichées en les faisant sonner à nouveau. */
    fun reaskEvents(ctx: Context, questions: List<Question>) {
        if (questions.isEmpty()) return
        val nm = nm(ctx)
        questions.forEach { nm.cancel(eventNotifId(it.key)) }
        nm.cancel(ID_EVENTS_SUMMARY)
        askEvents(ctx, questions)
    }

    private fun eventNotif(ctx: Context, q: Question, grouped: Boolean): Notification {
        val id = eventNotifId(q.key)
        val ended = Logic.dayTime(Instant.ofEpochMilli(q.end).atZone(ZoneId.systemDefault()).toLocalDateTime())
        val big = buildString {
            append("As-tu fait ce que tu avais à faire ?")
            if (q.description.isNotEmpty()) append("\n\n").append(q.description.take(600))
            append("\n\nTerminé ").append(ended)
        }
        val prefs = Prefs(ctx)
        val notDoneLabel = if (prefs.tasksConnected && prefs.createTaskWhenNotDone) "Pas fait → tâche" else "Pas fait"
        val b = Notification.Builder(ctx, CH_EVENTS)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("✔︎ ${q.title} ?")
            .setContentText("As-tu fait ce que tu avais à faire ?")
            .setStyle(Notification.BigTextStyle().bigText(big))
            .setContentIntent(openApp(ctx))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setWhen(q.end).setShowWhen(true)
            .setOnlyAlertOnce(true)
            .addAction(action(ctx, "C'est fait", ActionReceiver.eventIntent(ActionReceiver.EVENT_DONE, q), id))
            .addAction(action(ctx, notDoneLabel, ActionReceiver.eventIntent(ActionReceiver.EVENT_NOT_DONE, q), id))
            .addAction(action(ctx, "Dans 1 h", ActionReceiver.eventIntent(ActionReceiver.EVENT_SNOOZE, q), id))
        if (grouped) b.setGroup(GROUP_EVENTS).setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
        return b.build()
    }

    /** Retire le résumé d'un paquet quand il ne reste plus qu'une notification (ou aucune) dedans. */
    fun tidyGroups(ctx: Context) {
        val nm = nm(ctx)
        val active = nm.activeNotifications
        val events = active.count { it.notification.channelId == CH_EVENTS && it.id != ID_EVENTS_SUMMARY }
        if (events < 2) nm.cancel(ID_EVENTS_SUMMARY)
        val tasks = active.count { it.notification.channelId == CH_TASKS && it.id != ID_TASKS_SUMMARY }
        if (tasks == 0) nm.cancel(ID_TASKS_SUMMARY)
    }

    // ---------- Relance des tâches ----------

    /** Efface les anciennes relances de tâches (certaines ont pu être faites entre-temps). */
    fun clearTaskNotifs(ctx: Context) {
        val nm = nm(ctx)
        nm.activeNotifications.filter { it.notification.channelId == CH_TASKS }.forEach { nm.cancel(it.id) }
    }

    /**
     * Une notification par tâche, avec ses boutons. Les notifications sont reposées (donc refont
     * sonner et s'afficher en haut de l'écran) même si elles étaient encore là.
     * [replaceAll] : relance complète (on efface d'abord toutes les anciennes) ;
     * sinon on ne repose que [tasks] (insistance sur les tâches en retard et du jour).
     */
    fun remindTasks(ctx: Context, tasks: List<GTask>, replaceAll: Boolean, hidden: Int = 0) {
        val nm = nm(ctx)
        if (replaceAll) clearTaskNotifs(ctx)
        else tasks.forEach { nm.cancel(taskNotifId(it.id)) }
        if (tasks.isEmpty()) { tidyGroups(ctx); return }
        val today = LocalDate.now()
        val ids = tasks.map { taskNotifId(it.id) }.toSet()
        val others = nm.activeNotifications.count {
            it.notification.channelId == CH_TASKS && it.id != ID_TASKS_SUMMARY && it.id !in ids
        }
        val grouped = tasks.size + others >= 2
        tasks.forEach { taskNotif(ctx, it, today, grouped) }
        if (!grouped) return

        val late = tasks.count { it.due?.isBefore(today) == true }
        val todayCount = tasks.count { it.due == today }
        val parts = listOfNotNull(
            late.takeIf { it > 0 }?.let { "$it en retard" },
            todayCount.takeIf { it > 0 }?.let { "$it pour aujourd'hui" },
            (tasks.size - late - todayCount).takeIf { it > 0 }?.let { "$it à venir ou sans date" },
        )
        val title = "${tasks.size + others} tâche${if (tasks.size + others > 1) "s" else ""} à faire"
        val style = Notification.InboxStyle().setBigContentTitle(title)
        tasks.take(7).forEach { style.addLine(it.title) }
        if (hidden > 0) style.setSummaryText("+ $hidden autres dans l'appli")
        nm.notify(ID_TASKS_SUMMARY, Notification.Builder(ctx, CH_TASKS)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(parts.joinToString(" · "))
            .setStyle(style)
            .setGroup(GROUP_TASKS).setGroupSummary(true)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(openApp(ctx))
            .build())
    }

    private fun taskNotif(ctx: Context, t: GTask, today: LocalDate, grouped: Boolean) {
        val id = taskNotifId(t.id)
        val header = when {
            t.due == null -> "💭 Sans date"
            t.due.isBefore(today) -> "⚠️ En retard · prévu ${Logic.relative(t.due, today)}"
            t.due == today -> "📌 Pour aujourd'hui"
            else -> "📅 ${Logic.day(t.due)} (${Logic.relative(t.due, today)})"
        }
        val big = buildString {
            append(header).append("\n\n").append(t.title)
            if (t.notes.isNotEmpty()) append("\n\n").append(t.notes.take(500))
            append("\n\nListe : ").append(t.listTitle)
        }
        val b = Notification.Builder(ctx, CH_TASKS)
            .setSmallIcon(R.drawable.ic_notif)
            .setSubText(t.listTitle)
            .setContentTitle(t.title)
            .setContentText(header)
            .setStyle(Notification.BigTextStyle().bigText(big))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(openApp(ctx))
            .addAction(action(ctx, "C'est fait", ActionReceiver.taskIntent(ActionReceiver.TASK_DONE, t), id))
            .addAction(action(ctx, "Demain", ActionReceiver.taskIntent(ActionReceiver.TASK_TOMORROW, t), id))
            .addAction(action(ctx, "Dans 1 semaine", ActionReceiver.taskIntent(ActionReceiver.TASK_NEXT_WEEK, t), id))
        if (grouped) b.setGroup(GROUP_TASKS).setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
        nm(ctx).notify(id, b.build())
    }

    // ---------- Divers ----------

    fun needsAuth(ctx: Context) {
        nm(ctx).notify(ID_AUTH, Notification.Builder(ctx, CH_INFO)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Reconnecte Google Tasks")
            .setContentText("Ouvre Relance et touche « Se connecter à Google Tasks ».")
            .setContentIntent(openApp(ctx))
            .setAutoCancel(true)
            .build())
    }

    fun info(ctx: Context, title: String, text: String) {
        nm(ctx).notify(ID_INFO, Notification.Builder(ctx, CH_INFO)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp(ctx))
            .setAutoCancel(true)
            .build())
    }

    fun cancel(ctx: Context, id: Int) = nm(ctx).cancel(id)

    fun cancelAuth(ctx: Context) = nm(ctx).cancel(ID_AUTH)
}
