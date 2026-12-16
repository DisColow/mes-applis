package fr.mesapplis.relance

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class RelanceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.createChannels(this)
        Morning.createChannels(this)
        Checks.schedule(this)
    }
}

/** Boutons des notifications : on retire la notification tout de suite, le travail se fait ensuite. */
class ActionReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_NOTIF_ID = "notifId"
        const val EVENT_DONE = "fr.mesapplis.relance.EVENT_DONE"
        const val EVENT_NOT_DONE = "fr.mesapplis.relance.EVENT_NOT_DONE"
        const val EVENT_SNOOZE = "fr.mesapplis.relance.EVENT_SNOOZE"
        const val TASK_DONE = "fr.mesapplis.relance.TASK_DONE"
        const val TASK_TOMORROW = "fr.mesapplis.relance.TASK_TOMORROW"
        const val TASK_NEXT_WEEK = "fr.mesapplis.relance.TASK_NEXT_WEEK"
        const val TASK_PLAN = "fr.mesapplis.relance.TASK_PLAN"
        const val TASK_UNPLAN = "fr.mesapplis.relance.TASK_UNPLAN"
        const val TASK_ABANDON = "fr.mesapplis.relance.TASK_ABANDON"
        const val TASK_SET_DUE = "fr.mesapplis.relance.TASK_SET_DUE"
        const val EVENT_SKIPPED = "fr.mesapplis.relance.EVENT_SKIPPED"
        const val EVENT_IGNORE = "fr.mesapplis.relance.EVENT_IGNORE"
        const val TASK_CREATE = "fr.mesapplis.relance.TASK_CREATE"
        const val NEXT_ADD = "fr.mesapplis.relance.NEXT_ADD"
        const val NEXT_NONE = "fr.mesapplis.relance.NEXT_NONE"

        fun eventIntent(action: String, q: Question) = Intent(action)
            .putExtra("key", q.key).putExtra("title", q.title).putExtra("description", q.description)
            .putExtra("begin", q.begin).putExtra("end", q.end)

        fun taskIntent(action: String, t: GTask) = Intent(action)
            .putExtra("listId", t.listId).putExtra("taskId", t.id).putExtra("title", t.title)

        /** Travail Google Tasks (réseau) fait en arrière-plan, réessayé si besoin. */
        fun work(ctx: Context, action: String, values: Map<String, Any>) {
            val data = Data.Builder().putString("action", action)
            values.forEach { (k, v) ->
                when (v) {
                    is String -> data.putString(k, v)
                    is Long -> data.putLong(k, v)
                }
            }
            WorkManager.getInstance(ctx).enqueue(
                OneTimeWorkRequestBuilder<ActionWorker>()
                    .setInputData(data.build())
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                    .build(),
            )
        }
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        Notifier.cancel(ctx, notifId)
        // « Planifier » lit l'agenda : on travaille hors du fil principal.
        val pending = goAsync()
        val app = ctx.applicationContext
        kotlin.concurrent.thread {
            try {
                handle(app, intent)
                Notifier.tidyGroups(app, removedId = notifId)
                if (intent.action == EVENT_SNOOZE) Scheduler.schedule(app)
                // Fait depuis la notification : on propose la suite au même endroit.
                if (FollowUp.wanted(app)) when (intent.action) {
                    TASK_DONE -> Notifier.followUp(app, "t:" + intent.getStringExtra("taskId"),
                        intent.getStringExtra("title").orEmpty(), intent.getStringExtra("listId").orEmpty())
                    EVENT_DONE -> Notifier.followUp(app, "e:" + intent.getStringExtra("key"),
                        intent.getStringExtra("title").orEmpty(), "@default")
                }
            } finally {
                pending.finish()
            }
        }
    }

    /** Traite une réponse (depuis une notification ou depuis l'écran de l'appli). */
    fun handle(ctx: Context, intent: Intent) {
        val action = intent.action ?: return
        val prefs = Prefs(ctx)
        when (action) {
            EVENT_SNOOZE -> prefs.snooze(question(intent).copy(askAt = System.currentTimeMillis() + 3600_000L))
            EVENT_DONE -> {
                // Coche dans l'agenda tout de suite (pas besoin d'internet) ; les tâches ensuite.
                Sync.eventDone(ctx, question(intent))
                if (prefs.tasksConnected) enqueue(ctx, action, intent)
            }
            EVENT_NOT_DONE -> {
                // Créneau d'une tâche : la tâche existe déjà, on n'en crée pas une deuxième.
                val key = intent.getStringExtra("key").orEmpty()
                val linked = prefs.taskLinks().values.any { it.key == key }
                val createTask = prefs.tasksConnected && prefs.createTaskWhenNotDone && !linked
                prefs.addAnswer(answer(intent, done = false, taskCreated = createTask))
                if (createTask) enqueue(ctx, action, intent)
            }
            EVENT_SKIPPED -> prefs.addAnswer(answer(intent, done = false, taskCreated = false).copy(skipped = true))
            EVENT_IGNORE -> ignore(ctx, question(intent))
            TASK_DONE, TASK_TOMORROW, TASK_NEXT_WEEK -> enqueue(ctx, action, intent)
            TASK_ABANDON -> {
                val taskId = intent.getStringExtra("taskId").orEmpty()
                prefs.resetPostpones(taskId)
                // Un créneau à venir pour cette tâche n'a plus lieu d'être.
                prefs.plannedSlot(taskId)?.let { Planner.unplan(ctx, taskId, it.key) }
                enqueue(ctx, action, intent)
            }
            TASK_PLAN -> {
                val taskId = intent.getStringExtra("taskId") ?: return
                val title = intent.getStringExtra("title").orEmpty()
                try {
                    val q = Planner.plan(ctx, intent.getStringExtra("listId").orEmpty(), taskId, title)
                    Notifier.planned(ctx, taskId, q)
                } catch (e: Exception) {
                    Notifier.info(ctx, "Impossible de caler « $title »", e.message ?: "Erreur inconnue")
                }
            }
            NEXT_ADD -> {
                val text = android.app.RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(Notifier.KEY_NEXT)?.toString().orEmpty()
                FollowUp.create(ctx, text, intent.getStringExtra("source").orEmpty(),
                    intent.getStringExtra("listId").orEmpty(), intent.getBooleanExtra("today", true))
                if (text.isNotBlank()) Notifier.info(ctx, "Suite ajoutée", "« ${text.trim()} » est dans tes tâches" +
                    (if (intent.getBooleanExtra("today", true)) " pour aujourd'hui." else "."))
            }
            NEXT_NONE -> Unit
            TASK_UNPLAN -> {
                Planner.unplan(ctx, intent.getStringExtra("taskId").orEmpty(), intent.getStringExtra("key").orEmpty())
                runCatching { Scheduler.schedule(ctx) }
            }
        }
    }

    /** « Ne plus demander » : cet événement (et ceux qui portent le même titre) ne sont plus suivis. */
    private fun ignore(ctx: Context, q: Question) {
        val prefs = Prefs(ctx)
        prefs.ignore(q.title)
        prefs.addAnswer(Answer(q.key, q.title, q.end, done = false, taskCreated = false, skipped = true))
        val key = Logic.normalizeTitle(q.title)
        // Les questions déjà posées ou en attente pour ce titre disparaissent aussi.
        prefs.setSnoozed(prefs.snoozed().filter { Logic.normalizeTitle(it.title) != key })
        val nm = ctx.getSystemService(android.app.NotificationManager::class.java)
        nm.activeNotifications.filter {
            it.notification.channelId == Notifier.CH_EVENTS && Logic.normalizeTitle(
                it.notification.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()
                    ?.removePrefix("✔︎ ")?.removeSuffix(" ?") ?: "") == key
        }.forEach { nm.cancel(it.id) }
    }

    private fun question(i: Intent) = Question(
        i.getStringExtra("key") ?: "", i.getStringExtra("title") ?: "", i.getStringExtra("description") ?: "",
        i.getLongExtra("begin", 0), i.getLongExtra("end", 0),
    )

    private fun answer(i: Intent, done: Boolean, taskCreated: Boolean) = Answer(
        i.getStringExtra("key") ?: "", i.getStringExtra("title") ?: "", i.getLongExtra("end", 0), done, taskCreated,
    )

    private fun enqueue(ctx: Context, action: String, i: Intent) {
        val values = mutableMapOf<String, Any>()
        i.extras?.keySet()?.forEach { k ->
            @Suppress("DEPRECATION")
            when (val v = i.extras?.get(k)) {
                is String -> values[k] = v
                is Long -> values[k] = v
            }
        }
        work(ctx, action, values)
    }
}

/** Exécute dans Google Tasks l'action choisie depuis une notification. */
class ActionWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val d = inputData
        return try {
            val api = GoogleAuth.api(ctx)
            val today = LocalDate.now()
            when (d.getString("action")) {
                ActionReceiver.TASK_DONE -> {
                    api.complete(d.getString("listId")!!, d.getString("taskId")!!)
                    Sync.taskCompleted(ctx, d.getString("taskId")!!)
                }
                ActionReceiver.EVENT_DONE -> Sync.completeTasksOf(ctx, api, Question(
                    d.getString("key").orEmpty(), d.getString("title").orEmpty(), "",
                    d.getLong("begin", 0), d.getLong("end", 0)))
                ActionReceiver.TASK_TOMORROW -> api.setDue(d.getString("listId")!!, d.getString("taskId")!!, today.plusDays(1))
                ActionReceiver.TASK_NEXT_WEEK -> api.setDue(d.getString("listId")!!, d.getString("taskId")!!, today.plusDays(7))
                ActionReceiver.TASK_CREATE -> api.create(d.getString("title")!!, d.getString("notes").orEmpty(),
                    d.getString("due")?.takeIf { it.isNotEmpty() }?.let { LocalDate.parse(it) },
                    d.getString("listId")?.ifEmpty { null } ?: "@default")
                ActionReceiver.TASK_SET_DUE -> api.setDue(d.getString("listId")!!, d.getString("taskId")!!,
                    LocalDate.parse(d.getString("due")!!))
                ActionReceiver.TASK_ABANDON -> {
                    api.abandon(d.getString("listId")!!, d.getString("taskId")!!)
                    Prefs(ctx).unlinkTask(d.getString("taskId")!!)
                }
                ActionReceiver.EVENT_NOT_DONE -> {
                    val begin = Instant.ofEpochMilli(d.getLong("begin", 0)).atZone(ZoneId.systemDefault()).toLocalDateTime()
                    val notes = buildString {
                        append("À reprendre — prévu dans l'agenda le ").append(Logic.dayTime(begin)).append(".")
                        val desc = d.getString("description").orEmpty()
                        if (desc.isNotEmpty()) append("\n\n").append(desc)
                    }
                    val id = api.create(d.getString("title") ?: "À reprendre", notes, today)
                    // On retient le lien pour cocher l'événement quand la tâche sera faite.
                    if (id.isNotEmpty()) Prefs(ctx).linkTask(id, Question(
                        d.getString("key").orEmpty(), d.getString("title").orEmpty(), "",
                        d.getLong("begin", 0), d.getLong("end", 0)))
                }
            }
            Result.success()
        } catch (e: NeedsAuthException) {
            Notifier.needsAuth(ctx)
            Result.failure()
        } catch (e: IOException) {
            if (runAttemptCount < 5) Result.retry() else {
                Notifier.info(ctx, "Google Tasks injoignable", "L'action « ${d.getString("title")} » n'a pas pu être enregistrée : ${e.message}")
                Result.failure()
            }
        }
    }
}
