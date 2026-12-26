package com.discolow.traquevoix.ia

import com.discolow.traquevoix.audio.Pcm
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.sqrt

/** Une voix trouvée dans un fichier. */
class Found(val print: FloatArray, val seconds: Float)
/** Un passage : de [start] à [end] secondes, dit ou chanté par la voix [voice]. [shared] : la part où une autre voix se superpose. */
class Passage(val start: Float, val end: Float, val voice: Int, val print: FloatArray, val shared: Float)
class Heard(val voices: List<Found>, val passages: List<Passage>, /** Volume de la voix isolée, 59 fois par seconde. */ val volume: FloatArray)

/** Découpe une voix isolée en passages, et regroupe ceux d'une même personne. */
object Voices {
    const val RATE = 16_000
    /** Pas de temps du modèle : 270 échantillons, soit 17 ms. */
    const val STEP = 270; private const val WINDOW = 160_000; private const val HOP = 80_000; private const val OFFSET = 360
    const val PER_SECOND = RATE / STEP.toFloat()
    /** En dessous, deux groupes de passages ne sont pas réunis. */
    private const val SAME = 0.5f
    /** Un passage change de voix si une autre lui ressemble plus, avec cette marge. */
    private const val CLOSER = 0.1f

    private class Bit(val window: Int, val on: BooleanArray, val print: FloatArray?, val seconds: Float)

    fun listen(m: Models, sound: Pcm, progress: (Float) -> Unit): Heard {
        val volume = volume(sound); val active = active(volume)
        val windows = if (sound.size > WINDOW) ceil((sound.size - WINDOW) / HOP.toDouble()).toInt() + 1 else 1
        val bits = ArrayList<Bit>()
        for (k in 0 until windows) { cut(m, sound, active, k, bits); progress(0.7f * (k + 1) / windows) }
        return recheck(m, sound, gather(bits, volume.size, windows, volume)) { progress(0.7f + 0.3f * it) }
    }

    /**
     * Le modèle confond parfois deux personnes d'une même fenêtre, et un court passage de l'une hérite alors de l'empreinte de l'autre.
     * Chaque passage est donc réécouté seul, et rendu à la voix dont il est nettement plus proche.
     */
    private fun recheck(m: Models, sound: Pcm, h: Heard, progress: (Float) -> Unit): Heard {
        val heard = h.passages.mapIndexed { i, p ->
            progress((i + 1f) / h.passages.size)
            if (p.end - p.start < 1f || p.shared > 0.3f) return@mapIndexed p
            val from = (p.start * RATE).toLong(); val size = ((p.end - p.start) * RATE).toInt(); val k = maxOf(1, size / (6 * RATE)); val sum = FloatArray(p.print.size)
            for (part in 0 until k) m.print(sound.read(from + size / k * part, size / k)).forEachIndexed { j, z -> sum[j] += z }
            val own = Models.unit(sum); val near = h.voices.map { Models.likeness(own, it.print) }; val best = near.indices.maxBy { near[it] }
            Passage(p.start, p.end, if (near[best] > near[p.voice] + CLOSER) best else p.voice, own, p.shared)
        }
        val kept = h.voices.indices.filter { v -> heard.any { it.voice == v } }
        return Heard(kept.map { v -> Found(h.voices[v].print, heard.filter { it.voice == v }.sumOf { (it.end - it.start).toDouble() }.toFloat()) },
            heard.map { Passage(it.start, it.end, kept.indexOf(it.voice), it.print, it.shared) }, h.volume)
    }

    private fun volume(s: Pcm): FloatArray {
        val out = FloatArray((s.size / STEP).toInt()); var k = 0
        while (k < out.size) { val n = minOf(4000, out.size - k); val x = s.read(k.toLong() * STEP, n * STEP); for (i in 0 until n) { var e = 0f; for (j in i * STEP until (i + 1) * STEP) e += x[j] * x[j]; out[k + i] = sqrt(e / STEP) }; k += n }
        return out
    }

    /** Les instants où il y a de la voix. La musique étant retirée, le volume suffit à le dire. */
    fun active(v: FloatArray): BooleanArray {
        val r = FloatArray(v.size) { i -> ((if (i > 0) v[i - 1] else 0f) + v[i] + (if (i + 1 < v.size) v[i + 1] else 0f)) / 3 }
        val heard = r.filter { it > 1e-4f }.sorted(); val loud = if (heard.isEmpty()) 1f else heard[(heard.size * 9L / 10).toInt().coerceAtMost(heard.size - 1)]
        val limit = maxOf(loud * 10f.pow(-26 / 20f), 1.5e-3f)
        val a = BooleanArray(v.size); for (i in r.indices) if (r[i] > limit) for (j in maxOf(0, i - 4)..minOf(v.size - 1, i + 4)) a[j] = true
        for ((s, e) in runs(BooleanArray(a.size) { !a[it] })) if (e - s < 18 && s > 0 && e < a.size) a.fill(true, s, e)
        for ((s, e) in runs(a)) if (e - s < 14) a.fill(false, s, e)
        return a
    }

    fun runs(a: BooleanArray): List<Pair<Int, Int>> { val out = ArrayList<Pair<Int, Int>>(); var s = -1; for (i in 0..a.size) { val on = i < a.size && a[i]; if (on && s < 0) s = i; if (!on && s >= 0) { out += s to i; s = -1 } }; return out }

    private fun first(k: Int) = Math.round((k.toLong() * HOP + 495) / STEP.toFloat())

    private fun cut(m: Models, sound: Pcm, active: BooleanArray, k: Int, out: MutableList<Bit>) {
        val from = first(k); fun live(f: Int) = active.getOrElse(from + f) { false }
        val frames = WINDOW / STEP; if ((0 until frames).none { live(it) }) return
        val x = sound.read(k.toLong() * HOP, WINDOW); val who = m.speakers(x)
        val n = who.size; for (f in 0 until n) if (!live(f)) who[f] = 0
        // De la voix que le modèle n'attribue à personne : à la voix la plus proche si elle s'enchaîne, sinon à part (bit 3).
        val near = IntArray(n) { -1 }; var last = -1
        for (f in 0 until n) { if (who[f] != 0) last = f else if (!live(f)) last = -1; near[f] = last }
        last = -1; for (f in n - 1 downTo 0) { if (who[f] != 0) last = f else if (!live(f)) last = -1; if (last >= 0 && (near[f] < 0 || last - f < f - near[f])) near[f] = last }
        val given = who.copyOf()
        for (f in 0 until n) if (live(f) && given[f] == 0) who[f] = near[f].let { if (it >= 0 && abs(it - f) <= 36) Integer.lowestOneBit(given[it]) else 8 }
        for (b in 0..3) {
            val on = BooleanArray(n) { who[it] shr b and 1 == 1 }; if (on.count { it } * STEP < RATE / 4) continue
            var alone = 0; for (f in 0 until n) if (who[f] == 1 shl b) alone++
            var print: FloatArray? = null
            if (alone * STEP >= RATE / 2) {
                val y = FloatArray(alone * STEP); var p = 0
                for (f in 0 until n) if (who[f] == 1 shl b) { val a = OFFSET + f * STEP; val e = minOf(a + STEP, WINDOW); if (a < e) { x.copyInto(y, p, a, e); p += e - a } }
                print = m.print(y.copyOf(p))
            }
            out += Bit(k, on, print, alone * STEP / RATE.toFloat())
        }
    }

    private fun gather(bits: List<Bit>, frames: Int, windows: Int, volume: FloatArray): Heard {
        val (label, centers) = group(bits)
        // Vote des fenêtres, qui se recouvrent : le milieu d'une fenêtre compte plus que ses bords.
        val votes = Array(centers.size) { FloatArray(frames) }; val cover = FloatArray(frames); val count = FloatArray(frames)
        val n = bits.firstOrNull()?.on?.size ?: 0
        fun w(f: Int) = 0.1f + minOf(f, n - 1 - f) / (n / 2f)
        for (k in 0 until windows) for (f in 0 until n) { val t = first(k) + f; if (t < frames) cover[t] += w(f) }
        bits.forEachIndexed { i, b -> if (label[i] >= 0) for (f in 0 until n) if (b.on[f]) { val t = first(b.window) + f; if (t < frames) { votes[label[i]][t] += w(f); count[t] += w(f) } } }
        val on = Array(centers.size) { BooleanArray(frames) }; val crowd = IntArray(frames)
        for (t in 0 until frames) if (count[t] > 0) {
            val many = Math.round(count[t] / cover[t]).coerceIn(1, 3)
            for (c in centers.indices.filter { votes[it][t] > 0 }.sortedByDescending { votes[it][t] }.take(many)) { on[c][t] = true; crowd[t]++ }
        }
        val mine = Array(centers.size) { c -> bits.indices.filter { label[it] == c && bits[it].print != null } }
        val passages = ArrayList<Passage>()
        for (c in centers.indices) {
            for ((s, e) in runs(BooleanArray(frames) { !on[c][it] })) if (e - s < 21 && s > 0 && e < frames) on[c].fill(true, s, e)
            for ((s, e) in runs(on[c])) {
                if (e - s < 18) continue
                val sum = FloatArray(centers[c].size)
                for (i in mine[c]) { val b = bits[i]; val o = first(b.window); val shared = minOf(e, o + n) - maxOf(s, o); if (shared <= 0) continue
                    var k = 0; for (t in maxOf(s, o) until minOf(e, o + n)) if (b.on[t - o]) k++; for (j in sum.indices) sum[j] += b.print!![j] * k }
                passages += Passage(s / PER_SECOND, e / PER_SECOND, c, if (sum.any { it != 0f }) Models.unit(sum) else centers[c], (s until e).count { crowd[it] > 1 } / (e - s).toFloat())
            }
        }
        // Une voix sans passage assez long disparaît de la liste.
        val kept = centers.indices.filter { c -> passages.any { it.voice == c } }
        return Heard(kept.map { c -> Found(centers[c], passages.filter { it.voice == c }.sumOf { (it.end - it.start).toDouble() }.toFloat()) },
            passages.map { Passage(it.start, it.end, kept.indexOf(it.voice), it.print, it.shared) }.sortedBy { it.start }, volume)
    }

    /** Réunit de proche en proche les morceaux qui se ressemblent le plus. Rend le groupe de chaque morceau (-1 : trop court) et l'empreinte de chaque groupe. */
    private fun group(bits: List<Bit>): Pair<IntArray, List<FloatArray>> {
        val label = IntArray(bits.size) { -1 }
        val long = bits.indices.filter { bits[it].print != null && bits[it].seconds >= 1f }.ifEmpty { bits.indices.filter { bits[it].print != null } }
        if (long.isEmpty()) return label to emptyList()
        val n = long.size; val w = FloatArray(n) { minOf(bits[long[it]].seconds, 8f) }; val members = Array(n) { mutableListOf(it) }
        // Deux voix d'une même fenêtre sont en principe différentes.
        val near = Array(n) { a -> FloatArray(n) { b -> (Models.likeness(bits[long[a]].print!!, bits[long[b]].print!!) - if (bits[long[a]].window == bits[long[b]].window) 0.5f else 0f) * w[a] * w[b] } }
        val alive = BooleanArray(n) { true }; val best = IntArray(n) { -1 }; val top = FloatArray(n)
        fun seek(a: Int) { best[a] = -1; top[a] = -9f; for (b in 0 until n) if (b != a && alive[b]) { val v = near[a][b] / (w[a] * w[b]); if (v > top[a]) { top[a] = v; best[a] = b } } }
        for (a in 0 until n) seek(a)
        while (true) {
            var p = -1; for (a in 0 until n) if (alive[a] && best[a] >= 0 && (p < 0 || top[a] > top[p])) p = a
            if (p < 0 || top[p] < SAME) break
            val q = best[p]; alive[q] = false
            for (b in 0 until n) if (alive[b] && b != p) { near[p][b] += near[q][b]; near[b][p] = near[p][b] }
            w[p] += w[q]; members[p] += members[q]; seek(p)
            for (b in 0 until n) if (alive[b] && b != p) { if (best[b] == p || best[b] == q) seek(b) else { val v = near[b][p] / (w[b] * w[p]); if (v > top[b]) { top[b] = v; best[b] = p } } }
        }
        val groups = (0 until n).filter { alive[it] }
        val centers = groups.map { g -> val s = FloatArray(bits[long[0]].print!!.size); for (i in members[g]) { val b = bits[long[i]]; for (j in s.indices) s[j] += b.print!![j] * minOf(b.seconds, 8f) }; Models.unit(s) }
        groups.forEachIndexed { c, g -> for (i in members[g]) label[long[i]] = c }
        for (i in bits.indices) if (label[i] < 0) bits[i].print?.let { p -> label[i] = centers.indices.maxBy { Models.likeness(p, centers[it]) } }
        return label to centers
    }
}
