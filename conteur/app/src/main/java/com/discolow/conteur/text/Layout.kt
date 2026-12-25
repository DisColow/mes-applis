package com.discolow.conteur.text

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reconstruit les pages d'un livre ouvert à partir des lignes trouvées par l'OCR : redresse, sépare la page de gauche
 * de celle de droite, remet les lignes dans l'ordre, retrouve les paragraphes, et met de côté le numéro de page.
 */
object Layout {

    private class L(var words: List<OcrWord>) {
        val l get() = words.first().l
        val r get() = words.maxOf { it.r }
        val t = words.minOf { it.t }
        val b = words.maxOf { it.b }
        val cy get() = (t + b) / 2
        /** Hauteur médiane des mots : plus stable que celle de la ligne si elle est courbée. */
        val h = median(words.map { it.b - it.t })
        val text get() = words.joinToString(" ") { it.text }
    }

    /**
     * De combien le texte est tourné dans l'image : 0, 90, 180 ou 270 degrés, dans le sens des aiguilles d'une montre.
     * L'OCR lit aussi le texte couché ou à l'envers : c'est la place des mots d'une même ligne qui dit dans quel sens on lit.
     */
    fun heading(lines: List<OcrLine>): Int? {
        val votes = FloatArray(4)
        for (line in lines) {
            if (line.words.size < 2) continue
            val a = line.words.first(); val b = line.words.last()
            val dx = (b.l + b.r - a.l - a.r) / 2; val dy = (b.t + b.b - a.t - a.b) / 2
            votes[if (abs(dx) >= abs(dy)) (if (dx >= 0) 0 else 2) else (if (dy > 0) 1 else 3)] += maxOf(abs(dx), abs(dy))
        }
        val best = votes.indices.maxBy { votes[it] }
        return if (votes[best] > 0 && votes[best] > votes.sum() * 0.6f) best * 90 else null
    }

    /**
     * [whole] : page entière (PDF), rien n'est écarté parce que coupé par le bord de l'image.
     * [exact] : texte sûr, dont il n'y a pas de tiret oublié à remettre.
     * [side] : une seule page, déjà découpée et remise à plat.
     */
    fun pages(raw: List<OcrLine>, width: Int, height: Int, whole: Boolean = false, exact: Boolean = false, side: Side? = null): List<PageRead> {
        val lines = raw.filter { it.words.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()
        val angle = median(lines.filter { it.words.size >= 3 }.ifEmpty { lines }.map { it.angle })
        val rad = Math.toRadians(-angle.toDouble())
        val cx = width / 2f; val cy = height / 2f
        val co = cos(rad).toFloat(); val si = sin(rad).toFloat()
        fun turn(w: OcrWord): OcrWord {
            if (abs(angle) < 0.3f) return w
            val x = (w.l + w.r) / 2 - cx; val y = (w.t + w.b) / 2 - cy
            val nx = x * co - y * si + cx; val ny = x * si + y * co + cy
            // La boîte d'un mot penché est plus haute que le mot : on corrige avec l'angle.
            val bw = w.r - w.l; val bh = w.b - w.t
            val c = abs(co); val s = abs(si); val det = c * c - s * s
            var ww = if (abs(det) > 0.2f) (bw * c - bh * s) / det else bw
            var hh = if (abs(det) > 0.2f) (bh * c - bw * s) / det else bh
            if (ww <= 0 || hh <= 0) { ww = bw; hh = bh }
            return w.copy(l = nx - ww / 2, r = nx + ww / 2, t = ny - hh / 2, b = ny + hh / 2)
        }
        val origin = HashMap<OcrWord, OcrWord>()
        val upright = lines.map { line -> L(line.words.map { w -> turn(w).also { origin[it] = w } }.sortedBy { it.l }) }
        val h = median(upright.map { it.h })
        val kept = upright.filter { it.h > 0.45f * h && it.h < 5f * h }.flatMap { split(it, h) }
        if (kept.isEmpty()) return emptyList()

        val gutter = if (side != null) null else gutter(kept, h)
        val sides = if (gutter == null) listOf((side ?: Side.SINGLE) to kept) else {
            val left = kept.filter { (it.l + it.r) / 2 < gutter }
            val right = kept.filter { (it.l + it.r) / 2 >= gutter }
            val wl = spread(left); val wr = spread(right)
            // Une page dont on ne voit qu'une bande est ignorée : elle sera lue quand elle sera entière.
            when {
                whole -> listOf(Side.LEFT to left, Side.RIGHT to right)
                wl < 0.4f * wr -> listOf(Side.RIGHT to right)
                wr < 0.4f * wl -> listOf(Side.LEFT to left)
                else -> listOf(Side.LEFT to left, Side.RIGHT to right).filterNot { (_, s) -> cut(s, origin, width) }
            }
        }
        return sides.mapNotNull { (at, ls) -> page(at, if (exact || side != null) ls else flatten(ls, h, origin), h, origin, whole, exact) }
    }

    /** Largeur occupée par le texte (sans les extrêmes). */
    private fun spread(ls: List<L>): Float {
        if (ls.isEmpty()) return 0f
        return quantile(ls.map { it.r }, 0.85f) - quantile(ls.map { it.l }, 0.15f)
    }

    /** La plupart des lignes sortent de l'image : page coupée. */
    private fun cut(ls: List<L>, origin: Map<OcrWord, OcrWord>, width: Int): Boolean {
        val m = width * 0.004f
        return ls.size >= 4 && ls.count { l -> l.words.any { w -> origin.getValue(w).let { it.l <= m || it.r >= width - m } } } > ls.size / 2
    }

    /** Coupe une ligne que l'OCR a prolongée d'une page à l'autre, là où l'espace est anormalement grand. */
    private fun split(line: L, h: Float): List<L> {
        val out = mutableListOf<L>()
        var from = 0
        for (i in 1 until line.words.size) {
            if (line.words[i].l - line.words[i - 1].r > 2.2f * h) { out += L(line.words.subList(from, i)); from = i }
        }
        out += L(line.words.subList(from, line.words.size))
        return out
    }

    /** La position de la reliure entre deux pages, ou null si une seule page est visible. */
    private fun gutter(ls: List<L>, h: Float): Float? {
        val lo = ls.minOf { it.l }; val hi = ls.maxOf { it.r }
        if (hi - lo < 20 * h || ls.size < 8) return null
        var best: Float? = null; var bestScore = 0f
        val step = h / 3
        // Pour chaque position : combien de lignes la traversent, et la largeur du vide autour.
        val n = ((hi - lo) / step).toInt() + 1
        val cross = IntArray(n)
        for (l in ls) for (i in maxOf(0, ((l.l - lo) / step).toInt() + 1)..minOf(n - 1, ((l.r - lo) / step).toInt())) cross[i]++
        val tolerated = ls.size / 16
        var i = 0
        while (i < n) {
            if (cross[i] > tolerated) { i++; continue }
            var j = i
            while (j < n && cross[j] <= tolerated) j++
            val x = lo + (i + j) / 2f * step
            val rel = (x - lo) / (hi - lo)
            if (rel in 0.08f..0.92f && i > 0 && j < n) {
                val left = ls.count { it.r <= x + h }; val right = ls.count { it.l >= x - h }
                val gap = (j - i) * step
                val score = gap * (1f - abs(rel - 0.5f))
                if (left >= 3 && right >= 3 && gap >= 0.9f * h && score > bestScore) { best = x; bestScore = score }
            }
            i = j
        }
        return best
    }

    /**
     * Près de la reliure, la page se bombe et les lignes plongent ou remontent : la fin d'une ligne arrive à la hauteur du
     * début d'une autre. La pente entre mots voisins, mesurée partout dans la page, permet de remettre les lignes à plat.
     */
    private fun flatten(ls: List<L>, h: Float, origin: MutableMap<OcrWord, OcrWord>): List<L> {
        val words = ls.flatMap { it.words }
        val lo = words.minOf { it.l }; val hi = words.maxOf { it.r }
        if (ls.size < 6 || hi - lo < 10 * h) return ls
        val bins = 12; val step = (hi - lo) / bins
        // Pentes locales (x, y, pente), entre un mot et ses suivants sur la même ligne.
        val slopes = Array(bins) { mutableListOf<FloatArray>() }
        for (l in ls) for (i in l.words.indices) for (j in i + 1..minOf(i + 3, l.words.lastIndex)) {
            val a = l.words[i]; val b = l.words[j]
            val dx = (b.l + b.r - a.l - a.r) / 2
            if (dx < 1.2f * h || dx > 9 * h) continue
            val x = (b.l + b.r + a.l + a.r) / 4
            val s = (b.t + b.b - a.t - a.b) / 2 / dx
            if (abs(s) < 0.6f) slopes[((x - lo) / step).toInt().coerceIn(0, bins - 1)] += floatArrayOf((a.t + a.b + b.t + b.b) / 4, s, dx)
        }
        val top = words.minOf { it.t }; val mid = (top + words.maxOf { it.b }) / 2; val span = maxOf(1f, words.maxOf { it.b } - top)
        // Par tranche verticale, la pente en haut et en bas de page : la perspective les rend différentes.
        val fit = slopes.map { v ->
            if (v.size < 5) return@map null
            val all = median(v.map { it[1] })
            fun part(up: Boolean) = v.filter { (it[0] < mid) == up }.let { p -> if (p.size < 5) all else median(p.map { it[1] }) }
            part(true) to part(false)
        }
        val known = fit.indices.filter { fit[it] != null }
        if (known.isEmpty()) return ls
        val full = fit.indices.map { i -> fit[i] ?: fit[known.minBy { abs(it - i) }]!! }
        fun drop(x: Float, y: Float): Float {
            val k = ((y - top) / span).coerceIn(0f, 1f); val w = ((k - 0.25f) * 2).coerceIn(-0.5f, 1.5f)
            var d = 0f
            // À partir du milieu de la page, vers la gauche ou vers la droite.
            val m = (lo + hi) / 2; val from = minOf(m, x); val to = maxOf(m, x)
            for (i in 0 until bins) {
                val a = maxOf(from, if (i == 0) -1e9f else lo + i * step); val b = minOf(to, if (i == bins - 1) 1e9f else lo + (i + 1) * step)
                if (b > a) d += (b - a) * (full[i].first * (1 - w) + full[i].second * w)
            }
            return if (x < m) -d else d
        }
        return ls.map { l -> L(l.words.map { w -> val d = drop((w.l + w.r) / 2, (w.t + w.b) / 2); w.copy(t = w.t - d, b = w.b - d).also { n -> origin[n] = origin.getValue(w) } }) }
    }

    private fun page(given: Side, ls: List<L>, h: Float, origin: Map<OcrWord, OcrWord>, whole: Boolean, exact: Boolean): PageRead? {
        // Morceaux d'une même ligne : recollés s'ils sont à la même hauteur.
        val rows = mutableListOf<L>()
        for (l in ls.sortedBy { it.cy }) {
            val same = rows.lastOrNull { r -> abs(r.cy - l.cy) < 0.5f * h && (l.l >= r.r - 0.5f * h || l.r <= r.l + 0.5f * h) }
            if (same != null) { rows.remove(same); rows += L((same.words + l.words).sortedBy { it.l }) } else rows += l
        }
        rows.sortBy { it.cy }
        if (rows.isEmpty()) return null
        val pitch = median(rows.zipWithNext { a, b -> b.cy - a.cy }).takeIf { rows.size > 2 } ?: (1.5f * h)

        // Numéro de page et titre courant, en haut ou en bas.
        var number: Int? = null
        var side = given
        // Page d'en face vide : seuls les deux numéros se suivent en bas. On garde celui de la page écrite.
        if (rows.size > 3) for (pick in listOf(rows.lastIndex, 0)) {
            val w = rows[pick].words.takeIf { it.size == 2 } ?: continue
            val (a, z) = w.map { pageNumber(it.text)?.takeIf { n -> n.second }?.first ?: -9 }
            if (a < 0 || z != a + 1) continue
            val middle = median(rows.filterIndexed { i, _ -> i != pick }.map { (it.l + it.r) / 2 })
            val first = abs(w[0].l - middle) <= abs(w[1].l - middle)
            number = if (first) a else z; side = if (first) Side.LEFT else Side.RIGHT
            rows.removeAt(pick); break
        }
        for (pick in listOf(rows.lastIndex, 0)) {
            val row = rows.getOrNull(pick) ?: continue
            val (n, alone) = pageNumber(row.text) ?: continue
            if (rows.size < 3) { if (whole && alone) { if (number == null) number = n; rows.removeAt(pick) }; continue }
            val gap = if (pick == 0) rows[1].cy - row.cy else row.cy - rows[pick - 1].cy
            if (alone || (row.words.size <= 9 && (gap > 1.25f * pitch || caps(row.text)))) {
                if (number == null) number = n
                rows.removeAt(pick)
            }
        }
        if (rows.isEmpty()) return null

        val left = rows.map { it.l }
        val right = quantile(rows.map { it.r }, 0.75f)
        val width = right - quantile(left, 0.25f)
        // Dans un PDF, la marge est droite : c'est la position la plus à gauche partagée par deux lignes au moins.
        val straight = if (exact) left.filter { x -> left.count { abs(it - x) < 0.3f * h } > 1 }.minOrNull() else null
        var titled = false
        // Interligne à l'intérieur d'un paragraphe, quand le PDF sépare les paragraphes par un espace.
        val gaps = rows.zipWithNext { a, b -> b.cy - a.cy }
        val tight = if (exact && gaps.size > 5) quantile(gaps, 0.15f).takeIf { t -> t > 0 && gaps.count { it < 1.08f * t } >= maxOf(3, gaps.size / 5) && gaps.count { it > 1.2f * t } >= maxOf(2, gaps.size / 6) } else null
        // Réplique de théâtre en cours : ses lignes suivantes sont en retrait, ce ne sont pas de nouveaux paragraphes.
        var cued: L? = null
        val out = rows.mapIndexed { i, row ->
            val text = row.text
            val margin = straight ?: quantile(left.subList(maxOf(0, i - 6), minOf(left.size, i + 7)), 0.2f)
            val indent = row.l - margin
            val prev = rows.getOrNull(i - 1)
            val gapUp = if (prev == null) Float.MAX_VALUE else row.cy - prev.cy
            val gapDown = rows.getOrNull(i + 1)?.let { it.cy - row.cy } ?: Float.MAX_VALUE
            // Un titre en capitales peut occuper toute la ligne.
            val wide = caps(text) && (row.h > 1.1f * h || gapUp > 1.5f * pitch || titled)
            val short = wide || (row.r - row.l) < 0.75f * width
            val centered = (wide || indent > 1.5f * h) && abs((row.l - margin) - (right - row.r)) < 0.18f * width
            val more = titled && prev != null && caps(prev.text) && caps(text) && gapUp < 1.35f * pitch
            val title = !dash(text) && !text.startsWith('«') && row.words.size <= 10 && (more || short && (
                CHAPTER.containsMatchIn(text) && text.first().isUpperCase() ||
                (centered || row.h > 1.35f * h) && !text.trimEnd().endsWith(",") &&
                    (row.h > 1.25f * h || caps(text) || centered && titled || gapUp > 1.5f * pitch && gapDown > 1.4f * pitch)))
            // Un titre trop long pour une seule ligne.
            val follows = title && titled && prev != null && gapUp < 1.35f * pitch && abs(prev.h - row.h) < 0.15f * h && caps(prev.text) == caps(text) && !CHAPTER.containsMatchIn(prev.text) && !Lexicon.EMPTY.known(prev.text)
            titled = title
            val prevEnds = prev != null && ENDS.containsMatchIn(prev.text) && prev.r < right - 0.12f * width
            val cue = !title && Theatre.starts(text)
            // « Lina, gardienne » sous « Tibor, facteur » : la liste des personnages.
            val listed = !title && prev != null && LISTED.containsMatchIn(text) && LISTED.containsMatchIn(prev.text) && prev.r < rows.maxOf { it.r } - 0.1f * width
            val apart = tight != null && gapUp > 1.2f * tight
            if (cue) cued = row else if (title || apart || tight == null && (gapUp > 1.6f * pitch || row.l - cued.let { it?.l ?: 0f } < 0.6f * h)) cued = null
            val start = if (!title && !cue && cued != null && !dash(text)) false else cue || listed || !title && apart && prev != null || title && !follows || !title && (dash(text) || gapUp > 1.6f * pitch || indent > 0.9f * h && prev != null && prev.l - row.l < -0.6f * h ||
                indent > 0.9f * h && prev != null && ENDS.containsMatchIn(prev.text) || prevEnds)
            // Un paragraphe ne commence pas par une minuscule.
            val lower = text.firstOrNull { it.isLetterOrDigit() }?.isLowerCase() == true && text.first().let { it.isLetter() || it in "—–-_" }
            PageLine(row.words, start && (title || !lower) && (i > 0 || title || cue || dash(text) || indent > 0.9f * h), title)
        }
        // Une ligne qui suit un titre commence un paragraphe.
        val body = out.mapIndexed { i, l -> if (i > 0 && out[i - 1].title && !l.start && !l.title) l.copy(start = true) else l }
        val fixed = if (exact) body else dashes(rows, body, h)
        val o = ls.flatMap { it.words }.map { origin.getValue(it) }
        return PageRead(side, fixed, number, floatArrayOf(o.minOf { it.l }, o.minOf { it.t }, o.maxOf { it.r }, o.maxOf { it.b }), exact)
    }

    /**
     * L'OCR oublie la plupart des tirets de dialogue, mais leur place reste vide : la ligne commence plus à droite que les
     * autres débuts de paragraphe. On remet ces tirets.
     */
    private fun dashes(rows: List<L>, lines: List<PageLine>, h: Float): List<PageLine> {
        if (rows.size < 4) return lines
        // La marge n'est jamais tout à fait verticale (perspective) : on mesure sa pente.
        val slopes = rows.indices.flatMap { i -> (i + 1..minOf(i + 4, rows.lastIndex)).map { j -> rows[i] to rows[j] } }
            .filter { (a, c) -> abs(a.l - c.l) < 0.5f * h && c.cy - a.cy > 0.5f * h }.map { (a, c) -> (c.l - a.l) / (c.cy - a.cy) }
        val slope = median(slopes)
        // La boîte d'une lettre seule (« À ») est souvent mal placée : on se fie au mot suivant.
        fun pos(i: Int) = rows[i].words.let { w -> if (w.size > 1 && w[0].text.length == 1 && w[0].text[0].isLetter()) minOf(w[0].l, w[1].l - h) else w[0].l } - slope * rows[i].cy
        val inner = lines.indices.filter { !lines[it].start && !lines[it].title }.map { pos(it) }
        val margin = if (inner.size >= 3) median(inner) else null
        val starts = lines.indices.filter { lines[it].start && !lines[it].title && (margin == null || pos(it) > margin + 0.5f * h) }
        if (starts.isEmpty()) return lines
        val base = starts.minOf { pos(it) }.let { m -> if (margin != null && m > margin + 2.2f * h) margin + 1.2f * h else m }
        return lines.mapIndexed { i, l ->
            val w = l.words.first()
            val gap = listOf(w.copy(text = "—", conf = 0.5f, l = w.l - 1.3f * h, r = w.l - 0.3f * h))
            if (margin != null && !l.start && !l.title && w.text.first().isLowerCase() && pos(i) - margin in 0.9f * h..2.2f * h) l.copy(words = gap + l.words)
            else if (i in starts && w.text.first().let { it.isUpperCase() || it.isDigit() } && pos(i) - base in 0.75f * h..2.2f * h)
                l.copy(words = gap + l.words)
            else l
        }
    }

    private val CHAPTER = Regex("^(chapitre|chapter|prologue|[ée]pilogue|partie|livre)\\b.{0,24}$", RegexOption.IGNORE_CASE)
    private val LISTED = Regex("^(?:(?:M\\.|Mme|Mlle|Le|La) )?\\p{Lu}[\\p{L}'-]+(?: \\p{Lu}[\\p{L}'-]+)?, \\p{Ll}")
    private val ENDS = Regex("[.!?…»:”\"]\\s*$")
    /** Un tiret de dialogue : suivi d'une majuscule (sinon, c'est une incise coupée en fin de ligne). */
    fun dash(s: String) = DASH.containsMatchIn(s)
    private val DASH = Regex("^\\s*[—–_-]\\s*(?:[\\p{Lu}\\d«….(\"“]|$)")
    private fun caps(s: String) = s.count { it.isUpperCase() } > 0.7f * s.count { it.isLetter() } && s.count { it.isLetter() } > 3

    /** Le numéro contenu dans une ligne d'en-tête ou de pied, et s'il y est seul. */
    fun pageNumber(s: String): Pair<Int, Boolean>? {
        val t = s.trim().trim('-', '—', '–', '.', '•', '*', ' ', '|', '[', ']')
        // Un « l » ou un « O » lus à la place de 1 ou 0.
        val digits = t.replace('l', '1').replace('I', '1').replace('O', '0').replace('o', '0')
        if (t.any { it.isDigit() } && Regex("\\d{1,4}").matches(digits)) return digits.toInt() to true
        // « 12 / 350 », « Page 12 sur 350 ».
        Regex("^(?:page\\s+)?(\\d{1,4})\\s*(?:/|sur|of)\\s*\\d{1,4}$", RegexOption.IGNORE_CASE).find(t)?.let { return it.groupValues[1].toInt() to true }
        Regex("^(\\d{1,4})\\s+\\D+$").find(t)?.let { return it.groupValues[1].toInt() to false }
        Regex("^\\D+\\s(\\d{1,4})$").find(t)?.let { return it.groupValues[1].toInt() to false }
        return null
    }

    fun median(v: List<Float>) = quantile(v, 0.5f)
    fun quantile(v: List<Float>, q: Float): Float {
        if (v.isEmpty()) return 0f
        val s = v.sorted()
        return s[((s.size - 1) * q).toInt()]
    }
}
