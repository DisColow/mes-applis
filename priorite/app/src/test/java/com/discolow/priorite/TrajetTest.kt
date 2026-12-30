package com.discolow.priorite

import com.discolow.priorite.coeur.Juge
import com.discolow.priorite.coeur.Niveau
import com.discolow.priorite.coeur.Options
import com.discolow.priorite.coeur.Position
import com.discolow.priorite.coeur.Reseau
import com.discolow.priorite.coeur.Suivi
import com.discolow.priorite.coeur.Troncon
import com.discolow.priorite.donnees.LecteurOsm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.Random
import java.util.zip.GZIPInputStream

/** Roule pour de faux dans les vraies rues de Tours (données OpenStreetMap), avec un GPS imprécis. */
@RunWith(RobolectricTestRunner::class)
class TrajetTest {
    private val reseau by lazy {
        Reseau(listOf(javaClass.getResourceAsStream("/2369_34.json.gz")!!.use { LecteurOsm.lire(GZIPInputStream(it).reader()) }))
    }

    private fun itineraire(hasard: Random, longueur: Double): List<Troncon> {
        val departs = reseau.tousLesNoeuds().sorted().flatMap { reseau.depuis(it) }
            .filter { it.permis && it.voie.rang in 1..3 && !it.voie.sansPriorite }
        val route = arrayListOf(departs[hasard.nextInt(departs.size)])
        var total = 0.0
        while (total < longueur) {
            val t = route.last()
            total += reseau.longueur(t)
            val choix = reseau.depuis(t.arrivee)
                .filter { it != t.inverse() && it.permis && it.voie.rang in 1..3 && !it.voie.sansPriorite }
            // On va tout droit trois fois sur quatre.
            route += reseau.suite(t)?.takeIf { it in choix && hasard.nextInt(4) > 0 }
                ?: choix.ifEmpty { return route }.let { it[hasard.nextInt(it.size)] }
        }
        return route
    }

    private class Bilan(val prevus: Int, val trouves: Int, val alertes: Int, val distances: List<Double>)

    private fun rouler(graine: Long, vitesse: Double, bruit: Double): Bilan {
        val hasard = Random(graine)
        val route = itineraire(hasard, 1500.0)
        val suivi = Suivi()
        val options = Options()
        val alertes = HashMap<Long, Double>()
        var reste = 0.0
        var temps = 0L
        for (t in route) {
            val a = reseau.noeud(t.depart)
            val b = reseau.noeud(t.arrivee)
            val l = reseau.longueur(t)
            while (reste < l) {
                val k = reste / l
                val p = Position(
                    a.lat + (b.lat - a.lat) * k + hasard.nextGaussian() * bruit / 111_195,
                    a.lon + (b.lon - a.lon) * k + hasard.nextGaussian() * bruit / 75_300,
                    vitesse, (reseau.cap(t) + hasard.nextGaussian() * 6 + 360) % 360, temps,
                )
                val r = suivi.lire(reseau, p, options)
                if (r.alerter) alertes[r.prochain!!.verdict.noeud] = r.prochain!!.distance
                reste += vitesse
                temps += 1000
            }
            reste -= l
        }
        // On laisse de côté les 60 premiers mètres, trop courts pour prévenir.
        var fait = 0.0
        val prevus = route.dropLast(1).mapNotNull { t ->
            fait += reseau.longueur(t)
            Juge.examiner(reseau, t)?.takeIf { fait > 60 && it.niveau >= Niveau.POSSIBLE }?.noeud
        }.toSet()
        return Bilan(prevus.size, prevus.count { it in alertes }, alertes.size, alertes.values.toList())
    }

    @Test fun previentPresqueToujours() {
        val b = (1L..60).map { rouler(it, 9.0, 4.0) }
        val prevus = b.sumOf { it.prevus }
        val trouves = b.sumOf { it.trouves }
        val alertes = b.sumOf { it.alertes }
        println("prévus=$prevus trouvés=$trouves alertes=$alertes distance moyenne=${b.flatMap { it.distances }.average()}")
        assertTrue("$prevus carrefours", prevus > 150)
        assertTrue("$trouves alertes sur $prevus", trouves >= prevus * 0.95)
        // En trop : surtout les carrefours tout droit quand on tourne juste avant.
        assertTrue("$alertes alertes pour $trouves justes", alertes <= trouves * 1.35)
    }

    @Test fun neRepetePasEtRespecteLesCorrections() {
        val t = reseau.tousLesNoeuds().sorted().flatMap { reseau.depuis(it) }.first {
            it.permis && reseau.longueur(it) > 60 && Juge.examiner(reseau, it)?.niveau == Niveau.PROBABLE
        }
        val v = Juge.examiner(reseau, t)!!
        val a = reseau.noeud(t.depart)
        val b = reseau.noeud(t.arrivee)
        fun alertes(o: Options): Int {
            val s = Suivi()
            return (0..9).count { n ->
                val p = Position(a.lat + (b.lat - a.lat) * n / 10, a.lon + (b.lon - a.lon) * n / 10, 5.0, reseau.cap(t), n * 1000L)
                s.lire(reseau, p, o).let { it.alerter && it.prochain!!.verdict.noeud == v.noeud }
            }
        }
        assertEquals(1, alertes(Options()))
        assertEquals(0, alertes(Options(fausses = setOf(v.cle))))
    }

    @Test fun trajetSansCap() = suivreTrajet(null)

    /** Comme le GPS de l'émulateur, qui annonce toujours le nord. */
    @Test fun trajetAvecCapBidon() = suivreTrajet(0.0)

    /** Le trajet de l'essai dans l'émulateur : les huit rues attendues, et assez tôt. */
    private fun suivreTrajet(cap: Double?) {
        val points = File("../essais/trajet.txt").readLines().filter { !it.startsWith("#") }
            .map { l -> l.split(' ').map(String::toDouble) }
        val suivi = Suivi()
        val rues = ArrayList<String>()
        val distances = ArrayList<Double>()
        var reste = 0.0
        for ((a, b) in points.zipWithNext()) {
            val l = Math.hypot((b[0] - a[0]) * 111_195, (b[1] - a[1]) * 75_300)
            while (reste < l) {
                val k = reste / l
                val r = suivi.lire(reseau, Position(a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, 8.0, cap, 0), Options())
                if (r.alerter) {
                    rues += r.prochain!!.verdict.rueDroite
                    distances += r.prochain!!.distance
                }
                reste += 8
            }
            reste -= l
        }
        println("rues=$rues distances=${distances.map { it.toInt() }}")
        assertEquals("$rues", 8, rues.toSet().size)
        assertTrue("$distances", distances.count { it >= 25 } >= 7)
    }
}
