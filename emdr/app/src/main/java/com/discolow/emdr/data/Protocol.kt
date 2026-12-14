package com.discolow.emdr.data

object Phases {
    const val DESENSITIZATION = "desensibilisation"
    const val INSTALLATION = "installation"
    const val BODY_SCAN = "scan"

    const val STATUS_COMPLETE = "complete"       // perturbation à 0-1, croyance positive installée, corps calme
    const val STATUS_PARTIAL = "partielle"       // séance refermée avant la fin (normal : on reprendra)
    const val STATUS_UNFINISHED = "inachevee"    // pas encore refermée
}

/**
 * Les règles du protocole standard (8 phases de F. Shapiro), réduites à ce qu'une appli peut décider.
 * Tout est volontairement prudent : en cas de doute, on propose de se stabiliser ou de refermer.
 */
object Protocol {
    /** Au-delà, la séance devient trop longue : on propose de refermer (et de reprendre une autre fois). */
    const val MAX_MINUTES = 60
    const val MAX_DESENSITIZATION_SETS = 30
    /** Après ce nombre de séries sans revenir au souvenir, on propose de vérifier où en est la perturbation. */
    const val CHECK_EVERY = 5
    const val MAX_INSTALLATION_SETS = 6
    /** Perturbation de départ à partir de laquelle on conseille plutôt un thérapeute. */
    const val HEAVY_SUD = 8

    /** Séries plus courtes pour l'installation, le scan corporel et le lieu sûr. */
    const val SHORT_PASSES = 12
    const val SAFE_PLACE_PASSES = 6
    const val SAFE_PLACE_PERIOD = 2.0f

    enum class Advice { CONTINUE, CHECK_TARGET, CLOSE }

    fun isHeavy(sud: Int) = sud >= HEAVY_SUD

    /** Après une série de désensibilisation : que proposer en premier ? */
    fun afterDesensitizationSet(s: Session, now: Long): Advice {
        val minutes = (now - s.start) / 60_000
        if (minutes >= MAX_MINUTES || s.setsIn(Phases.DESENSITIZATION) >= MAX_DESENSITIZATION_SETS) return Advice.CLOSE
        // Séries depuis la dernière mesure de perturbation.
        val desens = s.sets.filter { it.phase == Phases.DESENSITIZATION }
        val lastCheck = desens.indexOfLast { it.sud >= 0 }
        val since = desens.size - 1 - lastCheck
        return if (since >= CHECK_EVERY) Advice.CHECK_TARGET else Advice.CONTINUE
    }

    enum class AfterSud { INSTALLATION, ASK_ECOLOGICAL, CONTINUE }

    /** Quand on revient au souvenir : 0 → installation ; 1 → on demande ce qui reste ; sinon on continue. */
    fun afterSudCheck(sud: Int): AfterSud = when {
        sud <= 0 -> AfterSud.INSTALLATION
        sud == 1 -> AfterSud.ASK_ECOLOGICAL
        else -> AfterSud.CONTINUE
    }

    /** L'installation est finie quand la croyance positive est vraie à 7, ou ≥ 6 et ne bouge plus, ou après assez de séries. */
    fun installationDone(s: Session): Boolean {
        val vocs = s.sets.filter { it.phase == Phases.INSTALLATION && it.voc >= 0 }.map { it.voc }
        if (vocs.isEmpty()) return false
        val last = vocs.last()
        if (last >= 7) return true
        if (last >= 6 && vocs.size >= 2 && vocs[vocs.size - 2] >= last) return true
        return s.setsIn(Phases.INSTALLATION) >= MAX_INSTALLATION_SETS
    }

    /** Statut final quand on referme la séance. */
    fun closingStatus(s: Session): String =
        if (s.lastSud in 0..1 && s.setsIn(Phases.INSTALLATION) > 0 && s.bodyClear == true) Phases.STATUS_COMPLETE
        else Phases.STATUS_PARTIAL

    // Listes de suggestions (on peut toujours écrire ses propres mots).

    /** Croyances négatives fréquentes, par thème, avec la croyance positive qui leur répond. */
    val BELIEFS: List<Pair<String, List<Pair<String, String>>>> = listOf(
        "Ce que je vaux" to listOf(
            "Je ne vaux rien" to "J'ai de la valeur",
            "Je suis nul(le)" to "Je suis quelqu'un de bien",
            "Je ne mérite pas d'être aimé(e)" to "Je mérite d'être aimé(e)",
            "Je ne suis pas à la hauteur" to "Je suis assez bien comme je suis",
            "Je suis différent(e), je n'ai pas ma place" to "J'ai ma place",
        ),
        "La faute" to listOf(
            "C'est de ma faute" to "J'ai fait de mon mieux",
            "J'aurais dû faire quelque chose" to "J'ai fait ce que je pouvais à ce moment-là",
            "Je suis quelqu'un de mauvais" to "Je suis quelqu'un de bien",
            "Je suis bête" to "Je suis intelligent(e) / capable d'apprendre",
        ),
        "La sécurité" to listOf(
            "Je suis en danger" to "C'est fini, je suis en sécurité maintenant",
            "Je ne peux faire confiance à personne" to "Je peux choisir à qui faire confiance",
            "Je vais mourir" to "J'ai survécu, c'est fini",
            "Je ne peux pas me protéger" to "Je peux me protéger maintenant",
        ),
        "Le contrôle" to listOf(
            "Je suis impuissant(e)" to "J'ai des choix maintenant",
            "Je n'ai aucun contrôle" to "J'ai du contrôle maintenant",
            "Je suis faible" to "Je suis fort(e)",
            "Je ne peux pas me faire confiance" to "Je peux me faire confiance",
            "Je dois être parfait(e)" to "J'ai le droit de faire des erreurs",
        ),
    )

    fun positiveFor(negative: String): String? =
        BELIEFS.flatMap { it.second }.firstOrNull { it.first.equals(negative.trim(), ignoreCase = true) }?.second

    val EMOTIONS = listOf(
        "Peur", "Tristesse", "Colère", "Honte", "Culpabilité", "Dégoût",
        "Impuissance", "Angoisse", "Solitude", "Rejet", "Gêne",
    )

    val BODY = listOf(
        "Tête", "Gorge", "Mâchoire", "Épaules", "Poitrine", "Cœur", "Ventre", "Dos", "Bras / mains", "Jambes",
    )

    fun sudLabel(v: Int) = when (v) {
        0 -> "aucune perturbation"
        in 1..3 -> "un peu"
        in 4..6 -> "moyennement"
        in 7..8 -> "beaucoup"
        else -> "le maximum imaginable"
    }

    fun vocLabel(v: Int) = when (v) {
        1 -> "complètement faux"
        in 2..3 -> "plutôt faux"
        4 -> "entre les deux"
        in 5..6 -> "plutôt vrai"
        else -> "complètement vrai"
    }
}
