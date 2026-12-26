package com.discolow.echo

import com.discolow.echo.audio.Sound
import com.discolow.echo.data.Langs
import com.discolow.echo.data.Source
import com.discolow.echo.voice.Numbers
import com.discolow.echo.voice.Prints
import com.discolow.echo.voice.Script
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class SonTest {
    private fun tone(hz: Double, rate: Int, seconds: Double, loud: Float = 0.5f) = FloatArray((rate * seconds).toInt()) { (loud * sin(2 * PI * hz * it / rate)).toFloat() }

    @Test fun reechantillonne() {
        for ((from, to) in listOf(44100 to 16000, 48000 to 16000, 8000 to 16000, 44160 to 44100, 22050 to 16000, 16000 to 16000)) {
            val y = Sound.resample(tone(440.0, from, 1.0), from, to); val want = tone(440.0, to, 1.0)
            assertEquals("$from vers $to", to.toDouble(), y.size.toDouble(), 2.0)
            for (i in 200 until to - 200) assertEquals("$from vers $to, $i", want[i], y[i], 0.004f)
        }
        // Un son trop aigu pour 16 000 Hz disparaît au lieu de se replier en sifflement.
        assertTrue(Sound.rms(Sound.resample(tone(10_000.0, 44100, 1.0), 44100, 16000), 400, 15600) < 0.002f)
    }

    @Test fun gardeLaVoixPasLeSilence() {
        val r = 16000; val dice = Random(1)
        val x = FloatArray(r * 10) { val s = it / r; (if (s in 2..4 || s in 7..8) 0.3f * sin(2 * PI * 200 * it / r).toFloat() else 0f) + 0.002f * (dice.nextFloat() - 0.5f) }
        val s = Sound.speech(x, r)
        assertEquals(5.6f, s.sound.size / r.toFloat(), 0.5f); assertTrue(s.clean > 35); assertFalse(s.clipped)
        assertEquals(0, Sound.speech(FloatArray(r * 3), r).sound.size)
        assertEquals(listOf(1, 1, 2, 5), listOf(2, 7, 11, 30).map { Sound.pieces(FloatArray(r * it), r).size })
    }

    @Test fun garderLaVoixLaPlusPresente() {
        val dice = Random(3)
        fun someone() = FloatArray(192) { dice.nextFloat() - 0.5f }
        fun like(p: FloatArray) = p.map { it + 0.25f * (dice.nextFloat() - 0.5f) }
        val me = someone(); val other = someone()
        val r = Prints.blend(listOf(Source("moi", 12f, List(3) { like(me) }), Source("entretien", 12f, listOf(like(me), like(other), like(other)))))
        assertEquals(1f, r.shares[0], 0f); assertEquals(1 / 3f, r.shares[1], 0.01f)
        assertTrue(Prints.likeness(r.print, me.toList()) > 0.98f); assertTrue(abs(Prints.likeness(r.print, other.toList())) < 0.4f)
    }

    @Test fun nombresEnLettres() {
        fun check(lang: String, text: String, want: String) = assertEquals(want, Numbers.spell(text, lang))
        check("fr", "J'ai 21 ans et 3,5 kilos en trop.", "J'ai vingt-et-un ans et trois virgule cinq kilos en trop.")
        check("fr", "Rendez-vous à 14h30, ou à 9 h.", "Rendez-vous à quatorze heures trente, ou à neuf heures.")
        check("fr", "Ça coûte 1 250 €, soit 20 % de moins.", "Ça coûte mille deux cent cinquante euros, soit vingt pour cent de moins.")
        check("fr", "Le 06 12", "Le zéro six douze")
        check("en", "It costs $1,250 in 1998.", "It costs one thousand two hundred fifty dollars in nineteen ninety-eight.")
        check("de", "Um 14:30 Uhr", "Um vierzehn dreißig Uhr")
        check("ja", "3時", "三時")
        check("te", "3", "3")
        // Aucune langue ne laisse de chiffres, sauf celles qu'ICU ne connaît pas.
        for (l in Langs.ALL) { val s = Numbers.spell("1 27 340 2024", l.code); println("${l.code} $s"); assertEquals(l.code, l.code in setOf("bn", "te", "mr", "gu", "kn", "ml", "pa", "or", "ur"), s.any { it.isDigit() }) }
    }

    @Test fun decoupage() {
        val fr = Langs["fr"]
        assertEquals(listOf("Bonjour. Ça va ?"), Script.lines("Bonjour. Ça va ?", fr).map { it.text })
        assertEquals(0, Script.lines(" \n … \n", fr).size)
        val long = List(40) { "Voici une phrase tout à fait ordinaire numéro $it, avec une virgule au milieu." }.joinToString(" ")
        val lines = Script.lines(long, fr)
        assertTrue(lines.all { Script.seconds(it.text, fr) <= 11.01f }); assertTrue(lines.all { it.text.endsWith(".") }); assertTrue(lines.size in 15..40)
        // Une phrase sans ponctuation, dans une langue avec et sans espaces.
        assertTrue(Script.lines("mot ".repeat(200), fr).all { Script.seconds(it.text, fr) <= 11.01f })
        val th = Langs["th"]; assertTrue(Script.lines(th.sample.repeat(10), th).all { Script.seconds(it.text, th) <= 11.01f })
    }

    @Test fun languesCompletes() {
        assertEquals(43, Langs.ALL.map { it.code }.toSet().size)
        for (l in Langs.ALL) { assertTrue(l.code, l.rate in 6f..29.2f); assertTrue(l.sample.isNotBlank()) }
    }

    @Test fun partageLeTempsDEcoute() {
        assertEquals(listOf(240, 10), Sound.share(listOf(240, 10), 300))
        assertEquals(listOf(270, 30), Sound.share(listOf(400, 30), 300))
        assertEquals(listOf(140, 20, 140), Sound.share(listOf(500, 20, 500), 300))
    }

    @Test fun vitesseGardeLaHauteur() {
        val rate = 44100; val x = FloatArray(rate * 2) { 0.5f * kotlin.math.sin(2 * Math.PI * 180 * it / rate).toFloat() }
        for (by in listOf(0.79f, 1.4f)) {
            val y = Sound.stretch(x, by, rate)
            assertEquals(2 / by, y.size / rate.toFloat(), 0.01f)
            val mid = y.copyOfRange(rate / 4, rate * 5 / 4)
            assertEquals(180f, (1 until mid.size).count { mid[it - 1] < 0 && mid[it] >= 0 }.toFloat(), 3f)
            assertTrue(mid.asList().chunked(rate / 50).all { c -> c.max() in 0.42f..0.55f })
        }
        assertSame(x, Sound.stretch(x, 1f, rate))
    }
}
