package com.discolow.conteur

import com.discolow.conteur.text.Tone
import com.discolow.conteur.tts.NaturalVoice
import com.discolow.conteur.tts.VoiceWords
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Les voix naturelles, avec les vrais fichiers : VOIX=dossier (ceux de la release conteur-voix-1). Sans eux, rien n'est essayé. */
class VoixNaturelleTest {
    private val dir = System.getenv("VOIX")?.let(::File)

    @Test fun `découpage en jetons identique à l'original`() {
        assumeTrue(dir != null)
        val w = VoiceWords(File(dir, "tokenizer.json").readText())
        for ((s, ids) in listOf(
            "La nuit tombait quand le quatre-quatre s'arrêta enfin devant le phare." to intArrayOf(6889, 2090, 285, 3151, 71, 1030, 4440, 568, 358, 309, 269, 18, 332, 309, 269, 267, 12, 2878, 755, 1456, 447, 6100, 3948, 453, 568, 281, 275, 269, 19),
            "Hein ?!  Non... « Où ça, monsieur ? »" to intArrayOf(1766, 266, 2897, 6, 226, 6102, 396, 813, 110, 445, 2382, 1842, 7323, 1375, 428, 426, 2897, 813, 125),
            "l'œil\nnoir 12345 été…" to intArrayOf(81, 12, 135, 247, 392, 456, 383, 226, 3586, 24, 25, 26, 3764, 390, 317),
            " a" to intArrayOf(264))) assertArrayEquals(s, ids, w.encode(s))
    }

    @Test fun `parle, s'arrête à temps, et vite`() {
        assumeTrue(dir != null)
        NaturalVoice(dir!!, File("src/main/assets/voix-naturelles.bin").readBytes(), File("src/main/assets/tons-naturels.bin").readBytes()).use { v ->
            var spent = 0f; var sound = 0f
            for ((i, t) in listOf("Viens", "Non.", "soupira Taylor.", "Oui, bien sûr, je comprends,", "Laisse tomber", "Je ne sais pas.", "Tu es sûr que c'est ici ? demanda Jeanne à voix basse.", "La nuit tombait quand le quatre-quatre s'arrêta enfin devant le phare. Personne n'en descendit.").withIndex()) for (id in listOf(8, i)) {
                val t0 = System.nanoTime()
                val y = v.say(t, id, 1f)
                val s = y.size / NaturalVoice.RATE.toFloat(); val want = 0.5f + t.length / 16f
                spent += (System.nanoTime() - t0) / 1e9f; sound += s
                val loud = kotlin.math.sqrt(y.sumOf { (it * it).toDouble() } / y.size)
                println("voix $id : %.1f s pour %.1f attendues, volume %.3f".format(s, want, loud))
                assertTrue("durée de « $t » : $s", s in want * 0.5f..want * 1.6f + 1f)
                // La fin n'est pas coupée : le son s'éteint.
                assertTrue("fin de « $t » voix $id", y.takeLast(1700).maxOf { kotlin.math.abs(it) } < 0.35f * y.maxOf { kotlin.math.abs(it) })
                assertTrue("volume de « $t » : $loud", loud > 0.01)
                System.getenv("ECOUTE")?.let { d -> save(File(d, "${"%02d".format(i)}-$id.wav"), y) }
            }
            println("VITESSE %.2f s de calcul par seconde de voix".format(spent / sound))
        }
    }

    /** Le chuchotement n'a presque plus de vibration dans les graves ; le cri est plus fort que le murmure. */
    @Test fun `le ton s'entend`() {
        assumeTrue(dir != null)
        NaturalVoice(dir!!, File("src/main/assets/voix-naturelles.bin").readBytes(), File("src/main/assets/tons-naturels.bin").readBytes()).use { v ->
            val y = (Tone.entries + null).associateWith { t -> v.say("Attends-moi, je viens avec toi.", 14, t?.speed ?: 1f, t).also { y -> System.getenv("ECOUTE")?.let { d -> save(File(d, "ton-${t ?: "NEUTRE"}.wav"), y) } } }
            // Part des graves : passe-bas à environ 300 Hz.
            fun low(x: FloatArray): Double { var l = 0.0; var a = 0.0; var b = 0.0; for (s in x) { l += 0.042 * (s - l); a += l * l; b += (s * s).toDouble() }; return a / b }
            fun loud(x: FloatArray) = kotlin.math.sqrt(x.sumOf { (it * it).toDouble() } / x.size)
            for ((t, x) in y) println("ton $t : %.1f s, volume %.3f, graves %.2f".format(x.size / 44160f, loud(x), low(x)))
            assertTrue(low(y.getValue(Tone.WHISPER)) < 0.5 * low(y.getValue(null)))
            assertTrue(loud(y.getValue(Tone.SHOUT)) > 1.5 * loud(y.getValue(Tone.SOFT)))
        }
    }

    /** Un mot seul est ce que le modèle réussit le moins bien : il doit s'arrêter, quelle que soit la voix. */
    @Test fun `mots seuls`() {
        assumeTrue(dir != null)
        NaturalVoice(dir!!, File("src/main/assets/voix-naturelles.bin").readBytes(), File("src/main/assets/tons-naturels.bin").readBytes()).use { v ->
            for ((i, t) in listOf("Non.", "Oui.", "Ah !", "Quoi ?", "Merci.", "Non !", "Hein ?", "Marc !", "Bon.", "Où ?").withIndex()) for (id in listOf(8, i, 29 - i)) {
                val s = v.say(t, id, if (id == i) 1.4f else 0.9f).also { y -> System.getenv("ECOUTE")?.let { d -> save(File(d, "mot-$i-$id.wav"), y) } }.size / NaturalVoice.RATE.toFloat()
                assertTrue("« $t » voix $id : $s s", s in 0.2f..2f)
            }
        }
    }

    private fun save(f: File, y: FloatArray) {
        val b = ByteBuffer.allocate(44 + y.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + y.size * 2).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(NaturalVoice.RATE).putInt(NaturalVoice.RATE * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(y.size * 2)
        for (v in y) b.putShort((v * 32767).toInt().toShort())
        f.writeBytes(b.array())
    }
}
