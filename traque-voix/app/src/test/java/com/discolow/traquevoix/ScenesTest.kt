package com.discolow.traquevoix

import com.discolow.traquevoix.audio.*
import com.discolow.traquevoix.data.*
import com.discolow.traquevoix.ia.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Toute la chaîne, sur PC, avec les vrais modèles. Mesure sur des scènes préparées : TRAQUE_SCENES=dossier (voir outils/scenes.py). */
class ScenesTest {
    private val models by lazy { Models { File("modeles/$it").readBytes() } }

    /** WAV 16 bits à 44 100 Hz, une ou deux voies. */
    private fun wav(f: File): Pair<FloatArray, FloatArray> { val b = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN); val c = b.getShort(22).toInt(); assertEquals(44_100, b.getInt(24)); b.position(44)
        val n = b.remaining() / 2 / c; val l = FloatArray(n); val r = FloatArray(n); for (i in 0 until n) { l[i] = b.getShort() / 32768f; r[i] = if (c == 2) b.getShort() / 32768f else l[i] }; return l to r }

    private fun listen(f: File, out: File? = null): Heard { val (l, r) = wav(f); val low = File.createTempFile("bas", ".pcm"); val all = out?.let { Pcm(it, true) }; val s = Separator(models); val down = Resampler(44_100, 16_000)
        try { Pcm(low, true).use { p -> val put = { x: FloatArray -> all?.add(x); p.add(down.push(x)) }; s.push(l, r, put); s.finish(put); p.add(down.push(FloatArray(0), true)); assertTrue(kotlin.math.abs(p.size - l.size * 16_000L / 44_100) < 3) }; return Pcm(low).use { Voices.listen(models, it) {} } } finally { low.delete(); all?.close() } }

    @Test fun silence() { val f = File.createTempFile("muet", ".wav"); Files.wav(FloatArray(44_100 * 13), f); val h = listen(f); assertTrue(h.passages.isEmpty() && h.voices.isEmpty()); f.delete() }

    @Test fun scenes() {
        val dir = System.getenv("TRAQUE_SCENES")?.let(::File); assumeTrue(dir != null)
        val sum = HashMap<String, MutableList<FloatArray>>()
        for (k in System.getenv("TRAQUE_NUMEROS").split(",")) {
            fun samples(kind: String) = listen(File(dir, "${k}_extrait_$kind.wav")).voices.maxBy { it.seconds }.let { Sample(kind, kind, it.seconds, it.print) }
            val p = samples("parle"); val c = samples("chante"); val t = System.currentTimeMillis()
            val h = listen(File(dir, "${k}_mix.wav"), File(dir, "${k}_kotlin.pcm")); val took = (System.currentTimeMillis() - t) / 1000f
            val truth = File(dir, "$k.verite").readText().trim(); val n = truth.length
            val m = Media("m", "", "", true, null, n / 10f, emptyList(), h.voices.map { Group(it.print, it.seconds) }, h.passages.map { Turn(it.start, it.end, it.voice, it.print, it.shared) })
            for ((name, s) in listOf("parlé" to listOf(p), "chanté" to listOf(c), "les deux" to listOf(p, c))) {
                val hunt = Hunt("h", "", "p", 0, listOf(m)); val j = Judge.judge(hunt, m, Person("p", "", 0, s)); val yes = BooleanArray(n); val ask = BooleanArray(n)
                for (x in j) for (i in (x.turn.start * 10).toInt() until minOf(n, (x.turn.end * 10).toInt() + 1)) { if (x.level == Level.YES) yes[i] = true; if (x.level == Level.MAYBE) ask[i] = true }
                val mine = (0 until n).filter { truth[it] == 'X' }; val other = (0 until n).filter { truth[it] == 'o' }
                val good = mine.count { yes[it] }; sum.getOrPut(name) { ArrayList() } += floatArrayOf(good / maxOf(1f, (good + other.count { yes[it] }).toFloat()), good / mine.size.toFloat(), mine.count { yes[it] || ask[it] } / mine.size.toFloat(), other.count { ask[it] } / other.size.toFloat())
            }
            println("scène $k : ${h.voices.size} voix, ${h.passages.size} passages, ${"%.2f".format(took / (n / 10f))} fois la durée | " + sum.map { (a, b) -> "$a " + b.last().joinToString(" ") { "%.2f".format(it) } }.joinToString(" | "))
        }
        for ((a, b) in sum) println("MOYENNE extrait $a : précision %.2f, retrouvé %.2f, retrouvé ou à vérifier %.2f, autres voix à vérifier %.2f".format(*Array(4) { i -> b.map { it[i] }.average() }))
    }
}
