package com.discolow.conteur.text

import com.discolow.conteur.data.*

/**
 * Les textes écrits comme une pièce : « LINA, au téléphone. — Allô ? », « HARPAGON (bas) : … », ou le nom seul sur sa ligne.
 * Qui parle est écrit noir sur blanc : ni devinette, ni IA.
 */
class Theatre private constructor(private val forms: List<Regex>, private val names: Set<String>, private val all: String) {
    /** Les noms de la pièce, pour ne pas confondre deux personnages. */
    val keys = names.map { Cast.key(it) }.toSet()
    fun has(name: String) = key(name) in names || Cast.key(name) in keys

    /** Celui qui vient de parler, si rien ne l'a interrompu : sa réplique peut continuer au paragraphe suivant. */
    private var speaking: Hint? = null
    /** Un nom seul sur sa ligne : le paragraphe suivant est sa réplique. */
    private var waiting = false
    /** Loin des numéros de [Dialogue], qui découpe le récit du même paragraphe. */
    private var turn = 1_000_000

    /** Découpe un paragraphe, ou null si c'est un titre. */
    fun split(text: String, title: Boolean, story: Dialogue): List<Piece>? {
        ALONE.find(text)?.takeIf { key(it.groupValues[1]) in names }?.let { m ->
            speaking = hint(m.groupValues[1]); waiting = true
            return listOf(Piece(text, false, 0, cue = true))
        }
        if (title) { speaking = null; waiting = false; return null }
        val cues = cues(text)
        val out = mutableListOf<Piece>()
        val head = text.substring(0, cues.firstOrNull()?.range?.first ?: text.length)
        if (head.isNotEmpty()) {
            val h = speaking
            if (h != null && (waiting || SPOKEN.containsMatchIn(head) && !TOLD.containsMatchIn(head))) speech(head, h, out)
            else { out += story.split(head); if (head.isNotBlank()) speaking = null }
        }
        waiting = false
        for ((i, m) in cues.withIndex()) {
            val h = hint(m.groupValues[1])
            out += Piece(m.value, false, 0, cue = true)
            speech(text.substring(m.range.last + 1, cues.getOrNull(i + 1)?.range?.first ?: text.length), h, out)
            speaking = h
        }
        return out
    }

    private fun cues(text: String): List<MatchResult> {
        val out = mutableListOf<MatchResult>()
        var at = 0
        while (at < text.length) {
            val m = forms.firstNotNullOfOrNull { it.matchAt(text, at) }?.takeIf { key(it.groupValues[1]) in names }
            if (m != null) { out += m; at = m.range.last + 1 }
            // Deux répliques recollées dans le même paragraphe : la suivante commence après une phrase finie.
            at = NEXT.find(text, at)?.let { it.range.last + 1 } ?: break
        }
        return out
    }

    /** La réplique, sans ses indications entre parenthèses, que lit le narrateur. */
    private fun speech(s: String, h: Hint, out: MutableList<Piece>) {
        if (s.isEmpty()) return
        val t = ++turn; var from = 0
        for (m in ASIDE.findAll(s)) {
            if (m.range.first > from) out += Piece(s.substring(from, m.range.first), true, t, h)
            out += Piece(m.value, false, t); from = m.range.last + 1
        }
        if (from < s.length) out += Piece(s.substring(from), true, t, h)
    }

    private fun hint(raw: String): Hint {
        val n = raw.trim(' ', '.', ',')
        // « TIBOR et LINA » : une seule voix peut lire, celle du premier.
        val name = pretty(n.split(AND)[0], all)
        return Hint(name, Dialogue.genderOf(name))
    }

    /** Ce que la liste des personnages et les indications disent de quelqu'un : « Lina, gardienne », « TIBOR, essoufflé. — ». */
    fun about(name: String): Pair<Gender, Age?> {
        var f = 0; var m = 0; var age: Age? = null
        val said = "\\s?[,(]\\s?([^.!?—:)\\n\\p{Lu}]{2,120})"
        fun read(text: String, listed: Boolean) {
            for (p in text.split(',').map { it.trim().lowercase() }) {
                val w = p.split(' ').dropWhile { it in ADVERBS }.firstOrNull() ?: continue
                when {
                    listed && w in listOf("le", "un", "son", "mari", "père", "fils", "frère", "valet") -> m++
                    listed && w in listOf("la", "une", "sa", "femme", "mère", "fille", "sœur", "servante") -> f++
                    w in NEUTRAL -> {}
                    FEMININE.containsMatchIn(w) -> f++
                    MASCULINE.containsMatchIn(w) -> m++
                }
                AGE.find(p)?.let { a -> age = age(a.groupValues[1]) }
            }
        }
        val top = all.take(3000)
        for (x in Regex("(?<![\\p{L}'])" + Regex.escape(name.uppercase()) + said).findAll(all)) read(x.groupValues[1], x.range.first < 3000 && (x.range.first == 0 || all[x.range.first - 1] == '\n') && !Regex("[—:]").matches(all.getOrElse(x.range.last + 1) { ' ' }.toString()))
        // La liste du début : « Lina, gardienne du phare ». Dans le récit, la virgule n'annonce pas une description.
        for (x in Regex("(?:^|\\n|\\p{L} )" + Regex.escape(name) + said).findAll(top)) if (name != name.uppercase()) read(x.groupValues[1], true)
        return (if (f > m) Gender.F else if (m > f) Gender.M else Gender.UNKNOWN) to age
    }

    companion object {
        private const val WORD = "\\p{Lu}(?:[\\p{Lu}'.-]*\\p{Lu}|\\.|[\\p{Lu}'-]+)\\.?"
        private const val NAME = "($WORD(?:(?:,? et | ET | de | DE | du | la | le | )(?:d'|l')?$WORD){0,4})"
        private const val PAREN = "\\s?\\([^)]{1,120}\\)"
        /** « LINA, au téléphone. — », « LINA (bas) — », « LINA — ». */
        private val DASH = Regex("$NAME(?:,\\s[^—!?:]{1,120}?\\.|$PAREN)?\\s?[.:]?\\s?(?:[—–]\\s?|-\\s)(?=\\S)")
        private val COLON = Regex("(?:$NAME)(?:,\\s[^—.!?:]{1,100}|$PAREN)?\\s?:\\s(?=\\S)")
        private val DOT = Regex("$NAME(?:,\\s[^—.!?:]{1,100}|$PAREN)?\\.\\s(?=\\S)")
        /** « Taylor : Salut. » */
        private val PLAIN = Regex("((?:(?:M\\.|Mme|Mlle|Le|La|Dr) )?\\p{Lu}[\\p{Ll}'-]+(?: \\p{Lu}[\\p{Ll}'-]+)?)(?:$PAREN)?\\s?:\\s(?=\\S)")
        private val ALONE = Regex("^$NAME(?:,\\s[^—.!?:]{1,100}|$PAREN)?\\s?[.:]?\\s*$")
        private val NEXT = Regex("[.!?…»)]\\s+")
        private val ASIDE = Regex("\\s?\\([^)]{2,200}\\)\\s?")
        private val AND = Regex(",? et | ET |, ")
        private val NOT_NAME = Regex("^(?:ACTE|SC[EÈ]NE|CHAPITRE|CHAPTER|PROLOGUE|[EÉ]PILOGUE|PARTIE|LIVRE|TOME|FIN|RIDEAU|NOIR|NOTE|PERSONNAGES|D[EÉ]COR|INT|EXT|ACT|PART|THE END|ANNEXE|SOMMAIRE|TABLE|[IVXLC]+|PS|NB|P\\.-?S)\\b")
        private val SPOKEN = Regex("(?i)(?<!\\p{L})(?:je|j'|tu|t'|toi|moi|me|m'|te|mon|ma|mes|ton|ta|tes|nous|notre|nos|vous|votre|vos)(?!\\p{L})|[!?]")
        /** « Lina regarda », « Elle tira » : on raconte. */
        private val TOLD = Regex("(?:^|[.!?…]\\s)(?:Il|Elle|Ils|Elles|\\p{Lu}[\\p{L}'-]+)(?: \\p{Lu}[\\p{L}'-]+)? (?:se |s'|le |la |l'|lui |ne |n')?\\p{Ll}+(?:a|it|ut|int|èrent|irent|urent|aient)(?!\\p{L})")
        private val ADVERBS = setOf("très", "peu", "plus", "toujours", "assez", "presque", "à", "moitié", "soudain")
        private val FEMININE = Regex("(?:ière|euse|trice|ée|enne|ive)$")
        private val MASCULINE = Regex("(?:ier|eur|é|ien|if|eux)$")
        /** « s'asseyant », « doucement » : ne dit rien du genre. */
        private val NEUTRAL = setOf("côté", "deux", "mieux", "leur", "rien", "bien", "premier")
        private val AGE = Regex("^((?:\\p{L}+-)*\\p{L}+(?: et (?:un|onze))?|\\d+) ans$")

        fun key(s: String) = Cast.plain(s).replace(Regex("[^a-z0-9]+"), " ").trim()

        /** La ligne commence-t-elle par un nom en capitales et un tiret ? */
        fun starts(line: String) = DASH.matchAt(line, 0)?.let { !NOT_NAME.containsMatchIn(it.value) && letters(it.groupValues[1]) } == true
        private fun letters(s: String) = s.count { it.isLetter() } > 1

        /** Reconnaît une pièce, ou null : un roman peut contenir un mot en capitales. */
        fun of(paras: List<String>): Theatre? {
            val texts = paras.map { it.trim() }
            fun found(r: Regex, inside: Boolean = false): List<String> = texts.flatMap { t ->
                val at = listOf(0) + if (inside) NEXT.findAll(t).map { it.range.last + 1 }.toList() else emptyList()
                at.mapNotNull { a -> r.matchAt(t, a)?.takeIf { !NOT_NAME.containsMatchIn(it.value) && letters(it.groupValues[1]) }?.let { key(it.groupValues[1]) } }
            }
            fun repeated(l: List<String>) = l.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
            val dash = found(DASH, true)
            val forms = mutableListOf<Regex>(); val names = mutableSetOf<String>()
            // « PARIS — », « LONDRES — » : il faut qu'un nom revienne, ou une ponctuation de théâtre.
            if (dash.size >= 2 && (repeated(dash).isNotEmpty() || texts.count { t -> DASH.matchAt(t, 0)?.let { Regex("[.):]\\s?[—–-]").containsMatchIn(it.value) } == true } >= 2)) { forms += DASH; names += dash }
            // Moins caractéristique : il en faut plus, et que les mêmes noms reviennent.
            for ((r, least) in listOf(COLON to 4, DOT to 6, PLAIN to 6)) {
                val l = found(r); val again = repeated(l) - setOf("note", "attention", "exemple", "remarque")
                if (again.size >= 2 && l.count { it in again } >= maxOf(least, if (r === PLAIN) texts.size / 4 else 0)) { forms += r; names += if (r === COLON) l.toSet() else again }
            }
            val alone = found(ALONE); val again = repeated(alone)
            if (again.size >= 2 && alone.count { it in again } >= 4) names += again
            return if (names.isEmpty()) null else Theatre(forms, names, texts.joinToString("\n"))
        }

        /** Refait la distribution d'une pièce déjà dans le livre, sans toucher à ce qui a été réglé à la main. */
        fun recast(book: Book, session: String): Book {
            val s = book.sessions.firstOrNull { it.id == session } ?: return book
            val paras = s.pages.flatMap { it.paras }
            fun put(b: Book, pages: List<Page>) = b.copy(sessions = b.sessions.map { if (it.id == session) it.copy(pages = pages, played = true) else it })
            if (paras.any { p -> p.segs.any { it.cue } } || of(paras.map { it.text }) == null) return put(book, s.pages)
            val cast = Cast(book.characters)
            val all = Speakers(cast).run { load(paras); written(); alternate(); result(paras) }
            val out = put(book, Reading.mapParas(s.pages) { all })
            val used = out.pages.flatMap { it.paras }.flatMap { it.segs }.mapNotNull { it.who }.toSet()
            val old = book.characters.associateBy { it.id }
            return Casting.assign(out.copy(characters = cast.list.filter { it.id in used || it.manual }
                .map { c -> val o = old[c.id]; if (o != null && !c.manual && (o.gender != c.gender || o.age != c.age)) c.copy(voice = null) else c }))
        }

        /** « MME CORVOL » → « Mme Corvol », comme ailleurs dans le texte si on l'y trouve. */
        fun pretty(name: String, all: String = ""): String {
            if (name.any { it.isLowerCase() }) return name
            Regex("(?i)(?<![\\p{L}'])" + Regex.escape(name) + "(?![\\p{L}'-])").findAll(all).map { it.value }.firstOrNull { x -> x.any { it.isLowerCase() } && x[0].isUpperCase() }?.let { return it }
            val words = name.lowercase().split(' ')
            val common = words[0] in setOf("le", "la", "les", "un", "une", "premier", "première", "deuxième", "second", "seconde", "troisième") || words[0].startsWith("l'")
            return words.mapIndexed { i, w -> if (i > 0 && (common || w in setOf("de", "du", "la", "le", "et", "des"))) w else w.split('-').joinToString("-") { p -> p.replaceFirstChar { it.uppercase() } } }.joinToString(" ")
        }

        /** « LINA, au téléphone. — » → (« LINA », « au téléphone »). */
        fun parts(cue: String): Pair<String, String> {
            val c = cue.trim().trimEnd(' ', '—', '–', '-', ':', '.')
            val at = c.indexOfFirst { it == ',' || it == '(' }.let { if (it < 0) c.length else it }
            // « HARPAGON, VALÈRE, bas » : la virgule sépare aussi des noms.
            val more = Regex("^(?:, $WORD)+(?=,|$)").find(c.substring(at))?.value?.length ?: 0
            return c.substring(0, at + more).trim(' ', '.') to c.substring(at + more).trim(' ', ',', '(', ')', '.')
        }

        private fun age(s: String): Age? {
            val n = s.toIntOrNull() ?: Regex("^(quatre-vingt|soixante|cinquante|quarante|trente|vingt)").find(s)?.let { mapOf("quatre-vingt" to 80, "soixante" to 60, "cinquante" to 50, "quarante" to 40, "trente" to 30, "vingt" to 20)[it.value] }
                ?: "un deux trois quatre cinq six sept huit neuf dix onze douze treize quatorze quinze seize dix-sept dix-huit dix-neuf".split(' ').indexOf(s).takeIf { it >= 0 }?.plus(1) ?: return null
            return when { n < 13 -> Age.CHILD; n < 26 -> Age.YOUNG; n < 60 -> Age.ADULT; else -> Age.OLD }
        }
    }
}
