package com.discolow.sotaque.coeur

import kotlin.random.Random

/** Les étapes d'une séance, dans l'ordre où elles se font. [pourquoi] renvoie à une fiche de [Methode]. */
enum class Etape(val titre: String, val sousTitre: String, val fiche: String) {
    RAPPEL("Se rappeler", "Retrouver avant d'oublier", "rappel"),
    NOUVEAU("Du nouveau", "Quelques phrases utiles", "cartes"),
    OREILLE("L'oreille", "Distinguer les sons", "oreille"),
    HISTOIRE("Le dialogue", "Comprendre une scène", "ecoute"),
    PAROLE("À voix haute", "Écouter, répéter, comparer", "parler"),
    VITESSE("Plus vite", "Du facile, de plus en plus vite", "equilibre"),
}

data class EtapePrevue(val etape: Etape, val detail: String, val minutes: Int)

data class QuestionSon(val son: Son, val paire: Paire, val premier: Boolean) {
    val juste get() = if (premier) paire.a else paire.b
}

/** Compose la séance du jour à partir de ce qui est dû et du temps choisi. */
class Seance(private val contenu: Contenu) {
    /** Nouvelles phrases par jour. Chacune donnera une bonne dizaine de révisions : mieux vaut peu, mais tenu. */
    fun rythme(minutes: Int) = when { minutes <= 5 -> 3; minutes <= 10 -> 5; minutes <= 20 -> 8; else -> 12 }
    private fun plafond(minutes: Int) = when { minutes <= 5 -> 15; minutes <= 10 -> 25; minutes <= 20 -> 45; else -> 70 }

    fun dues(e: Etat, jour: Long): List<Carte> =
        e.cartes.filter { it.value.du <= jour }.keys.map(Carte::lire).filter { contenu.phrase(it.phrase) != null } +
            // Séance quittée en cours de route : phrase comprise, mais jamais demandée dans l'autre sens.
            contenu.phrases.filter { p ->
                Carte(p.id, Sens.DIRE).cle !in e.cartes && (e.cartes[Carte(p.id, Sens.COMPRENDRE).cle]?.vu ?: jour) < jour
            }.map { Carte(it.id, Sens.DIRE) }

    /** Les plus en danger d'abord, sans dépasser le temps choisi. Les deux sens d'une phrase ne tombent pas le même jour. */
    fun revisions(e: Etat, jour: Long): List<Carte> {
        val reste = (plafond(e.reglages.minutes) - e.jour(jour).revues).coerceAtLeast(0)
        return dues(e, jour).sortedBy { c -> e.cartes[c.cle]?.let { Memoire.chance(it, jour) } ?: 0.0 }.distinctBy { it.phrase }.take(reste)
    }

    fun nouvelles(e: Etat, jour: Long): List<Phrase> {
        // Trop de retard : on consolide avant d'ajouter.
        if (dues(e, jour).size > plafond(e.reglages.minutes) * 2) return emptyList()
        val reste = (rythme(e.reglages.minutes) - e.jour(jour).nouvelles).coerceAtLeast(0)
        return contenu.phrases.asSequence().filterNot(e::connait).take(reste).toList()
    }

    fun plan(e: Etat, jour: Long): List<EtapePrevue> {
        val faites = e.jour(jour).etapes
        val m = e.reglages.minutes
        val r = revisions(e, jour).size
        val n = nouvelles(e, jour).size
        val connues = contenu.phrases.count(e::connait)
        val tour = listOf(Etape.OREILLE, Etape.HISTOIRE, Etape.PAROLE)
        val ateliers = when {
            m <= 5 -> listOf(tour[(jour % 3).toInt()])
            m <= 10 -> tour - tour[(jour % 3).toInt()]
            else -> tour + Etape.VITESSE
        }
        return Etape.entries.mapNotNull { x ->
            val garde = x in faites
            when (x) {
                Etape.RAPPEL -> if (r > 0 || garde) EtapePrevue(x, if (r > 0) pluriel(r, "carte") + " à retrouver" else "Fait", (r * 10 + 59) / 60) else null
                Etape.NOUVEAU -> if (n > 0 || garde) EtapePrevue(x, if (n > 0) pluriel(n, "phrase") else "Fait", (n * 25 + 59) / 60) else null
                Etape.OREILLE -> if (x in ateliers || garde) EtapePrevue(x, sonDuJour(e).titre, if (m <= 10) 2 else 3) else null
                Etape.HISTOIRE -> if (x in ateliers || garde) EtapePrevue(x, dialogueDuJour(e).dialogue.titre, 3) else null
                Etape.PAROLE -> if (x in ateliers || garde) EtapePrevue(x, pluriel(nombreParole(m), "phrase") + " à dire", if (m <= 10) 2 else 4) else null
                Etape.VITESSE -> if ((x in ateliers && connues >= TOURS) || garde) EtapePrevue(x, "$TOURS phrases connues, trois tours", 3) else null
            }
        }
    }

    fun nombreParole(minutes: Int) = if (minutes <= 10) 4 else 7

    /** La famille de sons la moins bien entendue, parmi les moins travaillées. */
    fun sonDuJour(e: Etat): Son = contenu.sons.minBy { s ->
        val o = e.oreille[s.id] ?: Oreille()
        if (o.essais < 8) o.essais / 100f else 0.1f + o.justes.toFloat() / o.essais + o.essais / 2000f
    }

    fun questionsSon(son: Son, n: Int, hasard: Random): List<QuestionSon> {
        val paires = generateSequence { son.paires.shuffled(hasard) }.flatten().take(n).toList()
        return paires.map { QuestionSon(son, it, hasard.nextBoolean()) }
    }

    /** Le dialogue de la leçon en cours dès que la moitié de ses phrases est vue ; sinon le moins récemment écouté. */
    fun dialogueDuJour(e: Etat): Lecon {
        val prets = contenu.lecons.filter { l -> l.phrases.count(e::connait) * 2 >= l.phrases.size }
        if (prets.isEmpty()) return contenu.lecons.first()
        return prets.lastOrNull { it.numero !in e.dialogues } ?: prets.minBy { e.dialogues[it.numero] ?: 0 }
    }

    fun aDire(e: Etat, hasard: Random): List<Phrase> {
        val vues = contenu.phrases.filter(e::connait)
        val n = nombreParole(e.reglages.minutes)
        val source = if (vues.size >= n) vues.takeLast(20) else contenu.phrases.take(n)
        return source.shuffled(hasard).take(n)
    }

    /** Pour aller vite, il faut du déjà connu : les phrases les plus solides, avec un peu de hasard. */
    fun aVite(e: Etat, hasard: Random): List<Phrase> = contenu.phrases.filter(e::connait)
        .sortedByDescending { e.cartes.getValue(Carte(it.id, Sens.COMPRENDRE).cle).solidite }.take(TOURS * 3).shuffled(hasard).take(TOURS)

    companion object {
        const val TOURS = 8
        fun pluriel(n: Int, mot: String) = "$n $mot" + if (n > 1) "s" else ""
    }
}
