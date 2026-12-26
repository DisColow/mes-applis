package com.discolow.echo.voice

import com.discolow.echo.audio.Sound
import kotlin.math.*
import kotlin.random.Random

/** Une note : [step] demi-tons au-dessus de la note de repos de la chanson, pendant [beats] temps. */
class Note(val step: Int, val beats: Float)

/** Une ligne chantée. [lead] : l'instant de la première note, en secondes, après les consonnes qui la précèdent. */
class Sung(val sound: FloatArray, val lead: Float)

/**
 * Fait chanter une phrase déjà dite. Le modèle de voix ne sait que parler : chaque syllabe est donc retrouvée dans le son, puis
 * posée sur sa note en changeant sa hauteur et sa durée, période par période. Le timbre, lui, ne bouge pas.
 */
object Singer {
    /** [takes] : combien de notes prend chaque syllabe de la phrase. [base] : la note de repos, en hertz. [beat] : la durée d'un temps, en secondes. */
    fun sing(x: FloatArray, rate: Int, takes: List<Int>, notes: List<Note>, base: Float, beat: Float, dice: Random = Random(1)): Sung {
        val f0 = Pitch.track(x, rate)
        val cores = cores(x, rate, f0, takes.size)
        val plan = share(notes, takes)
        // Le temps, en secondes : (dans la phrase dite, dans la phrase chantée). Chaque voyelle commence sur son temps.
        val seen = ArrayList<Float>(); val sung = ArrayList<Float>()
        fun pin(a: Float, b: Float) { if (seen.isEmpty() || a > seen.last() + 1e-4f && b > sung.last() + 1e-4f) { seen += a; sung += b } }
        val lead = cores[0].start; val whole = x.size / rate.toFloat()
        pin(0f, 0f); var now = lead; val times = ArrayList<Pair<Float, Note>>()
        for ((i, c) in cores.withIndex()) {
            val own = plan[i]; val last = own.sumOf { it.beats.toDouble() }.toFloat() * beat
            pin(c.start, now)
            var t = now; for (n in own) { times += t to n; t += n.beats * beat }
            // Les consonnes gardent leur durée naturelle, la voyelle prend le reste.
            val rest = (if (i < cores.lastIndex) cores[i + 1].start else whole) - c.end
            val tail = min(rest, if (i < cores.lastIndex) 0.45f * last else 0.35f)
            val hold = if (i < cores.lastIndex) last - tail else last * 0.92f
            val edge = min(0.035f, (c.end - c.start) / 4)
            pin(c.start + edge, now + min(edge, hold / 4)); pin(c.end - edge, now + hold - min(edge, hold / 4)); pin(c.end, now + hold)
            if (i == cores.lastIndex) pin(whole, now + hold + tail)
            now += last
        }
        val total = sung.last()
        fun back(t: Float): Float { var k = sung.binarySearch(t).let { if (it < 0) -it - 2 else it }.coerceIn(0, sung.size - 2); return seen[k] + (t - sung[k]) / (sung[k + 1] - sung[k]) * (seen[k + 1] - seen[k]) }

        val marks = marks(x, rate, f0)
        val out = FloatArray((total * rate).toInt() + rate / 10)
        var t = 0f; var k = 0; var note = 0; var hz = base * 2f.pow(times[0].second.step / 12f); var turn = 0; var wander = 0f
        while (t < total) {
            while (note < times.lastIndex && t >= times[note + 1].first - 0.03f) note++
            val (from, n) = times[note]; val aim = base * 2f.pow(n.step / 12f)
            val s = back(t)
            while (k < marks.lastIndex && abs(marks[k + 1].at / rate.toFloat() - s) <= abs(marks[k].at / rate.toFloat() - s)) k++
            while (k > 0 && abs(marks[k - 1].at / rate.toFloat() - s) < abs(marks[k].at / rate.toFloat() - s)) k--
            // Une voyelle tenue ne repasse pas sans cesse la même période : elle en parcourt quelques-unes, sinon elle bourdonne.
            var m = marks[k]
            if (m.voiced) { val near = k + WALK[turn++ % WALK.size]; if (near in marks.indices && marks[near].voiced) m = marks[near] }
            val step = if (m.voiced) {
                hz += (aim - hz) * min(1f, 1f / hz / 0.022f)
                val since = t - from; val long = n.beats * beat
                val sway = if (long > 0.55f) 0.0135f * ((since - 0.3f) / 0.3f).coerceIn(0f, 1f) * sin(2 * PI * 5.4 * since).toFloat() else 0f
                wander = 0.97f * wander + 0.0012f * (dice.nextFloat() - 0.5f)
                1f / (hz * (1 + sway + wander))
            } else 0.005f
            // Une période de voix, deux fois plus large que son écart, fondue avec ses voisines.
            val half = if (m.voiced) m.period else rate / 200
            val at = (t * rate).roundToInt()
            val loud = if (m.voiced) sqrt(step * rate / half).coerceIn(0.6f, 1.4f) else 1f
            for (i in -half..half) { val a = m.at + i; val b = at + i; if (a in x.indices && b in out.indices) out[b] += x[a] * loud * (0.5f + 0.5f * cos(PI.toFloat() * i / half)) }
            t += step
        }
        return Sung(out, lead)
    }

    /** La voyelle d'une syllabe, en secondes. */
    class Core(val start: Float, val end: Float)

    /** Retrouve [count] syllabes : les bosses de force de la voix, réparties au mieux dans la phrase. */
    fun cores(x: FloatArray, rate: Int, f0: FloatArray, count: Int): List<Core> {
        val hop = (rate * Pitch.HOP).toInt(); val n = min(f0.size, x.size / hop)
        // La force entre 300 et 3 000 Hz environ : là où les voyelles dominent.
        val e = FloatArray(n); var low = 0f; var high = 0f; val a = 1 - exp(-2 * PI.toFloat() * 3000 / rate); val b = 1 - exp(-2 * PI.toFloat() * 300 / rate)
        for (k in 0 until n) { var s = 0f; for (i in k * hop until (k + 1) * hop) { high += a * (x[i] - high); low += b * (high - low); val v = high - low; s += v * v }; e[k] = sqrt(s / hop) }
        val flat = smooth(e, 4); val top = flat.sorted()[(n * 95) / 100].coerceAtLeast(1e-6f)
        val v = FloatArray(n) { (ln(flat[it] / top + 0.02f) - ln(0.02f)) / ln(51f) * if (f0[it] > 0) 1f else 0.25f }
        val first = v.indexOfFirst { it > 0.45f }.coerceAtLeast(0); val end = v.indexOfLast { it > 0.45f }.coerceAtLeast(first + 1)
        val usual = (end - first) / count.toFloat()
        // Le meilleur placement de [count] centres : sur les bosses, séparés par des creux, à intervalles plausibles.
        val best = Array(count) { FloatArray(n) { -1e9f } }; val from = Array(count) { IntArray(n) }
        for (k in first..min(end, first + (2.5f * usual).toInt())) best[0][k] = v[k]
        for (c in 1 until count) for (k in first..end) {
            var dip = v[k]
            for (j in k - 1 downTo max(first, k - (3.2f * usual).toInt())) {
                dip = min(dip, v[j]); val gap = k - j; if (gap < 14 || gap < 0.3f * usual) continue
                val s = best[c - 1][j] + v[k] + 1.6f * (min(v[k], v[j]) - dip) - 0.35f * ln(gap / usual).pow(2)
                if (s > best[c][k]) { best[c][k] = s; from[c][k] = j }
            }
        }
        val at = IntArray(count); at[count - 1] = (first..end).maxBy { best[count - 1][it] - 0.0f }
        for (c in count - 1 downTo 1) at[c - 1] = from[c][at[c]]
        if (best[count - 1][at[count - 1]] < -1e8f) for (c in 0 until count) at[c] = (first + (c + 0.5f) * usual).toInt()
        return List(count) { c ->
            val left = if (c == 0) first else valley(v, at[c - 1], at[c]); val right = if (c == count - 1) end else valley(v, at[c], at[c + 1])
            var p = at[c]; while (p > left && v[p - 1] > 0.72f * v[at[c]] && f0[p - 1] > 0) p--
            var q = at[c]; while (q < right && v[q + 1] > 0.72f * v[at[c]] && f0[q + 1] > 0) q++
            Core(p * Pitch.HOP, max(q, p + 4) * Pitch.HOP)
        }
    }

    private fun valley(v: FloatArray, a: Int, b: Int) = (a..b).minBy { v[it] }
    private fun smooth(e: FloatArray, r: Int) = FloatArray(e.size) { k -> var s = 0f; var n = 0; for (i in max(0, k - r)..min(e.size - 1, k + r)) { s += e[i]; n++ }; s / n }

    /** La note de repos, en hertz, qui met la chanson à la portée d'une voix : [spoken], sa hauteur parlée ; [sung], celle où elle chante, ou 0. */
    fun key(verses: List<Verse>, spoken: Float, sung: Float): Float {
        val all = verses.flatMap { it.notes }.sortedBy { it.step }; val half = all.sumOf { it.beats.toDouble() } / 2
        var s = 0.0; val middle = all.first { s += it.beats; s >= half }.step
        // On chante un peu plus haut qu'on ne parle. Trop loin de la voix parlée, le son se dégrade.
        val up = if (sung > 0) (12 * ln(sung / spoken) / ln(2f)).coerceIn(-3f, 7f) else 2.5f
        return spoken * 2f.pow((up - middle) / 12f)
    }

    /** Assemble les lignes : chacune commence sur son temps, avec le souffle qu'il faut entre deux. */
    fun join(lines: List<Sung>, verses: List<Verse>, beat: Float, rate: Int): FloatArray {
        var t = lines[0].lead; val starts = verses.map { v -> t.also { t += v.notes.sumOf { n -> n.beats.toDouble() }.toFloat() * beat + 0.3f } }
        val out = FloatArray((t * rate).toInt() + rate)
        for ((i, l) in lines.withIndex()) { val o = ((starts[i] - l.lead) * rate).toInt(); for (k in l.sound.indices) if (o + k in out.indices) out[o + k] += l.sound[k] }
        return out
    }

    /** Donne à chaque syllabe ses notes. S'il en manque, les plus longues sont coupées en deux. */
    fun share(notes: List<Note>, takes: List<Int>): List<List<Note>> {
        val all = notes.toMutableList()
        while (all.size < takes.sum()) { val i = all.indices.maxBy { all[it].beats }; val n = Note(all[i].step, all[i].beats / 2); all[i] = n; all.add(i, n) }
        var at = 0
        return takes.mapIndexed { i, k -> all.subList(at, if (i == takes.lastIndex) all.size else at + k).also { at += k } }
    }

    private class Mark(val at: Int, val period: Int, val voiced: Boolean)

    /** Un repère par période de la voix, au même endroit de chaque période ; tous les 5 ms ailleurs. */
    private fun marks(x: FloatArray, rate: Int, f0: FloatArray): List<Mark> {
        val out = ArrayList<Mark>(); val hop = rate * Pitch.HOP; var k = 0
        while (k < f0.size) {
            if (f0[k] == 0f) { out += Mark((k * hop).toInt(), rate / 200, false); k++; continue }
            var z = k; while (z < f0.size && f0[z] > 0) z++
            val a = (k * hop).toInt(); val b = min(x.size - 1, (z * hop).toInt())
            fun period(i: Int) = (rate / f0[(i / hop).toInt().coerceIn(k, z - 1)]).toInt()
            var at = (a..min(b, a + period(a))).maxBy { x[it] }
            while (at < b) {
                val p = period(at); out += Mark(at, p, true)
                // La période suivante est là où le son ressemble le plus à celle-ci.
                var top = -Float.MAX_VALUE; var to = at + p
                for (d in (p * 0.85f).toInt()..(p * 1.15f).toInt()) { var s = 0f; var w = 1e-6f; for (i in -p / 2..p / 2 step 3) { val u = x.getOrElse(at + d + i) { 0f }; s += x.getOrElse(at + i) { 0f } * u; w += u * u }; val c = s / sqrt(w); if (c > top) { top = c; to = at + d } }
                at = to
            }
            k = z
        }
        return out.ifEmpty { listOf(Mark(0, rate / 200, false)) }
    }

    private val WALK = intArrayOf(0, 1, 2, 1, 0, -1, -2, -1)
}
