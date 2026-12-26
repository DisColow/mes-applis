package com.discolow.echo.voice

/** Une ligne à chanter : le texte à dire, les notes, et ce que chaque syllabe en prend ([takes] : combien de notes chacune). */
class Verse(val text: String, val notes: List<Note>, val takes: List<Int>)

/** Une chanson du domaine public. [lines] : la mélodie, ligne par ligne. [words] : les paroles, par langue. */
class Song(val id: String, val name: String, val beat: Float, private val lines: List<String>, private val words: Map<String, List<String>>) {
    val langs get() = words.keys

    /** Les paroles d'origine, à lire, ou rien si la chanson n'existe pas dans cette langue. */
    fun lyrics(lang: String) = words[lang]?.joinToString("\n") { it.replace(MARKS, "") }

    /** Les lignes à chanter. [own] : d'autres paroles sur le même air, une ligne de texte par ligne de musique. */
    fun verses(lang: String, own: String? = null): List<Verse> {
        val mine = own?.split(Regex("\\n+"))?.map { it.trim() }?.filter { l -> l.any { it.isLetter() } }
        val stock = words[lang]
        if (mine == null || own.trim() == lyrics(lang)) return stock.orEmpty().mapIndexed { i, w -> Verse(w.replace(MARKS, ""), notes(lines[i % lines.size]), w.split(' ', '|').filter { s -> s.any { it.isLetter() } }.map { s -> s.firstOrNull { it.isDigit() }?.digitToInt() ?: 1 }) }
        return mine.mapIndexed { i, l -> notes(lines[i % lines.size]).let { n -> Verse(l, n, spread(n.size, syllables(l, lang))) } }
    }

    companion object {
        private val MARKS = Regex("[|\\d]")
        /** « 4*2 » : quatre demi-tons au-dessus de la note de repos, pendant deux temps. */
        private fun notes(s: String) = s.split(' ').map { n -> n.split('*').let { Note(it[0].toInt(), it.getOrNull(1)?.toFloat() ?: 1f) } }
        private fun twice(s: String) = "$s $s"
        private fun spread(notes: Int, syllables: Int) = if (syllables <= notes) List(syllables) { (it + 1) * notes / syllables - it * notes / syllables } else List(syllables) { 1 }

        /** Combien de syllabes seront prononcées, à peu près : les groupes de voyelles, sans les « e » muets du français. */
        fun syllables(text: String, lang: String): Int = maxOf(1, text.lowercase().split(Regex("[^\\p{L}\\p{M}]+")).filter { it.isNotEmpty() }.sumOf { w ->
            when {
                w.any { it in '\u3040'..'\u30ff' } -> w.count { it !in "ゃゅょァィゥェォャュョっッー" }
                w.any { it in '\u4e00'..'\u9fff' || it in '\uac00'..'\ud7af' } -> w.length
                else -> {
                    var x = java.text.Normalizer.normalize(w, java.text.Normalizer.Form.NFD).replace(Regex("[\\u0300-\\u0307\\u0309-\\u036f]"), "")
                    val accent = w.last() == 'é' || w.endsWith("és")
                    if (lang == "fr" && !accent && Regex("[aeiouy]+").findAll(x).count() > 1) x = x.replace(Regex("(?<=[^aeiouy])es?$"), "")
                    if (lang == "fr" && !accent) x = x.replace(Regex("(?<=[aeiouy])es?$"), "")
                    if (lang == "en" && x.length > 3) x = x.replace(Regex("(?<=[^aeiouyl])es?$|(?<=[^aeiouytd])ed$"), "")
                    // En français, « i » et « ou » devant une voyelle glissent dans la même syllabe.
                    // Un « y » entre deux voyelles sépare deux syllabes : joyeux.
                    x = x.replace(Regex("(?<=[aeiou])y(?=[aeiou])"), "j")
                    Regex("[aeiouyœæøıαεηιουωаеёиоуыэюяіїє]+").findAll(x).count().let { if (it == 0 && Regex("\\p{IsLatin}").containsMatchIn(x)) 0 else maxOf(1, it) }
                }
            }
        })

        val all = listOf(
            Song("jacques", "Frère Jacques", 0.52f, listOf(twice("0 2 4 0"), twice("4 5 7*2"), twice("7*.5 9*.5 7*.5 5*.5 4 0"), twice("0 -5 0*2")), mapOf(
                "fr" to listOf("Frère2 Jacques2, Frère2 Jacques2,", "dor|mez-|vous ? Dor|mez-|vous ?", "Son|nez les ma|tines2, son|nez les ma|tines2 !", "Ding, dang, dong. Ding, dang, dong."),
                "en" to listOf("Are you slee|ping, are you slee|ping,", "Bro|ther John? Bro|ther John?", "Mor|ning bells are rin|ging, mor|ning bells are rin|ging!", "Ding, dang, dong. Ding, dang, dong."),
                "de" to listOf("Bru|der Ja|kob, Bru|der Ja|kob,", "schläfst du noch? Schläfst du noch?", "Hörst du nicht die Glo|cken, hörst du nicht die Glo|cken?", "Ding, dang, dong. Ding, dang, dong."),
                "es" to listOf("Mar|ti|ni|llo, Mar|ti|ni|llo,", "¿dónde es|tá? ¿Dónde es|tá?", "To|ca la cam|pa|na, to|ca la cam|pa|na.", "Din, don, dan. Din, don, dan."))),
            Song("lune", "Au clair de la lune", 0.5f, listOf("0 0 0 2 4*2 2*2", "0 4 2 2 0*4", "0 0 0 2 4*2 2*2", "0 4 2 2 0*4", "2 2 2 2 -3*2 -3*2", "2 0 -1 -3 -5*4", "0 0 0 2 4*2 2*2", "0 4 2 2 0*4"), mapOf(
                "fr" to listOf("Au clair de la lune2,", "mon a|mi Pier|rot,", "prête2-|moi ta plume2,", "pour é|crire un mot.", "Ma chan|delle est morte2,", "je n'ai plus de feu.", "Ouvre2-|moi ta porte2,", "pour l'a|mour de Dieu."))),
            Song("fete", "Joyeux anniversaire", 0.55f, listOf("-5*.75 -5*.25 -3 -5 0 -1*2", "-5*.75 -5*.25 -3 -5 2 0*2", "-5*.75 -5*.25 7 4 0 -1 -3*2", "5*.75 5*.25 4 0 2 0*2"), mapOf(
                "fr" to List(4) { if (it == 2) "Jo|yeux an|ni|ver|saire2," else if (it == 3) "jo|yeux an|ni|ver|saire !" else "Jo|yeux an|ni|ver|saire," },
                "en" to List(4) { if (it == 2) "Hap|py birth|day, my dear friend," else if (it == 3) "hap|py birth|day to you!" else "Hap|py birth|day to you," },
                "de" to List(4) { if (it == 2) "Zum Ge|burts|tag viel, viel Glück," else if (it == 3) "zum Ge|burts|tag viel Glück!" else "Zum Ge|burts|tag viel Glück," },
                "es" to List(4) { if (it == 2) "Te de|se|a|mos to|dos," else if (it == 3) "¡cum|ple|a|ños fe|liz!" else "Cum|ple|a|ños fe|liz," })),
            Song("souris", "Une souris verte", 0.3f, listOf("0 0 0 2 0*2 -5*2", "0 0 0 2 0*2 -5*2", "5 4 2 4 5 4 2*2", "5 4 2 4 5 4 2*2", "0 0 0 2 0*2 -5*2", "0 0 0 2 0*2 -5*2", "0 0 0 0 2*2", "0 0 2 0 2 7 0*2 7*2 0*2"), mapOf(
                "fr" to listOf("Une2 sou|ris verte2,", "qui cou|rait dans l'herbe2.", "Je l'at|trape2 par la queue,", "je la montre à ces mes|sieurs.", "Ces mes|sieurs me disent2 :", "Trem|pez-|la dans l'huile2 !", "Trem|pez-|la dans l'eau !", "Ça fe|ra un es|car|got tout chaud."))),
            Song("pont", "Sur le pont d'Avignon", 0.29f, listOf("0 0 0*2 2 2 2*2", "4 5 7 0 -1 0 2 -5", "0 0 0*2 2 2 2*2", "4 5 7 0 2 -1 0*2"), mapOf(
                "fr" to listOf("Sur le pont d'A|vi|gnon,", "on y danse2, on y danse2,", "sur le pont d'A|vi|gnon,", "on y danse2 tous en rond."))),
            Song("navire", "Il était un petit navire", 0.32f, listOf("4 4 4 -5*2 4*2 5 4 4*2 2", "2 2 2 -5*2 2*2 4 2 2*2 0", "4 4 4 4*2 4*2 4 7 5 4 2*2", "2 2 2 2*2 2*2 2 5 4 2 0*2"), mapOf(
                "fr" to listOf("Il é|tait un pe|tit na|vire2,", "il é|tait un pe|tit na|vire2,", "qui n'a|vait ja|ja|ja|mais na|vi|gué,", "qui n'a|vait ja|ja|ja|mais na|vi|gué."))),
            Song("fontaine", "À la claire fontaine", 0.33f, listOf("0*2 0 4 4 2 4 2", "0*2 0 4 4 2 4*2", "4*2 4 2 0 4 7 4", "7*2 7 4 0 4 2*2", "0*2 0 4 4 2*.6 0*.6 4 0", "4*2 4 2*.6 0*.6 4 2 0*2"), mapOf(
                "fr" to listOf("À la claire2 fon|taine2,", "m'en al|lant pro|me|ner,", "j'ai trou|vé l'eau si belle2", "que je m'y suis bai|gné.", "Il y a long|temps que je t'aime,", "ja|mais je ne t'ou|blie|rai."))),
            Song("marseillaise", "La Marseillaise", 0.6f, listOf("-5*.4 -5*.65 -5*.4 0 0 2 2 7*1.5 4*.5 0", "0*.4 4*.65 0*.35 -3 5*2 2*.65 -1*.35 0*2", "0*.65 2*.4 4 4 4 5*.65 4*.35 4 2*1.6", "2*.65 4*.35 5 5 5 7*.65 5*.35 4*2.5", "7*.65 7*.35 7 4*.65 0*.4 7 4*.65 0*.4 -5*2.6"), mapOf(
                "fr" to listOf("Al|lons en|fants de la Pa|trie3,", "le jour de gloire est ar|ri|vé !", "Contre2 nous de la ty|ran|nie2,", "l'é|ten|dard san|glant est le|vé,", "l'é|ten|dard san2|glant est le|vé !"))),
            Song("etoile", "Ah ! vous dirai-je, maman", 0.5f, listOf("0 0 7 7 9 9 7*2", "5 5 4 4 2 2 0*2", "7 7 5 5 4 4 2*2", "7 7 5 5 4 4 2*2", "0 0 7 7 9 9 7*2", "5 5 4 4 2 2 0*2"), mapOf(
                "fr" to listOf("Ah ! Vous di|rai-|je, ma|man,", "ce qui cause2 mon tour|ment ?", "Pa|pa veut que je rai|sonne", "comme une2 grande2 per|sonne.", "Moi, je dis que les bon|bons", "valent2 mieux que la rai|son."),
                "en" to listOf("Twin|kle, twin|kle, lit|tle star,", "how I won|der what you are.", "Up a|bove the world so high,", "like a dia|mond in the sky.", "Twin|kle, twin|kle, lit|tle star,", "how I won|der what you are."))))
        operator fun get(id: String) = all.firstOrNull { it.id == id } ?: all[0]
    }
}
