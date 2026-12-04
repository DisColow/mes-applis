package com.discolow.pilote.agent

/** Retrouve une appli installée d'après le nom donné par l'IA (« whatsapp », « parametres »…). */
object AppMatcher {

    data class App(val label: String, val packageName: String)

    private val ALIASES = mapOf(
        "parametres" to listOf("settings", "reglages"), "settings" to listOf("parametres", "reglages"),
        "appareil photo" to listOf("camera", "photo"), "camera" to listOf("appareil photo"),
        "telephone" to listOf("phone", "appels", "dialer"), "messages" to listOf("sms", "messagerie"),
        "sms" to listOf("messages", "messagerie"), "galerie" to listOf("photos", "gallery"), "photos" to listOf("galerie", "gallery"),
        "agenda" to listOf("calendar", "calendrier"), "calendrier" to listOf("agenda", "calendar"),
        "horloge" to listOf("clock", "alarme", "reveil"), "reveil" to listOf("horloge", "clock", "alarme"),
        "navigateur" to listOf("chrome", "browser"), "internet" to listOf("chrome", "browser"),
        "mail" to listOf("gmail", "email"), "email" to listOf("gmail", "mail"), "maps" to listOf("google maps", "plans"),
        "store" to listOf("play store"), "play" to listOf("play store"), "contacts" to listOf("contacts"),
        "calculatrice" to listOf("calculator"), "meteo" to listOf("weather"), "fichiers" to listOf("files", "gestionnaire"),
    )

    /** Meilleure appli pour [query], ou null si rien n'est assez proche. */
    fun best(query: String, apps: List<App>): App? = ranked(query, apps).firstOrNull()

    fun ranked(query: String, apps: List<App>): List<App> {
        val q = Safety.normalize(query).trim()
        if (q.isEmpty()) return emptyList()
        val queries = listOf(q) + (ALIASES[q] ?: emptyList())
        return apps.mapNotNull { app ->
            val l = Safety.normalize(app.label).trim()
            val p = app.packageName.lowercase()
            val s = queries.mapIndexed { i, qq -> score(qq, l, p) - i * 3 }.max()
            if (s > 0) app to s else null
        }.sortedByDescending { it.second }.map { it.first }
    }

    private fun score(q: String, label: String, pkg: String): Int = when {
        label == q -> 100
        label.startsWith(q) -> 80
        label.split(' ', '-', '.').any { it == q } -> 75
        label.contains(q) -> 60
        q.contains(label) && label.length >= 4 -> 50
        pkg.split('.').any { it == q.replace(" ", "") } -> 45
        pkg.contains(q.replace(" ", "")) -> 35
        q.length >= 5 && distance(q, label) <= 2 -> 30
        else -> 0
    }

    private fun distance(a: String, b: String): Int {
        val d = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = d[0]; d[0] = i
            for (j in 1..b.length) {
                val tmp = d[j]
                d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return d[b.length]
    }
}
