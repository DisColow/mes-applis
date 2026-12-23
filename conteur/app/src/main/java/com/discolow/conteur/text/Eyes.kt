package com.discolow.conteur.text

import com.discolow.conteur.data.Para
import com.discolow.conteur.ocr.Gray

/** Montre une image à l'IA locale et lui pose une question ; null si elle n'a pas répondu. */
fun interface Look { suspend fun look(image: Gray, prompt: String, maxTokens: Int): String? }

/**
 * Lecture « tout par l'IA » : l'IA regarde la photo de la page, par bandes de quelques lignes, et recopie ce qu'elle voit.
 * Son texte remplace celui de l'OCR ; l'OCR garde la mise en page et sert de garde-fou quand l'IA invente.
 */
class Eyes(private val lex: Lexicon) {

    /** Un bout de page montré à l'IA, et ce qu'elle a répondu. */
    class Strip(val rows: IntRange, val answer: String?)

    suspend fun read(page: Gray, ai: Look, height: Float? = null, progress: (Float) -> Unit = {}): List<Strip> {
        val cuts = cuts(page, height)
        return cuts.mapIndexed { i, r ->
            progress(i / cuts.size.toFloat())
            Strip(r, ai.look(Gray(page.width, r.last - r.first + 1, page.px.copyOfRange(r.first * page.width, (r.last + 1) * page.width)), PROMPT, 380))
        }
    }

    /** Reporte la lecture de l'IA dans les paragraphes de la page. [ocr] : les mots bruts de l'OCR et leur confiance. */
    fun apply(paras: List<Para>, strips: List<Strip>, ocr: List<Pair<String, Float>> = emptyList()): List<Para> {
        val seen = strips.mapNotNull { it.answer }.joinToString("\n") { it.trim() }
        // Mots coupés en fin de ligne.
        val text = seen.replace(Regex("(\\p{L})[-¬]\\s*\\n\\s*(?=\\p{Ll})")) { m -> val a = seen.substring(0, m.range.first + 1).takeLastWhile { it.isLetter() }; val b = seen.substring(m.range.last + 1).takeWhile { it.isLetter() }; if (lex.known(a + b)) m.groupValues[1] else m.groupValues[1] + "-" }
        val b = Revision.split(text)
        class At(val para: Int, val w: Revision.W)
        val a = paras.flatMapIndexed { i, p -> Revision.split(p.text).map { At(i, it) } }
        if (a.isEmpty() || b.isEmpty()) return paras
        val hunks = Revision.hunks(a.map { it.w }, b, gaps = true)
        // L'IA a lu tout autre chose : elle invente, ou elle n'a pas vu la page.
        if (hunks.sumOf { it.first.count() } > a.size * 0.6f) return paras
        // De vrais mots lus sans hésiter : l'IA, elle, glisse parfois vers un mot voisin.
        val sure = ocr.groupBy({ Lexicon.norm(Lexicon.core(it.first)) }, { it.second }).filter { it.value.min() >= SURE }.keys
        val out = paras.toMutableList()
        for ((x, y) in hunks.asReversed()) {
            if (y.isEmpty()) continue
            val new = b.slice(y); val fresh = text.substring(new.first().at.first, new.last().at.last + 1).replace(Regex("\\s+"), " ")
            if (new.any { w -> !lex.known(w.text) && lex.seen(w.text) < 2 && !(w.text[0].isUpperCase() && x.any { a[it].w.text[0].isUpperCase() }) }) continue
            if (x.isEmpty()) {
                // Mots que l'OCR n'a pas vus : au milieu d'un paragraphe seulement, et pas un titre courant ni un numéro.
                val before = a.getOrNull(x.first - 1) ?: continue; val after = a.getOrNull(x.first) ?: continue
                if (before.para != after.para || new.size > 8 || new.all { it.text == it.text.uppercase() } || paras[before.para].manual) continue
                val p = out[before.para]
                Revision.put(p, before.w.at.first, before.w.at.last, before.w.text + " " + fresh)?.let { out[before.para] = it }
                continue
            }
            val old = a.slice(x); val i = old[0].para
            if (old.any { it.para != i } || paras[i].manual) continue
            // « œ » fait toujours hésiter l'OCR, même quand il a raison.
            if (old.all { (it.w.key in sure || 'œ' in it.w.text.lowercase()) && lex.known(it.w.text) }) continue
            if (!credible(old.map { it.w }, new)) continue
            Revision.put(out[i], old.first().w.at.first, old.last().w.at.last, fresh)?.let { out[i] = it }
        }
        return dashes(out, text, b)
    }

    private fun credible(a: List<Revision.W>, b: List<Revision.W>): Boolean {
        val old = Cast.plain(a.joinToString("") { it.key }); val new = Cast.plain(b.joinToString("") { it.key })
        if (new.any { it.isDigit() } != old.any { it.isDigit() }) return false
        val junk = a.any { !lex.known(it.text) }
        // Un mot que l'OCR a lu et qui existe n'est remplacé que par un mot proche ; un charabia peut l'être par autre chose.
        if (!junk) return a.size <= 4 && b.size <= 4 && Lexicon.distance(old, new) <= maxOf(old.length, new.length) * 0.55f
        return b.size in a.size / 2..a.size * 2 + 1 && new.length in old.length / 2..old.length * 2 + 3
    }

    /** Un tiret de dialogue que l'OCR n'a pas vu, au début d'un paragraphe. */
    private fun dashes(paras: List<Para>, text: String, b: List<Revision.W>): List<Para> {
        val starts = b.withIndex().filter { (_, w) -> text.substring(0, w.at.first).substringAfterLast('\n').trim().let { it == "-" || it == "—" || it == "–" } }.map { (j, _) -> b.subList(j, minOf(b.size, j + 3)).map { it.key } }.filter { it.size == 3 }.toSet()
        return paras.map { p ->
            val w = Revision.split(p.text)
            if (p.title || p.cont || p.manual || w.size < 3 || p.text.trimStart().first() in "—-–«" || w.take(3).map { it.key } !in starts) p
            else p.copy(segs = p.segs.mapIndexed { i, s -> if (i == 0) s.copy(text = "— " + s.text.trimStart()) else s })
        }
    }

    companion object {
        /** Lignes par bande : assez pour que l'IA ait un contexte, assez peu pour que les lettres restent grandes. */
        private const val ROWS = 7
        private const val SURE = 0.93f
        const val PROMPT = "Transcris exactement le texte de cette image, mot pour mot, sans rien ajouter, résumer ni corriger. C'est un extrait d'une page de roman : il peut commencer ou finir au milieu d'une phrase. Garde les tirets de dialogue."

        /** Découpe la page entre les lignes, là où il y a le moins d'encre. [height] : hauteur des mots, si on la connaît. */
        fun cuts(g: Gray, height: Float? = null): List<IntRange> {
            // Encre de chaque rangée : les points nettement plus sombres que leur voisinage.
            val ink = FloatArray(g.height)
            for (y in 0 until g.height) {
                var n = 0; var s = 0; val m = 32
                for (x in 0 until 2 * m) s += g.at(x, y)
                for (x in m until g.width - m) { if (x > m) s += g.at(x + m - 1, y) - g.at(x - m - 1, y); if (x > g.width * 0.06f && x < g.width * 0.94f && g.at(x, y) * 2 * m < s * 0.72f) n++ }
                ink[y] = n.toFloat()
            }
            // Interligne : le décalage auquel ce profil se ressemble le plus.
            val mean = ink.average().toFloat()
            fun same(d: Int): Float { var t = 0f; for (y in 0 until g.height - d) t += (ink[y] - mean) * (ink[y + d] - mean); return t / (g.height - d) }
            val far = minOf(200, g.height / 3)
            // Le profil ne se ressemble plus à une demi-ligne, puis se ressemble de nouveau à une ligne.
            val half = if (height != null) (height * 0.9f).toInt() else (4..far).firstOrNull { same(it) < 0 } ?: return listOf(0 until g.height)
            val pitch = (half..minOf(far, if (height != null) (height * 1.7f).toInt() else half * 5)).maxBy { same(it) }
            val soft = FloatArray(g.height) { y -> val r = pitch / 10; (maxOf(0, y - r)..minOf(g.height - 1, y + r)).map { ink[it] }.average().toFloat() }
            val out = mutableListOf<IntRange>(); var y = 0
            while (y + pitch * (ROWS + 1.5f) < g.height) {
                val cut = ((y + pitch * (ROWS - 1))..(y + pitch * (ROWS + 0.6f)).toInt()).minBy { soft[it] }
                out += y until cut; y = cut
            }
            return out + listOf(y until g.height)
        }
    }
}
