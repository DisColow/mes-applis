package com.discolow.pilote.agent

import org.json.JSONObject

/**
 * Lit l'action renvoyée par l'IA : un objet JSON comme
 * `{"vu":"…","intention":"…","action":"toucher","element":12}`. Tolère le texte autour, les blocs ```json,
 * les noms anglais ou français, les nombres écrits en texte.
 */
object ActionParser {

    class ParseError(message: String) : Exception(message)

    /** Extrait le premier objet JSON complet du texte, puis le convertit en action. */
    fun parse(text: String): Action = fromJson(extractJson(text) ?: throw ParseError("aucun JSON dans la réponse"))

    fun extractJson(text: String): JSONObject? {
        var start = text.indexOf('{')
        while (start >= 0) {
            var depth = 0
            var inString = false
            var escape = false
            for (i in start until text.length) {
                val c = text[i]
                if (inString) {
                    if (escape) escape = false
                    else if (c == '\\') escape = true
                    else if (c == '"') inString = false
                    continue
                }
                when (c) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            try { return JSONObject(text.substring(start, i + 1)) } catch (_: Exception) { break }
                        }
                    }
                }
            }
            start = text.indexOf('{', start + 1)
        }
        return null
    }

    private val NAMES = mapOf(
        "tap" to "tap", "click" to "tap", "toucher" to "tap", "touche" to "tap", "appuyer" to "tap", "cliquer" to "tap",
        "long_press" to "long", "longpress" to "long", "appui_long" to "long", "long" to "long",
        "type" to "type", "write" to "type", "ecrire" to "type", "écrire" to "type", "saisir" to "type", "input_text" to "type",
        "scroll" to "scroll", "defiler" to "scroll", "défiler" to "scroll",
        "swipe" to "swipe", "glisser" to "swipe",
        "back" to "back", "retour" to "back",
        "home" to "home", "accueil" to "home",
        "recents" to "recents", "recentes" to "recents", "récentes" to "recents",
        "notifications" to "notifications",
        "open_app" to "open", "openapp" to "open", "ouvrir_appli" to "open", "ouvrir" to "open", "launch" to "open",
        "wait" to "wait", "attendre" to "wait",
        "ask" to "ask", "question" to "ask", "demander" to "ask",
        "done" to "done", "finish" to "done", "fini" to "done", "terminer" to "done", "termine" to "done", "terminé" to "done",
        "fail" to "fail", "abandon" to "fail", "abandonner" to "fail", "impossible" to "fail",
    )

    fun fromJson(o: JSONObject): Action {
        val rawName = str(o, "action", "type_action", "nom", "tool", "name")
            ?: throw ParseError("pas de champ \"action\"")
        val name = NAMES[rawName.trim().lowercase().replace(' ', '_').replace('-', '_')]
            ?: throw ParseError("action inconnue : $rawName")
        val why = str(o, "intention", "raison", "why", "reason", "pourquoi") ?: ""
        val target = int(o, "element", "élément", "target", "id", "cible")
        val x = int(o, "x"); val y = int(o, "y")
        return when (name) {
            "tap" -> { need(target != null || (x != null && y != null), "toucher : élément ou x,y manquant"); Action.Tap(target, x, y, why) }
            "long" -> { need(target != null || (x != null && y != null), "appui long : élément ou x,y manquant"); Action.LongPress(target, x, y, why) }
            "type" -> Action.Type(target, str(o, "texte", "text", "valeur", "value") ?: throw ParseError("écrire : texte manquant"),
                bool(o, "valider", "enter", "submit", "entree", "entrée") ?: false, why)
            "scroll" -> Action.Scroll(direction(str(o, "direction", "sens") ?: "bas"), target, why)
            "swipe" -> Action.Swipe(
                int(o, "x1") ?: throw ParseError("glisser : x1 manquant"), int(o, "y1") ?: throw ParseError("glisser : y1 manquant"),
                int(o, "x2") ?: throw ParseError("glisser : x2 manquant"), int(o, "y2") ?: throw ParseError("glisser : y2 manquant"), why)
            "back" -> Action.Back(why)
            "home" -> Action.Home(why)
            "recents" -> Action.Recents(why)
            "notifications" -> Action.Notifications(why)
            "open" -> Action.OpenApp(str(o, "appli", "app", "nom_appli", "application", "package") ?: throw ParseError("ouvrir : nom d'appli manquant"), why)
            "wait" -> Action.Wait((int(o, "secondes", "seconds", "duree", "durée") ?: 2).coerceIn(1, 15), why)
            "ask" -> Action.Ask(str(o, "question", "texte", "text", "message") ?: throw ParseError("question manquante"), why)
            "done" -> Action.Done(str(o, "message", "resume", "résumé", "summary", "texte", "text") ?: "C'est fait.",
                bool(o, "reussi", "réussi", "success") ?: true, why)
            "fail" -> Action.Done(str(o, "message", "raison", "reason", "texte", "text") ?: "Je n'y arrive pas.", false, why)
            else -> throw ParseError("action inconnue : $rawName")
        }
    }

    /** Ce que l'IA dit voir à l'écran (champ « vu »), ou "". */
    fun seen(o: JSONObject): String = str(o, "vu", "observation", "ecran", "écran", "seen") ?: ""

    fun direction(s: String): Action.Direction = when (s.trim().lowercase()) {
        "up", "haut", "vers_le_haut", "monter" -> Action.Direction.UP
        "left", "gauche" -> Action.Direction.LEFT
        "right", "droite" -> Action.Direction.RIGHT
        else -> Action.Direction.DOWN
    }

    private fun need(ok: Boolean, msg: String) { if (!ok) throw ParseError(msg) }

    private fun str(o: JSONObject, vararg keys: String): String? {
        for (k in keys) if (o.has(k) && !o.isNull(k)) {
            val v = o.get(k).toString().trim()
            if (v.isNotEmpty()) return v
        }
        return null
    }

    private fun int(o: JSONObject, vararg keys: String): Int? {
        for (k in keys) if (o.has(k) && !o.isNull(k)) {
            val v = o.get(k)
            when (v) {
                is Number -> return v.toInt()
                is String -> Regex("-?\\d+").find(v)?.let { return it.value.toInt() }
            }
        }
        return null
    }

    private fun bool(o: JSONObject, vararg keys: String): Boolean? {
        for (k in keys) if (o.has(k) && !o.isNull(k)) {
            return when (val v = o.get(k)) {
                is Boolean -> v
                is Number -> v.toInt() != 0
                else -> v.toString().trim().lowercase() in setOf("true", "oui", "yes", "1", "vrai")
            }
        }
        return null
    }
}
