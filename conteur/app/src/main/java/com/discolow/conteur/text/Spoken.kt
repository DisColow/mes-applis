package com.discolow.conteur.text

/** Écrit le texte comme il se prononce : la synthèse vocale lit mal les chiffres, les abréviations et les capitales. */
object Spoken {

    fun of(text: String, lang: String): String {
        var t = text.replace(Regex("[«»“”\"*_\\[\\]]"), " ").replace(Regex("^\\s*[—–-]+\\s*"), "").replace(Regex("\\s[—–]\\s"), ", ").replace("—", ", ").replace("…", "...")
        t = if (lang == "fr") french(t) else english(t)
        // Un mot tout en capitales serait épelé, ce qui ne convient qu'aux sigles sans voyelle (SNCF).
        t = Regex("\\p{Lu}{4,}(?:-\\p{Lu}+)*").replace(t) { if (it.value.none { c -> c in "AEIOUYÀÂÉÈÊËÎÏÔŒÙÛ" }) it.value else it.value.lowercase().replaceFirstChar { c -> c.uppercase() } }
        t = t.replace(Regex("\\s+([,.])"), "$1").replace(Regex(",\\s*([,.!?])"), "$1").replace(Regex("\\s+"), " ").trim().trimStart(',', '.', ';', ':', ' ')
        return if (t.none { it.isLetterOrDigit() }) "" else t
    }

    private fun french(s: String): String {
        var t = s
        for ((a, b) in listOf("MM." to "messieurs", "M." to "monsieur", "Mme" to "madame", "Mmes" to "mesdames", "Mlle" to "mademoiselle", "Mlles" to "mesdemoiselles", "Mgr" to "monseigneur", "Dr" to "docteur", "St" to "saint", "Ste" to "sainte", "etc." to "et cetera", "n°" to "numéro", "N°" to "numéro", "p." to "page"))
            t = t.replace(Regex("(?<![\\p{L}.])" + Regex.escape(a) + (if (a == "M.") "(?=\\s\\p{Lu})" else "(?![\\p{L}])")), b)
        t = Regex("(?<![\\p{L}\\d])((?i:chapitre|livre|tome|partie|acte|scène|volume))\\s+([IVXLC]+)(?![\\p{L}\\d'’])").replace(t) { m -> numeral(m.groupValues[2])?.let { m.groupValues[1] + " " + frNumber(it) } ?: m.value }
        t = Regex("(?<![\\p{L}\\d])((?i:chapitre|tome))\\s+([ivx]+)(?![\\p{L}\\d'’])").replace(t) { m -> numeral(m.groupValues[2])?.let { m.groupValues[1] + " " + frNumber(it) } ?: m.value }
        // XXe siècle, mais pas « Le », « Ce » ni « Ver ».
        t = Regex("(?<![\\p{L}\\d])(?![ILC]e(?!\\p{L}))(I(?=er|re)|[IVXLC]+(?=(?:e|ème)(?!\\p{L})))(er|e|ème|re)(?![\\p{L}\\d])").replace(t) { m -> numeral(m.groupValues[1])?.let { frOrdinal(it, m.groupValues[2] == "re") } ?: m.value }
        // Louis XIV, François Ier, Henri IV.
        t = Regex("(?<=\\p{Lu}[\\p{Ll}]{2,15}\\s)(?<!(?:Monsieur|Madame|Mademoiselle|Docteur|Professeur|Agent)\\s)([IVX]{2,}|V|X)(?![\\p{L}\\d'’])").replace(t) { m -> numeral(m.value)?.let(::frNumber) ?: m.value }
        t = Regex("\\b(\\d+)(er|re|e|ème|nd|nde)(s?)\\b").replace(t) { frOrdinal(it.groupValues[1].toLongOrNull()?.toInt() ?: 0, it.groupValues[2] == "re") + it.groupValues[3] }
        t = Regex("\\b(\\d{1,2})\\s?h\\s?(\\d{2})?\\b").replace(t) { m ->
            val h = m.groupValues[1].toInt()
            (if (h == 1) "une heure" else frNumber(h) + " heures") + m.groupValues[2].takeIf { it.isNotEmpty() && it != "00" }?.let { " " + frNumber(it.toInt()) }.orEmpty()
        }
        // 06 12 34 56 78 : par paires, avant de prendre les espaces pour des milliers.
        t = Regex("(?<!\\d)0\\d(?:[ .\\u00a0]\\d{2}){4}(?!\\d)").replace(t) { m -> m.value.split(' ', '.', '\u00a0').joinToString(", ") { p -> (if (p[0] == '0') "zéro " else "") + (if (p == "00") "zéro" else frNumber(p.toInt())) } }
        t = Regex("\\b(\\d{1,2})([/.])(\\d{1,2})\\2(\\d{4}|\\d{2})\\b").replace(t) { m ->
            val day = m.groupValues[1].toInt(); val month = m.groupValues[3].toInt()
            if (day in 1..31 && month in 1..12) (if (day == 1) "premier" else frNumber(day)) + " " + MONTHS[month - 1] + " " + frNumber(m.groupValues[4].toInt()) else m.value
        }
        t = t.replace(Regex("(?<=\\d)[\\s\\u00a0\\u202f](?=\\d{3}(?!\\d))"), "")
        // Un 4x4 est une voiture ; ailleurs, 3 x 4 se lit « trois par quatre ».
        t = Regex("(?i)\\b4\\s?[x×]\\s?4\\b").replace(t, "quatre-quatre")
        t = Regex("(?<=\\d)\\s?[x×]\\s?(?=\\d)", RegexOption.IGNORE_CASE).replace(t, " par ")
        t = Regex("(?i)(?<=\\d)\\s?[x×](?![\\p{L}\\d])").replace(t, " fois")
        t = Regex("(?<!\\d)1/2(?=\\s?(?:heure|journée|page|bouteille)\\b)").replace(t, "une demi")
        t = Regex("(?<!\\d)1/2(?![\\d/])").replace(t, "un demi")
        t = Regex("(?<!\\d)1/3(?![\\d/])").replace(t, "un tiers").replace(Regex("(?<!\\d)([13])/4(?![\\d/])")) { if (it.groupValues[1] == "1") "un quart" else "trois quarts" }
        t = Regex("(?<=\\d)/(?=\\d)").replace(t, " sur ")
        t = Regex("(\\d+)(?:[,.](\\d{1,2}))?\\s?([€$£])(?![\\p{L}\\d])").replace(t) { m ->
            val n = m.groupValues[1]; val cents = m.groupValues[2]; val one = n.toLongOrNull().let { it != null && it < 2 }
            val coin = when (m.groupValues[3]) { "€" -> "euro"; "$" -> "dollar"; else -> "livre" } + if (one) "" else "s"
            (if (n == "1" && coin == "livre") "une" else num(n, ::frNumber)) + (if (Regex("[1-9]\\d*000000").matches(n)) (if (coin.startsWith("e")) " d'" else " de ") else " ") + coin + if (cents.isEmpty() || cents.toInt() == 0) "" else " " + frNumber(if (cents.length == 1) cents.toInt() * 10 else cents.toInt())
        }
        // 1,80 m : un mètre quatre-vingts.
        t = Regex("\\b(\\d),(\\d{2})\\s?m(?![\\p{L}\\d²³/'’])").replace(t) { m -> m.groupValues[1] + (if (m.groupValues[1].toInt() < 2) " mètre " else " mètres ") + m.groupValues[2] }
        t = Regex("(\\d+(?:,\\d+)?)\\s?(" + UNITS.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) } + ")(?![\\p{L}\\d²³/'’])").replace(t) { m ->
            val (one, many, feminine) = UNITS.getValue(m.groupValues[2]); val single = m.groupValues[1].substringBefore(',').toLongOrNull().let { it != null && it < 2 }
            (if (feminine && m.groupValues[1] == "1") "une" else m.groupValues[1]) + " " + if (single) one else many
        }
        // Des lettres collées à des chiffres (A4, PS5, 2CV) : on les sépare, le nombre se lit en entier.
        t = Regex("(?<=\\p{Lu})-?(?=\\d)|(?<=\\d)(?=\\p{Lu})").replace(t, " ")
        // -5 en début de nombre ; 1914-1918 se lit sans rien.
        t = Regex("(?<![\\p{L}\\d])[-−](?=\\d)").replace(t, "moins ").replace(Regex("(?<=\\d)[-–](?=\\d)"), " ")
        t = Regex("(\\d+),(\\d+)").replace(t) { "${num(it.groupValues[1], ::frNumber)} virgule ${num(it.groupValues[2], ::frNumber)}" }
        t = Regex("\\d+").replace(t) { num(it.value, ::frNumber) }
        return t.replace("%", " pour cent").replace("€", " euros").replace("$", " dollars").replace("£", " livres").replace("&", " et ").replace("°", " degrés")
            .replace("+", " plus ").replace("=", " égale ").replace("²", " au carré").replace("³", " au cube")
    }

    private fun english(s: String): String {
        var t = s
        for ((a, b) in listOf("Mr" to "mister", "Mrs" to "missus", "Dr" to "doctor", "St" to "saint", "etc" to "et cetera")) t = t.replace(Regex("\\b$a\\b\\.?"), b)
        // « the book I read » : I n'est un chiffre qu'après un titre à majuscule.
        t = Regex("(?<![\\p{L}\\d])(Chapter|Book|Part|Act|Volume|CHAPTER|BOOK|PART|ACT|VOLUME|(?:chapter|book|part|act|volume)(?!\\s+I\\b))\\s+([IVXLC]+)(?![\\p{L}\\d'’])").replace(t) { m -> numeral(m.groupValues[2])?.let { m.groupValues[1] + " " + enNumber(it) } ?: m.value }
        t = t.replace(Regex("(?<=\\d),(?=\\d{3})"), "")
        // Une année : nineteen eighty-four.
        t = Regex("\\b(1[1-9])(\\d\\d)\\b").replace(t) { m -> enNumber(m.groupValues[1].toInt()) + " " + m.groupValues[2].toInt().let { if (it == 0) "hundred" else if (it < 10) "oh " + enNumber(it) else enNumber(it) } }
        t = Regex("\\d+").replace(t) { num(it.value, ::enNumber) }
        return t.replace("%", " percent").replace("&", " and ")
    }

    private fun num(s: String, f: (Int) -> String) = s.toIntOrNull()?.takeIf { it < 1_000_000_000 }?.let(f) ?: s.map { f(it - '0') }.joinToString(" ")

    /** La valeur d'un nombre romain bien écrit (XIV), ou rien (« IL », « CIVIL »). */
    private fun numeral(s: String) = s.takeIf { Regex("(?i)(?=.)C{0,3}(?:XC|XL|L?X{0,3})(?:IX|IV|V?I{0,3})").matches(it) }?.let(::roman)

    fun roman(s: String): Int {
        val v = s.uppercase().map { when (it) { 'I' -> 1; 'V' -> 5; 'X' -> 10; 'L' -> 50; 'C' -> 100; 'D' -> 500; else -> 1000 } }
        return v.indices.sumOf { if (it + 1 < v.size && v[it] < v[it + 1]) -v[it] else v[it] }
    }

    private val MONTHS = "janvier février mars avril mai juin juillet août septembre octobre novembre décembre".split(" ")
    private class Unit3(val one: String, val many: String, val feminine: Boolean) { operator fun component1() = one; operator fun component2() = many; operator fun component3() = feminine }
    private val UNITS: Map<String, Unit3> = listOf(
        "km/h" to "kilomètre-heure/kilomètres-heure", "m/s" to "mètre par seconde/mètres par seconde", "km²" to "kilomètre carré/kilomètres carrés", "km" to "kilomètre", "m²" to "mètre carré/mètres carrés", "m³" to "mètre cube/mètres cubes",
        "cm" to "centimètre", "mm" to "millimètre", "m" to "mètre", "kg" to "kilo", "g" to "gramme", "mg" to "milligramme", "l" to "litre", "L" to "litre", "cl" to "centilitre", "ml" to "millilitre",
        "ha" to "hectare", "min" to "+minute", "mn" to "+minute", "s" to "+seconde", "°C" to "degré Celsius/degrés Celsius", "° C" to "degré Celsius/degrés Celsius", "°" to "degré", "ch" to "cheval/chevaux", "CV" to "chevaux/chevaux",
        "Go" to "gigaoctet", "Mo" to "mégaoctet", "W" to "watt", "kW" to "kilowatt", "V" to "volt",
    ).associate { (k, v) -> val w = v.removePrefix("+").split('/'); k to Unit3(w[0], w.getOrElse(1) { w[0] + "s" }, v[0] == '+') }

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
