package com.discolow.echo.voice

import com.ibm.icu.text.RuleBasedNumberFormat
import com.ibm.icu.util.ULocale

/** Écrit les nombres en toutes lettres : le modèle de voix ne lit bien que des mots. */
object Numbers {
    /** Langues dont ICU ne connaît pas les nombres : ils restent en chiffres. */
    private val NONE = setOf("bn", "te", "mr", "gu", "kn", "ml", "pa", "or", "ur")
    private val names = HashMap<String, RuleBasedNumberFormat>()

    private class Words(val percent: String, val euro: String, val dollar: String, val pound: String, val degree: String)
    private val SIGNS = mapOf(
        "fr" to Words("pour cent", "euros", "dollars", "livres", "degrés"),
        "en" to Words("percent", "euros", "dollars", "pounds", "degrees"),
        "es" to Words("por ciento", "euros", "dólares", "libras", "grados"),
        "de" to Words("Prozent", "Euro", "Dollar", "Pfund", "Grad"),
        "it" to Words("per cento", "euro", "dollari", "sterline", "gradi"),
        "pt" to Words("por cento", "euros", "dólares", "libras", "graus"),
        "nl" to Words("procent", "euro", "dollar", "pond", "graden"))

    private val TIME = Regex("(?<![\\d:])([01]?\\d|2[0-3])(?::|\\s?h\\s?)([0-5]\\d)(?![\\d:])")
    private val HOUR = Regex("(?<!\\d)([01]?\\d|2[0-3])\\s?h(?!\\p{L}|\\d)")
    private val MONEY = Regex("([€$£])\\s?(\\d[\\d\\u00A0\\u202F .,]*\\d|\\d)")
    /** Un nombre, ses milliers séparés par une espace, un point ou une virgule, et ses décimales. */
    private val NUMBER = Regex("(?<![\\d.,])([-−](?=\\d))?(\\d{1,3}(?:[ \\u00A0\\u202F]\\d{3})+|\\d{1,3}(?:\\.\\d{3}){2,}|\\d{1,3}(?:,\\d{3}){2,}|\\d+)(?:([.,])(\\d+))?(?!\\d)")
    private val SIGN = Regex("(?<=[\\p{L}\\p{M}])\\s?(%|€|\\$|£|°\\s?C?)(?![\\p{L}\\d])")

    @Synchronized fun spell(text: String, lang: String): String {
        if (lang in NONE || text.none { it.isDigit() }) return text
        val f = names.getOrPut(lang) { RuleBasedNumberFormat(ULocale(if (lang == "tl") "fil" else lang), RuleBasedNumberFormat.SPELLOUT) }
        fun say(n: Long) = f.format(n).replace(HIDDEN, "")
        // Le chinois, le japonais et le thaï n'ont pas d'espaces : on n'en ajoute pas non plus.
        val gap = if (lang in setOf("zh", "ja", "th")) "" else " "
        var t = text.map { c -> if (c.isDigit() && c !in '0'..'9') '0' + Character.digit(c, 10) else c }.joinToString("")
        t = MONEY.replace(t) { it.groupValues[2] + " " + it.groupValues[1] }
        t = TIME.replace(t) { m ->
            val h = m.groupValues[1].toLong(); val min = m.groupValues[2].toLong()
            if (lang == "fr") (if (h == 1L) "une heure" else say(h) + " heures") + (if (min == 0L) "" else " " + say(min))
            else say(h) + (if (min == 0L) "" else gap + say(min))
        }
        if (lang == "fr") t = HOUR.replace(t) { m -> m.groupValues[1].toLong().let { if (it == 1L) "une heure" else say(it) + " heures" } }
        t = NUMBER.replace(t) { m ->
            val (minus, whole, mark, rest) = m.destructured
            val digits = whole.filter { it.isDigit() }
            fun each(s: String) = s.map { say((it - '0').toLong()) }.joinToString(gap)
            // « 1,250 » en anglais ou « 1.250 » ailleurs : des milliers, pas des décimales.
            val thousands = rest.length == 3 && whole.length <= 3 && whole != "0" && mark == (if (lang in DOT) "," else ".")
            val said = when {
                thousands -> say((digits + rest).toLong())
                rest.isNotEmpty() && digits.length < 16 -> f.format((digits + "." + rest.take(4)).toDouble()).replace(HIDDEN, "")
                // Un numéro de téléphone ou un code se dit chiffre par chiffre.
                digits.length > 12 || digits.length > 1 && digits[0] == '0' -> each(digits)
                digits.length == 4 && whole.length == 4 && digits[0] == '1' && digits[1] != '0' && minus.isEmpty() -> year(f, digits.toLong())
                else -> say(digits.toLong())
            }
            if (minus.isEmpty()) said else f.format(-1L).replace(HIDDEN, "").replace(say(1), "").trim() + gap + said
        }
        SIGNS[lang]?.let { w -> t = SIGN.replace(t) { m -> " " + when (m.groupValues[1][0]) { '%' -> w.percent; '€' -> w.euro; '$' -> w.dollar; '£' -> w.pound; else -> w.degree } } }
        return t
    }

    /** Césures et coupures invisibles qu'ICU glisse dans ses mots. */
    private val HIDDEN = Regex("[\\u00AD\\u200B]")
    private val DOT = setOf("en", "zh", "ja", "ko", "he", "hi", "ta", "th", "ms", "tl", "ar")
    private fun year(f: RuleBasedNumberFormat, n: Long): String {
        val rule = f.ruleSetNames.firstOrNull { it == "%spellout-numbering-year" }
        return (if (rule != null) f.format(n, rule) else f.format(n)).replace(HIDDEN, "")
    }
}
