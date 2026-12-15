package com.discolow.pilote.agent

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Ce que Pilote a appris de ses erreurs : des leçons courtes, rangées par appli (ou générales),
 * rappelées à l'IA lors des tâches suivantes.
 */
class Memory(private val file: File, private val max: Int = 80) {

    /** [app] : nom de l'appli concernée, ou "" pour une leçon générale. */
    data class Lesson(val app: String, val text: String, val created: Long, val uses: Int = 0, val fromUser: Boolean = false) {
        fun line() = (if (app.isBlank()) "" else "$app : ") + text
    }

    @Synchronized fun all(): List<Lesson> = load()

    /** Ajoute une leçon, sauf si elle existe déjà (même appli, même sens à peu près). Renvoie true si ajoutée. */
    @Synchronized fun add(app: String, text: String, fromUser: Boolean = false, now: Long = System.currentTimeMillis()): Boolean {
        val t = text.trim().trimEnd('.').trim().take(220)
        if (t.length < 8) return false
        val list = load()
        val key = Safety.normalize(t)
        if (list.any { sameApp(it.app, app) && similar(Safety.normalize(it.text), key) }) return false
        list.add(Lesson(app.trim().take(40), t, now, fromUser = fromUser))
        // Trop de leçons : on oublie d'abord les plus anciennes qui n'ont jamais servi (jamais celles de l'utilisateur).
        while (list.size > max) {
            val victim = list.filter { !it.fromUser }.minWithOrNull(compareBy<Lesson> { it.uses }.thenBy { it.created }) ?: list.first()
            list.remove(victim)
        }
        save(list); return true
    }

    @Synchronized fun remove(lesson: Lesson) {
        val list = load()
        if (list.removeAll { it.created == lesson.created && it.text == lesson.text }) save(list)
    }

    @Synchronized fun clear() = save(ArrayList())

    /**
     * Les leçons utiles maintenant : celles de l'appli à l'écran, celles des applis citées dans l'objectif,
     * puis les générales. Au plus [limit], les plus récentes d'abord.
     */
    @Synchronized fun relevant(goal: String, app: String, packageName: String, limit: Int = 8): List<Lesson> {
        val g = Safety.normalize(goal)
        val list = load()
        fun score(l: Lesson): Int = when {
            l.app.isBlank() -> 1
            sameApp(l.app, app) || (packageName.isNotBlank() && Safety.normalize(packageName).contains(Safety.normalize(l.app).replace(" ", ""))) -> 3
            Safety.normalize(l.app).let { it.length >= 3 && Regex("\\b" + Regex.escape(it) + "\\b").containsMatchIn(g) } -> 2
            else -> 0
        }
        return list.map { it to score(it) }.filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Lesson, Int>> { it.second }.thenByDescending { it.first.created })
            .take(limit).map { it.first }
    }

    /** Compte que ces leçons ont servi (une fois par tâche) : les plus utiles sont gardées le plus longtemps. */
    @Synchronized fun markUsed(lessons: Collection<Lesson>) {
        val list = load()
        var changed = false
        for (l in lessons) {
            val i = list.indexOfFirst { it.created == l.created && it.text == l.text }
            if (i >= 0) { list[i] = list[i].copy(uses = list[i].uses + 1); changed = true }
        }
        if (changed) save(list)
    }

    // Relu à chaque fois : l'appli (réglages) et le service peuvent le modifier chacun de leur côté.
    private fun load(): MutableList<Lesson> = runCatching {
        val a = JSONArray(file.readText())
        MutableList(a.length()) { i ->
            val o = a.getJSONObject(i)
            Lesson(o.optString("app"), o.getString("text"), o.optLong("created"), o.optInt("uses"), o.optBoolean("user"))
        }
    }.getOrElse { ArrayList() }

    private fun save(list: List<Lesson>) {
        val a = JSONArray()
        for (l in list) a.put(JSONObject().put("app", l.app).put("text", l.text).put("created", l.created).put("uses", l.uses).put("user", l.fromUser))
        runCatching { file.parentFile?.mkdirs(); file.writeText(a.toString(1)) }
    }

    companion object {
        fun sameApp(a: String, b: String): Boolean {
            val x = Safety.normalize(a).trim(); val y = Safety.normalize(b).trim()
            if (x.isEmpty() || y.isEmpty()) return x == y
            return x == y || (x.length >= 3 && y.contains(x)) || (y.length >= 3 && x.contains(y))
        }

        /** Deux leçons disent la même chose : l'une contient l'autre, ou elles partagent presque tous leurs mots. */
        fun similar(a: String, b: String): Boolean {
            if (a == b || a.contains(b) || b.contains(a)) return true
            val wa = a.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }.toSet()
            val wb = b.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }.toSet()
            if (wa.isEmpty() || wb.isEmpty()) return false
            return (wa intersect wb).size.toDouble() / minOf(wa.size, wb.size) >= 0.8
        }

        /**
         * Lit les leçons écrites par l'IA, une par ligne : « WhatsApp | leçon » ou « général | leçon ».
         * « AUCUNE » (ou rien d'utilisable) donne une liste vide.
         */
        fun parse(text: String): List<Pair<String, String>> = text.lines().mapNotNull { raw ->
            val line = raw.trim().trimStart('-', '*', '•', ' ').replace(Regex("^\\d+[.)]\\s*"), "").trim()
            val i = line.indexOf('|')
            if (i <= 0) return@mapNotNull null
            val app = line.substring(0, i).trim().trim('*', '«', '»', '"', ' ')
            val lesson = line.substring(i + 1).trim().trim('"')
            if (lesson.length < 8 || Safety.normalize(lesson).startsWith("aucune")) return@mapNotNull null
            val general = Safety.normalize(app).let { it.startsWith("general") || it == "tous" || it == "toutes" || it == "android" }
            (if (general) "" else app) to lesson
        }.take(3)

        /** « Retiens que … » / « Retiens : … » / « N'oublie pas que … » : la leçon dictée par l'utilisateur, sinon null. */
        fun userLesson(goal: String): String? {
            val m = Regex("^\\s*(retiens(?:\\s+bien)?|souviens[- ]toi|n'oublie pas|n’oublie pas|rappelle[- ]toi)\\s*(que|qu'|qu’|:|,)?\\s*", RegexOption.IGNORE_CASE).find(goal)
                ?: return null
            return goal.substring(m.range.last + 1).trim().takeIf { it.length >= 8 }?.replaceFirstChar { it.uppercase() }
        }
    }
}
