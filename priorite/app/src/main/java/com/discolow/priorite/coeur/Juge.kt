package com.discolow.priorite.coeur

import kotlin.math.abs
import kotlin.math.roundToInt

/** À quel point on pense que la priorité à droite s'applique vraiment. */
enum class Niveau { PEU_PROBABLE, POSSIBLE, PROBABLE }

/** Une rue du carrefour, vue par le conducteur : 0 = devant, 90 = à droite, ±180 = derrière. */
data class Branche(val angle: Float, val prioritaire: Boolean)

data class Verdict(
    val noeud: Long,
    val lat: Double,
    val lon: Double,
    val niveau: Niveau,
    /** Seuls des vélos peuvent venir de droite (rue à sens unique avec contresens cyclable). */
    val velo: Boolean,
    val rue: String,
    val rueDroite: String,
    val branches: List<Branche>,
    /** Identifie le carrefour et le côté par lequel on y arrive. */
    val cle: String,
)

/**
 * Applique l'article R415-5 du code de la route : à une intersection sans feu ni panneau,
 * on cède le passage aux véhicules qui viennent de droite.
 */
object Juge {
    /** Renvoie null quand on n'a pas à céder à droite, ou qu'un feu ou un panneau règle le passage. */
    fun examiner(r: Reseau, t: Troncon): Verdict? {
        val ici = r.noeud(t.arrivee)
        val toutes = r.depuis(ici.id)
        if (toutes.size < 3 || t.voie.sansPriorite || t.voie.rang >= 5 || t.voie.rondPoint || t.voie.prioritaire || t.voie.bretelle) return null
        if (ici.miniRondPoint || ici.signal == Signal.FEU || toutes.any { it.voie.rondPoint }) return null

        val monAmont = r.amont(t, 60.0)
        val maRegle = regle(monAmont)
        if (maRegle == Signal.FEU || maRegle == Signal.STOP || maRegle == Signal.CEDEZ) return null
        val mesPanneaux = monAmont.filter { !it.apresCarrefour && (it.noeud.sens == 0 || it.noeud.sens == it.pas) }
            .joinToString(";") { it.noeud.panneaux }
        if (PRIORITAIRE.containsMatchIn(mesPanneaux)) return null
        val annoncee = ANNONCEE.containsMatchIn(mesPanneaux)

        val cap = r.capArrivee(t)
        val retour = t.inverse()
        val autres = toutes.filter { it != retour }.map { it to ecart(r.capDepart(it), cap) }
        val suite = r.suite(t)

        var meilleur: Triple<Troncon, Niveau, Boolean>? = null
        for ((b, angle) in autres) {
            if (angle < 25 || angle > 165) continue
            if (b == suite && angle < 45) continue // ma route qui tourne un peu
            if (b.voie.sansPriorite || b.voie.rang >= 5) continue
            val versMoi = b.inverse()
            val velo = !versMoi.permis
            if (velo && !b.voie.veloContresens) continue
            val saRegle = if (velo) Signal.AUCUN else regle(r.amont(versMoi, 40.0))
            if (saRegle == Signal.FEU || saRegle == Signal.STOP || saRegle == Signal.CEDEZ) continue

            var n = niveau(t.voie, b.voie)
            if (annoncee) n = Niveau.PROBABLE
            // Feu pour piétons au carrefour, ou stop posé sur le croisement lui-même : sûrement réglé autrement.
            else if (maRegle == Signal.FEU_PIETON || saRegle == Signal.FEU_PIETON || ici.signal != Signal.AUCUN) {
                n = Niveau.PEU_PROBABLE
            } else if (velo && n == Niveau.PROBABLE) n = Niveau.POSSIBLE

            val m = meilleur
            if (m == null || (m.third && !velo && n >= m.second) || (m.third == velo && n > m.second) ||
                (!m.third && velo && n > m.second)
            ) meilleur = Triple(b, n, velo)
        }
        val (droite, niveau, velo) = meilleur ?: return null
        return Verdict(
            ici.id, ici.lat, ici.lon, niveau, velo, t.voie.nom, droite.voie.nom,
            autres.filter { !it.first.voie.sansPriorite }
                .map { Branche(it.second.toFloat(), it.first == droite) },
            "${ici.id}/${(cap / 45).roundToInt() % 8}",
        )
    }

    /** Le feu ou panneau qui s'impose à ceux qui arrivent par là. */
    private fun regle(amont: List<Reseau.Amont>): Signal {
        var trouve = Signal.AUCUN
        for (a in amont) {
            if (a.noeud.sens != 0 && a.noeud.sens != a.pas) continue
            when (a.noeud.signal) {
                Signal.FEU -> if (a.distance <= 35) return Signal.FEU
                Signal.STOP, Signal.CEDEZ -> if (a.distance <= 35 && !a.apresCarrefour) return a.noeud.signal
                Signal.FEU_PIETON -> if (a.distance <= 20 && !a.apresCarrefour) trouve = Signal.FEU_PIETON
                Signal.AUCUN -> {}
            }
        }
        return trouve
    }

    /** Sans panneau connu, on devine selon l'importance des deux routes. */
    private fun niveau(moi: Voie, lui: Voie): Niveau {
        if (lui.bretelle || lui.rang == 0 || moi.rang == 0) return Niveau.PEU_PROBABLE
        val difference = moi.rang - lui.rang
        val zone30 = moi.vitesse in 1..30
        val campagne = moi.vitesse >= 70
        return when {
            difference == 0 -> if (moi.rang <= 2) Niveau.PROBABLE else Niveau.POSSIBLE
            campagne -> Niveau.PEU_PROBABLE // les grandes routes y sont presque toujours prioritaires
            difference == 1 -> if (zone30) Niveau.PROBABLE else Niveau.POSSIBLE
            difference > 1 -> if (zone30) Niveau.POSSIBLE else Niveau.PEU_PROBABLE
            abs(difference) == 1 -> Niveau.POSSIBLE
            else -> Niveau.PEU_PROBABLE // petite rue vers un grand axe : presque toujours un stop ou un cédez
        }
    }

    /** AB1 = danger « priorité à droite » ; AB2 et AB6 = c'est moi qui suis prioritaire. */
    private val ANNONCEE = Regex("\\bAB1\\b")
    private val PRIORITAIRE = Regex("\\bAB[26]\\b")
}
