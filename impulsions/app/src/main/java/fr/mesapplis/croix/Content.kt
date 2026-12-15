package fr.mesapplis.croix

import kotlin.random.Random

/** Un rappel prêt à être envoyé. key sert à ne pas répéter les mêmes trop souvent. */
data class Msg(val key: String, val title: String, val body: String, val croixId: Long? = null, val situation: String? = null)

/** Tous les textes de l'appli : impulsions proposées, rappels, déclencheurs, excuses. */
object Content {

    /** Impulsions proposées au premier lancement (les deux premières sont cochées). */
    val SUGGESTIONS: List<Pair<String, String>> = listOf(
        "Me moquer de quelqu'un" to
            "Je fais rire les gens sans me moquer de personne. Si rien ne me vient, je me tais.",
        "Dire quelque chose de blessant" to
            "Je respire, je compte jusqu'à trois et je me demande si ma phrase sera utile.",
        "Répondre sous le coup de l'énervement" to
            "Je dis « je te réponds dans cinq minutes », puis je m'éloigne pour me calmer.",
        "Critiquer quelqu'un qui n'est pas là" to
            "Je ne dis d'une personne absente que ce que je pourrais lui dire en face.",
        "Taquiner jusqu'à ce que ça devienne lourd" to
            "Je m'arrête après une seule taquinerie et je regarde comment la personne réagit.",
        "Couper la parole" to
            "J'attends que la personne ait fini sa phrase, puis je reformule ce qu'elle vient de dire.",
        "Envoyer un message sans le relire" to
            "Je relis mon message en imaginant comment la personne va le recevoir.",
    )

    /**
     * Anciennes formulations des impulsions proposées → nouvelles. Les impulsions déjà enregistrées
     * avec un ancien texte (jamais modifié par la personne) sont mises à jour à la lecture.
     */
    val REWORDED: Map<String, String> = mapOf(
        "Je fais rire avec les gens, pas contre eux. Ou je me tais." to
            "Je fais rire les gens sans me moquer de personne. Si rien ne me vient, je me tais.",
        "Je respire, je compte jusqu'à trois, et je me demande si c'est utile." to
            "Je respire, je compte jusqu'à trois et je me demande si ma phrase sera utile.",
        "Je dis « je te réponds dans cinq minutes » et je m'éloigne." to
            "Je dis « je te réponds dans cinq minutes », puis je m'éloigne pour me calmer.",
        "Je ne dis rien que je ne dirais pas devant la personne." to
            "Je ne dis d'une personne absente que ce que je pourrais lui dire en face.",
        "Une taquinerie, pas deux. Et je regarde son visage." to
            "Je m'arrête après une seule taquinerie et je regarde comment la personne réagit.",
        "J'attends la fin de la phrase, puis je reformule ce que j'ai entendu." to
            "J'attends que la personne ait fini sa phrase, puis je reformule ce qu'elle vient de dire.",
        "Je le relis une fois en imaginant la réaction de la personne." to
            "Je relis mon message en imaginant comment la personne va le recevoir.",
    )

    /** Ce qui fait déraper le plus souvent (à cocher dans le carnet). */
    val TRIGGERS = listOf(
        "Fatigue", "Faim", "Énervement", "Ennui", "Pour faire rire", "En groupe",
        "Alcool", "Stress", "Réseaux / messages", "Traitement oublié",
    )

    /** Le moment de la pause : quatre questions avant de parler. */
    val PAUSE_QUESTIONS = listOf(
        "Est-ce que c'est vrai ?",
        "Est-ce que c'est gentil ?",
        "Est-ce que c'est utile ?",
        "Est-ce que ça peut attendre ?",
    )

    /** Rappels qui ne dépendent d'aucune impulsion : questions, défis, signaux du corps. */
    private val GENERIC: List<Pair<String, String>> = listOf(
        "Qui est autour de toi ?" to "Pense à une personne que tu vas croiser aujourd'hui. Sois de son côté.",
        "Avant de parler" to "Demande-toi si c'est vrai, gentil et utile. Si ce n'est pas le cas, ça peut attendre.",
        "Ralentis" to "Pendant les cinq prochaines minutes, prends une respiration avant chaque phrase.",
        "Petit défi" to "Fais un compliment sincère à la prochaine personne à qui tu parles.",
        "Petit défi" to "Dans ta prochaine conversation, pose deux questions avant de donner ton avis.",
        "Rire avec, pas contre" to "Si c'est drôle seulement pour toi, ce n'est pas une blague.",
        "Ton corps te prévient" to "Une mâchoire serrée, un cœur qui accélère, un sourire en coin : ce sont des signaux d'alerte. Quand tu les sens, fais une pause.",
        "Où en es-tu ?" to "La fatigue, la faim et l'agacement font déraper. Comment te sens-tu en ce moment ?",
        "Trois secondes" to "Entre l'envie et la phrase, il y a trois secondes. Elles t'appartiennent.",
        "Avant d'envoyer" to "Ce message, relis-le en imaginant le visage de la personne qui va le lire.",
        "Ton bouton pause" to "Pose le pouce sur ta main (ou ton bracelet) : c'est ton bouton pause.",
        "Ce que tu veux être" to "Les gens se souviennent surtout de ce que tu leur as fait ressentir.",
    )

    /** Rappels construits à partir d'une impulsion : plusieurs tournures, pour ne pas s'y habituer. */
    private fun specific(c: Croix): List<Msg> = listOf(
        Msg("c${c.id}-0", watchTitle(c), "Comment lutter : ${lowerFirst(c.instead)}", c.id),
        Msg("c${c.id}-1", watchTitle(c), "Si l'envie arrive, voici ton plan : ${lowerFirst(c.instead)}", c.id),
        Msg("c${c.id}-2", watchTitle(c), "Là, maintenant, rappelle-toi ce que tu fais à la place : ${lowerFirst(c.instead)}", c.id),
        Msg("c${c.id}-3", watchTitle(c), "Quand l'envie monte, tu sais quoi faire : ${lowerFirst(c.instead)}", c.id),
    )

    private fun progress(heldWeek: Int, repairedMonth: Int): List<Msg> = buildList {
        if (heldWeek >= 1) add(Msg("p0", "Ça marche",
            "Cette semaine, tu as tenu bon ${times(heldWeek)}. Chaque fois renforce le réflexe."))
        if (repairedMonth >= 1) add(Msg("p1", "Réparer compte",
            "Ce mois-ci, tu as réparé ${times(repairedMonth)}. C'est ce que les gens retiennent."))
    }

    const val WATCH = "À surveiller : "

    /** Titre d'un rappel : « À surveiller : me moquer de quelqu'un ». */
    fun watchTitle(c: Croix) = WATCH + lowerFirst(c.avoid)

    fun times(n: Int) = if (n == 1) "une fois" else "$n fois"

    /** « tu as tenu bon 2 fois et tu as dérapé une fois » (sans majuscule ni point). */
    fun daySummary(held: Int, slips: Int): String = listOfNotNull(
        if (held > 0) "tu as tenu bon ${times(held)}" else null,
        if (slips > 0) "tu as dérapé ${times(slips)}" else null,
    ).joinToString(" et ").ifEmpty { "tu n'as rien noté" }

    /** Résumé de la semaine en phrases complètes. */
    fun weekSummary(held: Int, slips: Int, repaired: Int): String {
        if (held == 0 && slips == 0) return "Tu n'as rien noté."
        val first = daySummary(held, slips).replaceFirstChar { it.uppercase() }
        return when {
            slips == 0 -> "$first, sans aucun dérapage."
            repaired >= slips -> "$first. Tu as tout réparé."
            repaired == 0 -> "$first. Tu n'as encore rien réparé."
            else -> "$first. Tu as réparé ${times(repaired)}."
        }
    }

    fun lowerFirst(s: String): String {
        val t = s.trim()
        if (t.length < 2) return t.lowercase()
        // Ne pas toucher aux sigles (« TDAH ») ni aux noms propres probables après le premier mot.
        return if (t[1].isUpperCase()) t else t[0].lowercase() + t.substring(1)
    }

    /** Pendant une situation, part des rappels qui portent sur ses impulsions (les autres restent possibles). */
    const val FOCUS_SHARE = 0.8

    /** Les impulsions ciblées par une situation (une impulsion désactivée reste rappelée pendant ses situations). */
    fun focused(croix: List<Croix>, s: Situation?): List<Croix> = when {
        s == null -> emptyList()
        s.croixIds.isEmpty() -> croix.filter { it.active }
        else -> croix.filter { it.id in s.croixIds }
    }

    /**
     * Choisit le prochain rappel : surtout tes impulsions, souvent une question ou un défi,
     * parfois tes progrès. Évite ceux envoyés récemment.
     * Pendant une situation, huit rappels sur dix portent sur ses impulsions ; les autres impulsions
     * gardent une petite place, pour ne pas créer d'angle mort.
     */
    fun pick(
        croix: List<Croix>,
        recent: List<String>,
        heldWeek: Int = 0,
        repairedMonth: Int = 0,
        rnd: Random = Random.Default,
        situation: Situation? = null,
    ): Msg {
        val all = croix.filter { it.active }
        val focus = focused(croix, situation)
        val active = when {
            focus.isEmpty() -> all
            all.isEmpty() || rnd.nextDouble() < FOCUS_SHARE -> focus
            else -> all
        }
        val spec = active.flatMap { specific(it) }
        val gen = GENERIC.mapIndexed { i, (t, b) -> Msg("g$i", t, b) }
        val prog = progress(heldWeek, repairedMonth)

        fun fresh(l: List<Msg>) = l.filter { it.key !in recent }

        val r = rnd.nextDouble()
        val pool = when {
            prog.isNotEmpty() && r < 0.10 -> prog
            spec.isNotEmpty() && r < 0.62 -> spec
            else -> gen
        }
        // Si toute cette catégorie vient d'être envoyée, on pioche ailleurs plutôt que de répéter.
        val choice = fresh(pool).ifEmpty { fresh(spec + gen) }.ifEmpty { spec + gen }
        val msg = choice.random(rnd).copy(situation = situation?.name)
        // Chaque rappel nomme l'impulsion à surveiller : les défis et les questions générales
        // sont rattachés à une des impulsions actives, qui devient le titre.
        if (msg.croixId != null || active.isEmpty()) return msg
        val c = active.random(rnd)
        return msg.copy(title = watchTitle(c), croixId = c.id)
    }

    /** Idées de situations, proposées dans l'onglet « Impulsions ». */
    val SITUATION_IDEAS = listOf("Soirée entre amis", "Réunion de travail", "Repas de famille", "Midi avec les collègues", "Fin de journée fatigué")

    /** « me moquer de quelqu'un et couper la parole », ou « toutes tes impulsions actives ». */
    fun situationTargets(s: Situation, croix: List<Croix>): String {
        if (s.croixIds.isEmpty()) return "toutes tes impulsions actives"
        val names = croix.filter { it.id in s.croixIds }.map { lowerFirst(it.avoid) }
        if (names.isEmpty()) return "toutes tes impulsions actives"
        return if (names.size == 1) names[0] else names.dropLast(1).joinToString(", ") + " et " + names.last()
    }

    /** « Le week-end, de 20:00 à 23:59 » */
    fun slotLabel(r: RiskSlot) = "${Planner.daysLabel(r.days)}, de ${Planner.hhmm(r.startMin)} à ${Planner.hhmm(r.endMin)}"

    /** Résumé d'une situation, en phrases complètes. */
    fun situationSummary(s: Situation, croix: List<Croix>): String = buildString {
        append("Rappels surtout sur : ${situationTargets(s, croix)}. ")
        append(if (s.intense) "Mode intensif : deux à trois rappels par heure. " else "Deux fois plus de rappels que d'habitude. ")
        append(if (s.slots.isEmpty()) "Elle s'active seulement à la main."
        else "Elle s'active toute seule : " + s.slots.joinToString(" ; ") { slotLabel(it).replaceFirstChar { c -> c.lowercase() } } + ".")
    }

    /** L'impulsion du jour (celle du widget) : change chaque jour, tourne parmi les impulsions actives. */
    fun croixOfDay(croix: List<Croix>, epochDay: Long): Croix? {
        val active = croix.filter { it.active }.sortedBy { it.id }
        if (active.isEmpty()) return null
        return active[Math.floorMod(epochDay, active.size.toLong()).toInt()]
    }

    /** Message pour s'excuser : court, sur l'autre, sans « mais ». */
    fun apology(name: String, what: String): String {
        val who = name.trim().ifEmpty { "" }
        val hello = if (who.isEmpty()) "" else "$who, "
        val fact = lowerFirst(what.trim().trimEnd('.', '!', ' ')).ifEmpty { "ce que j'ai dit tout à l'heure" }
        return "${hello}je repense à $fact. C'était blessant et tu ne méritais pas ça. " +
            "Je te demande pardon. Je fais attention à ne pas recommencer."
    }

    /** Conseils pour s'excuser : un titre court, puis une explication avec un exemple. */
    val REPAIR_TIPS: List<Pair<String, String>> = listOf(
        "Excuse-toi vite" to
            "Le jour même, c'est l'idéal. Mais même plusieurs jours après, une excuse fait encore du bien : il n'est jamais trop tard.",
        "Ne dis pas « pardon, mais… »" to
            "Tout ce qui vient après le « mais » sonne comme une justification, et la personne n'entend plus l'excuse. " +
            "Dis plutôt : « Pardon pour ce que j'ai dit. » et arrête-toi là.",
        "Parle de ce que la personne a ressenti" to
            "Par exemple : « Ça a dû te vexer devant tout le monde. » Ne commence pas par ton TDAH : il aide à comprendre " +
            "pourquoi ça arrive, mais ce n'est pas une excuse. Si tu veux lui en parler, fais-le plus tard, à un autre moment.",
        "Fais court et sincère" to
            "Trois phrases suffisent : ce que tu as dit, le fait que tu le regrettes, et que tu vas faire attention.",
    )
}
