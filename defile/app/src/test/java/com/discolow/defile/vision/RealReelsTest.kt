package com.discolow.defile.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Vraie capture vidéo d'Instagram Reels (2,5 images par seconde), dans `test/resources/reels` :
 * `NNN.jpg` (écran réduit à 180 px de large) et `barNNN.png` (bande du bas en pleine résolution, avec
 * la barre de progression : ligne fine claire au-dessus du champ « Ajoutez un commentaire »).
 *
 * Images 1-4 : on déplace la barre jusqu'au bout ; 5-12 : fin du Reel (barre de 89 % à 99 %) ;
 * 13-14 : le Reel recommence au début ; 15-18 : on est passé au Reel suivant.
 */
class RealReelsTest {

    private fun bar(i: Int) = loadImage("/reels/bar%03d.png".format(i))

    private fun fraction(i: Int) = BarScanner.scan(bar(i)).map { it.second }.maxOrNull()

    @Test
    fun barIsReadOnEveryFrame() {
        val expected = mapOf(5 to 528, 6 to 537, 7 to 544, 8 to 553, 9 to 562, 10 to 570, 11 to 578, 12 to 587)
        for ((i, px) in expected) assertEquals("image $i", px / 591f, fraction(i) ?: -1f, 0.015f)
        for (i in 15..18) assertNull("image $i", fraction(i))
    }

    @Test
    fun endIsAnnouncedWhenTheReelRestarts() {
        val tr = ProgressTracker()
        var swipeAt: Long? = null
        for (i in 5..18) {
            val t = i * 400L
            when (val ev = tr.feed(t, BarScanner.scan(bar(i)))) {
                is ProgressTracker.Event.Ended -> if (swipeAt == null) swipeAt = t
                is ProgressTracker.Event.Progress -> {
                    val eta = ev.etaMs
                    if (eta != null && eta <= 1200 && swipeAt == null) swipeAt = t + eta + 250
                }
                null -> {}
            }
        }
        assertNotNull("fin jamais annoncée", swipeAt)
        // Le Reel recommence entre l'image 12 (4,8 s) et l'image 13 (5,2 s).
        assertTrue("passage à $swipeAt ms", swipeAt!! in 4_400L..5_800L)
    }
}
