package fr.mesapplis.relance

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Un événement terminé sur lequel on doit (re)poser la question « c'est fait ? ». */
data class Question(
    val key: String,
    val title: String,
    val description: String,
    val begin: Long,
    val end: Long,
    val askAt: Long = 0,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("key", key).put("title", title).put("description", description)
        .put("begin", begin).put("end", end).put("askAt", askAt)

    companion object {
        fun fromJson(o: JSONObject) = Question(
            o.getString("key"), o.optString("title"), o.optString("description"),
            o.optLong("begin"), o.optLong("end"), o.optLong("askAt"),
        )
    }
}

/** Réponse donnée à une question, gardée pour l'historique affiché dans l'appli. */
data class Answer(
    val key: String, val title: String, val end: Long, val done: Boolean, val taskCreated: Boolean,
    val ticked: Boolean = false,
    /** « N'a pas eu lieu » (ou événement qu'on ne veut plus suivre) : ni fait ni pas fait. */
    val skipped: Boolean = false,
)

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("relance", Context.MODE_PRIVATE)

    var account: String?
        get() = sp.getString("account", null)
        set(v) = sp.edit().putString("account", v).apply()

    var tasksConnected: Boolean
        get() = sp.getBoolean("tasksConnected", false)
        set(v) = sp.edit().putBoolean("tasksConnected", v).apply()

    var askEvents: Boolean
        get() = sp.getBoolean("askEvents", true)
        set(v) = sp.edit().putBoolean("askEvents", v).apply()

    var remindTasks: Boolean
        get() = sp.getBoolean("remindTasks", true)
        set(v) = sp.edit().putBoolean("remindTasks", v).apply()

    /** Crée une tâche Google Tasks quand on répond « Pas fait » à un événement. */
    var createTaskWhenNotDone: Boolean
        get() = sp.getBoolean("createTaskWhenNotDone", true)
        set(v) = sp.edit().putBoolean("createTaskWhenNotDone", v).apply()

    /** Après « C'est fait », propose « Et ensuite ? » pour créer la tâche suivante. */
    var askFollowUp: Boolean
        get() = sp.getBoolean("askFollowUp", true)
        set(v) = sp.edit().putBoolean("askFollowUp", v).apply()

    var reminderTimes: String
        get() = sp.getString("reminderTimes", "9h, 18h")!!
        set(v) = sp.edit().putString("reminderTimes", v).apply()

    /** Début et fin de la journée : pas de notification en dehors. */
    var dayStart: String
        get() = sp.getString("dayStart", "8h")!!
        set(v) = sp.edit().putString("dayStart", v).apply()

    var dayEnd: String
        get() = sp.getString("dayEnd", "21h")!!
        set(v) = sp.edit().putString("dayEnd", v).apply()

    /** Attendre que l'agenda soit libre (aucun événement en cours) pour notifier. */
    var waitUntilFree: Boolean
        get() = sp.getBoolean("waitUntilFree", true)
        set(v) = sp.edit().putBoolean("waitUntilFree", v).apply()

    /** Nombre de jours à l'avance pour les tâches « à venir ». */
    var horizonDays: Int
        get() = sp.getInt("horizonDays", 7)
        set(v) = sp.edit().putInt("horizonDays", v).apply()

    /** Insister toutes les N heures sur ce qui est en retard, du jour ou sans réponse (0 = jamais). */
    var nagHours: Int
        get() = sp.getInt("nagHours", 2)
        set(v) = sp.edit().putInt("nagHours", v).apply()

    var lastNag: Long
        get() = sp.getLong("lastNag", 0)
        set(v) = sp.edit().putLong("lastNag", v).apply()

    /** Inclure les tâches sans date dans les relances. */
    var remindUndated: Boolean
        get() = sp.getBoolean("remindUndated", true)
        set(v) = sp.edit().putBoolean("remindUndated", v).apply()

    /** Listes Google Tasks dont on veut les relances. null = toutes. */
    var chosenLists: Set<String>?
        get() = sp.getStringSet("chosenLists", null)
        set(v) = sp.edit().putStringSet("chosenLists", v).apply()

    /** Heure du prochain réveil programmé (affichée dans l'appli). */
    var nextWake: Long
        get() = sp.getLong("nextWake", 0)
        set(v) = sp.edit().putLong("nextWake", v).apply()

    /** Dernier passage effectif de la vérification en arrière-plan. */
    var lastRun: Long
        get() = sp.getLong("lastRun", 0)
        set(v) = sp.edit().putLong("lastRun", v).apply()

    // --- Point du matin ---

    var morningEnabled: Boolean
        get() = sp.getBoolean("morningEnabled", true)
        set(v) = sp.edit().putBoolean("morningEnabled", v).apply()

    /** Plage du matin : le point s'affiche au premier déverrouillage entre ces deux heures. */
    var morningFrom: String
        get() = sp.getString("morningFrom", "5h")!!
        set(v) = sp.edit().putString("morningFrom", v).apply()

    var morningUntil: String
        get() = sp.getString("morningUntil", "12h")!!
        set(v) = sp.edit().putString("morningUntil", v).apply()

    /** Jour (epochDay) où le point du matin a été lu jusqu'au bout. */
    var morningDoneDay: Long
        get() = sp.getLong("morningDoneDay", -1)
        set(v) = sp.edit().putLong("morningDoneDay", v).apply()

    /** Le point du matin est à l'écran (jusqu'à cette heure) : pas d'autre notification de Relance par-dessus. */
    var briefShownUntil: Long
        get() = sp.getLong("briefShownUntil", 0)
        set(v) = sp.edit().putLong("briefShownUntil", v).apply()

    // --- Dernières tâches connues (pour afficher le point du matin même sans réseau) ---

    var tasksCacheTime: Long
        get() = sp.getLong("tasksCacheTime", 0)
        set(v) = sp.edit().putLong("tasksCacheTime", v).apply()

    @Synchronized
    fun saveTasks(tasks: List<GTask>) {
        // Une échéance qui recule depuis la dernière fois = un report (depuis Relance ou Google Tasks).
        val before = cachedTasks().associate { it.id to it.due }
        val counts = postponeCounts().toMutableMap()
        tasks.forEach { if (Logic.isPostponed(before[it.id], it.due)) counts[it.id] = (counts[it.id] ?: 0) + 1 }
        val ids = tasks.map { it.id }.toSet()
        setPostponeCounts(counts.filterKeys { it in ids })
        val arr = JSONArray()
        tasks.forEach {
            arr.put(JSONObject().put("listId", it.listId).put("listTitle", it.listTitle).put("id", it.id)
                .put("title", it.title).put("notes", it.notes).put("due", it.due?.toString() ?: ""))
        }
        sp.edit().putString("tasksCache", arr.toString()).apply()
        tasksCacheTime = System.currentTimeMillis()
    }

    @Synchronized
    fun cachedTasks(): List<GTask> {
        val arr = JSONArray(sp.getString("tasksCache", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            GTask(o.getString("listId"), o.optString("listTitle"), o.getString("id"), o.optString("title"),
                o.optString("notes"), o.optString("due").takeIf { d -> d.isNotEmpty() }?.let { d -> java.time.LocalDate.parse(d) })
        }
    }

    var lastCalendarCheck: Long
        get() = sp.getLong("lastCalendarCheck", 0)
        set(v) = sp.edit().putLong("lastCalendarCheck", v).apply()

    var lastSlotHandled: Long
        get() = sp.getLong("lastSlotHandled", 0)
        set(v) = sp.edit().putLong("lastSlotHandled", v).apply()

    var rotation: Int
        get() = sp.getInt("rotation", 0)
        set(v) = sp.edit().putInt("rotation", v).apply()

    /** Agendas surveillés (identifiants). null = choix par défaut (agendas modifiables). */
    var chosenCalendars: Set<String>?
        get() = sp.getStringSet("chosenCalendars", null)
        set(v) = sp.edit().putStringSet("chosenCalendars", v).apply()

    // --- Questions remises à plus tard ---

    @Synchronized
    fun snoozed(): List<Question> {
        val arr = JSONArray(sp.getString("snoozed", "[]"))
        return (0 until arr.length()).map { Question.fromJson(arr.getJSONObject(it)) }
    }

    @Synchronized
    fun setSnoozed(list: List<Question>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp.edit().putString("snoozed", arr.toString()).apply()
    }

    @Synchronized
    fun snooze(q: Question) = setSnoozed(snoozed().filter { it.key != q.key } + q)

    // --- Tâches créées après un « Pas fait » : tâche → événement d'origine ---

    @Synchronized
    fun taskLinks(): Map<String, Question> {
        val o = JSONObject(sp.getString("taskLinks", "{}")!!)
        return o.keys().asSequence().associateWith { Question.fromJson(o.getJSONObject(it)) }
    }

    @Synchronized
    fun setTaskLinks(links: Map<String, Question>) {
        val o = JSONObject()
        links.forEach { (k, q) -> o.put(k, q.toJson()) }
        sp.edit().putString("taskLinks", o.toString()).apply()
    }

    @Synchronized
    fun linkTask(taskId: String, q: Question) = setTaskLinks(taskLinks() + (taskId to q))

    @Synchronized
    fun unlinkTask(taskId: String) = setTaskLinks(taskLinks() - taskId)

    // --- Historique des réponses ---

    @Synchronized
    fun history(): List<Answer> {
        val arr = JSONArray(sp.getString("history", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Answer(o.getString("key"), o.optString("title"), o.optLong("end"),
                o.optBoolean("done"), o.optBoolean("taskCreated"), o.optBoolean("ticked"), o.optBoolean("skipped"))
        }
    }

    @Synchronized
    fun addAnswer(a: Answer) {
        val list = (listOf(a) + history().filter { it.key != a.key }).take(100)
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("key", it.key).put("title", it.title).put("end", it.end)
                .put("done", it.done).put("taskCreated", it.taskCreated).put("ticked", it.ticked)
                .put("skipped", it.skipped))
        }
        sp.edit().putString("history", arr.toString()).apply()
    }

    /** Change l'échéance d'une tâche dans la liste connue, sans que ça compte comme un report. */
    @Synchronized
    fun patchCachedDue(taskId: String, due: java.time.LocalDate?) {
        val list = cachedTasks()
        if (list.none { it.id == taskId }) return
        val arr = JSONArray()
        list.map { if (it.id == taskId) it.copy(due = due) else it }.forEach {
            arr.put(JSONObject().put("listId", it.listId).put("listTitle", it.listTitle).put("id", it.id)
                .put("title", it.title).put("notes", it.notes).put("due", it.due?.toString() ?: ""))
        }
        sp.edit().putString("tasksCache", arr.toString()).apply()
    }

    // --- Reports (tâches zombies) ---

    @Synchronized
    fun postponeCounts(): Map<String, Int> {
        val o = JSONObject(sp.getString("postpones", "{}")!!)
        return o.keys().asSequence().associateWith { o.optInt(it) }
    }

    @Synchronized
    fun setPostponeCounts(m: Map<String, Int>) {
        val o = JSONObject()
        m.forEach { (k, v) -> if (v > 0) o.put(k, v) }
        sp.edit().putString("postpones", o.toString()).apply()
    }

    fun postponeCount(taskId: String) = postponeCounts()[taskId] ?: 0

    @Synchronized
    fun resetPostpones(taskId: String) = setPostponeCounts(postponeCounts() - taskId)

    // --- Créneaux posés dans l'agenda ---

    /** Durée d'un créneau posé par « Planifier », en minutes. */
    var slotMinutes: Int
        get() = sp.getInt("slotMinutes", 30)
        set(v) = sp.edit().putInt("slotMinutes", v).apply()

    /** Créneau à venir d'une tâche (l'événement lié pas encore terminé), ou null. */
    fun plannedSlot(taskId: String, now: Long = System.currentTimeMillis()): Question? =
        taskLinks()[taskId]?.takeIf { it.end > now }

    // --- Événements à ne plus suivre (par titre) ---

    /** Titre normalisé → titre affiché. */
    @Synchronized
    fun ignoredTitles(): Map<String, String> {
        val o = JSONObject(sp.getString("ignored", "{}")!!)
        return o.keys().asSequence().associateWith { o.optString(it) }
    }

    @Synchronized
    fun setIgnored(m: Map<String, String>) {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v) }
        sp.edit().putString("ignored", o.toString()).apply()
    }

    fun ignore(title: String) {
        val key = Logic.normalizeTitle(title)
        if (key.isNotEmpty()) setIgnored(ignoredTitles() + (key to title.replace(Logic.DONE_MARK, "").trim()))
    }

    fun unignore(key: String) = setIgnored(ignoredTitles() - key)

    // --- Priorités du jour (choisies au bilan du soir) ---

    var priorityDay: Long
        get() = sp.getLong("priorityDay", -1)
        set(v) = sp.edit().putLong("priorityDay", v).apply()

    fun prioritiesFor(day: java.time.LocalDate): Set<String> =
        if (priorityDay == day.toEpochDay()) sp.getStringSet("priorityIds", emptySet())!!.toSet() else emptySet()

    fun setPriorities(day: java.time.LocalDate, ids: Set<String>) {
        sp.edit().putLong("priorityDay", day.toEpochDay()).putStringSet("priorityIds", ids).apply()
    }

    fun togglePriority(day: java.time.LocalDate, id: String) {
        val cur = prioritiesFor(day)
        setPriorities(day, if (id in cur) cur - id else cur + id)
    }

    // --- Bilan du soir ---

    var eveningEnabled: Boolean
        get() = sp.getBoolean("eveningEnabled", true)
        set(v) = sp.edit().putBoolean("eveningEnabled", v).apply()

    /** Bilan du soir obligatoire : il s'ouvre en plein écran et ne se ferme qu'avec « Bonne nuit ». */
    var eveningForced: Boolean
        get() = sp.getBoolean("eveningForced", true)
        set(v) = sp.edit().putBoolean("eveningForced", v).apply()

    var eveningAt: String
        get() = sp.getString("eveningAt", "20h30")!!
        set(v) = sp.edit().putString("eveningAt", v).apply()

    var eveningDoneDay: Long
        get() = sp.getLong("eveningDoneDay", -1)
        set(v) = sp.edit().putLong("eveningDoneDay", v).apply()

    var eveningLastNotif: Long
        get() = sp.getLong("eveningLastNotif", 0)
        set(v) = sp.edit().putLong("eveningLastNotif", v).apply()

    // --- Revue du dimanche (tâches sans date) ---

    var weeklyEnabled: Boolean
        get() = sp.getBoolean("weeklyEnabled", true)
        set(v) = sp.edit().putBoolean("weeklyEnabled", v).apply()

    /** Revue du dimanche obligatoire : plein écran, ne se ferme qu'avec « Revue terminée ». */
    var weeklyForced: Boolean
        get() = sp.getBoolean("weeklyForced", true)
        set(v) = sp.edit().putBoolean("weeklyForced", v).apply()

    /** Jour de la revue : 1 = lundi … 7 = dimanche. */
    var weeklyDay: Int
        get() = sp.getInt("weeklyDay", 7)
        set(v) = sp.edit().putInt("weeklyDay", v).apply()

    var weeklyAt: String
        get() = sp.getString("weeklyAt", "18h")!!
        set(v) = sp.edit().putString("weeklyAt", v).apply()

    var weeklyDoneWeek: String
        get() = sp.getString("weeklyDoneWeek", "")!!
        set(v) = sp.edit().putString("weeklyDoneWeek", v).apply()

    var weeklyLastNotif: Long
        get() = sp.getLong("weeklyLastNotif", 0)
        set(v) = sp.edit().putLong("weeklyLastNotif", v).apply()

    // --- Escalade en plein écran ---

    var escalateEnabled: Boolean
        get() = sp.getBoolean("escalateEnabled", true)
        set(v) = sp.edit().putBoolean("escalateEnabled", v).apply()

    /** Une tâche en retard depuis ce nombre de jours passe en plein écran. */
    var escalateDays: Int
        get() = sp.getInt("escalateDays", 7)
        set(v) = sp.edit().putInt("escalateDays", v).apply()

    /** Jour (epochDay) de la dernière escalade : une fois par jour au plus. */
    var escalateShownDay: Long
        get() = sp.getLong("escalateShownDay", -1)
        set(v) = sp.edit().putLong("escalateShownDay", v).apply()

    // --- Point du matin à voix haute ---

    var morningSpeak: Boolean
        get() = sp.getBoolean("morningSpeak", false)
        set(v) = sp.edit().putBoolean("morningSpeak", v).apply()
}
