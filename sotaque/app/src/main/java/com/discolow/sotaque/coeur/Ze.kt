package com.discolow.sotaque.coeur

enum class Humeur { CALME, JOIE, PENSE, FIERTE }

data class Parole(val texte: String, val humeur: Humeur = Humeur.CALME, val fiche: String? = null)

/**
 * Zé, le coq de Barcelos : le coach. Il parle de ce que la personne a vraiment fait, dit pourquoi, et ne culpabilise jamais.
 */
object Ze {
    private fun s(n: Int) = if (n > 1) "s" else ""

    fun salut(heure: Int) = when (heure) { in 5..11 -> "Bom dia"; in 12..18 -> "Boa tarde"; else -> "Boa noite" }

    /** Le mot de l'accueil. Le premier cas qui s'applique l'emporte : du plus précis au plus général. */
    fun accueil(e: Etat, jour: Long, plan: List<EtapePrevue>): Parole {
        val passes = e.jours.filter { it.value.etapes.isNotEmpty() && it.key < jour }.keys
        val faites = e.jour(jour).etapes
        val fini = plan.isNotEmpty() && plan.all { it.etape in faites }
        val absence = passes.maxOrNull()?.let { (jour - it - 1).toInt() } ?: 0
        val retenu = e.retention(jour)
        val semaine = e.joursActifs(jour - 7, jour - 1)
        return when {
            fini -> listOf(
                Parole("C'est fait pour aujourd'hui. La suite se passe cette nuit : ta mémoire range pendant que tu dors.", Humeur.FIERTE, "dormir"),
                Parole("Séance finie, bravo. Ne révise pas plus : laisser un peu oublier rendra demain plus utile.", Humeur.FIERTE, "espacer"),
                Parole("Voilà, tu as fait ta part. S'il te reste de l'énergie, va écouter du vrai portugais.", Humeur.FIERTE, "ecoute"),
            ).tour(jour)
            passes.isEmpty() && faites.isEmpty() -> Parole("On commence petit : quelques phrases, un dialogue, ta voix. À chaque étape, je te dirai pourquoi on la fait.", Humeur.JOIE, "equilibre")
            faites.isNotEmpty() -> Parole("Bien parti ! Chaque étape compte, même si tu t'arrêtes là aujourd'hui.", Humeur.JOIE, "habitude")
            absence >= 3 -> Parole("Te revoilà ! $absence jours de pause, ce n'est pas grave : réapprendre va plus vite qu'apprendre. On reprend doucement.", Humeur.JOIE, "habitude")
            absence >= 1 -> Parole("Content de te revoir. Rater un jour ne casse rien, c'est revenir qui compte.", Humeur.CALME, "habitude")
            retenu != null && retenu < 0.75f -> Parole("Tu retrouves ${pourcent(retenu)} de tes phrases. C'est un peu bas : baisse le temps par jour pour avoir moins de nouveau, et ça remontera.", Humeur.PENSE, "espacer")
            passes.size in listOf(7, 30, 60, 100, 200, 365) -> Parole("${passes.size} jours de portugais, déjà. Les habitudes se construisent sur des mois, et tu es dedans.", Humeur.FIERTE, "habitude")
            semaine >= 6 -> Parole("$semaine jours sur les 7 derniers. Cette régularité vaut plus que n'importe quelle longue séance.", Humeur.FIERTE, "espacer")
            else -> listOf(
                Parole("Pense à ${e.reglages.raison.rappel}. C'est pour ça qu'on est là.", Humeur.JOIE, "plaisir"),
                Parole("Aujourd'hui, cherche vraiment chaque réponse avant de la montrer. C'est l'effort qui fait retenir.", Humeur.PENSE, "rappel"),
                Parole("Parle fort, même faux. Personne n'a appris à parler en silence.", Humeur.JOIE, "parler"),
                Parole("Si tu as un casque, mets-le : ton oreille entendra mieux les voyelles qui s'effacent.", Humeur.CALME, "oreille"),
                Parole("Neuf bonnes réponses sur dix, c'est parfait. Dix sur dix, ce serait trop facile.", Humeur.CALME, "erreurs"),
                Parole("Pas besoin d'être motivé pour commencer. Ouvre la première étape, l'envie suit souvent.", Humeur.CALME, "habitude"),
            ).tour(jour)
        }
    }

    fun avant(e: Etape) = when (e) {
        Etape.RAPPEL -> Parole("On va chercher ce que tu sais déjà, juste avant que ça s'efface. Réponds dans ta tête ou à voix haute avant de regarder. L'effort de chercher est ce qui fixe le souvenir.", Humeur.PENSE)
        Etape.NOUVEAU -> Parole("Quelques phrases entières, prêtes à servir. Écoute d'abord, répète, puis je te les redemande tout de suite. Peu, mais pour de bon.", Humeur.JOIE)
        Etape.OREILLE -> Parole("Tu vas entendre un mot : à toi de dire lequel. Au début, on devine, et c'est normal. C'est la réponse immédiate qui apprend à ton oreille ce que le français ne lui a jamais demandé.", Humeur.PENSE)
        Etape.HISTOIRE -> Parole("Première écoute sans le texte : cherche seulement l'idée. Ensuite, tu réécoutes en lisant. Comprendre une scène entière fait entrer les mots mieux qu'une liste.", Humeur.CALME)
        Etape.PAROLE -> Parole("Écoute, puis parle en même temps que la voix, comme en chantant par-dessus un disque. Enregistre-toi et compare. On cherche à être compris, pas à être parfait.", Humeur.JOIE)
        Etape.VITESSE -> Parole("Rien de nouveau ici, seulement du facile, trois fois, de plus en plus vite. C'est ce qui transforme « je sais » en « ça sort tout seul ».", Humeur.JOIE)
    }

    fun apres(e: Etape, justes: Int, total: Int): Parole {
        val part = if (total == 0) 1f else justes.toFloat() / total
        return when (e) {
            Etape.RAPPEL -> when {
                part >= 0.95f -> Parole("Presque tout est là. Tes phrases vont s'espacer : tu les reverras plus tard, donc moins souvent.", Humeur.FIERTE)
                part >= 0.75f -> Parole("Bel équilibre. Celles que tu as ratées reviendront demain, et c'est elles qui te feront le plus progresser.", Humeur.JOIE)
                else -> Parole("Séance difficile, donc utile. Tu as revu chaque bonne réponse : demain, elles reviendront plus vite.", Humeur.CALME)
            }
            Etape.NOUVEAU -> Parole("$total phrase${s(total)} de plus. Emploie-en une aujourd'hui, même tout seul : c'est comme ça qu'elle devient à toi.", Humeur.FIERTE)
            Etape.OREILLE -> when {
                part >= 0.9f -> Parole("Ton oreille a compris ce son. La prochaine fois, on en prendra un autre.", Humeur.FIERTE)
                part >= 0.65f -> Parole("Ça vient. L'oreille progresse par petites touches : quelques minutes de temps en temps, sur plusieurs semaines.", Humeur.JOIE)
                else -> Parole("Ces deux sons se ressemblent beaucoup pour une oreille française. Le hasard donne la moitié : tout ce qui dépasse est gagné. On y reviendra.", Humeur.PENSE)
            }
            Etape.HISTOIRE -> if (justes == total) Parole("Tu as suivi une vraie scène en portugais. Réécoute-la demain dans les transports : elle te semblera plus lente.", Humeur.FIERTE)
                else Parole("Tu as saisi une partie de la scène, et c'est ainsi qu'on commence. Réécoute-la quand tu veux, elle est dans les leçons.", Humeur.CALME)
            Etape.PAROLE -> Parole("Tu as parlé portugais aujourd'hui. C'est plus que beaucoup de gens qui l'étudient depuis des mois.", Humeur.FIERTE)
            Etape.VITESSE -> Parole("Voilà ce que donne la répétition : les mêmes phrases, moins d'effort. C'est ce qui te sauvera dans une vraie conversation.", Humeur.FIERTE)
        }
    }

    fun rappel(e: Etat, jour: Long, dues: Int): Pair<String, String> {
        val titre = listOf("Olá ! C'est ton moment.", "On y va ?", "Dez minutos ?", "Un peu de portugais ?").let {
            if (e.reglages.minutes == 10) it else it - "Dez minutos ?"
        }.tour(jour)
        val texte = when {
            dues > 0 -> "$dues phrase${s(dues)} commence${if (dues > 1) "nt" else ""} à s'effacer. C'est le meilleur moment pour les retrouver."
            e.phrasesVues() == 0 -> "Tes premières phrases t'attendent. Trois suffisent pour commencer."
            else -> "Rien à réviser aujourd'hui : profites-en pour écouter un dialogue."
        }
        return titre to texte
    }

    fun mission(jour: Long) = Methode.missions.tour(jour)

    private fun <T> List<T>.tour(jour: Long) = this[Math.floorMod(jour, size.toLong()).toInt()]
    private fun pourcent(f: Float) = "${(f * 100).toInt()} %"
}
