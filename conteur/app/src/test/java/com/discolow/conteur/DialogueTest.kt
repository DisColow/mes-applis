package com.discolow.conteur

import com.discolow.conteur.data.*
import com.discolow.conteur.text.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DialogueTest {
    private fun cut(s: String) = Dialogue().split(s).map { (if (it.dialogue) "D:" else "N:") + it.text.trim() }

    @Test fun incises() {
        assertEquals(listOf("D:— Il rentrera,", "N:répondit Mme Kerbrat en essuyant un verre.", "D:Il rentre toujours."), cut("— Il rentrera, répondit Mme Kerbrat en essuyant un verre. Il rentre toujours."))
        assertEquals(listOf("D:— Fermez !", "N:cria-t-il.", "D:Fermez vite, elle me suit !"), cut("— Fermez ! cria-t-il. Fermez vite, elle me suit !"))
        assertEquals(listOf("D:— Bonjour,", "N:dit-il en souriant,", "D:comment allez-vous ?"), cut("— Bonjour, dit-il en souriant, comment allez-vous ?"))
        assertEquals(listOf("D:« Qui donc ? »", "N:souffla Mme Kerbrat."), cut("« Qui donc ? » souffla Mme Kerbrat."))
        assertEquals(listOf("N:Il parlait du « progrès » avec dédain."), cut("Il parlait du « progrès » avec dédain."))
        assertEquals(listOf("D:— Salut.", "D:— Bonsoir."), cut("— Salut. — Bonsoir."))
        assertEquals(listOf("D:“Come in,”", "N:said Mary.", "D:“Quickly!”"), cut("“Come in,” said Mary. “Quickly!”"))
        assertEquals(listOf("D:— C'est loin ?", "N:demanda M. Dupont."), cut("— C'est loin ? demanda M. Dupont."))
    }

    @Test fun `dialogue sur plusieurs paragraphes`() {
        val d = Dialogue()
        assertTrue(d.split("« Je me souviens de tout.").single().dialogue)
        assertEquals(listOf(true, false), d.split("La mer était noire. » Il se tut.").map { it.dialogue })
        assertFalse(d.split("Le vent tomba.").single().dialogue)
    }

    @Test fun interpelle() {
        assertEquals(setOf("Morvan"), Dialogue.addressed("— Taisez-vous, Morvan ! Vous allez effrayer la petite."))
        assertEquals(emptySet<String>(), Dialogue.addressed("— Fermez vite, elle me suit !"))
        assertEquals(setOf("Fogg"), Dialogue.addressed("« Eh bien, oui, monsieur Fogg, oui, je parie ! »"))
    }

    @Test fun `incise après le guillemet fermant`() {
        val p = listOf("« J'accepte, dit Paul.", "— Soit ! » dit Mr. Fogg. Puis, se tournant vers ses collègues :").map { Para(listOf(Seg(it))) }
        val cast = Cast(emptyList()); val sp = Speakers(cast); sp.load(p); sp.written()
        assertEquals(listOf("Paul", "Mr. Fogg"), sp.turns.map { cast.byId(it.who)?.name })
    }

    @Test fun `deux tirets de suite sont deux personnes, même si l'IA se trompe`() = runBlocking {
        val p = listOf("— Non, dit Morvan.", "— Taisez-vous, Morvan ! dit Mme Kerbrat.", "— La petite a plus de courage que nous.").map { Para(listOf(Seg(it))) }
        val cast = Cast(emptyList()); val sp = Speakers(cast); sp.load(p); sp.written()
        sp.withAi({ _, _, _ -> "1 = Morvan\n2 = Mme Kerbrat\n3 = Mme Kerbrat" }); sp.alternate()
        assertEquals("Morvan", cast.byId(sp.turns[2].who)?.name)
    }

    @Test fun `une majuscule en début de phrase ne fait pas un personnage`() {
        val p = listOf("Et Passepartout ajouta : « Bien. »", "Mais, d'une voix ferme : « Non ! »").map { Para(listOf(Seg(it))) }
        val cast = Cast(emptyList()); Speakers(cast).run { load(p); written(); alternate() }
        assertEquals(listOf("Passepartout"), cast.list.map { it.name })
    }

    @Test fun `monsieur Stuart est un homme`() {
        val p = listOf("— C'est de la folie, s'écria Andrew Stuart.", "— À vous de jouer, monsieur Stuart, dit Fogg.").map { Para(listOf(Seg(it))) }
        val cast = Cast(emptyList()); val sp = Speakers(cast); sp.load(p); sp.written(); sp.result(p)
        assertEquals(com.discolow.conteur.data.Gender.M, cast.find("Andrew Stuart")!!.gender)
    }

    private fun paras() = resource("livre.txt").trim().split("\n\n").mapIndexed { i, s -> Para(listOf(Seg(s)), title = i < 2) }
    private val truth = listOf("elise", "kerbrat", "morvan", "kerbrat", "morvan", "elise", "morvan", "jonas", "kerbrat", "jonas", "morvan", "elise", "morvan")

    private fun check(cast: Cast, sp: Speakers): Int {
        assertEquals(truth.size, sp.turns.size)
        val got = sp.turns.map { cast.byId(it.who)?.name ?: "?" }
        println(got.zip(sp.turns.map { it.by }))
        println(cast.list.joinToString("\n") { "${it.name} (${it.aliases}) ${it.gender} ${it.age} ${it.trait}" })
        return truth.zip(got).count { (t, g) -> t in Cast.plain(g) }
    }

    @Test fun `sans IA, les règles trouvent l'essentiel et ne se trompent pas`() {
        val cast = Cast(emptyList()); val sp = Speakers(cast); val p = paras()
        sp.load(p); sp.written(); sp.alternate()
        val ok = check(cast, sp)
        val wrong = sp.turns.withIndex().count { (i, t) -> t.who != null && truth[i] !in Cast.plain(cast.byId(t.who)!!.name) }
        assertTrue("$ok justes, $wrong faux", ok >= 8 && wrong <= 1)
        assertEquals(p.map { it.text }, sp.result(p).map { it.text })
    }

    @Test fun `réponse de l'IA, avec garde-fous`() = runBlocking {
        val cast = Cast(emptyList()); val sp = Speakers(cast); val p = paras()
        sp.load(p); sp.written()
        // L'IA attribue « Taisez-vous, Morvan ! » à Morvan : refusé.
        sp.withAi({ _, prompt, _ -> assertTrue("[2 = Mme Kerbrat]" in prompt)
            (1..13).joinToString("\n") { "$it = " + if (it == 4) "Morvan" else truth[it - 1].replaceFirstChar { c -> c.uppercase() } } + "\nPERSO Élise | femme | enfant | curieuse\nPERSO Morvan | homme | âgé | taciturne" })
        sp.alternate()
        val ok = check(cast, sp)
        assertTrue("$ok", ok >= 12)
        assertEquals(Age.CHILD, cast.find("Élise")!!.age)
        assertEquals(1, cast.list.count { "Morvan" in it.name })
    }

    @Test fun `le choix fait à la main est gardé`() {
        val cast = Cast(listOf(Character("x", "Yves")))
        val sp = Speakers(cast)
        val p = listOf(Para(listOf(Seg("— Bonjour.", true, "x", Seg.MANUAL))), Para(listOf(Seg("— Salut, dit Anna."))))
        sp.load(p); sp.written(); sp.alternate()
        assertEquals("x", sp.result(p)[0].segs[0].who)
    }

    @Test fun `réplique à cheval sur deux pages`() {
        val cast = Cast(emptyList()); val sp = Speakers(cast)
        val p = listOf(Para(listOf(Seg("— Je partirai demain, dit Marie. Et toi, tu"))), Para(listOf(Seg("resteras ici.")), cont = true))
        sp.load(p); sp.written()
        val r = sp.result(p)
        assertEquals("marie", r[1].segs.single().who); assertEquals(p.map { it.text }, r.map { it.text })
    }

    @Test fun distribution() {
        val cs = listOf(Character("m", "Morvan", gender = Gender.M, age = Age.OLD), Character("e", "Élise", gender = Gender.F, age = Age.CHILD), Character("k", "Mme Kerbrat", gender = Gender.F), Character("j", "Jonas", gender = Gender.M, age = Age.YOUNG)) +
            (1..40).map { Character("x$it", "X$it", gender = if (it % 2 == 0) Gender.F else Gender.M) }
        val b = Casting.assign(Book("b", "b", characters = cs))
        val v = b.characters.map { it.voice!! }
        assertEquals("voix toutes différentes", v.size, v.distinct().size)
        for (c in b.characters.take(4)) { println("${c.name} ${Casting.info(c.voice!!).label} ${c.voice}"); assertEquals(c.gender == Gender.F, Casting.info(c.voice!!).gender == Gender.F) }
        assertEquals(b, Casting.assign(b))
    }

    @Test fun prononciation() {
        fun fr(s: String) = Spoken.of(s, "fr")
        assertEquals("Il est né en mille huit cent quarante-sept.", fr("Il est né en 1847."))
        assertEquals("monsieur Dupont habite au numéro douze.", fr("M. Dupont habite au n° 12."))
        assertEquals("Louis quatorze et le dix-neuvième siècle.", fr("Louis XIV et le XIXe siècle."))
        assertEquals("Chapitre quatre", fr("CHAPITRE IV"))
        assertEquals("à huit heures trente", fr("à 8 h 30"))
        assertEquals("trois mille cinq cents hommes", fr("3 500 hommes"))
        assertEquals("Bonjour,", fr("« Bonjour, »"))
        assertEquals("soixante et onze, quatre-vingt-un, quatre-vingts, deux cents", listOf(71, 81, 80, 200).joinToString { Spoken.frNumber(it) })
        assertEquals("", fr("* * *"))
        assertEquals("In nineteen eighty-four, mister Smith", Spoken.of("In 1984, Mr. Smith", "en"))
    }

    /** « Le » était lu « cinquantième », et « Ce » « centième ». */
    @Test fun `un mot n'est pas un chiffre romain`() {
        for (t in listOf("Le chat dort. Ce soir, Le Havre.", "Ils ouvrent le livre, il lit.", "Cette partie l'ennuie.", "Une partie civile, un livre vil.", "Livre César, livre Câlin. Ver de terre.", "Paul L'aîné, Monsieur X et Madame V.", "La partie. Il attend."))
            assertEquals(t, Spoken.of(t, "fr"))
        for (t in listOf("The book I read. A part I like. The book I'll read.", "Le Mans")) assertEquals(t, Spoken.of(t, "en"))
        for ((a, b) in listOf("Le XXe siècle, le Ier et la Ire" to "Le vingtième siècle, le premier et la première", "au VIème étage" to "au sixième étage", "Napoléon III et Henri V" to "Napoléon trois et Henri cinq",
            "Livre I" to "Livre un", "Chapitre XL" to "Chapitre quarante", "chapitre iv" to "chapitre quatre", "Tome L" to "Tome cinquante", "le Le XIXe" to "le Le dix-neuvième"))
            assertEquals(b, Spoken.of(a, "fr"))
        assertEquals("Chapter one. part four. Book one", Spoken.of("Chapter I. part IV. Book I", "en"))
        // Aucun mot du dictionnaire ne devient un nombre, seul ou après un mot qui annonce un numéro.
        for (lang in listOf("fr", "en")) {
            val words = java.util.zip.GZIPInputStream(java.io.File("src/main/assets/$lang.dicz").inputStream()).bufferedReader().readLines().map { it.substringBefore('\t') }
                .filter { w -> w.length > 1 && w.all { it.isLetter() } && !Regex("[ivxlc]+").matches(w) }
            val short = words.filter { it.length <= 6 }
            val bad = ArrayList<String>()
            fun check(list: List<String>) = list.chunked(3000).forEach { l ->
                val got = Spoken.of(l.joinToString(" ; "), lang).split(" ; ")
                assertEquals(l.size, got.size); l.zip(got).filterTo(ArrayList()) { (a, b) -> a != b }.forEach { (a, b) -> bad += "$a=$b" }
            }
            check(words.map { it.replaceFirstChar(Char::uppercase) }); check(short)
            for (h in if (lang == "fr") listOf("livre", "Partie", "Paul") else listOf("book", "Part", "Paul")) { check(short.map { "$h $it" }); check(short.map { h + " " + it.replaceFirstChar(Char::uppercase) }) }
            println("$lang : ${words.size} mots, changés : ${bad.size} $bad".take(3000))
            assertTrue(bad.toString().take(500), bad.all { b -> ABBREVIATIONS.any { b.substringBefore('=').endsWith(it) } })
        }
    }
    private val ABBREVIATIONS = listOf("Mme", "Mmes", "Mlle", "Mlles", "Mgr", "Dr", "St", "Ste", "Mr", "Mrs", "etc", "Ire", "Ve")

    @Test fun `prononciation des chiffres et des signes`() {
        for ((a, b) in listOf(
            "Il gara son 4x4." to "Il gara son quatre-quatre.", "un vieux 4×4 rouge" to "un vieux quatre-quatre rouge", "deux 4 X 4" to "deux quatre-quatre",
            "une planche de 3 x 5 m" to "une planche de trois par cinq mètres", "un mur de 2,5x4 m" to "un mur de deux virgule cinq par quatre mètres", "10x plus" to "dix fois plus",
            "à 130 km/h" to "à cent trente kilomètres-heure", "1 km plus loin" to "un kilomètre plus loin", "1,80 m de haut" to "un mètre quatre-vingts de haut", "21 m² au sol" to "vingt et un mètres carrés au sol",
            "2 kg de pain, 1 min" to "deux kilos de pain, une minute", "il fait -5 °C" to "il fait moins cinq degrés Celsius", "à 180° !" to "à cent quatre-vingts degrés !",
            "12,50 € pièce" to "douze euros cinquante pièce", "1 €" to "un euro", "3 000 000 €" to "trois millions d'euros", "20 $" to "vingt dollars", "1 £" to "une livre",
            "le 14/07/1789" to "le quatorze juillet mille sept cent quatre-vingt-neuf", "le 01/03/2024" to "le premier mars deux mille vingt-quatre", "1/2 heure" to "une demi heure", "3/4 du chemin" to "trois quarts du chemin", "18/20" to "dix-huit sur vingt",
            "au 06 12 34 56 78." to "au zéro six, douze, trente-quatre, cinquante-six, soixante-dix-huit.", "la guerre de 1914-1918" to "la guerre de mille neuf cent quatorze mille neuf cent dix-huit",
            "l'A6, une 2CV et une PS5" to "l'A six, une deux chevaux et une PS cinq", "2 + 2 = 4" to "deux plus deux égale quatre", "la SNCF et le GARAGE" to "la SNCF et le Garage",
            "les 3 lits" to "les trois lits", "il a 3 s'il veut" to "il a trois s'il veut", "20 % des 1ers" to "vingt pour cent des premiers", "chapitre 4" to "chapitre quatre"))
            assertEquals(b, Spoken.of(a, "fr"))
    }

    @Test fun `ton des répliques`() {
        for ((s, t) in listOf(", soupira Taylor." to Tone.SIGH, ", dit-elle en soupirant." to Tone.SIGH, ", murmura-t-il à son oreille." to Tone.SOFT, " cria Marc, hors de lui." to Tone.SHOUT, ", s’écria-t-elle." to Tone.SHOUT,
            ", dit-il à voix basse." to Tone.SOFT, ", gronda le vieux." to Tone.ANGRY, ", répondit-elle sèchement." to Tone.ANGRY, ", balbutia l'enfant." to Tone.AFRAID, ", sanglota Marie." to Tone.SAD, ", dit Paul en riant." to Tone.HAPPY,
            ", se lamenta-t-elle." to Tone.SAD, ", reprit Mr. Fogg sans élever la voix davantage." to null, ", dit-il sans crier." to null, " Il souffla la bougie." to null, ", dit Marc. Au loin, un chien hurla." to null, ", demanda-t-il." to null, ", he sighed." to Tone.SIGH, ", she whispered." to Tone.WHISPER, ", chuchota-t-il." to Tone.WHISPER))
            assertEquals(s, t, Tone.of(s, true))
        assertEquals(Tone.SIGH, Tone.of("Il entra. Taylor soupira :", false)); assertEquals(null, Tone.of("Taylor soupira.", false))
        val segs = listOf(Seg("Non", true, "t"), Seg(", soupira Taylor. "), Seg("Je ne viens pas.", true, "t"), Seg(" Marc cria : "), Seg("Alors reste !", true, "m"))
        assertEquals(listOf(Tone.SIGH, null, Tone.SIGH, null, Tone.SHOUT), Tone.of(segs))
    }

    /** Du paragraphe lu dans le livre jusqu'aux phrases à dire. */
    @Test fun `le ton arrive jusqu'à la voix`() {
        fun tones(vararg t: String): List<Pair<String, Tone?>> {
            val d = Dialogue(); val p = t.map { Para(d.split(it).map { x -> Seg(x.text, x.dialogue) }) }
            return Script.chunks(Book("b", "b", sessions = listOf(Session("s", 0, pages = listOf(Page("p", 1, paras = p)))))).filter { it.dialogue }.map { it.text to it.tone }
        }
        assertEquals(listOf(Tone.SIGH, Tone.SIGH), tones("— Je suis fatigué, soupira Taylor. Laisse-moi.").map { it.second })
        assertEquals(listOf(Tone.SHOUT, Tone.SHOUT), tones("— Fermez ! cria-t-il. Fermez vite, elle me suit !").map { it.second })
        assertEquals(listOf(Tone.WHISPER), tones("« Qui donc ? » chuchota Mme Kerbrat.").map { it.second })
        assertEquals(listOf(Tone.SOFT, null), tones("Elle dit tout bas :", "— Viens.", "— Pourquoi ?").map { it.second })
        assertEquals(listOf(null, null), tones("— Il rentrera, répondit Mme Kerbrat en essuyant un verre. Il rentre toujours.").map { it.second })
    }

    @Test fun `phrases à dire`() {
        val p = paras(); val b = Book("b", "b", sessions = listOf(Session("s", 0, pages = listOf(Page("p", 1, paras = p)))))
        val c = Script.chunks(b)
        assertTrue(c.all { it.text.isNotBlank() && it.to - it.from <= 260 })
        for (x in c) assertEquals(x.text, p[x.para].text.substring(x.from, x.to).trim())
        assertEquals(p.sumOf { it.text.count { ch -> ch.isLetter() } }, c.sumOf { it.text.count { ch -> ch.isLetter() } })
        assertEquals(listOf("M. Dupont entra dans la grande salle vide.", "Il pleuvait depuis trois longues journées."), Script.sentences("M. Dupont entra dans la grande salle vide. Il pleuvait depuis trois longues journées.").map { (a, z) -> "M. Dupont entra dans la grande salle vide. Il pleuvait depuis trois longues journées.".substring(a, z).trim() })
    }
}
