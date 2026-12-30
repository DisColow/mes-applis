package com.discolow.priorite

import com.discolow.priorite.coeur.Juge
import com.discolow.priorite.coeur.Morceau
import com.discolow.priorite.coeur.Niveau
import com.discolow.priorite.coeur.Noeud
import com.discolow.priorite.coeur.Reseau
import com.discolow.priorite.coeur.Troncon
import com.discolow.priorite.coeur.Verdict
import com.discolow.priorite.donnees.LecteurOsm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Un croisement en croix : 1 = sud (moi), 2 = est (droite), 3 = nord, 4 = ouest, 0 = centre.
 * Les branches font 100 m, avec un point à 10 m du centre (11 à 14) pour y poser feux et panneaux.
 */
class JugeTest {
    private fun croix(
        moi: Map<String, String> = emptyMap(),
        droite: Map<String, String>? = emptyMap(),
        gauche: Map<String, String>? = emptyMap(),
        nord: Map<String, String>? = moi,
        points: Map<Long, Map<String, String>> = emptyMap(),
    ): Verdict? {
        val m = 1 / 111_195.0
        fun p(id: Long, x: Double, y: Double) = LecteurOsm.noeud(id, y * m, x * m, points[id].orEmpty())
        val noeuds: List<Noeud> = listOf(
            p(0, 0.0, 0.0), p(1, 0.0, -100.0), p(11, 0.0, -10.0), p(2, 100.0, 0.0), p(12, 10.0, 0.0),
            p(3, 0.0, 100.0), p(13, 0.0, 10.0), p(4, -100.0, 0.0), p(14, -10.0, 0.0),
        )
        fun voie(id: Long, tags: Map<String, String>?) =
            tags?.let { LecteurOsm.voie(id, longArrayOf(id, id + 10, 0), mapOf("highway" to "residential") + it) }
        val voies = listOfNotNull(voie(1, moi), voie(2, droite), voie(3, nord), voie(4, gauche))
        return Juge.examiner(Reseau(listOf(Morceau(noeuds, voies))), Troncon(voies[0], 1, 2))
    }

    private val secondaire = mapOf("highway" to "secondary")

    @Test fun deuxRuesSansPanneau() {
        val v = croix(droite = mapOf("name" to "Rue de Droite"))
        assertEquals(Niveau.PROBABLE, v!!.niveau)
        assertEquals("Rue de Droite", v.rueDroite)
        assertFalse(v.velo)
        assertEquals(90f, v.branches.single { it.prioritaire }.angle, 1f)
    }

    @Test fun rueAGaucheSeulement() = assertNull(croix(droite = null))

    @Test fun finDeRue() = assertNotNull(croix(nord = null))

    @Test fun rueDeDroiteQuiSEloigne() = assertNull(croix(droite = mapOf("oneway" to "-1")))

    @Test fun rueDeDroiteQuiArrive() = assertNotNull(croix(droite = mapOf("oneway" to "yes")))

    @Test fun veloAContresens() {
        val v = croix(droite = mapOf("oneway" to "-1", "oneway:bicycle" to "no"))
        assertTrue(v!!.velo)
        assertEquals(Niveau.POSSIBLE, v.niveau)
    }

    @Test fun feuSurMonApproche() = assertNull(
        croix(points = mapOf(11L to mapOf("highway" to "traffic_signals", "traffic_signals:direction" to "forward"))),
    )

    @Test fun feuPourLAutreSens() = assertNotNull(
        croix(points = mapOf(11L to mapOf("highway" to "traffic_signals", "traffic_signals:direction" to "backward"))),
    )

    @Test fun feuAuCentre() = assertNull(croix(points = mapOf(0L to mapOf("highway" to "traffic_signals"))))

    @Test fun ceuxDeDroiteOntUnStop() =
        assertNull(croix(points = mapOf(12L to mapOf("highway" to "stop", "direction" to "forward"))))

    @Test fun jAiUnCedezLePassage() = assertNull(croix(points = mapOf(11L to mapOf("highway" to "give_way"))))

    @Test fun ceuxDeGaucheOntUnStop() = assertNotNull(croix(points = mapOf(14L to mapOf("highway" to "stop"))))

    @Test fun rondPoint() = assertNull(croix(droite = mapOf("junction" to "roundabout")))

    @Test fun routePrioritaire() = assertNull(croix(moi = mapOf("priority_road" to "designated")))

    @Test fun sortieDeParkingOuPrivee() {
        assertNull(croix(droite = mapOf("highway" to "service", "service" to "driveway")))
        assertNull(croix(droite = mapOf("access" to "private")))
        assertNotNull(croix(droite = mapOf("access" to "no", "motor_vehicle" to "yes")))
    }

    @Test fun petiteRueSurGrandAxe() {
        assertEquals(Niveau.PEU_PROBABLE, croix(moi = secondaire)!!.niveau)
        assertEquals(Niveau.POSSIBLE, croix(moi = secondaire + ("maxspeed" to "30"))!!.niveau)
    }

    @Test fun panneauPrioriteADroiteAnnoncee() = assertEquals(
        Niveau.PROBABLE,
        croix(moi = secondaire, points = mapOf(11L to mapOf("traffic_sign" to "FR:AB1")))!!.niveau,
    )

    @Test fun panneauJeSuisPrioritaire() =
        assertNull(croix(points = mapOf(11L to mapOf("traffic_sign" to "FR:AB2"))))
}
