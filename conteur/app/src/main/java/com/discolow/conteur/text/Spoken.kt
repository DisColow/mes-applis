package com.discolow.conteur.text

/** Écrit le texte comme il se prononce : la synthèse vocale lit mal les chiffres, les abréviations et les capitales. */
object Spoken {

    fun of(text: String, lang: String): String {
        var t = text.replace(Regex("[«»“”\"*_\\[\\]]"), " ").replace(Regex("^\\s*[—–-]+\\s*"), "").replace(Regex("\\s[—–]\\s"), ", ").replace("—", ", ").replace("…", "...")
        t = if (lang == "fr") french(t) else english(t)
        // Un mot tout en capitales serait épelé.
        t = Regex("\\p{Lu}{4,}(?:-\\p{Lu}+)*").replace(t) { it.value.lowercase().replaceFirstChar { c -> c.uppercase() } }
        t = t.replace(Regex("\\s+([,.])"), "$1").replace(Regex(",\\s*([,.!?])"), "$1").replace(Regex("\\s+"), " ").trim().trimStart(',', '.', ';', ':', ' ')
        return if (t.none { it.isLetterOrDigit() }) "" else t
    }

    private fun french(s: String): String {
        var t = s
        for ((a, b) in listOf("MM." to "messieurs", "M." to "monsieur", "Mme" to "madame", "Mmes" to "mesdames", "Mlle" to "mademoiselle", "Mlles" to "mesdemoiselles", "Mgr" to "monseigneur", "Dr" to "docteur", "St" to "saint", "Ste" to "sainte", "etc." to "et cetera", "n°" to "numéro", "N°" to "numéro", "p." to "page"))
            t = t.replace(Regex("(?<![\\p{L}.])" + Regex.escape(a) + (if (a == "M.") "(?=\\s\\p{Lu})" else "(?![\\p{L}])")), b)
        t = Regex("(?i)\\b(chapitre|livre|tome|partie|acte|scène|volume)\\s+([IVXLC]+)\\b").replace(t) { it.groupValues[1] + " " + frNumber(roman(it.groupValues[2])) }
        t = Regex("\\b([IVXLC]+)(er|e|ème|re)\\b").replace(t) { frOrdinal(roman(it.groupValues[1]), it.groupValues[2] == "re") }
        // Louis XIV, François Ier, Henri IV.
        t = Regex("(?<=\\p{Lu}[\\p{Ll}]{2,15}\\s)([IVX]{2,}|V|X)\\b").replace(t) { frNumber(roman(it.value)) }
        t = Regex("\\b(\\d+)(er|re|e|ème|nd|nde)\\b").replace(t) { frOrdinal(it.groupValues[1].toLongOrNull()?.toInt() ?: 0, it.groupValues[2] == "re") }
        t = Regex("\\b(\\d{1,2})\\s?h\\s?(\\d{2})?\\b").replace(t) { m ->
            val h = m.groupValues[1].toInt()
            (if (h == 1) "une heure" else frNumber(h) + " heures") + m.groupValues[2].takeIf { it.isNotEmpty() && it != "00" }?.let { " " + frNumber(it.toInt()) }.orEmpty()
        }
        t = t.replace(Regex("(?<=\\d)[\\s\\u00a0\\u202f](?=\\d{3}(?!\\d))"), "")
        t = Regex("(\\d+),(\\d+)").replace(t) { "${num(it.groupValues[1], ::frNumber)} virgule ${num(it.groupValues[2], ::frNumber)}" }
        t = Regex("\\d+").replace(t) { num(it.value, ::frNumber) }
        return t.replace("%", " pour cent").replace("€", " euros").replace("&", " et ").replace("°", " degrés")
    }

    private fun english(s: String): String {
        var t = s
        for ((a, b) in listOf("Mr" to "mister", "Mrs" to "missus", "Dr" to "doctor", "St" to "saint", "etc" to "et cetera")) t = t.replace(Regex("\\b$a\\b\\.?"), b)
        t = Regex("(?i)\\b(chapter|book|part|act|volume)\\s+([IVXLC]+)\\b").replace(t) { it.groupValues[1] + " " + enNumber(roman(it.groupValues[2])) }
        t = t.replace(Regex("(?<=\\d),(?=\\d{3})"), "")
        // Une année : nineteen eighty-four.
        t = Regex("\\b(1[1-9])(\\d\\d)\\b").replace(t) { m -> enNumber(m.groupValues[1].toInt()) + " " + m.groupValues[2].toInt().let { if (it == 0) "hundred" else if (it < 10) "oh " + enNumber(it) else enNumber(it) } }
        t = Regex("\\d+").replace(t) { num(it.value, ::enNumber) }
        return t.replace("%", " percent").replace("&", " and ")
    }

    private fun num(s: String, f: (Int) -> String) = s.toIntOrNull()?.takeIf { it < 1_000_000_000 }?.let(f) ?: s.map { f(it - '0') }.joinToString(" ")

    fun roman(s: String): Int {
        val v = s.uppercase().map { when (it) { 'I' -> 1; 'V' -> 5; 'X' -> 10; 'L' -> 50; 'C' -> 100; 'D' -> 500; else -> 1000 } }
        return v.indices.sumOf { if (it + 1 < v.size && v[it] < v[it + 1]) -v[it] else v[it] }
    }

    private val U = "zéro un deux trois quatre cinq six sept huit neuf dix onze douze treize quatorze quinze seize dix-sept dix-huit dix-neuf".split(" ")
    private val T = listOf("", "", "vingt", "trente", "quarante", "cinquante", "soixante", "soixante", "quatre-vingt", "quatre-vingt")

    fun frNumber(n: Int): String = when {
        n < 20 -> U[maxOf(0, n)]
        n < 100 -> {
            val t = n / 10; val u = if (t == 7 || t == 9) n % 10 + 10 else n % 10
            when { u == 0 -> if (t == 8) "quatre-vingts" else T[t]; (u == 1 || u == 11) && t < 8 -> T[t] + " et " + U[u]; else -> T[t] + "-" + U[u] }
        }
        n < 1000 -> { val c = n / 100; val r = n % 100; (if (c == 1) "cent" else U[c] + " cent" + if (r == 0) "s" else "") + if (r > 0) " " + frNumber(r) else "" }
        n < 1_000_000 -> { val m = n / 1000; val r = n % 1000; (if (m == 1) "mille" else frNumber(m).removeSuffix(if (m % 100 == 0 || m % 100 == 80) "s" else "") + " mille") + if (r > 0) " " + frNumber(r) else "" }
        else -> { val m = n / 1_000_000; val r = n % 1_000_000; frNumber(m) + (if (m > 1) " millions" else " million") + if (r > 0) " " + frNumber(r) else "" }
    }

    fun frOrdinal(n: Int, feminine: Boolean = false): String = if (n == 1) (if (feminine) "première" else "premier") else {
        val c = frNumber(n)
        when { c.endsWith("cinq") -> c + "uième"; c.endsWith("neuf") -> c.dropLast(1) + "vième"; c.endsWith("vingts") -> c.dropLast(1) + "ième"; c.endsWith("e") -> c.dropLast(1) + "ième"; else -> c + "ième" }
    }

    private val EU = "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen".split(" ")
    private val ET = "_ _ twenty thirty forty fifty sixty seventy eighty ninety".split(" ")
    fun enNumber(n: Int): String = when {
        n < 20 -> EU[maxOf(0, n)]
        n < 100 -> ET[n / 10] + if (n % 10 > 0) "-" + EU[n % 10] else ""
        n < 1000 -> EU[n / 100] + " hundred" + if (n % 100 > 0) " and " + enNumber(n % 100) else ""
        n < 1_000_000 -> enNumber(n / 1000) + " thousand" + if (n % 1000 > 0) " " + enNumber(n % 1000) else ""
        else -> enNumber(n / 1_000_000) + " million" + if (n % 1_000_000 > 0) " " + enNumber(n % 1_000_000) else ""
    }
}
