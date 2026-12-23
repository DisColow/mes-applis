package com.discolow.conteur.text

/** Une page reconnue pendant le film, avec toutes ses lectures. */
class TrackedPage(val id: Int) {
    class Seen(val frame: Int, val read: PageRead, val score: Float)
    val seen = mutableListOf<Seen>()
    /** Images où la page a été reconnue sans être relue de près. */
    val also = mutableListOf<Int>()
    /** Meilleure note du premier coup d'œil : une image plus lisible vaut une relecture. */
    var glance = 0f
    val best get() = seen.maxBy { it.score }
    val side: Side get() = seen.groupBy { it.read.side }.maxBy { it.value.size }.key
    val frames get() = seen.map { it.frame }.toSet() + also
    val time: Float get() = frames.map { it.toFloat() }.sorted().let { it[it.size / 2] }
    var number: Int? = null
}

/**
 * Regroupe les images qui montrent la même page. Pas besoin de détecter le geste qui tourne la page :
 * c'est le texte lu qui dit si on est encore sur la même.
 */
class PageTracker(private val lex: Lexicon) {
    val pages = mutableListOf<TrackedPage>()

    /** Ajoute les pages lues sur l'image [frame]. Renvoie celles dont c'est la meilleure lecture jusqu'ici. */
    fun add(frame: Int, reads: List<PageRead>): List<Pair<TrackedPage, PageRead>> = reads.mapNotNull { r ->
        val score = Merger.score(r, lex)
        val words = r.words.size
        if (words < 3 || score < 0.25f * words) return@mapNotNull null
        // On compare avec les dernières pages vues : on peut revenir un peu en arrière, pas au début du livre.
        val hit = pages.takeLast(8).map { it to similarity(it.best.read, r) }.filter { it.second > 0.5f }.maxByOrNull { it.second }?.first
        val page = hit ?: TrackedPage(pages.size).also { pages += it }
        val best = page.seen.isEmpty() || score > page.best.score
        page.seen += TrackedPage.Seen(frame, r, score)
        if (page.seen.size > 40) page.seen.remove(page.seen.minBy { it.score })
        if (best) page to r else null
    }

    /**
     * Une page déjà lue de près [LOOKS] fois n'a pas besoin de l'être encore, sauf sur une image nettement plus lisible.
     * [r] : ce qu'un premier coup d'œil a vu. Renvoie true si la page est notée sans relecture.
     */
    fun enough(frame: Int, r: PageRead): Boolean {
        val page = pages.takeLast(8).map { it to similarity(it.best.read, r) }.filter { it.second > 0.5f }.maxByOrNull { it.second }?.first ?: return false
        val score = Merger.score(r, lex); val better = score > page.glance * 1.03f
        page.glance = maxOf(page.glance, score)
        if (page.seen.size < LOOKS || better && page.seen.size < 2 * LOOKS) return false
        page.also += frame
        return true
    }

    /** Les pages dans l'ordre de lecture, sans les images de passage. */
    fun finish(): List<TrackedPage> {
        // Une page vue une seule fois, en plein mouvement, avec peu de texte lisible : un débris.
        val solid = pages.filter { p ->
            val b = p.best
            p.frames.size > 1 || b.score > 0.72f * b.read.words.size && b.read.words.size >= 12
        }.toMutableList()
        // Deux groupes qui sont en fait la même page (lue de travers au début).
        for (p in solid.toList()) {
            val twin = solid.firstOrNull { it !== p && it.best.score >= p.best.score && (it.best.score > p.best.score || it.id < p.id) && similarity(it.best.read, p.best.read) > 0.45f }
            if (twin != null) { twin.seen += p.seen; twin.also += p.also; solid.remove(p) }
        }
        // Chaque page de gauche va avec la page de droite vue le plus souvent en même temps qu'elle.
        val left = solid.filter { it.side != Side.RIGHT }
        val right = solid.filter { it.side == Side.RIGHT }.toMutableList()
        val spreads = mutableListOf<Pair<Float, List<TrackedPage>>>()
        val pairs = left.flatMap { l -> right.map { r -> Triple(l, r, l.frames.intersect(r.frames).size) } }.filter { it.third > 0 }.sortedByDescending { it.third }
        val used = HashSet<TrackedPage>()
        for ((l, r, _) in pairs) if (l !in used && r !in used) {
            used += l; used += r
            val common = l.frames.intersect(r.frames).sorted()
            spreads += common[common.size / 2].toFloat() to listOf(l, r)
        }
        for (p in solid) if (p !in used) spreads += p.time to listOf(p)
        val ordered = spreads.sortedBy { it.first }.flatMap { it.second }
        numbers(ordered)
        return if (ordered.isNotEmpty() && ordered.all { it.number != null }) ordered.sortedBy { it.number } else ordered
    }

    private fun numbers(ps: List<TrackedPage>) {
        for (p in ps) p.number = p.seen.mapNotNull { it.read.number }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        // Un numéro mal lu saute aux yeux : ses voisins sont d'accord entre eux, pas avec lui.
        for (i in ps.indices) {
            val a = ps.getOrNull(i - 1)?.number; val b = ps.getOrNull(i + 1)?.number; val n = ps[i].number
            if (a != null && b != null && b - a == 2 && n != a + 1) ps[i].number = a + 1
            else if (n != null && a != null && b != null && b in a + 1..a + 20 && n !in a..b) ps[i].number = null
        }
        // Page sans numéro (début de chapitre) : déduit de celle d'en face.
        for (i in ps.indices) if (ps[i].number == null) {
            val prev = ps.getOrNull(i - 1); val next = ps.getOrNull(i + 1)
            if (ps[i].side == Side.RIGHT && prev?.side == Side.LEFT) prev.number?.let { ps[i].number = it + 1 }
            else if (ps[i].side == Side.LEFT && next?.side == Side.RIGHT) next.number?.takeIf { it > 1 }?.let { ps[i].number = it - 1 }
        }
    }

    companion object {
        const val LOOKS = 3

        /** Part des mots en commun entre deux lectures (1 = même page). */
        fun similarity(a: PageRead, b: PageRead) = similarity(bag(a.words.map { it.text }), bag(b.words.map { it.text }))

        fun bag(words: List<String>): Set<String> {
            val long = words.map { Lexicon.norm(Lexicon.core(it)) }.filter { it.length >= 5 }.toSet()
            return if (long.size >= 6) long else words.map { Lexicon.norm(Lexicon.core(it)) }.filter { it.length >= 2 }.toSet()
        }

        fun similarity(a: Set<String>, b: Set<String>): Float {
            val m = minOf(a.size, b.size)
            if (m == 0) return 0f
            val common = a.count { it in b }.toFloat()
            // Un tout petit bout de texte ne suffit pas à dire que c'est la même page.
            return if (m < 6) common / maxOf(a.size, b.size) else common / m
        }
    }
}
