package com.discolow.defile.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Vraie capture vidéo de YouTube Shorts (2,5 images par seconde, soit une toutes les 400 ms comme
 * le service), dans `test/resources/shorts` :
 * - `NNN.jpg` : l'écran entier réduit à 180 px de large (comme pour l'empreinte du service) ;
 * - `barNNN.png` : la bande du bas en pleine résolution, avec la barre de progression rouge / grise.
 *
 * Images 1-5 : un premier Short (barre vers 28 %) ; 6 : on glisse au suivant ; 7-9 : début du
 * deuxième ; 10 : on déplace la barre presque au bout ; 11-27 : fin de la vidéo (barre de 94 % à
 * 100 %) ; 28-32 : la vidéo recommence au début.
 */
class RealShortsTest {

    private fun load(name: String) = loadImage("/shorts/$name")

    private fun bar(i: Int) = load("bar%03d.png".format(i))
    private fun frame(i: Int) = load("%03d.jpg".format(i))

    /** Fraction lue sur la barre, ou null si aucune barre. */
    private fun fraction(i: Int) = BarScanner.scan(bar(i)).map { it.second }.maxOrNull()

    @Test
    fun barIsReadOnEveryFrame() {
        for (i in 1..5) assertEquals("image $i", 0.28f, fraction(i) ?: -1f, 0.02f)
        for (i in 11..26) assertEquals("image $i", 0.95f, fraction(i) ?: -1f, 0.05f)
        // Au tout début de la vidéo, la partie rouge est trop courte pour être reconnue.
        for (i in 28..32) assertNull("image $i", fraction(i))
    }

    @Test
    fun endIsAnnouncedWhenTheBarReachesTheEnd() {
        val tr = ProgressTracker()
        var swipeAt: Long? = null
        var reason = ""
        for (i in 11..32) {
            val t = i * 400L
            val c = BarScanner.scan(bar(i)).map { (y, f) -> (y + 1100) to f }
            when (val ev = tr.feed(t, c)) {
                is ProgressTracker.Event.Ended -> if (swipeAt == null) { swipeAt = t; reason = "fin" }
                is ProgressTracker.Event.Progress -> {
                    val eta = ev.etaMs
                    if (eta != null && eta <= 1200 && swipeAt == null) { swipeAt = t + eta + 250; reason = "eta" }
                }
                null -> {}
            }
        }
        assertNotNull("fin jamais annoncée", swipeAt)
        // La vidéo recommence entre l'image 27 (10,8 s) et l'image 28 (11,2 s).
        assertTrue("passage à ${swipeAt} ms ($reason)", swipeAt!! in 10_000L..12_400L)
    }

    @Test
    fun barIsNotFollowedTooEarly() {
        val tr = ProgressTracker()
        for (i in 11..24) {
            val ev = tr.feed(i * 400L, BarScanner.scan(bar(i)))
            assertTrue("image $i : $ev", ev !is ProgressTracker.Event.Ended)
            if (ev is ProgressTracker.Event.Progress) {
                val eta = ev.etaMs
                assertTrue("image $i : fin annoncée trop tôt ($eta)", eta == null || eta > 1200)
            }
        }
    }

    /** La fin du deuxième Short (images 11 à 27), jouée deux fois de suite comme une boucle. */
    @Test
    fun loopOfALetterboxedShortIsFound() {
        val seq = (11..27).toList()
        val d = LoopDetector()
        var found: Int? = null
        for ((k, i) in (seq + seq).withIndex()) {
            if (d.feed(k * 400L, Fingerprint.of(frame(i)))) { found = k; break }
        }
        assertNotNull("boucle non repérée", found)
        assertTrue("repérée à l'image ${found}", found!! in seq.size..seq.size + 5)
    }

    @Test
    fun noLoopWhileTheVideoPlaysOnce() {
        val d = LoopDetector()
        for ((k, i) in (7..27).withIndex()) {
            assertTrue("image $i", !d.feed(k * 400L, Fingerprint.of(frame(i))))
        }
    }
}
