package com.discolow.echo

import com.discolow.echo.data.Source
import com.discolow.echo.voice.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class ChantTest {
    /** Une voix de synthèse rudimentaire : des impulsions qui font sonner deux résonances, syllabe après syllabe. */
    private fun voice(hz: Float, syllables: Int, rate: Int, each: Float = 0.25f): FloatArray {
        val n = (rate * (syllables * each + 0.2f)).toInt(); val x = FloatArray(n); var t = 0.1f
        while (t < 0.1f + syllables * each) {
            val at = (t - 0.1f) / each % 1f
            if (at < 0.75f) { val loud = sin(PI * at / 0.75).toFloat().pow(0.5f); val s = (t * rate).toInt(); for (i in 0 until rate / 40) if (s + i < n) x[s + i] += loud * (0.4f * exp(-i * 400f / rate) * sin(2 * PI * 700 * i / rate) + 0.2f * exp(-i * 500f / rate) * sin(2 * PI * 1900 * i / rate)).toFloat() }
            t += 1 / hz
        }
        return x
    }

    @Test fun trouveLaHauteur() {
        for (hz in listOf(95f, 130f, 220f, 330f)) { val f = Pitch.usual(Pitch.track(voice(hz, 4, 44160), 44160)); assertEquals("$hz", hz, f, hz * 0.02f) }
        assertEquals(0f, Pitch.usual(Pitch.track(FloatArray(20000), 44160)), 0f)
    }

    @Test fun trouveLesSyllabes() {
        val x = voice(140f, 6, 44160); val c = Singer.cores(x, 44160, Pitch.track(x, 44160), 6)
        for ((i, k) in c.withIndex()) assertEquals(0.1f + 0.25f * (i + 0.375f), (k.start + k.end) / 2, 0.05f)
    }

    @Test fun chanteJuste() {
        for (hz in listOf(110f, 210f)) {
            val x = voice(hz, 4, 44160); val notes = listOf(Note(0, 1f), Note(2, 1f), Note(4, 1f), Note(0, 1f)); val base = hz * 1.1f
            val y = Singer.sing(x, 44160, listOf(1, 1, 1, 1), notes, base, 0.6f).also { assertEquals(0.1f, it.lead, 0.06f) }.sound; val f = Pitch.track(y, 44160)
            for ((i, n) in notes.withIndex()) {
                val a = ((0.1f + i * 0.6f + 0.15f) / Pitch.HOP).toInt(); val heard = f.slice(a..a + 40).filter { it > 0 }.sorted()
                assertTrue("note $i", heard.size > 20); assertEquals("note $i", 0f, 12 * ln(heard[heard.size / 2] / (base * 2f.pow(n.step / 12f))) / ln(2f), 0.35f)
            }
        }
    }

    @Test fun lesTons() {
        val tones = Tones(java.io.File("src/main/assets/tons.bin").inputStream()); val r = kotlin.random.Random(3)
        val plain = List(192) { r.nextFloat() - 0.5f }; val angry = plain.map { it + 0.2f * (r.nextFloat() - 0.5f) }; val other = List(192) { r.nextFloat() - 0.5f }
        assertNull(tones.mood(Tone.PLAIN, plain).push)
        for (t in Tone.entries) for (own in listOf(null, angry)) { val m = tones.mood(t, plain, own, 1.4f); assertEquals(t.id, Prints.size(plain), Prints.size(m.print.asList()), 0.01f); assertTrue(t.id, Prints.likeness(plain, m.print.asList()) > 0.75f); if (t != Tone.PLAIN) assertTrue(m.push != null) }
        // L'enregistrement d'une autre personne ne donne pas de ton.
        val s = listOf(Source("a", 9f, listOf(angry, other), "colere"), Source("b", 9f, listOf(other), "triste"))
        assertTrue(Prints.likeness(Tones.own(s, "colere", plain)!!, angry) > 0.999f); assertNull(Tones.own(s, "triste", plain)); assertNull(Tones.own(s, "joie", plain))
        // Une voix enregistrée avec la version précédente se relit.
        val old = kotlinx.serialization.json.Json.decodeFromString<Source>("""{"name":"x","seconds":3.0,"prints":[[1.0]]}"""); assertNull(old.tone); assertEquals(0f, old.pitch, 0f)
    }

    @Test fun lesChansonsTombentJuste() {
        for (s in Song.all) for (l in s.langs) for (v in s.verses(l)) assertEquals("${s.name}, $l : ${v.text}", v.notes.size, v.takes.sum())
        assertEquals("Frère Jacques, Frère Jacques,", Song["jacques"].verses("fr")[0].text)
        for ((t, n) in listOf("Bonjour tout le monde" to 5, "la petite maison" to 5, "je t'aime" to 2, "été" to 2, "une chanson pour toi" to 5)) assertEquals(t, n, Song.syllables(t, "fr"))
        assertEquals(6, Song.syllables("Hello my dear old friend", "en")); assertEquals(5, Song.syllables("こんにちは", "ja"))
        // D'autres paroles, plus longues ou plus courtes que l'air.
        for (t in listOf("Oui", "Bonjour tout le monde et bienvenue chez moi ce soir")) { val v = Song["lune"].verses("fr", t).single(); assertTrue(Singer.share(v.notes, v.takes).all { it.isNotEmpty() }) }
    }
}
