package com.discolow.conteur.text

import com.discolow.conteur.data.Seg

/** Le ton d'une réplique, tel que le texte le dit : « soupira Taylor », « cria-t-il », « à voix basse »… */
enum class Tone(val speed: Float, val volume: Float, /** Pour les voix qui ne savent pas jouer. */ val pitch: Float) {
    // L'ordre est celui de tons-naturels.bin (voir outils/voix_tons.py).
    SIGH(0.86f, 0.8f, 0.96f), SOFT(0.95f, 0.65f, 0.98f), WHISPER(0.95f, 0.5f, 0.97f), SHOUT(1f, 1.3f, 1.08f),
    ANGRY(1.03f, 1.12f, 0.97f), SAD(0.88f, 0.8f, 0.96f), HAPPY(1.05f, 1f, 1.04f), AFRAID(1.08f, 0.9f, 1.05f);

    companion object {
        /** Ce qu'une incise dit du ton. Les verbes ne comptent que là : « il souffla la bougie » n'est pas un murmure. */
        private val VERBS = listOf(
            SIGH to "soupir|lâch\\p{L}+ dans un soupir|sigh",
            SAD to "sanglot|pleur|gémi|geign|se lament|renifl|hoquet|sobbed|wept|moaned",
            AFRAID to "balbuti|bégay|bégai|bafouill|bredouill|trembl|s'affol|paniqu|stammer|stutter",
            ANGRY to "grond|grogn|gromm|rugi|crach|siffl|s'emport|s'énerv|pest(?:a|ait|e)\\b|tempêt|fulmin|râl|aboy|maugré|s'indign|s'offusqu|growl|snapp|snarl|hiss",
            SHOUT to "cri(?:a|ait|e|èrent|ai|ent)\\b|hurl|s'écri|s'exclam|beugl|brail|tonn(?:a|ait|e)\\b|vocifér|s'époumon|shout|yell|scream|cried|exclaim",
            WHISPER to "chuchot|susurr|whisper",
            SOFT to "murmur|souffl|marmonn|marmott|mutter",
            HAPPY to "ri(?:t|ait)\\b|glouss|pouff|rican|s'esclaff|plaisant|s'enthousiasm|se réjoui|s'amus|sourit|souriait|laugh|chuckl|giggl",
        ).map { (t, r) -> t to Regex("^(?:$r)", RegexOption.IGNORE_CASE) }

        /** Ces expressions se comprennent partout. Elles l'emportent sur le verbe : « dit-il en soupirant ». */
        private val WORDS = listOf(
            SIGH to "en soupirant|(?:dans|avec|poussa|poussant) un (?:long |profond |petit |gros )?soupir|avec lassitude|(?:voix|ton|air) las(?:se)?|with a sigh",
            SAD to "tristement|avec tristesse|en (?:pleurant|sanglotant|reniflant)|(?:entre|dans) (?:deux|un) sanglots?|larmes aux yeux|en larmes|(?:voix|ton|air) (?:brisée?|triste|étranglée?|éteinte?)|sadly|in tears",
            AFRAID to "en tremblant|avec (?:effroi|terreur|angoisse|inquiétude)|(?:voix|air) (?:tremblante?|chevrotante?|affolée?|paniquée?|apeurée?|inquiète?|inquiet|blanche)|terrifiée?|effrayée?|trembling|nervously",
            ANGRY to "avec (?:colère|rage|fureur|agacement|humeur)|en colère|furieu(?:x|se|sement)|sèchement|rageusement|(?:voix|ton|air) (?:sec|sèche|dur|dure|mauvais|mauvaise|glacial|glaciale|menaçante?|agacée?|cassante?)|entre ses dents|angrily",
            SHOUT to "en (?:criant|hurlant)|à tue-tête|à pleins? poumons?|de toutes ses forces|haussant le ton|voix forte|élevant la voix|loudly",
            WHISPER to "en (?:chuchotant|susurrant)|dans un chuchotement|in a whisper",
            SOFT to "à (?:voix basse|mi-voix)|tout bas|en murmurant|à (?:son|mon|leur|ton) oreille|dans un (?:souffle|murmure)|baissant la voix|(?:voix|ton) (?:douce|doux|feutrée?)|doucement|tendrement|softly|quietly|under (?:his|her) breath",
            HAPPY to "en (?:riant|souriant|rigolant|plaisantant)|avec (?:joie|enthousiasme|entrain|malice|un (?:grand |large |petit )?sourire)|joyeu(?:x|se|sement)|gaiement|(?:voix|ton|air) (?:enjouée?|amusée?|gaie?|ravie?|malicieu(?:x|se))|éclat(?:a|ant|ait) de rire|happily|cheerfully|with a (?:smile|grin)",
        ).map { (t, r) -> t to Regex("(?<!\\p{L})(?:$r)(?!\\p{L})", RegexOption.IGNORE_CASE) }

        /** Les indications de jeu d'une pièce : « LINA, bas. — », « (Riant.) ». */
        private val STAGE = listOf(
            WHISPER to "chuchotant|chuchoté", SOFT to "(?:tout |plus |très )?bas|à part|murmurant|timidement|timide|gênée?|confus|confuse|tendre|attendrie?",
            SHOUT to "criant|hurlant|(?:très |plus )?fort|s'écriant", ANGRY to "agacée?|irritée?|fâchée?|menaçante?|indignée?|outrée?|exaspérée?|sec|sèche",
            SAD to "triste|pleurant|sanglotant|émue?|bouleversée?|accablée?", AFRAID to "tremblante?|affolée?|paniquée?|apeurée?|inquiète?|inquiet|angoissée?",
            SIGH to "soupirant|las|lasse|fatiguée?|résignée?|épuisée?", HAPPY to "riant|souriante?|amusée?|ravie?|gaie?|enthousiaste|radieu(?:x|se)|taquine?",
        ).map { (t, r) -> t to Regex("(?<!\\p{L})(?:$r)(?!\\p{L})", RegexOption.IGNORE_CASE) }

        /** Le ton que donne une indication de jeu. */
        fun stage(text: String): Tone? {
            val t = text.replace('’', '\'')
            for ((tone, r) in WORDS + STAGE) { val m = r.find(t) ?: continue; if (!NOT.containsMatchIn(t.substring(0, m.range.first))) return tone }
            return null
        }

        private val NOT = Regex("(?:sans|ni|pas|without|not)\\s+(?:\\p{L}+\\s+)?$", RegexOption.IGNORE_CASE)
        private val END = Regex("[.!?…](?=\\s|$)")

        /** Le ton que donne [text], récit placé juste après ([after]) ou juste avant une réplique. */
        fun of(text: String, after: Boolean): Tone? {
            val t = text.replace('’', '\'').trim().trimStart(',', ' ', '»', '"', '”')
            if (t.isEmpty()) return null
            // Après la réplique, une incise commence par une minuscule. Avant, le récit l'annonce par deux-points.
            val near = if (after) { if (!t[0].isLowerCase()) return null; t.substring(0, END.find(t)?.range?.first ?: t.length) }
                else { if (!t.endsWith(":")) return null; t.substring(END.findAll(t).lastOrNull()?.let { it.range.last + 1 } ?: 0) }
            for ((tone, r) in WORDS) { val m = r.find(near) ?: continue; if (!NOT.containsMatchIn(near.substring(0, m.range.first))) return tone }
            // Le verbe est au début de l'incise ; avant une réplique, n'importe où dans la phrase qui l'annonce.
            val words = near.split(Regex("[\\s,]+")).filter { it.isNotEmpty() }.let { if (after) it.take(3) else it }
            for ((i, w) in words.withIndex()) {
                if (i > 0 && words[i - 1].lowercase() in listOf("sans", "ne", "n'", "de", "à")) continue
                val two = if (i + 1 < words.size) w + " " + words[i + 1] else w
                for ((tone, r) in VERBS) if (r.containsMatchIn(w) || r.containsMatchIn(two) && w.equals("se", true)) return tone
            }
            return null
        }

        /** Le ton de chaque morceau d'un paragraphe. [before] : le paragraphe d'avant, s'il se termine par deux-points. */
        fun of(segs: List<Seg>, before: String? = null, cue: String? = null): List<Tone?> {
            val out = arrayOfNulls<Tone>(segs.size)
            for ((i, s) in segs.withIndex()) {
                if (!s.dialogue) continue
                // Au théâtre, l'indication est toujours avant ce qu'elle décrit.
                val said = if (i > 0) segs[i - 1].let { p -> if (p.cue) Theatre.parts(p.text).second else p.text.trim().takeIf { !p.dialogue && it.startsWith("(") && it.endsWith(")") } } else cue?.let { Theatre.parts(it).second }
                if (said != null) { out[i] = stage(said) ?: out.getOrNull(i - 2)?.takeIf { !segs[i - 1].cue && segs[i - 2].who == s.who }; continue }
                out[i] = segs.getOrNull(i + 1)?.takeIf { !it.dialogue }?.let { of(it.text, true) }
                    ?: (if (i > 0) segs[i - 1].takeIf { !it.dialogue }?.text else before)?.let { of(it, false) }
                    // « Non, soupira-t-il. Je ne viens pas. » : la suite garde le même ton.
                    ?: out.getOrNull(i - 2)?.takeIf { segs[i - 2].who == s.who }
            }
            return out.toList()
        }
    }
}
