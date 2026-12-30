package com.discolow.priorite.coeur

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot

/** Ce qu'un point de la route impose à ceux qui y passent. */
enum class Signal { AUCUN, FEU, FEU_PIETON, STOP, CEDEZ }

/** [sens] : 0 = non précisé, 1 = pour qui roule dans le sens du tracé de la voie, -1 = l'inverse. */
class Noeud(
    val id: Long,
    val lat: Double,
    val lon: Double,
    val signal: Signal = Signal.AUCUN,
    val sens: Int = 0,
    val panneaux: String = "",
    val miniRondPoint: Boolean = false,
)

class Voie(
    val id: Long,
    val noeuds: LongArray,
    /** Importance : 0 = desserte, 1 = rue, 2 = tertiaire, 3 = secondaire, 4 = primaire, 5 = voie rapide. */
    val rang: Int,
    val nom: String,
    /** Sens des voitures : 0 = double sens, 1 = dans le sens du tracé, -1 = l'inverse. */
    val sensUnique: Int,
    /** Les vélos peuvent-ils rouler à contresens ? */
    val veloContresens: Boolean = false,
    val rondPoint: Boolean = false,
    val prioritaire: Boolean = false,
    val bretelle: Boolean = false,
    /** Sortie de parking, allée privée, accès interdit… : n'a jamais la priorité à droite. */
    val sansPriorite: Boolean = false,
    /** Vitesse maximale en km/h, 0 si inconnue. */
    val vitesse: Int = 0,
)

/** Un morceau de carte, tel que téléchargé. */
class Morceau(val noeuds: List<Noeud>, val voies: List<Voie>)

/** Une portion de voie entre deux points consécutifs, parcourue dans un sens donné. */
data class Troncon(val voie: Voie, val de: Int, val vers: Int) {
    val pas get() = vers - de
    val depart get() = voie.noeuds[de]
    val arrivee get() = voie.noeuds[vers]
    fun inverse() = Troncon(voie, vers, de)

    /** Les voitures ont-elles le droit de rouler dans ce sens ? */
    val permis get() = voie.sensUnique == 0 || voie.sensUnique == pas
}

/** Écart entre deux caps, dans ]-180 ; 180] : positif = à droite. */
fun ecart(cap: Double, reference: Double): Double {
    var d = (cap - reference) % 360
    if (d > 180) d -= 360
    if (d <= -180) d += 360
    return d
}

/** Le réseau routier autour de la voiture, projeté en mètres. */
class Reseau(morceaux: Collection<Morceau>) {
    private val noeuds = HashMap<Long, Noeud>()
    private val branches = HashMap<Long, MutableList<Troncon>>()
    private val grille = HashMap<Long, MutableList<Troncon>>()
    private val lat0: Double
    private val lon0: Double
    private val parLon: Double

    init {
        val voies = HashMap<Long, Voie>()
        for (m in morceaux) {
            m.noeuds.forEach { noeuds[it.id] = it }
            m.voies.forEach { voies[it.id] = it }
        }
        lat0 = noeuds.values.firstOrNull()?.lat ?: 0.0
        lon0 = noeuds.values.firstOrNull()?.lon ?: 0.0
        parLon = PAR_DEGRE * cos(Math.toRadians(lat0))
        for (v in voies.values) for (i in 0 until v.noeuds.size - 1) {
            val a = noeuds[v.noeuds[i]] ?: continue
            val b = noeuds[v.noeuds[i + 1]] ?: continue
            if (a.id == b.id) continue
            val t = Troncon(v, i, i + 1)
            branches.getOrPut(a.id) { ArrayList(4) }.add(t)
            branches.getOrPut(b.id) { ArrayList(4) }.add(t.inverse())
            ranger(t)
        }
    }

    val vide get() = branches.isEmpty()
    fun x(lon: Double) = (lon - lon0) * parLon
    fun y(lat: Double) = (lat - lat0) * PAR_DEGRE
    fun noeud(id: Long): Noeud = noeuds.getValue(id)
    fun tousLesNoeuds(): Collection<Long> = branches.keys

    /** Les tronçons qui partent de ce point (y compris en sens interdit). */
    fun depuis(id: Long): List<Troncon> = branches[id].orEmpty()

    fun longueur(t: Troncon) = distance(t.depart, t.arrivee)

    fun distance(a: Long, b: Long): Double {
        val p = noeud(a)
        val q = noeud(b)
        return hypot(x(q.lon) - x(p.lon), y(q.lat) - y(p.lat))
    }

    private fun cap(a: Long, b: Long): Double {
        val p = noeud(a)
        val q = noeud(b)
        val c = Math.toDegrees(atan2(x(q.lon) - x(p.lon), y(q.lat) - y(p.lat)))
        return if (c < 0) c + 360 else c
    }

    fun cap(t: Troncon) = cap(t.depart, t.arrivee)

    /** Direction d'une branche en quittant un carrefour, mesurée sur ~15 m pour ignorer les petits arrondis. */
    fun capDepart(t: Troncon): Double {
        var i = t.vers
        var d = longueur(t)
        while (d < 15 && i + t.pas in t.voie.noeuds.indices) {
            val suivant = i + t.pas
            if (t.voie.noeuds[suivant] !in noeuds || t.voie.noeuds[suivant] == t.depart) break
            d += distance(t.voie.noeuds[i], t.voie.noeuds[suivant])
            i = suivant
        }
        return cap(t.depart, t.voie.noeuds[i])
    }

    /** Direction suivie en arrivant au bout de ce tronçon. */
    fun capArrivee(t: Troncon) = (capDepart(t.inverse()) + 180) % 360

    /** Vrai croisement : au moins trois branches ouvertes à la circulation. */
    fun estCarrefour(id: Long) = depuis(id).let { b -> b.size > 2 && b.count { !it.voie.sansPriorite } > 2 }

    /** La suite naturelle de la route après ce tronçon, ou null si on ne peut pas deviner. */
    fun suite(t: Troncon): Troncon? {
        val retour = t.inverse()
        val choix = depuis(t.arrivee).filter { it != retour && it.permis }
        if (choix.size <= 1) return choix.firstOrNull()
        val capA = capArrivee(t)
        val classes = choix.map { s ->
            val memeRoute = s.voie.id == t.voie.id || (s.voie.nom.isNotEmpty() && s.voie.nom == t.voie.nom)
            s to abs(ecart(capDepart(s), capA)) - (if (memeRoute) 20 else 0) + (if (s.voie.sansPriorite) 20 else 0)
        }.sortedBy { it.second }
        val (premier, second) = classes
        return premier.first.takeIf { premier.second < 45 && second.second - premier.second > 12 }
    }

    /** Même chose vers l'arrière : le tronçon par lequel on est sans doute arrivé. */
    private fun precedent(t: Troncon): Troncon? {
        val capD = capDepart(t)
        return depuis(t.depart).filter { it != t && it.inverse().permis }
            .map { it.inverse() }
            .minByOrNull { abs(ecart(capArrivee(it), capD)) }
            ?.takeIf { abs(ecart(capArrivee(it), capD)) < 45 }
    }

    /** Un point rencontré en remontant la route ; [pas] = sens de circulation par rapport au tracé de la voie. */
    class Amont(val noeud: Noeud, val distance: Double, val pas: Int, val apresCarrefour: Boolean)

    /** Remonte la route depuis l'arrivée de [t], pour y lire feux et panneaux. */
    fun amont(t: Troncon, max: Double): List<Amont> {
        val liste = ArrayList<Amont>()
        var courant = t
        var d = 0.0
        var carrefour = false
        repeat(60) {
            d += longueur(courant)
            if (d > max) return liste
            liste += Amont(noeud(courant.depart), d, courant.pas, carrefour)
            if (estCarrefour(courant.depart)) carrefour = true
            courant = precedent(courant) ?: return liste
        }
        return liste
    }

    private fun ranger(t: Troncon) {
        val a = noeud(t.depart)
        val b = noeud(t.arrivee)
        val x1 = floor(minOf(x(a.lon), x(b.lon)) / CASE).toInt()
        val x2 = floor(maxOf(x(a.lon), x(b.lon)) / CASE).toInt()
        val y1 = floor(minOf(y(a.lat), y(b.lat)) / CASE).toInt()
        val y2 = floor(maxOf(y(a.lat), y(b.lat)) / CASE).toInt()
        for (i in x1..x2) for (j in y1..y2) grille.getOrPut(cle(i, j)) { ArrayList() }.add(t)
    }

    private fun cle(i: Int, j: Int) = (i.toLong() shl 32) xor (j.toLong() and 0xffffffffL)

    /** Un tronçon proche d'une position : [ecart] à la route, [fait] = mètres déjà parcourus dessus. */
    class Proche(val troncon: Troncon, val ecart: Double, val fait: Double)

    /** Les tronçons (dans le sens du tracé) à moins de [rayon] mètres. */
    fun proches(lat: Double, lon: Double, rayon: Double): List<Proche> {
        val px = x(lon)
        val py = y(lat)
        val vus = HashSet<Troncon>()
        val liste = ArrayList<Proche>()
        for (i in floor((px - rayon) / CASE).toInt()..floor((px + rayon) / CASE).toInt())
            for (j in floor((py - rayon) / CASE).toInt()..floor((py + rayon) / CASE).toInt())
                for (t in grille[cle(i, j)].orEmpty()) if (vus.add(t)) {
                    val a = noeud(t.depart)
                    val b = noeud(t.arrivee)
                    val ax = x(a.lon)
                    val ay = y(a.lat)
                    val dx = x(b.lon) - ax
                    val dy = y(b.lat) - ay
                    val l2 = dx * dx + dy * dy
                    if (l2 == 0.0) continue
                    val k = (((px - ax) * dx + (py - ay) * dy) / l2).coerceIn(0.0, 1.0)
                    val e = hypot(px - ax - k * dx, py - ay - k * dy)
                    if (e <= rayon) liste += Proche(t, e, k * Math.sqrt(l2))
                }
        return liste
    }

    private companion object {
        const val PAR_DEGRE = 111_195.0
        const val CASE = 100.0
    }
}
