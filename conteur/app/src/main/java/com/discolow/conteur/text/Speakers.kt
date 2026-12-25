package com.discolow.conteur.text

import com.discolow.conteur.data.Gender
import com.discolow.conteur.data.Para
import com.discolow.conteur.data.Seg

/** Une question posée à l'IA locale ; null si elle n'est pas disponible. */
fun interface Ask { suspend fun ask(system: String, prompt: String, maxTokens: Int): String? }

/**
 * Attribue chaque réplique à un personnage, en trois passes :
 * 1. ce qui est écrit noir sur blanc (« dit Marie ») ;
 * 2. l'IA locale, pour le reste, avec le contexte ;
 * 3. l'alternance des répliques, quand l'IA n'est pas là ou ne sait pas.
 */
class Speakers(private val cast: Cast) {

    /** Une réplique complète (ses morceaux peuvent être séparés par des incises). */
    class Turn(val para: Int, val segs: MutableList<Int> = mutableListOf()) {
        var hint = Hint()
        var text = ""
        var who: String? = null
        var by = Seg.UNKNOWN
    }

    private val segs = mutableListOf<MutableList<Seg>>()
    private val titles = mutableListOf<Boolean>()
    val turns = mutableListOf<Turn>()
    private var theatre: Theatre? = null
    /** Les paragraphes qui ne sont que l'annonce d'une réplique (« HARPAGON, bas. »). */
    private val alone = HashSet<Int>()

    /** Découpe les paragraphes. Ce qui a été choisi à la main est conservé. */
    fun load(paras: List<Para>) {
        val splitter = Dialogue()
        theatre = Theatre.of(paras.map { it.text })
        // Un paragraphe à cheval sur deux pages est analysé d'un seul tenant, puis recoupé.
        var i = 0
        while (i < paras.size) {
            var j = i + 1
            while (j < paras.size && paras[j].cont && !paras[j - 1].title) j++
            val group = paras.subList(i, j)
            val joined = group.joinToString(" ") { it.text }
            val pieces = theatre?.split(joined, group[0].title, splitter) ?: splitter.split(joined, group[0].title)
            if (pieces.size == 1 && pieces[0].cue) alone += i until j
            var pos = 0
            var p = 0
            var start = 0
            repeat(group.size) { segs += mutableListOf<Seg>(); titles += group[it].title }
            val local = HashMap<Int, Turn>()
            for (piece in pieces) {
                var a = pos; val b = pos + piece.text.length
                while (a < b) {
                    val end = start + group[p].text.length
                    if (a >= end) { if (p == group.lastIndex) break; start = end + 1; p++; if (a < start) a = start; continue }
                    val cut = minOf(b, end)
                    val list = segs[i + p]
                    val old = group[p].segs.let { s -> var x = start; s.firstOrNull { x += it.text.length; a < x } }
                    list += Seg(joined.substring(a, cut), piece.dialogue, cue = piece.cue)
                    if (piece.dialogue) {
                        val turn = local.getOrPut(piece.turn) { Turn(i + p).also { turns += it } }
                        turn.segs += (i + p) * 1000 + list.lastIndex
                        turn.text += joined.substring(a, cut) + " "
                        piece.hint?.let { turn.hint = it }
                        if (old != null && old.dialogue && old.by == Seg.MANUAL) { turn.who = old.who; turn.by = Seg.MANUAL }
                    }
                    a = cut
                }
                pos = b
            }
            i = j
        }
    }

    /** 1re passe : les noms écrits dans les incises. */
    fun written() {
        val seen = HashMap<String, Pair<Gender, com.discolow.conteur.data.Age?>>()
        for (t in turns) {
            if (t.by == Seg.MANUAL) continue
            val name = t.hint.name ?: continue
            if (Lexicon.core(name).length < 2) continue
            val play = theatre?.takeIf { it.has(name) }
            if (play != null) {
                val (g, age) = seen.getOrPut(name) { play.about(name) }
                val c = cast.getOrAdd(name, if (t.hint.gender != Gender.UNKNOWN) t.hint.gender else g, play.keys)
                if (age != null && !c.manual && c.age != age && c.trait.isEmpty()) cast.set(c.copy(age = age))
                t.who = c.id; t.by = Seg.WRITTEN
                continue
            }
            t.who = cast.getOrAdd(t.hint.label?.takeIf { it.length < 30 && Regex("^(?:le|la|l'|un|une|the|a)\\b").containsMatchIn(it).not() } ?: name, t.hint.gender).id
            t.by = Seg.WRITTEN
        }
        val called = HashMap<String, String>()
        // « le capitaine » désigne « le capitaine Morvan » si le livre l'a présenté ainsi.
        for (t in turns) {
            val label = t.hint.label ?: continue
            if (t.who != null || t.hint.name != null) continue
            val noun = label.trim().substringAfterLast(' ').substringAfter('\'')
            if (noun.length < 4) continue
            val name = called.getOrPut(noun.lowercase()) { Regex("(?i:\\b" + Regex.escape(noun) + ") (" + Dialogue.NAME + ")").find(everything)?.groupValues?.get(1) ?: "" }
            if (name.isNotEmpty()) cast.find(name)?.let { t.who = it.id; t.by = Seg.WRITTEN }
        }
        // « Élise… demanda-t-elle » : le pronom suit souvent le nom ; une seule personne possible = genre appris.
    }

    /** 2e passe : l'IA lit les répliques sans auteur certain, par morceaux d'histoire. */
    suspend fun withAi(ai: Ask, progress: (Float) -> Unit = {}) {
        val chunks = chunks()
        chunks.forEachIndexed { n, (from, to) ->
            progress(n / chunks.size.toFloat())
            val here = turns.withIndex().filter { it.value.para in from until to }
            if (here.none { it.value.by < Seg.AI }) return@forEachIndexed
            val answer = ai.ask(SYSTEM, prompt(from, to, here), 24 * here.size + 220) ?: return@forEachIndexed
            read(answer, here)
        }
        progress(1f)
    }

    private fun chunks(): List<Pair<Int, Int>> {
        val out = mutableListOf<Pair<Int, Int>>()
        var from = 0; var size = 0; var n = 0
        for (i in segs.indices) {
            size += segs[i].sumOf { it.text.length }; n += turns.count { it.para == i }
            if (size > 3200 || n >= 22) { out += from to i + 1; from = i + 1; size = 0; n = 0 }
        }
        if (from < segs.size) out += from to segs.size
        return out
    }

    private fun prompt(from: Int, to: Int, here: List<IndexedValue<Turn>>): String {
        val num = here.withIndex().associate { (k, t) -> t.value to k + 1 }
        fun para(i: Int, tag: Boolean) = buildString {
            val seen = HashSet<Turn>()
            segs[i].forEachIndexed { k, s ->
                val t = if (s.dialogue) turns.firstOrNull { i * 1000 + k in it.segs } else null
                if (t != null && seen.add(t) && tag) {
                    append("[").append(num[t])
                    if (t.by >= Seg.WRITTEN) append(" = ").append(cast.byId(t.who)?.name)
                    append("] ")
                }
                append(s.text)
            }
        }
        val before = (maxOf(0, from - 5) until from).joinToString("\n") { i ->
            val t = turns.firstOrNull { it.para == i }
            (if (t?.who != null) "(${cast.byId(t.who)?.name}) " else "") + para(i, false)
        }
        val known = cast.list.sortedByDescending { c -> turns.count { it.who == c.id } }.take(25).joinToString(", ") { it.name }
        return buildString {
            append("Personnages déjà connus : ").append(known.ifEmpty { "aucun" }).append("\n\n")
            if (before.isNotBlank()) append("JUSTE AVANT :\n").append(before).append("\n\n")
            append("EXTRAIT :\n").append((from until to).joinToString("\n") { para(it, true) }).append("\n\n")
            append(ORDER)
        }
    }

    private fun read(answer: String, here: List<IndexedValue<Turn>>) {
        val names = HashMap<Int, String>()
        for (line in answer.lines()) {
            Regex("^[\\s\\[*-]*(\\d+)[\\s\\].*]*[=:]\\s*(.+)$").find(line.trim())?.let { m ->
                val name = m.groupValues[2].substringBefore('|').trim().trim('*', '.', '"', '«', '»', ' ', '[', ']')
                if (name.isNotEmpty() && name.length < 40 && !NOBODY.containsMatchIn(name)) names[m.groupValues[1].toInt()] = name
            }
        }
        // Les fiches d'abord : le genre sert à vérifier les réponses.
        val cards = answer.lines().filter { l -> l.count { it == '|' } >= 2 }
            .map { l -> l.trim().removePrefix("PERSO").split('|').map { f -> f.trim().trim('*', ' ', ':', '-') }.dropWhile { it.isEmpty() } }
            .filter { it.isNotEmpty() && it[0] != "Nom" }
        val genders = cards.associate { Cast.key(it[0]) to gender(it.getOrNull(1)) }
        here.forEachIndexed { k, (_, t) ->
            val name = names[k + 1] ?: return@forEachIndexed
            if (t.by >= Seg.WRITTEN) return@forEachIndexed
            // Celui qu'on interpelle n'est pas celui qui parle.
            val called = Dialogue.addressed(t.text)
            val c = cast.find(name)
            if (called.any { a -> Cast.key(a) == Cast.key(name) || c != null && cast.find(a)?.id == c.id }) return@forEachIndexed
            val g = c?.gender?.takeIf { it != Gender.UNKNOWN } ?: genders[Cast.key(name)] ?: Gender.UNKNOWN
            if (t.hint.gender != Gender.UNKNOWN && g != Gender.UNKNOWN && g != t.hint.gender && t.hint.label == null) return@forEachIndexed
            // Deux tirets qui se suivent sont deux personnes : dans le doute, l'alternance décidera.
            val before = turns.getOrNull(here[k].index - 1)
            if (c != null && before != null && before.who == c.id && before.para == t.para - 1 && Layout.dash(t.text)) { t.who = null; t.by = Seg.UNKNOWN; return@forEachIndexed }
            t.who = cast.getOrAdd(name, if (t.hint.label == null) t.hint.gender else Gender.UNKNOWN).id
            t.by = Seg.AI
        }
        for (f in cards) {
            val c = cast.find(f[0]) ?: continue
            if (c.manual) continue
            val g = gender(f.getOrNull(1))
            cast.set(c.copy(
                gender = if (g != Gender.UNKNOWN && Dialogue.genderOf(c.name) == Gender.UNKNOWN && c.trait.isEmpty()) g else c.gender,
                age = if (c.trait.isEmpty()) Cast.age(f.getOrNull(2) ?: "") ?: c.age else c.age,
                trait = c.trait.ifEmpty { f.getOrNull(3)?.trim('.', ' ')?.lowercase()?.take(40) ?: "" }))
        }
    }

    private fun gender(s: String?) = when {
        s == null -> Gender.UNKNOWN
        s.contains("femme", true) || s.contains("fille", true) -> Gender.F
        s.contains("homme", true) || s.contains("garçon", true) -> Gender.M
        else -> Gender.UNKNOWN
    }

    /** 3e passe : dans une conversation à deux, on parle chacun son tour. */
    fun alternate() {
        var lastPara = -10
        val run = mutableListOf<Turn>()
        fun flush() {
            for (pass in 0..1) for ((i, t) in run.withIndex()) {
                if (t.who != null) continue
                val called = Dialogue.addressed(t.text).mapNotNull { cast.find(it)?.id }
                fun fits(id: String?): Boolean {
                    val c = cast.byId(id) ?: return false
                    if (c.id in called || run.getOrNull(i - 1)?.let { it.who == id && it.para != t.para } == true || run.getOrNull(i + 1)?.let { it.who == id && it.para != t.para } == true) return false
                    return t.hint.gender == Gender.UNKNOWN || c.gender == Gender.UNKNOWN || c.gender == t.hint.gender
                }
                val label = t.hint.label
                val pick = when {
                    // « grogna le vieil homme » : quelqu'un de précis, mais on ne sait pas qui. On évite d'inventer.
                    label != null && label != "je" -> null
                    // « Élise regardait la lanterne. — Qu'est-ce que c'est ? demanda-t-elle. »
                    t.hint.gender != Gender.UNKNOWN && told(t.para - 1) && present(t.para - 1, t.hint.gender, 0).any { fits(it) } -> present(t.para - 1, t.hint.gender, 0).first { fits(it) }
                    fits(run.getOrNull(i - 2)?.who) -> run[i - 2].who
                    fits(run.getOrNull(i + 2)?.who) -> run[i + 2].who
                    t.hint.gender != Gender.UNKNOWN -> present(t.para, t.hint.gender).firstOrNull { fits(it) }
                    // Celui à qui on vient de parler répond.
                    i > 0 -> Dialogue.addressed(run[i - 1].text).mapNotNull { cast.find(it)?.id }.firstOrNull { fits(it) }
                    else -> null
                }
                if (pick != null) { t.who = pick; t.by = Seg.GUESS }
            }
            run.clear()
        }
        for (t in turns) {
            // Plus de deux paragraphes de récit : une autre conversation commence.
            if (t.para - lastPara > 3) flush()
            run += t; lastPara = t.para
        }
        flush()
    }

    private fun told(para: Int) = para >= 0 && segs[para].none { it.dialogue }

    private val everything by lazy { segs.joinToString("\n") { p -> p.joinToString("") { it.text } } }
    private val propers = HashMap<String, Boolean>()
    /** Un vrai nom propre garde sa majuscule au milieu d'une phrase, contrairement au premier mot d'une phrase. */
    private fun proper(name: String) = propers.getOrPut(name) { name.length > 2 && Regex("[\\p{Ll},]\\s" + Regex.escape(name) + "(?![\\p{L}])").containsMatchIn(everything) }

    /** Qui peut être ce « il » ou cette « elle » : d'abord ceux qui viennent d'agir dans le récit, puis ceux qu'on a nommés. */
    private fun present(para: Int, gender: Gender, back: Int = 8): List<String> {
        val out = LinkedHashSet<String>()
        for (i in para downTo maxOf(0, para - back)) {
            val told = segs[i].filter { !it.dialogue }.joinToString(" ") { it.text }
            for (name in Dialogue.actors(told).asReversed()) {
                if (!proper(name)) continue
                val g = cast.find(name)?.gender ?: Cast.guess(name)
                if (g == gender || g == Gender.UNKNOWN) out += cast.getOrAdd(name, gender).id
            }
        }
        return out.toList() + if (back == 0) emptyList() else mentioned(para).filter { cast.byId(it)?.gender == gender }
    }

    /** Les personnages nommés juste avant ce paragraphe, du plus proche au plus lointain. */
    private fun mentioned(para: Int): List<String> {
        val out = LinkedHashSet<String>()
        for (i in para downTo maxOf(0, para - 8)) for (s in segs[i].asReversed()) if (!s.dialogue)
            Regex(Dialogue.NAME).findAll(s.text).toList().asReversed().forEach { m -> cast.find(m.value)?.let { out += it.id } }
        return out.toList()
    }

    /** « À vous de jouer, monsieur Stuart » : Stuart est un homme. */
    private fun titled() {
        for (c in cast.list.toList()) if (c.gender == Gender.UNKNOWN && !c.manual) {
            val last = c.name.substringAfterLast(' ')
            val found = Regex("(" + Dialogue.TITLE + ")\\s(?:\\p{Lu}[\\p{L}'-]+\\s)?" + Regex.escape(last) + "(?!\\p{L})").findAll(everything)
                .map { Dialogue.genderOf(it.groupValues[1] + " ") }.filter { it != Gender.UNKNOWN }.toSet()
            found.singleOrNull()?.let { cast.set(c.copy(gender = it)) }
        }
    }

    /** Les paragraphes avec leurs voix. */
    fun result(paras: List<Para>): List<Para> {
        titled()
        for (t in turns) for (code in t.segs) {
            val i = code / 1000; val k = code % 1000
            segs[i][k] = segs[i][k].copy(who = t.who, by = t.by)
        }
        return paras.mapIndexed { i, p -> if (segs[i].isEmpty()) p else p.copy(segs = segs[i].toList(), title = p.title && i !in alone) }
    }

    companion object {
        const val SYSTEM = "Tu es un expert en analyse littéraire. Tu identifies qui parle dans chaque réplique d'un roman. Tu réponds uniquement dans le format demandé."
        private const val ORDER = """Pour chaque réplique numérotée, dis qui PARLE (pas à qui on parle). Quand la réponse est déjà donnée ([3 = Nom]), garde-la.
Aide-toi des incises (« dit-il »), de l'alternance (deux répliques qui se suivent sont presque toujours de deux personnes différentes) et du contexte. Quelqu'un dont le nom est appelé dans la réplique n'est pas celui qui parle. Utilise toujours le même nom pour un même personnage. Si tu ne sais pas, écris ?
Réponds exactement ainsi, une ligne par réplique, sans rien d'autre :
1 = Nom
2 = Nom
Puis une ligne par personnage qui parle :
PERSO Nom | homme ou femme | enfant, jeune, adulte ou âgé | caractère en deux mots"""
        private val NOBODY = Regex("^[(\\[*]*(\\?|inconnue?|narrat|aucun|personne|unknown|nom$|non nommé|pas nommé|panneau|affiche|pancarte|texte|voix off|réplique|dialogue)", RegexOption.IGNORE_CASE)
    }
}
