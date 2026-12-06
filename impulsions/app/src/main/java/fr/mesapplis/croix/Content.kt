package fr.mesapplis.croix

import kotlin.random.Random

/** Un rappel prêt à être envoyé. key sert à ne pas répéter les mêmes trop souvent. */
data class Msg(val key: String, val title: String, val body: String, val croixId: Long? = null)

/** Tous les textes de l'appli : croix proposées, rappels, déclencheurs, excuses. */
object Content {

    /** Impulsions proposées au premier lancement (les deux premières sont cochées). */
    val SUGGESTIONS: List<Pair<String, String>> = listOf(
        "Me moquer de quelqu'un" to
            "Je fais rire avec les gens, pas contre eux. Ou je me tais.",
        "Dire quelque chose de blessant" to
            "Je respire, je compte jusqu'à trois, et je me demande si c'est utile.",
        "Répondre sous le coup de l'énervement" to
            "Je dis « je te réponds dans cinq minutes » et je m'éloigne.",
        "Critiquer quelqu'un qui n'est pas là" to
            "Je ne dis rien que je ne dirais pas devant la personne.",
        "Taquiner jusqu'à ce que ça devienne lourd" to
            "Une taquinerie, pas deux. Et je regarde son visage.",
        "Couper la parole" to
            "J'attends la fin de la phrase, puis je reformule ce que j'ai entendu.",
        "Envoyer un message sans le relire" to
            "Je le relis une fois en imaginant la réaction de la personne.",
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
        "Avant de parler" to "Est-ce vrai ? Est-ce gentil ? Est-ce utile ? Sinon, ça peut attendre.",
        "Ralentis" to "Pendant les cinq prochaines minutes : une respiration avant chaque phrase.",
        "Petit défi" to "Fais un compliment sincère à la prochaine personne à qui tu parles.",
        "Petit défi" to "Dans ta prochaine conversation, pose deux questions avant de donner ton avis.",
        "Rire avec, pas contre" to "Si c'est drôle seulement pour toi, ce n'est pas une blague.",
        "Ton corps te prévient" to "Mâchoire serrée, cœur qui accélère, sourire en coin : c'est le signal. Pause.",
        "Où en es-tu ?" to "La fatigue, la faim et l'agacement font déraper. Là, maintenant, comment tu te sens ?",
        "Trois secondes" to "Entre l'envie et la phrase, il y a trois secondes. Elles t'appartiennent.",
        "Avant d'envoyer" to "Ce message, relis-le en imaginant le visage de la personne qui va le lire.",
        "Ton bouton pause" to "Pose le pouce sur ta main (ou ton bracelet) : c'est ton bouton pause.",
        "Ce que tu veux être" to "Les gens se souviennent de comment tu les as fait se sentir.",
    )

    /** Rappels construits à partir d'une impulsion : plusieurs tournures, pour ne pas s'y habituer. */
    private fun specific(c: Croix): List<Msg> = listOf(
        Msg("c${c.id}-0", "✕ ${c.avoid}", "À la place : ${lowerFirst(c.instead)}", c.id),
        Msg("c${c.id}-1", "Petit rappel", c.instead, c.id),
        Msg("c${c.id}-2", "Là, maintenant", "Si l'envie « ${lowerFirst(c.avoid)} » arrive : ${lowerFirst(c.instead)}", c.id),
        Msg("c${c.id}-3", "Ton plan", "Quand ça monte → ${lowerFirst(c.instead)}", c.id),
    )

    private fun progress(heldWeek: Int, repairedMonth: Int): List<Msg> = buildList {
        if (heldWeek >= 1) add(Msg("p0", "Ça marche",
            "Cette semaine, tu as tenu bon ${times(heldWeek)}. Chaque fois renforce le réflexe."))
        if (repairedMonth >= 1) add(Msg("p1", "Réparer compte",
            "Ce mois-ci, tu as réparé ${times(repairedMonth)}. C'est ce que les gens retiennent."))
    }

    fun times(n: Int) = if (n == 1) "une fois" else "$n fois"

    fun lowerFirst(s: String): String {
        val t = s.trim()
        if (t.length < 2) return t.lowercase()
        // Ne pas toucher aux sigles (« TDAH ») ni aux noms propres probables après le premier mot.
        return if (t[1].isUpperCase()) t else t[0].lowercase() + t.substring(1)
    }

    /**
     * Choisit le prochain rappel : surtout tes impulsions, souvent une question ou un défi,
     * parfois tes progrès. Évite ceux envoyés récemment.
     */
    fun pick(
        croix: List<Croix>,
        recent: List<String>,
        heldWeek: Int = 0,
        repairedMonth: Int = 0,
        rnd: Random = Random.Default,
    ): Msg {
        val active = croix.filter { it.active }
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
        return choice.random(rnd)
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
        val fact = what.trim().ifEmpty { "ce que j'ai dit tout à l'heure" }
        return "${hello}je repense à $fact. C'était blessant et tu ne méritais pas ça. " +
            "Je te demande pardon. Je fais attention à ne pas recommencer."
    }

    val REPAIR_TIPS = listOf(
        "Le plus tôt est le mieux, mais il n'est jamais trop tard.",
        "Pas de « mais » : « pardon, mais… » annule l'excuse.",
        "Parle de ce que l'autre a ressenti, pas de ton TDAH. Il explique, il n'excuse pas à ta place — tu pourras en parler plus tard si c'est utile.",
        "Pas besoin d'en faire trop : court et sincère, c'est parfait.",
    )
}
