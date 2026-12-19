package com.discolow.elan.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

enum class Verdict(val label: String) { TODO("À juger"), ABOLISHED("Abolie"), SOFTENED("Assouplie"), KEPT("Gardée, choisie") }

/** Une règle du règlement intérieur. */
class Rule(
    val id: Long = Ids.next(),
    var text: String = "",
    var author: String = "",
    var threat: String = "",
    /** Loi, norme partagée ou règle inventée. */
    var origin: String = "",
    var want: String = "",
    var reframe: String = "",
    var verdict: Verdict = Verdict.TODO,
) {
    fun toJson() = JSONObject().put("id", id).put("text", text).put("author", author).put("threat", threat)
        .put("origin", origin).put("want", want).put("reframe", reframe).put("verdict", verdict.name)

    companion object {
        fun from(o: JSONObject) = Rule(
            o.getLong("id"), o.optString("text"), o.optString("author"), o.optString("threat"), o.optString("origin"),
            o.optString("want"), o.optString("reframe"),
            runCatching { Verdict.valueOf(o.optString("verdict")) }.getOrDefault(Verdict.TODO),
        )
    }
}

class Wish(val id: Long = Ids.next(), var text: String, var done: Int = 0, var last: Long = 0) {
    fun toJson() = JSONObject().put("id", id).put("text", text).put("done", done).put("last", last)
    companion object {
        fun from(o: JSONObject) = Wish(o.getLong("id"), o.optString("text"), o.optInt("done"), o.optLong("last"))
    }
}

/** Une expérience : ce qu'on craint avant, ce qui s'est passé après. */
class Experiment(
    val id: Long = Ids.next(),
    var source: String = "",
    var what: String = "",
    var fear: String = "",
    /** Peur prévue, 0 à 10 (-1 : pas notée). */
    var fearBefore: Int = -1,
    var outcome: String = "",
    var fearAfter: Int = -1,
    /** La catastrophe crainte est-elle arrivée ? -1 : pas dit, 0 non, 1 en partie, 2 oui. */
    var happened: Int = -1,
    var learned: String = "",
) {
    val finished get() = outcome.isNotBlank() || fearAfter >= 0 || happened >= 0

    fun toJson() = JSONObject().put("id", id).put("source", source).put("what", what).put("fear", fear)
        .put("fearBefore", fearBefore).put("outcome", outcome).put("fearAfter", fearAfter).put("happened", happened).put("learned", learned)

    companion object {
        fun from(o: JSONObject) = Experiment(
            o.getLong("id"), o.optString("source"), o.optString("what"), o.optString("fear"), o.optInt("fearBefore", -1),
            o.optString("outcome"), o.optInt("fearAfter", -1), o.optInt("happened", -1), o.optString("learned"),
        )
    }
}

class TestResult(val date: Long, val score: Int)

/** Ce que l'utilisateur a noté pour un jour du programme. */
class DayEntry(
    var done: Boolean = false,
    /** Jour (depuis 1970) où il a été terminé, ou -1 s'il est encore ouvert. */
    var closedOn: Long = -1,
    var level: Level = Level.MOYEN,
    var answer: String = "",
    var experimentId: Long = 0,
) {
    fun toJson() = JSONObject().put("done", done).put("closedOn", closedOn).put("level", level.name).put("answer", answer).put("exp", experimentId)
    companion object {
        fun from(o: JSONObject) = DayEntry(
            o.optBoolean("done"), o.optLong("closedOn", -1),
            runCatching { Level.valueOf(o.optString("level")) }.getOrDefault(Level.MOYEN), o.optString("answer"), o.optLong("exp"),
        )
    }
}

/** Bilan des expériences : ce que le cerveau prévoyait, ce qui s'est passé. */
class Stats(val count: Int, val fearBefore: Double?, val fearAfter: Double?, val feared: Int, val happened: Int, val partly: Int) {
    companion object {
        fun of(list: List<Experiment>): Stats {
            val done = list.filter { it.finished }
            val pairs = done.filter { it.fearBefore >= 0 && it.fearAfter >= 0 }
            val answered = done.filter { it.happened >= 0 }
            return Stats(
                done.size,
                pairs.takeIf { it.isNotEmpty() }?.map { it.fearBefore }?.average(),
                pairs.takeIf { it.isNotEmpty() }?.map { it.fearAfter }?.average(),
                answered.size, answered.count { it.happened == 2 }, answered.count { it.happened == 1 },
            )
        }
    }
}

/** Tout ce que l'appli garde, dans les préférences du téléphone (JSON). */
class Store(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("elan", Context.MODE_PRIVATE)

    var onboarded: Boolean
        get() = p.getBoolean("onboarded", false)
        set(v) = p.edit().putBoolean("onboarded", v).apply()

    /** Tous les jours du programme ouverts d'un coup. */
    var freeMode: Boolean
        get() = p.getBoolean("freeMode", false)
        set(v) = p.edit().putBoolean("freeMode", v).apply()

    var reminderOn: Boolean
        get() = p.getBoolean("reminderOn", true)
        set(v) = p.edit().putBoolean("reminderOn", v).apply()

    /** Heure du rappel du défi du jour, en minutes depuis minuit. */
    var reminderMinutes: Int
        get() = p.getInt("reminderMinutes", 9 * 60)
        set(v) = p.edit().putInt("reminderMinutes", v).apply()

    /** Nombre de questions surprises par jour (0 à 3). */
    var nudges: Int
        get() = p.getInt("nudges", 2)
        set(v) = p.edit().putInt("nudges", v).apply()

    var compass: String
        get() = p.getString("compass", "") ?: ""
        set(v) = p.edit().putString("compass", v).apply()

    var values: List<String>
        get() = strings("values")
        set(v) = putStrings("values", v)

    var rights: List<String>
        get() = strings("rights")
        set(v) = putStrings("rights", v)

    // ——— Compteur d'« il faut » ———

    fun count(day: Long): Int = p.getInt("count_$day", 0)
    fun setCount(day: Long, v: Int) = p.edit().putInt("count_$day", v.coerceAtLeast(0)).apply()
    fun counts(today: Long, days: Int) = (days - 1 downTo 0).map { count(today - it) }

    // ——— Programme ———

    fun entry(n: Int): DayEntry = p.getString("day_$n", null)?.let { DayEntry.from(JSONObject(it)) } ?: DayEntry()
    fun saveEntry(n: Int, e: DayEntry) = p.edit().putString("day_$n", e.toJson().toString()).apply()

    fun closed(): Map<Int, Pair<Boolean, Long>> = (1..Program.size).mapNotNull { n ->
        val e = entry(n)
        if (e.closedOn >= 0) n to (e.done to e.closedOn) else null
    }.toMap()

    fun states(today: Long = today()) = Program.states(closed(), today, freeMode)

    // ——— Listes ———

    var rules: List<Rule>
        get() = list("rules").map(Rule::from)
        set(v) = putList("rules", v.map { it.toJson() })

    fun saveRule(r: Rule) { rules = rules.filter { it.id != r.id } + r }
    fun deleteRule(id: Long) { rules = rules.filter { it.id != id } }

    var wishes: List<Wish>
        get() = list("wishes").map(Wish::from)
        set(v) = putList("wishes", v.map { it.toJson() })

    var experiments: List<Experiment>
        get() = list("experiments").map(Experiment::from)
        set(v) = putList("experiments", v.map { it.toJson() })

    fun experiment(id: Long) = experiments.firstOrNull { it.id == id }
    fun saveExperiment(e: Experiment) {
        val l = experiments.toMutableList()
        val i = l.indexOfFirst { it.id == e.id }
        if (i >= 0) l[i] = e else l.add(e)
        experiments = l
    }
    fun deleteExperiment(id: Long) { experiments = experiments.filter { it.id != id } }

    var tests: List<TestResult>
        get() = list("tests").map { TestResult(it.getLong("date"), it.getInt("score")) }
        set(v) = putList("tests", v.map { JSONObject().put("date", it.date).put("score", it.score) })

    fun addTest(score: Int) { tests = tests + TestResult(System.currentTimeMillis(), score) }

    fun clear() = p.edit().clear().apply()

    private fun list(key: String): List<JSONObject> {
        val a = JSONArray(p.getString(key, "[]"))
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun putList(key: String, v: List<JSONObject>) = p.edit().putString(key, JSONArray(v).toString()).apply()

    private fun strings(key: String): List<String> {
        val a = JSONArray(p.getString(key, "[]"))
        return (0 until a.length()).map { a.getString(it) }
    }

    private fun putStrings(key: String, v: List<String>) = p.edit().putString(key, JSONArray(v).toString()).apply()

    companion object {
        /** Aujourd'hui, en jours depuis le 1er janvier 1970 (heure locale). */
        fun today(now: Long = System.currentTimeMillis()): Long {
            val off = TimeZone.getDefault().getOffset(now)
            return Math.floorDiv(now + off, 86_400_000L)
        }

        /** Le début (minuit, heure locale) d'un jour donné. */
        fun startOf(day: Long): Long {
            val c = Calendar.getInstance()
            c.timeInMillis = day * 86_400_000L
            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = day * 86_400_000L }
            c.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
            c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }
    }
}

/** Identifiants uniques (l'heure en millisecondes, sans doublon même si on crée deux choses d'affilée). */
object Ids {
    private var last = 0L
    @Synchronized
    fun next(): Long {
        val n = maxOf(System.currentTimeMillis(), last + 1)
        last = n
        return n
    }
}
