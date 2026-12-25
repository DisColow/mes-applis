package com.discolow.conteur.text

import com.discolow.conteur.data.Gender
import com.discolow.conteur.data.Seg

/** Ce que le texte lui-même dit de celui qui parle : « dit Marie » (nom), « répondit-elle » (pronom), « grogna le vieil homme » (description). */
data class Hint(val name: String? = null, val gender: Gender = Gender.UNKNOWN, val label: String? = null)

/** Un bout de paragraphe pendant l'analyse. [turn] : numéro de la réplique (les morceaux coupés par une incise ont le même). */
class Piece(val text: String, val dialogue: Boolean, val turn: Int, var hint: Hint? = null, /** « LINA, au téléphone. — » : l'annonce d'une réplique de théâtre. */ val cue: Boolean = false)

/** Sépare ce que disent les personnages de ce que dit le narrateur. */
class Dialogue {
    private var turn = 0
    /** Guillemet ouvert et pas encore refermé : le dialogue continue au paragraphe suivant. */
    private var open = false

    fun split(text: String, title: Boolean = false): List<Piece> {
        if (title) { open = false; return listOf(Piece(text, false, 0)) }
        val out = mutableListOf<Piece>()
        val starts = DASH.find(text)?.range?.let { it.first == 0 } == true
        if (starts) {
            // « — Bonjour. — Salut. » : deux répliques dans le même paragraphe.
            var from = 0
            for (m in NEXT_TURN.findAll(text)) { speech(text.substring(from, m.range.last + 1), out); from = m.range.last + 1 }
            var rest = text.substring(from)
            val close = rest.indexOf('»')
            if (close >= 0 && '«' !in rest.substring(0, close)) {
                speech(rest.substring(0, close + 1), out); open = false
                rest = rest.substring(close + 1)
                closing(rest, out)
                if (rest.isNotBlank()) quotes(rest, out)
            } else speech(rest, out)
            return out
        }
        if (!open && text.none { it in "«»“”\"" } && SAID.containsMatchIn(text)) { speech(text, out); return out }
        quotes(text, out)
        return out
    }

    private fun quotes(text: String, out: MutableList<Piece>) {
        var i = 0
        if (open) {
            val c = text.indexOfFirst { it == '»' || it == '”' }
            val o = text.indexOfFirst { it == '«' || it == '“' }
            when {
                // Pas de guillemet fermant : la citation continue, sauf si elle dure sans doute par erreur de lecture.
                c < 0 && o < 0 -> { open = false; out += Piece(text, false, 0); return }
                c >= 0 && (o < 0 || c < o) -> { speech(text.substring(0, c + 1), out); open = false; i = c + 1 }
                else -> open = false
            }
        }
        val straight = text.count { it == '"' } % 2 == 0
        while (i < text.length) {
            val o = (i until text.length).firstOrNull { text[it] == '«' || text[it] == '“' || text[it] == '"' && straight }
            if (o == null) { narr(text.substring(i), out); break }
            val closing = when (text[o]) { '«' -> '»'; '“' -> '”'; else -> '"' }
            val c = text.indexOf(closing, o + 1)
            val inner = if (c < 0) text.substring(o + 1) else text.substring(o + 1, c)
            val before = text.substring(i, o)
            // Un mot entre guillemets au milieu d'une phrase n'est pas une réplique : « le fameux « progrès » ».
            val word = c >= 0 && inner.trim().split(' ').size <= 4 && inner.trim().lastOrNull()?.let { it in ".!?…," } != true && before.trim().lastOrNull()?.let { it.isLetter() } == true
            if (word) { narr(text.substring(i, c + 1), out); i = c + 1; continue }
            if (SIGN.containsMatchIn(before.trim())) { narr(text.substring(i, if (c < 0) text.length else c + 1), out); if (c < 0) break; i = c + 1; continue }
            if (before.isNotEmpty()) narr(before, out)
            if (c < 0) { speech(text.substring(o), out); open = true; break }
            speech(text.substring(o, c + 1), out)
            i = c + 1
            // « Qui donc ? » souffla Mme Kerbrat.
            closing(text.substring(i), out)
            val lead = LEAD.findAll(before.trim()).map { named(it.value) }.firstOrNull { it.isNotEmpty() }
            if (lead != null && out.last { it.dialogue }.hint == null) out.last { it.dialogue }.hint = subject(lead)
        }
    }

    /** L'incise qui suit un guillemet fermant désigne celui qui vient de parler. */
    private fun closing(after: String, out: List<Piece>) {
        val m = INCISE.find(after) ?: return
        if (after.substring(0, m.range.first).all { it in " ,." }) out.lastOrNull { it.dialogue }?.hint = hint(m)
    }

    private fun narr(s: String, out: MutableList<Piece>) {
        val last = out.lastOrNull()
        if (s.isBlank() && last != null || last != null && !last.dialogue && last.turn == 0) out[out.lastIndex] = Piece(last!!.text + s, last.dialogue, last.turn, last.hint)
        else out += Piece(s, false, 0)
    }

    /** Une réplique, dont on détache les incises (« , dit-il en souriant, »). */
    private fun speech(s: String, out: MutableList<Piece>) {
        val t = ++turn
        var from = 0
        var h: Hint? = null
        val pieces = mutableListOf<Piece>()
        while (from < s.length) {
            val m = INCISE.find(s, from)
            if (m == null || m.range.first == 0) { pieces += Piece(s.substring(from), true, t); break }
            // L'incise commence après la ponctuation : « Fermez ! cria-t-il ».
            var a = m.range.first
            while (a < s.length && s[a] in " ,!?….;—") a++
            if (h == null) h = hint(m)
            val end = inciseEnd(s, m.range.last + 1)
            pieces += Piece(s.substring(from, a), true, t)
            pieces += Piece(s.substring(a, end), false, t)
            from = end
        }
        // Après un tiret, rien ne ferme la réplique : c'est la phrase elle-même qui montre que le récit a repris.
        val told = if (s.any { it in "«»“”" } && !DASH.containsMatchIn(s)) pieces else pieces.flatMapIndexed { i, p ->
            val cut = if (p.dialogue) resume(p.text, i > 0) else -1
            if (cut < 0) listOf(p) else listOf(Piece(p.text.substring(0, cut), true, t), Piece(p.text.substring(cut), false, t))
        }
        for (p in told) if (p.text.isNotEmpty()) {
            val last = out.lastOrNull()
            if (!p.dialogue && last != null && !last.dialogue && last.turn == t) { out[out.lastIndex] = Piece(last.text + p.text, false, t); continue }
            if (p.dialogue) p.hint = h; out += p
        }
    }

    /** Où le récit reprend dans une réplique (« Euh oui, répondit Erick. Taylor ouvrit le coffre. »), ou -1. */
    private fun resume(s: String, after: Boolean): Int {
        val starts = (if (after) listOf(0) else emptyList()) + SENTENCE.findAll(s).filter { !TITLE_BEFORE.containsMatchIn(s.substring(0, it.range.first)) }.map { it.range.last + 1 }
        // Le récit va jusqu'au bout : si quelqu'un dit « je » ou « vous » plus loin, c'est encore la réplique.
        return starts.firstOrNull { a -> s.substring(a).let { TOLD.containsMatchIn(it) && !SPOKEN.containsMatchIn(it) } } ?: -1
    }

    /** Où s'arrête l'incise : au point, ou à la virgule qui rend la parole au personnage. */
    private fun inciseEnd(s: String, from: Int): Int {
        var i = from
        while (i < s.length) {
            when (s[i]) {
                '.', '!', '?', '…' -> { if (!(s[i] == '.' && TITLE_BEFORE.containsMatchIn(s.substring(maxOf(0, i - 4), i)))) return skip(s, i + 1) }
                ':', '—', '»', '”' -> return if (s[i] == ':') (if (FACT.containsMatchIn(s.substring(i + 1))) { i++; continue } else skip(s, i + 1)) else i
                ',' -> { val rest = s.substring(i + 1).trimStart(); if (!STAGE.containsMatchIn(rest) && !(GROUP.containsMatchIn(rest) && PLURAL.containsMatchIn(s.substring(0, i)))) return skip(s, i + 1) }
            }
            i++
        }
        return s.length
    }

    private fun skip(s: String, i: Int): Int { var k = i; while (k < s.length && s[k] == ' ') k++; return k }

    private fun hint(m: MatchResult): Hint {
        val pro = (m.groups["pro"] ?: m.groups["pro2"])?.value?.lowercase()
        if (pro != null) return when (pro) { "il", "he" -> Hint(gender = Gender.M); "elle", "she" -> Hint(gender = Gender.F); "je", "i" -> Hint(label = "je"); else -> Hint() }
        return subject((m.groups["suj"] ?: m.groups["suj2"] ?: m.groups["suj3"] ?: m.groups["suj4"])?.value ?: "")
    }

    companion object {
        private const val UP = "[A-ZÀÂÇÉÈÊËÎÏÔÛŒ]"
        private const val TITLES = "(?:M\\.|MM\\.|Mr\\.?|Mrs\\.?|Ms\\.?|Miss|Mme|Mlle|Mgr|Dr\\.?|Me|Monsieur|Madame|Mademoiselle|Docteur|Maître|Lord|Lady|Sir|Sire|Père|Mère|Oncle|Tante|Uncle|Aunt|Captain)"
        const val NAME = "(?:$TITLES\\s)?$UP[\\p{L}'’-]+(?:\\s(?:de |du |d'|des |le |la |von |of )?$UP[\\p{L}'’-]+){0,3}"

        /** Verbes qui introduisent la parole : ceux en -er par leur radical, les autres en toutes formes. */
        private const val STEMS = "demand|murmur|souffl|cri|s'écri|écri|ajout|répliqu|grogn|grommel|soupir|chuchot|hurl|balbuti|déclar|expliqu|continu|insist|protest|s'exclam|exclam|s'étonn|étonn|s'inquiét|inquiét|interrog|object|observ|remarqu|approuv|avou|assur|affirm|comment|confi|coup|marmonn|articul|ordonn|plaisant|précis|propos|rican|ripost|sanglot|tonn|tranch|vocifér|bougonn|ronchonn|rétorqu|s'esclaff|suppli|implor|bégay|chuint|siffl|questionn|constat|déplor|s'énerv|s'emport|s'impatient|s'indign|enchaîn|chanton|susurr|bafouill|glapi|clam|proclam|raill|moqu|nota|not|pens|song|lâch|jet|râl|pest|gliss|risqu|tent|hasard|conseill|recommand|invit|encourag|consol|rassur|salu|appel|parl|répét|révél|suggér|gueul|aboy|couin|minaud|confirm|inform|s'amus|s'excus|ironis|grimaç|s'enthousiasm|s'offusqu|s'alarm|s'agaç|réclam|exig|jubil|tempêt|taquin|hoquet|chantonn|soulign|indiqu|complét|corrig|relanç|temporis|nuanç|argument|se justifi|résum|signal|marmott|s'étrangl|se vant|se plaign|devin|annonç|lanç|commenç|pouff|s'égosill|gloss|gouaill"
        private const val FORMS = "dit|disait|dis|dirent|avait dit|a dit|fit|faisait|répond|répondit|répondait|répondis|répondirent|reprit|reprend|reprenait|lança|lance|lançait|poursuivit|poursuit|poursuivait|s'enquit|s'enquiert|enquit|conclut|concluait|admit|admet|acquiesça|acquiesce|annonça|annonce|commença|interrompit|interrompt|intervint|intervient|gronda|gronde|gémit|gémissait|jura|jure|maugréa|maugrée|promit|promet|rappela|rappelle|rugit|bredouilla|bredouille|renchérit|convint|convient|prévint|prévient|avertit|menaça|menace|reconnut|reconnaît|concéda|concède|souffre|sourit|rit|voulut savoir|appela|appelle|jeta|jette|s'exclama|coupa court|s'exclamèrent|dirent"
        private const val EN = "said|says|asked|asks|replied|answered|whispered|murmured|cried|shouted|exclaimed|muttered|added|continued|growled|sighed|yelled|screamed|snapped|repeated|insisted|agreed|remarked|observed|called|began|went on|laughed|groaned|grunted|demanded|declared|admitted|explained"
        private const val VERB = "(?:(?:finit|finissait|finirent|commença) par (?:dire|demander|répondre|avouer|ajouter|lâcher|murmurer)|(?:$STEMS)(?:a|e|ait|ent|èrent|aient|ai)|$FORMS)"
        private const val PRE = "(?:me |m'|te |t'|lui |leur |se |nous |vous |y |les |le |la |l')?"
        private const val AFTER_VERB = "(?: alors| enfin| soudain| aussitôt|(?: très| trop| fort| presque| plus)? \\p{Ll}{3,}ment| encore| ensuite| à (?:son|leur) tour| à voix basse| une voix de| en \\p{L}+ant)?"
        private const val SUBJECT = "$NAME|(?:l'|le |la |les |un |une |mon |ma |son |sa |ce |cette |the |a |my |his |her )[\\p{L}'’-]+(?: [\\p{Ll}\\p{Lu}][\\p{L}'’-]+){0,2}"

        val INCISE = Regex(
            "(?:[,!?…;.—»”\"]\\s*|^\\s*)(?:$PRE$VERB(?:-t)?-(?<pro>il|elle|ils|elles|on|je)\\b" +
                // « Appelle la police » est un ordre, pas une incise.
                "|(?!(?:r?appelle|jette|lance|note|indique|corrige|résume|signale|complète|devine) (?:le|la|les|un|une|mon|ma|son|sa|ce|cette|l')\\b)$PRE$VERB$AFTER_VERB (?<suj>$SUBJECT)" +
                "|(?<pro2>he|she|I|they) (?:$EN)\\b|(?:$EN) (?<suj2>$NAME|the [\\p{L}]+(?: [\\p{L}]+)?)|(?<suj3>$NAME) (?:$EN)\\b" +
                // Sujet mal lu ou perdu (« affirma a tournant ») : au passé simple, un verbe de parole ouvre quand même l'incise.
                "|$PRE(?:(?:$STEMS)(?:a|èrent)|dirent|répondirent|répondit|reprit|poursuivit|conclut|intervint|interrompit|renchérit|bredouilla|gémit|lança|gronda|annonça|commença)(?=[\\s,.]|$)" +
                // Verbe perdu : « , a Taylor en ricanant ».
                "|(?:\\p{Ll}{1,3} )?(?<suj4>$NAME) en \\p{Ll}+ant\\b)")

        /** « … avec écrit en bleu : « Garage réservé » » : un texte qu'on lit, pas quelqu'un qui parle. */
        private val SIGN = Regex("(?<!\\p{L})(?:écrit|écrite|écrits|inscrit|inscrite|inscription|gravé|gravée|marqué|marquée|imprimé|imprimée|affichait|indiquait|lisait|pancarte|panneau|écriteau|enseigne|étiquette|intitulée?|written|sign|label)(?!\\p{L})[^.!?]*:$")

        /** « C'est vrai, remarqua Taylor. » : sans tiret (l'OCR l'a perdu), l'incise dit quand même que quelqu'un parle. */
        private val SAID = Regex("[,!?…]\\s(?:$PRE$VERB(?:-t)?-(?:il|elle|ils|elles)(?!\\p{L})|$PRE$VERB$AFTER_VERB $NAME)")
        private val SENTENCE = Regex("[.!?…]\\s+(?=$UP)")
        private const val PAST = "(?!\\p{L}*(?:er|ir|dr|vr|rr|ur|or)a\\b)\\p{L}{2,}(?<!cel|déj|voil|cec|viv)a|\\p{L}+(?:èrent|irent|urent|inrent)|(?:re|de|par|inter|sur|pré)?vint|(?:re|main|ob|sou)?tint" +
            "|f[ui]t|eut|put|dut|voulut|sut|crut|parut|apparut|disparut|courut|reçut|aperçut|connut|reconnut|se tut|mourut" +
            "|(?:ouvr|découvr|offr|souffr|pr|repr|appr|compr|surpr|m|rem|prom|perm|sort|ressort|part|dorm|sent|ressent|serv|sour|r|descend|rend|répond|attend|entend|tend|étend|perd|saisi?|sais|assi?|suiv|v|rougi?|roug|pâl|réfléch|fin|rempl|bond|surg|gém|obé|réuss)it"
        /** Un personnage ou une chose, puis un verbe au passé simple : on raconte. À l'imparfait, seulement avec un nom propre. */
        private val TOLD = Regex("^(?:(?:$NAME(?:(?:, | et )$NAME)*|Ils?|Elles?|(?:L[ea]s? |L'|Une? |Des |Son |Sa |Ses |Leurs? |Ce |Cette |Ces )(?:\\p{Ll}[\\p{L}'-]* ){0,2}?\\p{Ll}[\\p{L}'-]*) (?:n'|ne )?(?:(?:se|le|la|les|lui|leur|en|y) |s'|l')*(?:$PAST)(?!\\p{L})" +
            "|(?!(?:Ils?|Elles?|On|Cela|Ceci|Ça|Tout|Rien|Personne|Qui|Ce|Et|Mais)\\b)$NAME(?:(?:, | et )$NAME)* (?:n'|ne )?(?:(?:se|le|la|les|lui|leur|en|y) |s'|l')*(?!fait\\b)\\p{L}+(?<!au|[edviuo]r)ai(?:t|ent)(?!\\p{L}))")
        private val SPOKEN = Regex("(?i)(?<!\\p{L})(?:je|j'|tu|t'|toi|moi|me|m'|te|mon|ma|mes|ton|ta|tes|nous|notre|nos|vous|votre|vos)(?!\\p{L})|[!?»]")

        /** « s'exclamèrent Taylor, Marvin et Erick ». */
        private val GROUP = Regex("^$NAME(?:, $NAME)* et $NAME")
        private val PLURAL = Regex("(?:èrent|irent)(?!\\p{L})[^.!?]*$")
        /** « répondit Marvin, mal à l'aise : c'était la première fois » : l'explication vient du narrateur. */
        private val FACT = Regex("^\\s*(?:c'était|il|elle|ils|elles|(?:le|la|les|son|sa|ses|l') ?\\p{L}+) ?[^.!?]*?(?:(?<=c')était|\\p{L}+ait)(?!\\p{L})")
        private val STAGE = Regex("^(?:mi-|plutôt |un peu |assez |en |tout en |d'un |d'une |d'un|avec |sans |le |la |les |l'|son |sa |ses |puis |comme |qui |une |un |à |au |tandis |alors |l'air |visiblement|soudain|presque|toujours|très )")
        private val TITLE_BEFORE = Regex("\\b(?:M|MM|Mr|Mrs|Dr|St)$")
        private val DASH = Regex("^\\s*[—–-]\\s*")
        private val NEXT_TURN = Regex("[.!?…»]\\s(?=[—–]\\s?(?:$UP|«|…))")
        /** « Marie se retourna : « … » » */
        private val LEAD = Regex("(?:$NAME|\\b(?:Il|Elle|He|She)\\b)(?=[^.!?]*[:,]$)")

        /** « Et Passepartout » → « Passepartout » ; « Mais » → rien : une majuscule en début de phrase ne fait pas un nom. */
        private fun named(s: String) = if (s in PRONOUNS) s else s.split(' ').dropWhile { it.lowercase() in NOT_ACTOR }.joinToString(" ")
        private val PRONOUNS = setOf("Il", "Elle", "He", "She")

        fun subject(raw: String): Hint {
            val s = raw.trim().trimEnd('.', ',')
            // « répondirent MM. Stuart, Fallentin et Ralph » : tout un groupe, pas quelqu'un.
            if (s.startsWith("MM.")) return Hint(label = s)
            when (s.lowercase()) { "" -> return Hint(); "il", "he" -> return Hint(gender = Gender.M); "elle", "she" -> return Hint(gender = Gender.F) }
            val name = Regex(NAME).find(s)?.value
            val g = genderOf(s)
            // « l'aubergiste », « le vieil homme » : pas un nom, mais ça aide.
            return if (name != null && s.startsWith(name)) Hint(name, g) else if (name != null) Hint(name, g, s) else Hint(null, g, s)
        }

        fun genderOf(s: String): Gender {
            val l = s.lowercase()
            return when {
                Regex("^(mme|mlle|madame|mademoiselle|mrs|ms|miss|lady|la |une |ma |sa |cette |tante|mère|aunt|her )").containsMatchIn(l) -> Gender.F
                Regex("^(m\\.|mr|monsieur|lord|sir|le |un |mon |son |ce |père|oncle|uncle|his )").containsMatchIn(l) -> Gender.M
                else -> Gender.UNKNOWN
            }
        }

        /** Ceux à qui on parle dans la réplique (« Taisez-vous, Morvan ! ») : ce ne sont pas eux qui parlent. */
        fun addressed(quote: String): Set<String> {
            val q = quote.trim().trimStart('—', '«', '“', '"', ' ')
            return (Regex(",\\s(?:$TITLE\\s)?($NAME)\\s?(?=[,.!?…»]|$)").findAll(q) + Regex("^(?:\\p{L}+\\s){0,1}?($NAME)\\s?[,!]").findAll(q)).map { it.groupValues[1] }.filterNot { NOT_NAME.containsMatchIn(it) }.toSet()
        }
        const val TITLE = "(?:[Mm]onsieur|[Mm]adame|[Mm]ademoiselle|M\\.|Mr\\.?|Mrs\\.?|Ms\\.?|Mme|Mlle|Miss|[Cc]apitaine|[Dd]octeur)"
        /** « Taisez-vous, », « Dis-moi, » : un verbe, pas un nom. */
        private val NOT_NAME = Regex("-(?:vous|toi|moi|le|la|les|lui|nous|ce|tu|il|elle|on|je|y|en)$")

        /** Ceux qui agissent dans le récit : « Morvan se leva », « Élise colla son nez ». */
        fun actors(narration: String): List<String> = ACTOR.findAll(narration).map { it.groupValues[1] }.filter { a -> a.split(' ', '-').first().lowercase() !in NOT_ACTOR }.toList()
        private val ACTOR = Regex("($NAME)(?:,[^,.]{3,60},)? (?:ne |n')?(?:se |s'|lui |leur |le |la |l'|les |en |y )?\\p{Ll}{1,}(?:a|it|ut|int|ait)(?![\\p{L}])")
        private val NOT_ACTOR = setOf("il", "elle", "on", "ce", "cela", "ça", "qui", "tout", "rien", "le", "la", "un", "une", "personne", "chacun", "quand", "puis", "alors", "mais", "et", "dehors", "je", "j'ai", "c'était", "là", "qu'il", "son", "sa", "mon", "ma", "the", "he", "she", "it",
            "certains", "certaines", "plusieurs", "quelques", "aucun", "aucune", "tous", "toute", "toutes", "les", "des", "du", "de", "ses", "mes", "ces", "cet", "cette", "leur", "leurs", "notre", "votre", "au", "aux", "à",
            "ils", "elles", "nous", "vous", "tu", "en", "y", "si", "or", "car", "ni", "ou", "où", "donc", "dans", "sur", "sous", "pour", "par", "avec", "sans", "après", "avant", "pendant", "lorsque", "comme", "comment", "pourquoi",
            "aussi", "ainsi", "enfin", "cependant", "toutefois", "pourtant", "aussitôt", "soudain", "ensuite", "encore", "déjà", "jamais", "plus", "non", "oui", "ici", "voici", "voilà", "seul", "seule", "deux", "trois", "autre", "autres", "celui", "celle", "ceux", "celles",
            "and", "but", "then", "his", "her", "they", "we", "you", "this", "that", "these", "those", "so", "when", "as", "in", "at", "for", "with", "after", "before", "my", "no", "yes", "there", "here", "what", "why", "how")
    }
}
