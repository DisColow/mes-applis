package com.discolow.conteur.text

import com.discolow.conteur.data.Page
import com.discolow.conteur.data.Para

/** Du texte brut des pages aux pages prêtes à lire. */
object Reading {

    /** Assemble les pages d'une vidéo ou d'un PDF. [previous] : les dernières pages du livre, pour ne pas lire deux fois la même. */
    fun pages(tracked: List<TrackedPage>, lex: Lexicon, previous: List<Page>, image: (TrackedPage) -> String?, id: (Int) -> String): List<Page> {
        val compounds = tracked.flatMap { t -> t.best.read.lines.flatMap { l -> l.words.dropLast(1) } }.map { Lexicon.norm(Lexicon.core(it.text)) }.filter { '-' in it }.toSet()
        val merged = across(tracked.map { it to Merger.merge(it.seen.map { s -> s.read }, lex, compounds) }.filter { it.second.isNotEmpty() }, lex, compounds)
        lex.clearLearned()
        for ((_, t) in merged) for (w in t) Lexicon.core(w.text).let { if (it.length > 2 && it[0].isUpperCase() && it.drop(1).none { c -> c.isUpperCase() }) lex.learn(it.substringAfter('\'')) }
        val headers = running(merged.map { it.second })
        val old = previous.map { p -> p to PageTracker.bag(p.paras.flatMap { it.text.split(' ') }) }
        val corrector = Corrector(lex)
        return merged.mapIndexedNotNull { i, (page, tokens) ->
            val body = tokens.dropWhileHeader(headers)
            val bag = PageTracker.bag(body.map { it.text })
            val again = old.any { (p, b) -> PageTracker.similarity(b, bag) > 0.6f && minOf(b.size, bag.size) >= 5 && (p.number == null || page.number == null || p.number == page.number) }
            if (again || body.isEmpty()) null else Page(id(i), page.number, image(page), corrector.paragraphs(body), exact = body.all { it.exact })
        }
    }

    /** Recolle un mot coupé entre deux pages qui se suivent. */
    private fun across(pages: List<Pair<TrackedPage, List<Token>>>, lex: Lexicon, compounds: Set<String>): List<Pair<TrackedPage, List<Token>>> {
        val out = pages.toMutableList()
        for (i in 0 until out.lastIndex) {
            val (p, a) = out[i]; val (q, b) = out[i + 1]
            val last = a.last(); val first = b.first()
            val pn = p.number; val qn = q.number
            if (first.start || b.size < 2 || pn != null && qn != null && qn != pn + 1) continue
            val cut = last.text.length > 2 && last.text.last() in "-¬" && last.text[last.text.length - 2].isLetter()
            val whole = if (cut) Merger.glue(last.text, first.text, lex, compounds).takeIf { last.exact || lex.known(it) } else if (last.exact) null else Merger.torn(last.text, first.text, lex)
            if (whole != null) { out[i] = p to a.dropLast(1) + last.copy(text = whole, doubtful = false); out[i + 1] = q to b.drop(1) }
        }
        return out
    }

    /** Titres courants : la même première ligne sur plusieurs pages. */
    private fun running(pages: List<List<Token>>): Set<String> =
        pages.mapNotNull { first(it) }.groupingBy { it }.eachCount().filter { it.value >= 3 }.keys

    private fun first(t: List<Token>): String? {
        val end = t.indexOfFirst { it.lineEnd }
        return if (end < 0 || end > 8) null else t.subList(0, end + 1).joinToString(" ") { Lexicon.norm(Lexicon.core(it.text)) }.takeIf { it.isNotBlank() }
    }

    private fun List<Token>.dropWhileHeader(h: Set<String>): List<Token> = if (first(this) in h) drop(indexOfFirst { it.lineEnd } + 1) else this

    /** Redécoupe les voix de toute une série de pages d'un coup (un dialogue peut passer d'une page à l'autre). */
    inline fun mapParas(pages: List<Page>, f: (List<Para>) -> List<Para>): List<Page> {
        val all = f(pages.flatMap { it.paras })
        var i = 0
        return pages.map { p -> p.copy(paras = all.subList(i, i + p.paras.size).toList()).also { i += p.paras.size } }
    }
}
