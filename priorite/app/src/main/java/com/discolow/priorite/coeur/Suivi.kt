package com.discolow.priorite.coeur

import kotlin.math.abs
import kotlin.math.hypot

/** Une position donnée par le GPS. [vitesse] en m/s, [cap] en degrés ou null si inconnu. */
data class Position(
    val lat: Double,
    val lon: Double,
    val vitesse: Double,
    val cap: Double?,
    val temps: Long,
    val precision: Double = 5.0,
)

data class Prochain(val verdict: Verdict, val distance: Double)

data class Lecture(
    /** null : aucune route reconnue sous la voiture. */
    val rue: String?,
    val prochain: Prochain?,
    /** Vrai au moment précis où il faut prévenir le conducteur. */
    val alerter: Boolean,
)

class Options(
    val niveauMini: Niveau = Niveau.POSSIBLE,
    val velos: Boolean = true,
    /** Combien de secondes avant le carrefour prévenir. */
    val avance: Double = 6.0,
    val fausses: Set<String> = emptySet(),
)

/** Replace la voiture sur sa route, regarde les carrefours devant elle et décide quand prévenir. */
class Suivi {
    private var troncon: Troncon? = null
    private var ancre: Position? = null
    private var cap: Double? = null
    private val signales = ArrayList<Verdict>()

    fun lire(r: Reseau, p: Position, o: Options): Lecture {
        if (p.precision > 50) return Lecture(null, null, false)
        orienter(r, p)
        signales.removeAll { eloignement(r, it, p) > 150 }
        val c = cap ?: return Lecture(null, null, false)
        val ici = replacer(r, p, c) ?: run {
            troncon = null
            return Lecture(null, null, false)
        }
        troncon = ici.troncon

        val portee = maxOf(150.0, p.vitesse * (o.avance + 4))
        // Le GPS a toujours un léger retard sur la voiture.
        val retard = p.vitesse * 0.7
        var d = r.longueur(ici.troncon) - ici.fait - retard
        var t = ici.troncon
        var prochain: Prochain? = null
        var tours = 0
        while (d <= portee && tours++ < 100) {
            val v = if (d > -retard - 1) Juge.examiner(r, t) else null
            if (v != null && v.niveau >= o.niveauMini && (o.velos || !v.velo) && v.cle !in o.fausses) {
                prochain = Prochain(v, maxOf(0.0, d))
                break
            }
            t = r.suite(t) ?: break
            d += r.longueur(t)
        }

        val v = prochain?.verdict
        val alerter = v != null && p.vitesse > 1.5 &&
            prochain!!.distance <= maxOf(35.0, p.vitesse * o.avance) &&
            signales.none { it.noeud == v.noeud || (r.distance(it.noeud, v.noeud) < 15) }
        if (alerter) signales += v!!
        return Lecture(ici.troncon.voie.nom, prochain, alerter)
    }

    private fun eloignement(r: Reseau, v: Verdict, p: Position) =
        hypot(r.x(v.lon) - r.x(p.lon), r.y(v.lat) - r.y(p.lat))

    /** Le cap du GPS n'est fiable qu'en roulant ; sinon on garde le dernier, ou on le déduit du déplacement. */
    private fun orienter(r: Reseau, p: Position) {
        // Certains GPS annoncent exactement 0° quand ils ne connaissent pas le cap.
        if (p.cap != null && p.cap != 0.0 && p.vitesse > 1.5) {
            cap = p.cap
            ancre = p
            return
        }
        val a = ancre
        if (a == null) {
            ancre = p
            return
        }
        val dx = r.x(p.lon) - r.x(a.lon)
        val dy = r.y(p.lat) - r.y(a.lat)
        if (hypot(dx, dy) >= 10) {
            cap = (Math.toDegrees(Math.atan2(dx, dy)) + 360) % 360
            ancre = p
        }
    }

    private fun replacer(r: Reseau, p: Position, cap: Double): Reseau.Proche? {
        val avant = troncon
        val attendus = HashSet<Long>()
        if (avant != null) {
            attendus += avant.voie.id
            var t: Troncon? = avant
            repeat(4) {
                t = t?.also { x -> r.depuis(x.arrivee).forEach { attendus += it.voie.id } }?.let(r::suite)
            }
        }
        return r.proches(p.lat, p.lon, 40.0).flatMap { pr ->
            listOf(pr, Reseau.Proche(pr.troncon.inverse(), pr.ecart, r.longueur(pr.troncon) - pr.fait))
        }.mapNotNull { pr ->
            val angle = abs(ecart(r.cap(pr.troncon), cap))
            if (angle > 65) return@mapNotNull null
            var note = pr.ecart + angle * 0.4
            if (!pr.troncon.permis) note += 30
            if (pr.troncon.voie.sansPriorite) note += 8
            if (attendus.isNotEmpty() && pr.troncon.voie.id !in attendus) note += 8
            pr to note
        }.minByOrNull { it.second }?.first
    }
}
