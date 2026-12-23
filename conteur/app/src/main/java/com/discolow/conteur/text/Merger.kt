package com.discolow.conteur.text

/**
 * Une même page est lue sur plusieurs images de la vidéo, et l'OCR ne fait pas les mêmes erreurs à chaque fois
 * (reflet, flou, doigt…). On aligne ces lectures mot à mot et on garde, pour chaque mot, celle qui l'emporte.
 */
object Merger {

    private class W(val text: String, val conf: Float, val start: Boolean, val title: Boolean, val end: Boolean, val known: Boolean) {
        val key = Lexicon.norm(Lexicon.core(text))
        val bare = Cast.plain(key)
        val weight get() = (0.4f + if (conf > 0) conf else 0.6f) * if (known) 1.6f else 0.6f
    }

    /** Qualité d'une lecture : beaucoup de mots qui existent, peu de charabia. */
    fun score(p: PageRead, lex: Lexicon): Float = p.words.sumOf { w -> if (lex.known(w.text)) 1.0 + w.conf * 0.3 else -0.6 }.toFloat()

    /** [compounds] : les mots composés vus en entier ailleurs dans le livre (« saville-row »). */
    fun merge(reads: List<PageRead>, lex: Lexicon, compounds: Set<String> = emptySet()): List<Token> {
        val sorted = reads.sortedByDescending { score(it, lex) }.take(5).map { flat(it, lex) }
        if (sorted.isEmpty()) return emptyList()
        val base = sorted.first()
        val votes = Array(base.size) { mutableListOf(base[it]) }
        // Mots absents de la meilleure lecture, à insérer avant la position donnée.
        val inserts = HashMap<Int, MutableList<List<W>>>()
        for (other in sorted.drop(1)) {
            var gap = mutableListOf<W>()
            var at = 0
            for ((i, j) in align(base, other)) {
                if (i >= 0) {
                    if (gap.isNotEmpty()) { inserts.getOrPut(at) { mutableListOf() } += gap; gap = mutableListOf() }
                    at = i + 1
                    if (j >= 0) votes[i] += other[j]
                } else gap += other[j]
            }
            if (gap.isNotEmpty()) inserts.getOrPut(at) { mutableListOf() } += gap
        }
        val others = sorted.size - 1
        val out = mutableListOf<Token>()
        for (i in 0..base.size) {
            inserts[i]?.let { cand ->
                // Une ligne cachée par un doigt sur la meilleure image, mais visible sur les autres.
                val best = cand.maxBy { g -> g.sumOf { if (it.known) 1.0 else -1.0 } }
                val readable = best.count { it.known } >= 0.7f * best.size
                // Un petit tiret de dialogue se perd souvent, mais l'OCR n'en invente pas : une seule image suffit (0,5 : tiret supposé par la mise en page).
                val dash = best.size == 1 && best[0].text == "—" && cand.any { g -> g.any { it.conf != 0.5f } } && base.getOrNull(i)?.let { it.start && it.text.first().isUpperCase() } == true
                if (dash && out.lastOrNull()?.text != "—") out += Token("—", true, false, false)
                else if (readable && (cand.size * 2 > others || best.size >= 4 && cand.size >= 2)) best.forEach { out += Token(it.text, it.start, it.title, !it.known, it.end) }
            }
            if (i == base.size) break
            val group = votes[i].groupBy { it.text }
            // L'OCR perd des accents, il n'en invente presque jamais : une lecture accentuée compte double.
            fun accent(t: String) = group.size > 1 && group.keys.any { o -> o != t && Cast.plain(o) == Cast.plain(t) && o.count { it.code > 127 } < t.count { it.code > 127 } }
            val win = group.maxBy { (t, ws) -> ws.sumOf { it.weight.toDouble() } * if (accent(t)) 2.2 else 1.0 }
            val w = win.value.first()
            // Un tiret ajouté juste avant le début d'un paragraphe : c'est lui qui commence le paragraphe.
            val opened = out.lastOrNull()?.let { it.text == "—" && it.start } == true
            if (opened && w.text == "—") continue
            val doubtful = !w.known || w.conf in 0.01f..0.35f && win.value.size * 2 <= votes[i].size
            out += Token(w.text, base[i].start && !opened, base[i].title, doubtful, base[i].end)
        }
        val exact = reads.any { it.exact }
        return hyphens(out, lex, exact, compounds).let { t -> if (exact) t.map { it.copy(doubtful = false, exact = true) } else t }
    }

    private fun flat(p: PageRead, lex: Lexicon) = p.lines.flatMap { l ->
        l.words.mapIndexed { i, w -> W(clean(w.text), w.conf, l.start && i == 0, l.title, i == l.words.lastIndex, lex.known(w.text)) }
    }.filter { it.text.isNotEmpty() }

    /** Uniformise les signes que l'OCR écrit de plusieurs façons. */
    fun clean(s: String) = s.replace("<<", "«").replace(">>", "»").replace("‹‹", "«").replace("››", "»").replace("...", "…").replace(Regex("»>+"), "»").replace(Regex("<+«"), "«")
        .replace('’', '\'').replace('`', '\'').replace('‘', '\'').replace('–', '—').replace(",,", "«")
        .let(::marks).replace(Regex("^([^\\p{L}\\d]*)[I1|]'(?=[aeiouyhàâéèêîôœ])"), "$1l'").replace(Regex("(?<=\\p{L})-i[ti](?=[^\\p{L}]*$)"), "-il")
        .replace(Regex("^(-|_|—)(?=\\p{L})"), "— ").let { if (it == "-" || it == "_") "—" else it }.trim()

    /** L'OCR invente parfois des lettres à deux accents (« tếte ») : on ne garde que ceux du français. */
    private fun marks(s: String): String {
        if (s.none { it.code > 0xFF && it.isLetter() && it !in "œŒ" }) return s
        val out = StringBuilder(); var marked = false
        for (c in java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)) when {
            c.category != CharCategory.NON_SPACING_MARK -> { out.append(if (c == 'ı') 'i' else c); marked = false }
            !marked && c in "\u0300\u0301\u0302\u0308\u0327" -> { out.append(c); marked = true }
        }
        return java.text.Normalizer.normalize(out, java.text.Normalizer.Form.NFC)
    }

    private fun cost(a: W, b: W): Int {
        if (a.key == b.key) return 0
        // « a » et « à » sont le même mot, lu avec ou sans son accent.
        if (a.bare == b.bare) return 1
        val m = maxOf(a.key.length, b.key.length)
        if (m == 0) return 0
        val d = Lexicon.distance(a.key, b.key, m)
        return if (d * 3 <= m) 3 else if (d * 2 <= m) 7 else 14
    }

    /** Alignement global de deux suites de mots : paires d'indices, -1 pour « rien en face ». */
    private fun align(a: List<W>, b: List<W>): List<Pair<Int, Int>> {
        val gap = 6
        val n = a.size; val m = b.size
        val d = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) d[i][0] = i * gap
        for (j in 0..m) d[0][j] = j * gap
        val c = Array(n) { i -> IntArray(m) { j -> cost(a[i], b[j]) } }
        for (i in 1..n) for (j in 1..m) d[i][j] = minOf(d[i - 1][j - 1] + c[i - 1][j - 1], d[i - 1][j] + gap, d[i][j - 1] + gap)
        val out = ArrayList<Pair<Int, Int>>()
        var i = n; var j = m
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && d[i][j] == d[i - 1][j - 1] + c[i - 1][j - 1] -> out += --i to --j
                i > 0 && d[i][j] == d[i - 1][j] + gap -> out += --i to -1
                else -> out += -1 to --j
            }
        }
        return out.asReversed()
    }

    /** Le mot coupé en deux dont le trait d'union a disparu, ou null si ce sont bien deux mots. */
    fun torn(a: String, b: String, lex: Lexicon): String? {
        if (a.length < 2 || !a.last().isLetter() || b.firstOrNull()?.isLowerCase() != true) return null
        val whole = a + b
        if (!lex.known(whole)) return null
        val end = Lexicon.core(b)
        return whole.takeIf { !lex.known(a) || !lex.known(end) || end.length < 4 && lex.freq(end) < 1 }
    }

    /** « capi- » + « taine » → « capitaine », mais « guet- » + « apens » → « guet-apens ». */
    fun glue(a: String, b: String, lex: Lexicon, compounds: Set<String> = emptySet()): String {
        val joined = a.dropLast(1) + b
        val kept = a.dropLast(1) + "-" + b
        return when {
            // « soir—vingt- » + « cinq » : le tiret long sépare deux mots.
            '—' in a -> a.substringBeforeLast('—') + "—" + glue(a.substringAfterLast('—'), b, lex, compounds)
            Lexicon.norm(Lexicon.core(kept)) in compounds -> kept
            lex.known(joined) -> joined
            lex.has(Lexicon.core(kept)) || lex.known(kept) -> kept
            b.first().isUpperCase() && b.drop(1).any { it.isLowerCase() } -> kept
            else -> joined
        }
    }

    /** Recolle les mots coupés en fin de ligne. */
    fun hyphens(t: List<Token>, lex: Lexicon, exact: Boolean = false, compounds: Set<String> = emptySet()): List<Token> {
        val out = mutableListOf<Token>()
        var i = 0
        while (i < t.size) {
            val a = t[i]; val b = t.getOrNull(i + 1)
            if (a.lineEnd && b != null && !b.start && a.text.length > 1 && a.text.last() in "-¬­" && a.text[a.text.length - 2].isLetter()) {
                val text = glue(a.text, b.text, lex, compounds)
                out += Token(text, a.start, a.title, !lex.known(text), b.lineEnd)
                i += 2
            } else {
                // L'OCR oublie souvent le trait d'union en fin de ligne : « prév » + « oyait ».
                val whole = if (!exact && a.lineEnd && b != null && !b.start) torn(a.text, b.text, lex) else null
                if (whole != null) { out += Token(whole, a.start, a.title, false, b!!.lineEnd); i += 2 } else { out += a; i++ }
            }
        }
        return out
    }
}
