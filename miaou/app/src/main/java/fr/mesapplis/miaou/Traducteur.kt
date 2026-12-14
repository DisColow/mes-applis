package fr.mesapplis.miaou

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.random.Random

/** Ce que la phrase veut dire, du point de vue d'un chat : une intention, pas des mots. */
enum class Humeur(
    val nom: String,
    /** Comment un chat ferait passer ce message. */
    val glose: String,
) {
    SALUT("Bonjour", "« Te revoilà, je suis content de te voir ! » Un chat accueille avec une trille, bouche fermée, puis un petit miaou qui monte."),
    FAIM("J'ai faim", "« Nourris-moi, maintenant ! » Des miaous à la mélodie montante, de plus en plus insistants, puis le ronron qui réclame, avec son petit cri caché."),
    DEMANDE("Je veux quelque chose", "« S'il te plaît, ouvre / donne / laisse-moi ! » Des miaous qui montent et qui se répètent, de plus en plus aigus, comme devant une porte fermée."),
    AFFECTION("Je t'aime", "« Je suis bien avec toi. » Un chat ne le dit pas fort : un clignement lent des yeux, puis il ronronne et finit par une trille douce."),
    JEU("On joue ?", "« Une proie ! » Le chat claque des mâchoires, pépie d'excitation, puis lance une trille pour t'inviter au jeu."),
    COLERE("Laisse-moi tranquille", "« Recule, sinon… » D'abord un grognement d'avertissement, puis un feulement. Pas besoin de traduction pour ça."),
    DETRESSE("J'ai peur / j'ai mal", "« Ça ne va pas, aide-moi. » De longs miaulements dont la mélodie descend, comme chez le vétérinaire."),
    SOMMEIL("Calme et sommeil", "« Tout va bien, je somnole. » Un ronronnement lent et régulier, et un tout petit « mrrm » endormi."),
    NEUTRE("Bavardage", "« Je te parle, tu m'écoutes ? » Des miaous qui suivent le rythme de ta phrase. Le chat n'a pas de mots, mais il répond quand on lui parle."),
}

/** Un son de la traduction. Les hauteurs sont relatives à la voix du chat (1 = sa hauteur habituelle). */
data class Note(
    val son: Son,
    val ms: Int,
    val debut: Float = 1f,
    val fin: Float = 1f,
    val fort: Float = 1f,
    /** Silence après le son. */
    val pause: Int = 180,
) {
    val montant get() = fin > debut * 1.08f
    val descendant get() = fin < debut * 0.92f

    /** Comment l'écrire : « miaaou ↗ ». */
    fun ecrit(): String = when (son) {
        Son.MIAOU, Son.MIAULEMENT_PLAINTIF -> {
            val a = "a".repeat((ms / 220).coerceIn(1, 6))
            val o = if (son == Son.MIAULEMENT_PLAINTIF) "ouuu" else "ou"
            val m = if (ms < 380) "m${a}ou" else "mi${a}$o"
            m + fleche()
        }
        Son.TRILLE -> "b" + "r".repeat((ms / 70).coerceIn(2, 6)) + "p" + fleche()
        Son.RONRON -> List((ms / 900).coerceIn(1, 4)) { "rrrr" }.joinToString("… ") + "…"
        Son.RONRON_DEMANDE -> List((ms / 900).coerceIn(1, 4)) { "rrr-iii" }.joinToString("… ") + "…"
        Son.PEPIEMENT -> "piip !"
        Son.CLAQUETTEMENT -> List((ms / 110).coerceIn(3, 9)) { "ek" }.joinToString("-")
        Son.GROGNEMENT -> "g" + "r".repeat((ms / 150).coerceIn(4, 10))
        Son.FEULEMENT -> "k" + "h".repeat((ms / 120).coerceIn(4, 9)) + " !"
        Son.CLIGNEMENT -> "(clignement lent)"
    }

    private fun fleche() = when {
        montant -> " ↗"
        descendant -> " ↘"
        else -> ""
    }
}

data class Traduction(
    val phrase: String,
    val humeur: Humeur,
    val notes: List<Note>,
    val question: Boolean,
) {
    val ecrit get() = notes.joinToString("  ") { it.ecrit() }
    /** Les sons utilisés, sans doublon, dans l'ordre. */
    val sons get() = notes.map { it.son }.distinct()
}

/**
 * Traduit une phrase en « langage chat ».
 *
 * Un chat ne comprend pas les mots : il réagit à l'intention, à l'émotion et à la mélodie.
 * Miaou cherche donc d'abord l'intention de la phrase (des mots-clés : faim, bonjour, arrête…),
 * puis choisit les sons qu'un chat utiliserait dans cette situation d'après les études
 * (voir [Son] et [Sources]). Le nombre et la longueur des miaous suivent le rythme de la phrase,
 * la mélodie monte pour une question, le volume suit les points d'exclamation.
 * La même phrase donne toujours la même traduction.
 */
object Traducteur {

    /** Mots-clés par intention. « mang* » : tous les mots qui commencent par « mang ». */
    private val lexique: Map<Humeur, List<String>> = mapOf(
        Humeur.SALUT to listOf("bonjour", "salut", "coucou", "hello", "bonsoir", "hey", "yo", "revoila", "rentre", "rentree",
            "me voila", "c est moi", "bienvenue", "au revoir", "a plus", "ciao", "bye"),
        Humeur.FAIM to listOf("faim", "mang*", "croquette*", "patee", "gamelle*", "bouffe*", "miam", "repas", "diner*", "dejeun*",
            "petit dej*", "thon", "poisson*", "saumon", "poulet", "jambon", "soif", "boire", "eau", "nourri*", "friandise*", "manger",
            "a table", "goute*", "affame*", "croqu*"),
        Humeur.DEMANDE to listOf("ouvr*", "ouvre", "porte", "sortir", "sors", "dehors", "entrer", "rentrer", "veux", "voudrais",
            "donne*", "s il te plait", "s il vous plait", "stp", "svp", "please", "laisse moi sortir", "laisse moi entrer", "viens",
            "venez", "aide moi a", "attention", "regarde*", "ecoute*"),
        Humeur.AFFECTION to listOf("aime", "aimes", "t aime", "adore*", "calin*", "bisou*", "caress*", "doux", "douce", "mignon*",
            "cheri*", "gentil*", "merci", "beau", "belle", "chou", "amour*", "tendre*", "mon coeur", "trop chou", "content*",
            "heureux", "heureuse", "bravo", "felicit*"),
        Humeur.JEU to listOf("joue", "joues", "jouer", "jouons", "jouez", "joueur*", "jeu", "jeux", "souris", "oiseau*", "balle*", "chass*", "attrap*", "ficelle", "laser",
            "plume*", "mouche*", "cours", "courir", "saute*", "bondi*", "pigeon*", "lezard*", "papillon*", "jouet*"),
        Humeur.COLERE to listOf("non", "arret*", "stop", "degage*", "laisse moi tranquille", "va t en", "allez vous en",
            "enerv*", "colere", "pas touche", "touche pas", "interdit", "mechant*", "fache*", "grr*", "ferme la", "tais toi",
            "silence", "nul", "nulle", "deteste*", "hais", "marre", "ras le bol", "vilain*", "bagarre", "chiant*"),
        Humeur.DETRESSE to listOf("peur", "mal", "aide", "aidez", "au secours", "veterinaire", "veto", "aie", "triste*",
            "seul", "seule", "perdu*", "pleur*", "malade", "bless*", "souffr*", "angoiss*", "stress*", "inquiet*", "manque*",
            "orage", "aspirateur", "douche", "bain"),
        Humeur.SOMMEIL to listOf("dodo", "dormir", "dors", "fatigue*", "sieste", "nuit", "calme", "repos", "reposer",
            "bonne nuit", "sommeil", "couch*", "lit", "reve", "reves", "rever", "relax*", "tranquille", "doucement", "chut", "zen", "bailler"),
    )

    /** Les mots-clés « longs » (plusieurs mots) passent en premier : « laisse moi tranquille » avant « laisse ». */
    private val phrases = lexique.flatMap { (h, l) -> l.filter { ' ' in it }.map { it to h } }
    private val mots = lexique.flatMap { (h, l) -> l.filter { ' ' !in it }.map { it to h } }

    fun normaliser(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace('’', ' ').replace('\'', ' ').replace('-', ' ')
            .replace(Regex("[^a-z0-9!? ]"), " ")
            .replace(Regex("\\s+"), " ").trim()

    /** Points obtenus par chaque intention. */
    fun scores(phrase: String): Map<Humeur, Int> {
        val n = normaliser(phrase)
        val scores = mutableMapOf<Humeur, Int>()
        var reste = " ${n.replace("!", " ").replace("?", " ")} "
        for ((p, h) in phrases.sortedByDescending { it.first.length }) {
            val cle = " $p "
            while (cle in reste) {
                scores[h] = (scores[h] ?: 0) + 2
                reste = reste.replaceFirst(cle, " ")
            }
        }
        for (mot in reste.split(' ').filter { it.isNotEmpty() }) {
            for ((cle, h) in mots) {
                val ok = if (cle.endsWith("*")) mot.startsWith(cle.dropLast(1)) else mot == cle
                if (ok) {
                    scores[h] = (scores[h] ?: 0) + 1
                    break
                }
            }
        }
        return scores
    }

    fun humeur(phrase: String): Humeur {
        val s = scores(phrase)
        if (s.isEmpty()) return Humeur.NEUTRE
        // En cas d'égalité, l'ordre de l'énumération départage (la colère et la détresse passent avant le bavardage).
        val priorite = listOf(Humeur.DETRESSE, Humeur.COLERE, Humeur.FAIM, Humeur.JEU, Humeur.AFFECTION,
            Humeur.SALUT, Humeur.SOMMEIL, Humeur.DEMANDE)
        return s.entries.maxWith(compareBy<Map.Entry<Humeur, Int>> { it.value }.thenByDescending { priorite.indexOf(it.key) }).key
    }

    fun traduire(phrase: String): Traduction {
        val texte = phrase.trim()
        val n = normaliser(texte)
        val mots = n.replace("!", " ").replace("?", " ").split(' ').filter { it.isNotEmpty() }
        val nbMots = mots.size.coerceAtLeast(1)
        val question = '?' in texte || (mots.size > 1 && mots[0] == "est" && mots[1] == "ce")
        val exclamations = texte.count { it == '!' }
        val lettres = texte.filter { it.isLetter() }
        val crie = lettres.length >= 4 && lettres.count { it.isUpperCase() } > lettres.length * 0.7
        val fort = (0.8f + 0.1f * exclamations.coerceAtMost(3) + if (crie) 0.25f else 0f).coerceAtMost(1.2f)
        val r = Random(n.hashCode())
        fun varie(x: Float, ecart: Float = 0.06f) = x * (1f + (r.nextFloat() * 2f - 1f) * ecart)
        // Longueur moyenne des mots : de longs mots donnent des miaous plus longs.
        val longueur = mots.map { it.length }.average().let { if (it.isNaN()) 4.0 else it }
        val nbMiaous = ceil(nbMots / 4.0).toInt().coerceIn(1, 4)

        val humeur = humeur(texte)
        val notes = mutableListOf<Note>()
        when (humeur) {
            Humeur.SALUT -> {
                notes += Note(Son.TRILLE, varie(340f).toInt(), 0.85f, 1.15f, fort * 0.9f, 140)
                notes += Note(Son.MIAOU, varie(360f).toInt(), varie(0.95f), varie(1.25f), fort)
                if (nbMots > 4) notes += Note(Son.TRILLE, varie(260f).toInt(), 0.9f, 1.2f, fort * 0.8f)
            }
            Humeur.FAIM -> {
                val k = nbMiaous.coerceIn(2, 4)
                repeat(k) { i ->
                    notes += Note(Son.MIAOU, varie(520f + 60f * i).toInt(), varie(0.95f + 0.05f * i), varie(1.3f + 0.08f * i),
                        fort * (0.9f + 0.05f * i), 220)
                }
                notes += Note(Son.RONRON_DEMANDE, 2200, fort = 0.9f, pause = 0)
            }
            Humeur.DEMANDE -> {
                val k = nbMiaous.coerceIn(2, 4) + if (exclamations > 0) 1 else 0
                repeat(k) { i ->
                    notes += Note(Son.MIAOU, varie(420f).toInt(), varie(1f + 0.07f * i), varie(1.3f + 0.1f * i),
                        fort * (0.85f + 0.06f * i), 260)
                }
            }
            Humeur.AFFECTION -> {
                notes += Note(Son.CLIGNEMENT, 900, pause = 100)
                notes += Note(Son.RONRON, 2600 + 300 * nbMiaous, fort = 0.9f, pause = 160)
                notes += Note(Son.TRILLE, varie(300f).toInt(), 0.9f, 1.05f, 0.7f)
            }
            Humeur.JEU -> {
                notes += Note(Son.CLAQUETTEMENT, 700 + 110 * nbMiaous, 1f, 1f, fort * 0.9f, 160)
                notes += Note(Son.PEPIEMENT, 110, 1f, 1f, fort, 140)
                notes += Note(Son.PEPIEMENT, 100, 1.08f, 1.08f, fort * 0.9f, 220)
                notes += Note(Son.TRILLE, varie(320f).toInt(), 0.9f, 1.25f, fort)
            }
            Humeur.COLERE -> {
                notes += Note(Son.GROGNEMENT, (1100 + 250 * nbMiaous).coerceAtMost(2000), fort = fort, pause = 60)
                notes += Note(Son.FEULEMENT, if (exclamations > 0 || crie) 1100 else 850, fort = fort * 1.05f, pause = 200)
                if (nbMots > 6) notes += Note(Son.MIAOU, varie(700f).toInt(), 1.05f, 0.7f, fort * 0.9f)
            }
            Humeur.DETRESSE -> {
                val k = nbMiaous.coerceIn(1, 3)
                repeat(k) { i ->
                    notes += Note(Son.MIAULEMENT_PLAINTIF, varie(1100f + 120f * i).toInt(), varie(1.15f), varie(0.72f),
                        fort * (0.9f + 0.05f * i), 420)
                }
            }
            Humeur.SOMMEIL -> {
                notes += Note(Son.RONRON, 3200, fort = 0.75f, pause = 240)
                notes += Note(Son.TRILLE, 260, 0.85f, 0.75f, 0.55f)
            }
            Humeur.NEUTRE -> {
                val parMiaou = (nbMots + nbMiaous - 1) / nbMiaous
                repeat(nbMiaous) { i ->
                    val ms = (280 + parMiaou * longueur * 22).toFloat().coerceIn(300f, 900f)
                    val dernier = i == nbMiaous - 1
                    // Une phrase qui s'achève descend un peu ; une question monte.
                    val fin = when {
                        dernier && question -> 1.35f
                        dernier -> 0.8f
                        else -> 1.08f
                    }
                    notes += Note(Son.MIAOU, varie(ms).toInt(), varie(1f, if (dernier) 0.03f else 0.08f), varie(fin, 0.04f), fort, (150 + r.nextInt(140)))
                }
            }
        }
        // Une question se termine par un petit « mrrp ? » qui monte, sauf quand c'est déjà le cas.
        if (question && humeur != Humeur.NEUTRE && humeur != Humeur.COLERE && notes.lastOrNull()?.montant != true) {
            notes += Note(Son.TRILLE, 260, 0.95f, 1.4f, fort * 0.85f)
        }
        return Traduction(texte, humeur, notes, question)
    }

    /** Petit utilitaire pour les tests : la mélodie générale (montante, descendante). */
    fun pente(t: Traduction): Float = t.notes.filter { it.son == Son.MIAOU || it.son == Son.MIAULEMENT_PLAINTIF }
        .map { it.fin - it.debut }.let { if (it.isEmpty()) 0f else it.sum() / it.size }.let { if (abs(it) < 1e-6f) 0f else it }
}
