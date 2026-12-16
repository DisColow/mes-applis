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
    const val CH_NEXT = "next"
    const val KEY_NEXT = "next"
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
        nm.createNotificationChannel(NotificationChannel(CH_NEXT, "Et ensuite ?",
            NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Après « C'est fait », propose d'écrire la prochaine étape"
            setSound(null, null)
            enableVibration(false)
        })
        Rituals.createChannel(ctx)
    }

    private fun nm(ctx: Context) = ctx.getSystemService(NotificationManager::class.java)

    fun eventNotifId(key: String) = 1000 + (key.hashCode() and 0x3fffffff)
    fun taskNotifId(taskId: String) = 1000 + ("t:$taskId".hashCode() and 0x3fffffff)
    fun plannedNotifId(taskId: String) = 1000 + ("p:$taskId".hashCode() and 0x3fffffff)
    fun nextNotifId(source: String) = 1000 + ("n:$source".hashCode() and 0x3fffffff)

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
            eventSummary(ctx, titles, alert = true)
        }
    }

    /**
     * Résumé du paquet de questions. On ne le supprime jamais tant qu'il reste des questions :
     * Android supprimerait alors tout le paquet avec lui.
     */
    private fun eventSummary(ctx: Context, titles: List<CharSequence>, alert: Boolean) {
        val title = if (titles.size > 1) "${titles.size} bilans à faire" else "1 bilan à faire"
        val style = Notification.InboxStyle().setBigContentTitle(title)
        titles.take(6).forEach { style.addLine(it) }
        nm(ctx).notify(ID_EVENTS_SUMMARY, Notification.Builder(ctx, CH_EVENTS)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText("As-tu fait ce que tu avais à faire ?")
            .setStyle(style)
            .setGroup(GROUP_EVENTS).setGroupSummary(true)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            .setOnlyAlertOnce(!alert)
            .setContentIntent(openApp(ctx))
            .build())
    }

    /** Notifications posées depuis [since]. */
    fun recentIds(ctx: Context, since: Long): Set<Int> =
        nm(ctx).activeNotifications.filter { it.postTime >= since }.map { it.id }.toSet()

    /** Repose des questions déjà affichées en les faisant sonner à nouveau. */
    fun reaskEvents(ctx: Context, questions: List<Question>) {
        if (questions.isEmpty()) return
        val nm = nm(ctx)
        questions.forEach { nm.cancel(eventNotifId(it.key)) }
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
        val notDoneLabel = notDoneLabel(ctx, q)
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
            .addAction(more(ctx, q, id))
        if (grouped) b.setGroup(GROUP_EVENTS).setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
        return b.build()
    }

    /** « Pas fait → tâche », sauf si l'événement est le créneau d'une tâche (elle existe déjà). */
    fun notDoneLabel(ctx: Context, q: Question): String {
        val prefs = Prefs(ctx)
        val linked = prefs.taskLinks().values.any { it.key == q.key }
        return if (prefs.tasksConnected && prefs.createTaskWhenNotDone && !linked) "Pas fait → tâche" else "Pas fait"
    }

    /** « Autre… » : Dans 1 h, N'a pas eu lieu, Ne plus demander (petite fenêtre de choix). */
    private fun more(ctx: Context, q: Question, notifId: Int): Notification.Action {
        val i = ActionReceiver.eventIntent(ChoiceActivity.ACTION, q)
            .setClass(ctx, ChoiceActivity::class.java)
            .putExtra(ActionReceiver.EXTRA_NOTIF_ID, notifId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
        val pi = PendingIntent.getActivity(ctx, ("more" + notifId).hashCode(), i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return Notification.Action.Builder(null, "Autre…", pi).build()
    }

    /** Retire le résumé d'un paquet quand il ne reste plus qu'une notification (ou aucune) dedans. */
    fun tidyGroups(ctx: Context, removedId: Int = 0) {
        val nm = nm(ctx)
        // La notification qu'on vient de retirer peut encore apparaître un court instant : on l'ignore.
        val active = nm.activeNotifications.filter { it.id != removedId }
        fun children(group: String, summaryId: Int) =
            active.filter { it.notification.group == group && it.id != summaryId }
        fun summary(id: Int) = active.firstOrNull { it.id == id }?.notification
        fun titles(list: List<android.service.notification.StatusBarNotification>) =
            list.mapNotNull { it.notification.extras.getCharSequence(Notification.EXTRA_TITLE) }

        // Paquet vide : on retire le résumé. Sinon on met juste son texte à jour, en silence.
        val events = children(GROUP_EVENTS, ID_EVENTS_SUMMARY)
        if (events.isEmpty()) nm.cancel(ID_EVENTS_SUMMARY)
        else if (summary(ID_EVENTS_SUMMARY) != null) eventSummary(ctx, titles(events), alert = false)

        val tasks = children(GROUP_TASKS, ID_TASKS_SUMMARY)
        if (tasks.isEmpty()) nm.cancel(ID_TASKS_SUMMARY)
        else summary(ID_TASKS_SUMMARY)?.let { old ->
            val hidden = old.extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)
            taskSummary(ctx, titles(tasks), null, hidden, alert = false)
        }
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
        val othersList = nm.activeNotifications.filter {
            it.notification.channelId == CH_TASKS && it.id != ID_TASKS_SUMMARY && it.id !in ids
        }
        val others = othersList.size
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
        val titles = othersList.mapNotNull { it.notification.extras.getCharSequence(Notification.EXTRA_TITLE) } +
            tasks.map { it.title }
        taskSummary(ctx, titles, parts.joinToString(" · "),
            if (hidden > 0) "+ $hidden autres dans l'appli" else null, alert = true)
    }

    /** Résumé du paquet de tâches (jamais supprimé tant qu'il reste des tâches dedans). */
    private fun taskSummary(ctx: Context, titles: List<CharSequence>, text: String?, hidden: CharSequence?, alert: Boolean) {
        val title = "${titles.size} tâche${if (titles.size > 1) "s" else ""} à faire"
        val style = Notification.InboxStyle().setBigContentTitle(title)
        titles.take(7).forEach { style.addLine(it) }
        if (hidden != null) style.setSummaryText(hidden)
        nm(ctx).notify(ID_TASKS_SUMMARY, Notification.Builder(ctx, CH_TASKS)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text ?: titles.take(3).joinToString(", "))
            .setStyle(style)
            .setGroup(GROUP_TASKS).setGroupSummary(true)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            .setOnlyAlertOnce(!alert)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(openApp(ctx))
            .build())
    }

    private fun taskNotif(ctx: Context, t: GTask, today: LocalDate, grouped: Boolean) {
        val prefs = Prefs(ctx)
        val id = taskNotifId(t.id)
        val postponed = prefs.postponeCount(t.id)
        val zombie = postponed >= Logic.ZOMBIE_AFTER
        val priority = t.id in prefs.prioritiesFor(today)
        val header = when {
            priority -> "⭐ Priorité du jour"
            zombie -> "🧟 Repoussée $postponed fois"
            t.due == null -> "💭 Sans date"
            t.due.isBefore(today) -> "⚠️ En retard · prévu ${Logic.relative(t.due, today)}"
            t.due == today -> "📌 Pour aujourd'hui"
            else -> "📅 ${Logic.day(t.due)} (${Logic.relative(t.due, today)})"
        }
        val big = buildString {
            append(header).append("\n\n").append(t.title)
            if (zombie) append("\n\nTu l'as repoussée $postponed fois. Fais-la, cale-la dans ton agenda, ou abandonne-la.")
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
        if (zombie) b
            .addAction(action(ctx, "Planifier", ActionReceiver.taskIntent(ActionReceiver.TASK_PLAN, t), id))
            .addAction(action(ctx, "Abandonner", ActionReceiver.taskIntent(ActionReceiver.TASK_ABANDON, t), id))
        else b
            .addAction(action(ctx, "Demain", ActionReceiver.taskIntent(ActionReceiver.TASK_TOMORROW, t), id))
            .addAction(action(ctx, "Planifier", ActionReceiver.taskIntent(ActionReceiver.TASK_PLAN, t), id))
        if (grouped) b.setGroup(GROUP_TASKS).setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
        nm(ctx).notify(id, b.build())
    }

    /** La tâche est calée dans l'agenda (avec un bouton pour annuler si le créneau ne va pas). */
    fun planned(ctx: Context, taskId: String, q: Question) {
        val id = plannedNotifId(taskId)
        val undo = Intent(ActionReceiver.TASK_UNPLAN).putExtra("taskId", taskId).putExtra("key", q.key)
            .putExtra("title", q.title)
        nm(ctx).notify(id, Notification.Builder(ctx, CH_INFO)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("📅 Calée : ${Planner.describe(q)}")
            .setContentText("« ${q.title} » est dans ton agenda. À la fin, je te demanderai si c'est fait.")
            .setStyle(Notification.BigTextStyle().bigText(
                "« ${q.title} » est dans ton agenda. À la fin, je te demanderai si c'est fait."))
            .setContentIntent(openApp(ctx))
            .setTimeoutAfter(6 * 3600_000L)
            .setAutoCancel(true)
            .addAction(action(ctx, "Annuler le créneau", undo, id))
            .build())
    }

    // ---------- Et ensuite ? ----------

    /**
     * Juste après « C'est fait » depuis une notification : un champ pour taper la prochaine étape,
     * directement dans la notification. Silencieuse, elle disparaît d'elle-même au bout de 30 min.
     */
    fun followUp(ctx: Context, sourceId: String, sourceTitle: String, listId: String) {
        val id = nextNotifId(sourceId)
        fun reply(label: String, today: Boolean): Notification.Action {
            val intent = Intent(ActionReceiver.NEXT_ADD).setClass(ctx, ActionReceiver::class.java)
                .putExtra(ActionReceiver.EXTRA_NOTIF_ID, id)
                .putExtra("source", sourceTitle).putExtra("listId", listId).putExtra("today", today)
            // Une réponse tapée dans la notification exige un PendingIntent modifiable.
            val pi = PendingIntent.getBroadcast(ctx, ("next$today$id").hashCode(), intent,
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val input = android.app.RemoteInput.Builder(KEY_NEXT)
                .setLabel(if (today) "Prochaine étape (pour aujourd'hui)" else "Prochaine étape (sans date)")
                .build()
            return Notification.Action.Builder(null, label, pi).addRemoteInput(input).build()
        }
        val text = "Une prochaine étape ? Écris-la ici, elle devient une tâche."
        nm(ctx).notify(id, Notification.Builder(ctx, CH_NEXT)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("✅ « $sourceTitle » : et ensuite ?")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp(ctx))
            .setTimeoutAfter(30 * 60_000L)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .addAction(reply("Pour aujourd'hui", today = true))
            .addAction(reply("Sans date", today = false))
            .addAction(action(ctx, "Rien", Intent(ActionReceiver.NEXT_NONE), id))
            .build())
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
