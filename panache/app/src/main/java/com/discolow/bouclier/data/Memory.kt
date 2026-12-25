package com.discolow.bouclier.data

import kotlin.random.Random

/**
 * Parcours mémoire : retenir les enseignements de l'appli avec des méthodes étudiées par la recherche.
 *
 * - Se tester plutôt que relire (effet de test) : chaque carte est une question.
 * - Répétition espacée (boîtes de Leitner) : une carte réussie revient de plus en plus tard.
 * - Réapprendre jusqu'à réussir plusieurs fois : « acquise » après 3 réussites, à des jours différents.
 * - Mélanger les thèmes : la révision du jour alterne les étapes.
 * - Plans « si… alors… » : ce qu'on fera dans la vraie vie, révisé comme le reste.
 */

/** Un plan « si… alors… » (intention de mise en œuvre). */
class Plan(val id: String, val ifText: String, val thenText: String)

/** Une étape du parcours. [refs] : les fiches à lire (« RUBRIQUE/id » ou « ESC/id »). */
class PathStep(
    val id: String,
    val title: String,
    val goal: String,
    val refs: List<String>,
    val plans: List<Plan>,
    /** Les questions de ce thème sans fiche liée sont rangées dans cette étape. */
    val defaultFor: QuizTheme? = null,
)

/** L'état d'une carte : sa boîte (0 à 5), le jour où elle revient, le dernier jour réussi. */
data class CardState(val box: Int, val due: Long, val lastWin: Long = -1) {
    val acquired get() = box >= Memory.ACQUIRED

    override fun toString() = "$box:$due:$lastWin"

    companion object {
        fun parse(s: String): CardState? = s.split(":").takeIf { it.size == 3 }?.let {
            CardState(it[0].toIntOrNull() ?: return null, it[1].toLongOrNull() ?: return null, it[2].toLongOrNull() ?: -1)
        }
    }
}

/** Comment s'est passée une carte. */
enum class Recall { GOOD, ALMOST, MISSED }

object Memory {
    /** Jours avant le retour d'une carte, selon sa boîte (boîtes 1 à 5). */
    val INTERVALS = intArrayOf(0, 1, 3, 7, 16, 35)
    /** Une carte est acquise à partir de cette boîte : 3 réussites, à des jours différents. */
    const val ACQUIRED = 3
    /** Nouvelles cartes ajoutées au plus par révision du jour. */
    const val NEW_PER_DAY = 5
    /** Cartes présentées quand on commence une étape. */
    const val FIRST_TEST = 6

    /** Le nouvel état d'une carte après une réponse, le jour [today]. */
    fun next(state: CardState?, r: Recall, today: Long): CardState {
        val box = state?.box ?: 0
        return when (r) {
            Recall.GOOD -> {
                // Une seule montée par jour : c'est la réussite sur plusieurs jours qui fixe le souvenir.
                val nb = if (state != null && state.lastWin == today) box else (box + 1).coerceAtMost(INTERVALS.size - 1)
                CardState(nb, today + INTERVALS[nb.coerceAtLeast(1)], today)
            }
            Recall.ALMOST -> CardState(box.coerceAtMost(1), today + 1, state?.lastWin ?: -1)
            Recall.MISSED -> CardState(0, today + 1, state?.lastWin ?: -1)
        }
    }

    /** Durée approximative d'une révision, en minutes (environ 30 secondes par carte). */
    fun minutes(cards: Int) = ((cards + 1) / 2).coerceAtLeast(1)

    // ——— Le parcours ———

    private fun p(id: String, ifText: String, thenText: String) = Plan("p-$id", ifText, thenText)

    val steps = listOf(
        PathStep("moquerie", "Reconnaître une moquerie", "Savoir si c'est de la taquinerie, de l'ironie, un sous-entendu ou une vraie attaque.",
            listOf("LEARN/taquinerie", "LEARN/sarcasme", "LEARN/sousentendus", "LEARN/tests", "LEARN/pasattaque", "LEARN/doute"),
            listOf(
                p("doute", "je ne sais pas si c'est une blague ou une moquerie", "je demande calmement : « Tu veux dire quoi exactement ? »"),
                p("susceptible", "on me dit « t'es trop susceptible » après ma limite", "je ne débats pas : « Pour toi c'était drôle. Pour moi, non. »"),
                p("compliment", "on me fait un « compliment » qui pique", "je réponds « Merci » et je passe à autre chose, sans montrer que ça m'atteint"),
            )),
        PathStep("limite", "Poser une limite", "Dire non et poser une limite clairement, calmement, sans se justifier.",
            listOf("REPLY/non", "REPLY/disque", "REPLY/desc", "REPLY/nommer", "LEARN/precedent", "LEARN/politesse", "SOCIAL/base", "SOCIAL/excuses"),
            listOf(
                p("non", "on insiste après mon non", "je répète la même phrase, calmement, sans nouvelle raison (le disque rayé)"),
                p("premiere", "quelqu'un se moque de moi pour la première fois", "je réagis tout de suite, en une phrase courte : « Je n'aime pas ça. »"),
                p("desc", "ça recommence alors que j'ai déjà demandé d'arrêter", "je dis les faits, ce que je ressens, ce que je veux, et ce qui se passera sinon"),
            ), defaultFor = QuizTheme.DEFENSE),
        PathStep("repartie", "Répondre du tac au tac", "Avoir des répliques prêtes, et la bonne voix pour les dire.",
            listOf("REPLY/brouillard", "REPLY/miroir", "REPLY/echelle", "REPLY/preparer", "SOCIAL/repartie", "SOCIAL/pareille", "LEARN/sourire", "LEARN/posture"),
            listOf(
                p("blanc", "rien ne me vient pour répondre", "je dis un de mes jokers : « Et alors ? » ou « C'est censé être drôle ? »"),
                p("miroir", "on me lance une pique floue", "je pose la question-miroir : « Qu'est-ce que tu veux dire par là ? »"),
                p("voix", "je réponds à une pique", "je parle lentement, voix posée, et je m'arrête après une phrase"),
            )),
        PathStep("escalade", "Arrêter l'escalade", "Faire redescendre une moquerie qui s'emballe, et savoir partir.",
            listOf("ESC/pique", "ESC/continue", "ESC/groupe", "ESC/empire", "ESC/exploser", "ESC/danger", "LEARN/spirale", "REPLY/partir", "REPLY/apres", "SOCIAL/colere", "SOCIAL/distance"),
            listOf(
                p("empire", "ma réponse a fait empirer les choses", "je baisse le ton le premier et je renonce au dernier mot"),
                p("exploser", "je sens que je vais exploser", "je dis « Je reviens » et je sors quelques minutes"),
                p("danger", "je me sens en danger", "je pars sans répondre, vers un endroit avec du monde, et j'appelle le 17 si besoin"),
            ), defaultFor = QuizTheme.ESCALADE),
        PathStep("proches", "Famille, amis, travail, rue", "Adapter sa réponse à la personne en face, et savoir à qui en parler.",
            listOf("SOCIAL/famille", "SOCIAL/relations", "SOCIAL/signaler", "SOCIAL/honneur", "SOCIAL/public", "SOCIAL/rue", "LEARN/public", "LEARN/profiteurs", "LEARN/fauxamis", "LEARN/honneur", "LEARN/outils"),
            listOf(
                p("chef", "un collègue continue malgré mes limites", "je note les faits (date, mots, témoins) et j'en parle à mon responsable"),
                p("famille", "un proche me blesse à table", "je dis calmement « Ça me blesse quand tu dis ça » et je change de sujet"),
                p("rue", "un inconnu m'insulte dans la rue", "je ne réponds pas et je continue mon chemin : ma sécurité passe avant"),
            )),
        PathStep("attitudes", "Mes attitudes au quotidien", "Savoir ce que tu peux faire sans que ça pose problème, et la bonne manière de le faire.",
            Attitudes.all.map { "ATTITUDE/${it.id}" },
            listOf(
                p("partir", "je veux partir tôt d'une soirée", "je dis au revoir à l'hôte avec un merci, sans longue justification"),
                p("bise", "je ne veux pas faire la bise", "je tends la main avec un sourire : « Je préfère serrer la main »"),
                p("autisme", "on trouve mon comportement bizarre", "je peux expliquer en une phrase : « Je suis autiste, c'est ma façon de me concentrer »"),
            ), defaultFor = QuizTheme.ATTITUDES),
        PathStep("loi", "Ce que dit la loi", "Connaître l'injure, la diffamation, le harcèlement, la légitime défense et la plainte.",
            Rights.all.map { "RIGHTS/${it.id}" },
            listOf(
                p("preuves", "je subis du harcèlement", "je garde les preuves : captures, dates, noms des témoins, dans le carnet"),
                p("plainte", "on refuse ma plainte au commissariat", "je rappelle que la police doit l'enregistrer, ou j'écris au procureur"),
                p("frapper", "on me pousse ou on me menace", "je m'éloigne au lieu de frapper : la légitime défense est très encadrée"),
            ), defaultFor = QuizTheme.LOI),
        PathStep("signes", "Lire les signes", "Repérer l'intérêt et le désintérêt, flirter et faire un compliment sans mettre mal à l'aise.",
            listOf("FLIRT/interet", "FLIRT/desinteret", "FLIRT/flirt", "FLIRT/compliments", "FLIRT/malvu"),
            listOf(
                p("doute-interet", "je ne sais pas si je lui plais", "je regarde plusieurs signes ensemble, pas un seul, et dans le doute je pose une question"),
                p("compliment-choix", "je veux faire un compliment", "je complimente un choix (style, humour, passion) plutôt que son corps"),
                p("desinteret", "elle répond court et regarde ailleurs", "je termine poliment la conversation, sans insister"),
            )),
        PathStep("aborder", "Aborder et proposer", "Engager la conversation, proposer un rendez-vous, et parler de toi.",
            Approaches.all.map { "APPROACH/${it.id}" } + listOf("FLIRT/premierrdv", "FLIRT/messages", "FLIRT/autisme"),
            listOf(
                p("proposer", "la conversation se passe bien depuis plusieurs échanges", "je propose quelque chose de précis : « Un café samedi, ça te dirait ? »"),
                p("rue-aborder", "je veux aborder une inconnue dans la rue", "je vérifie qu'elle n'est pas pressée ni avec des écouteurs, et je pars au premier signe de gêne"),
                p("rdv-silence", "il y a un silence au rendez-vous", "je pose une question ouverte sur ce qu'elle aime"),
            ), defaultFor = QuizTheme.SEDUCTION),
        PathStep("refus", "Consentement et refus", "Demander avant un geste, accepter un non, et te protéger toi aussi.",
            listOf("FLIRT/consentement", "FLIRT/rejet", "FLIRT/proteger"),
            listOf(
                p("non-elle", "elle dit non ou hésite", "je dis « D'accord, pas de souci » et je n'insiste pas"),
                p("geste", "j'ai envie de l'embrasser", "je demande avant : « J'ai envie de t'embrasser, ça te dirait ? »"),
                p("refus-triste", "un refus me rend triste", "je me rappelle que ce n'est pas un jugement sur moi, et j'en parle à quelqu'un de confiance"),
            )),
        PathStep("applis", "Les applis de rencontre", "Profil, messages, rendez-vous, silences et arnaques.",
            Dating.all.map { "DATING/${it.id}" },
            listOf(
                p("premier", "j'ai un nouveau match", "j'écris un premier message qui parle d'un détail de son profil, avec une question"),
                p("argent", "on me demande de l'argent sur une appli", "je refuse, je ne paie rien, et je signale le profil"),
                p("ghosting", "elle ne répond plus", "j'envoie au plus une relance, puis je passe à autre chose sans le prendre pour moi"),
            ), defaultFor = QuizTheme.APPLIS),
    )

    fun step(id: String) = steps.firstOrNull { it.id == id }

    val plans: List<Plan> by lazy { steps.flatMap { it.plans } }
    fun plan(id: String) = plans.firstOrNull { it.id == id }

    /** Les questions de chaque étape : celles liées à ses fiches, plus celles de son thème sans fiche. */
    val questions: Map<String, List<String>> by lazy {
        val byRef = HashMap<String, String>()
        for (s in steps) for (r in s.refs) byRef[r] = s.id
        val out = steps.associate { it.id to ArrayList<String>() }
        for (q in QuizBank.all) {
            val sid = q.ref?.let { byRef[it] } ?: steps.firstOrNull { it.defaultFor == q.theme && q.theme != QuizTheme.MIX }?.id ?: continue
            out.getValue(sid) += q.id
        }
        out
    }

    /** L'étape d'une carte. */
    fun stepOf(card: String): String? = stepIndex[card]

    private val stepIndex: Map<String, String> by lazy {
        val m = HashMap<String, String>()
        for (s in steps) { s.plans.forEach { m[it.id] = s.id }; questions.getValue(s.id).forEach { m[it] = s.id } }
        m
    }

    /** Toutes les cartes d'une étape : ses questions, ses plans et mes propres plans ([mine]). */
    fun cards(step: PathStep, mine: List<Pair<String, Plan>> = emptyList()): List<String> =
        questions.getValue(step.id) + step.plans.map { it.id } + mine.filter { it.first == step.id }.map { it.second.id }

    /** Les nouvelles cartes à découvrir dans une étape, dans un ordre stable mais mélangé. */
    fun fresh(step: PathStep, known: Set<String>, n: Int, random: Random = Random(step.id.hashCode())): List<String> {
        val qs = questions.getValue(step.id).filter { it !in known }.shuffled(random)
        // Surtout des situations, quelques « accepté ou mal vu ».
        val (verdicts, situations) = qs.partition { QuizBank.byId(it)?.ordered == true }
        val pick = situations.take(n - n / 4) + verdicts.take(n / 4)
        return (pick + qs.filter { it !in pick }).take(n)
    }

    /**
     * La révision du jour : les cartes à revoir (les plus en retard d'abord), puis quelques nouvelles cartes
     * des étapes commencées, jusqu'à [limit]. Les étapes sont mélangées (entrelacement).
     */
    fun daily(states: Map<String, CardState>, today: Long, limit: Int, random: Random = Random(today), exists: (String) -> Boolean = ::exists): List<String> {
        val due = states.filter { it.value.due <= today && exists(it.key) }.entries.sortedBy { it.value.due }.map { it.key }.take(limit)
        val room = (limit - due.size).coerceAtMost(NEW_PER_DAY)
        val news = ArrayList<String>()
        if (room > 0) {
            val started = steps.filter { s -> cards(s).any { it in states } }
            for (s in started) {
                if (news.size >= room) break
                news += fresh(s, states.keys, room - news.size)
            }
        }
        return interleave(due + news, random)
    }

    /** Une carte existe encore (une question peut disparaître d'une version à l'autre). */
    fun exists(card: String) = if (card.startsWith("p-")) plan(card) != null else QuizBank.byId(card) != null

    /** Mélange en évitant deux cartes de la même étape à la suite, quand c'est possible. */
    fun interleave(cards: List<String>, random: Random): List<String> {
        val groups = cards.shuffled(random).groupBy { stepOf(it) ?: "" }.values.map { ArrayDeque(it) }.toMutableList()
        val out = ArrayList<String>()
        var last: String? = null
        while (groups.any { it.isNotEmpty() }) {
            val choices = groups.filter { it.isNotEmpty() }.sortedByDescending { it.size }
            val g = choices.firstOrNull { stepOf(it.first()) != last } ?: choices.first()
            val c = g.removeFirst()
            out += c; last = stepOf(c)
        }
        return out
    }

    /** Où en est une étape : cartes vues, cartes acquises, total. */
    class Progress(val seen: Int, val acquired: Int, val total: Int) {
        val started get() = seen > 0
        /** Étape acquise : 80 % de ses cartes. */
        val done get() = total > 0 && acquired * 10 >= total * 8
    }

    fun progress(step: PathStep, states: Map<String, CardState>, mine: List<Pair<String, Plan>> = emptyList()): Progress {
        val cards = cards(step, mine)
        return Progress(cards.count { it in states }, cards.count { states[it]?.acquired == true }, cards.size)
    }

    /** Combien de cartes reviennent chacun des [days] prochains jours. */
    fun forecast(states: Map<String, CardState>, today: Long, days: Int): IntArray {
        val out = IntArray(days)
        for (s in states.values) {
            val d = (s.due - today).toInt().coerceAtLeast(0)
            if (d < days) out[d]++
        }
        return out
    }
}
