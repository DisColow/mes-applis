package com.discolow.conteur.ocr

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.discolow.conteur.text.OcrLine
import com.discolow.conteur.text.OcrWord
import java.io.Closeable
import java.nio.FloatBuffer
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * PP-OCRv5 (PaddleOCR), dans le téléphone : un premier réseau trouve les lignes de texte, un second les lit.
 * [det] et [rec] : les deux modèles, au format ONNX.
 */
class Paddle(det: ByteArray, rec: ByteArray, threads: Int = 4) : Closeable {
    private val env = OrtEnvironment.getEnvironment()
    private val opt = OrtSession.SessionOptions().apply { setIntraOpNumThreads(threads) }
    private val finder = env.createSession(det, opt)
    private val reader = env.createSession(rec, opt)
    /** Les caractères que le modèle sait écrire ; le premier veut dire « rien ». */
    private val chars = listOf("") + reader.metadata.customMetadata.getValue("character").split('\n').let { if (it.last().isEmpty()) it.dropLast(1) else it } + " "

    /** Un rectangle penché : centre, direction de la ligne, longueur, hauteur. [bend] : de combien la ligne s'en écarte, le long de sa longueur. */
    private class Box(val cx: Float, val cy: Float, val angle: Float, val w: Float, val h: Float, val grown: Float, val bend: FloatArray? = null) {
        fun off(u: Float): Float { val b = bend ?: return 0f; val p = (u / w * b.size - 0.5f).coerceIn(0f, b.size - 1f); val i = p.toInt(); return b[i] + (b[minOf(b.size - 1, i + 1)] - b[i]) * (p - i) }
    }

    /** Les lignes lues, avec la position et la confiance de chaque mot. */
    fun read(g: Gray, active: () -> Unit = {}): List<OcrLine> = find(g).mapNotNull { active(); line(g, it) }

    private fun find(g: Gray): List<Box> {
        val k = minOf(1f, SIDE / maxOf(g.width, g.height))
        val w = maxOf(32, Math.round(g.width * k / 32) * 32); val h = maxOf(32, Math.round(g.height * k / 32) * 32)
        val kx = g.width / w.toFloat(); val ky = g.height / h.toFloat()
        val buf = FloatBuffer.allocate(3 * w * h); val n = w * h
        for (y in 0 until h) for (x in 0 until w) { val v = g.linear((x + 0.5f) * kx - 0.5f, (y + 0.5f) * ky - 0.5f) / 127.5f - 1f; val i = y * w + x; buf.put(i, v); buf.put(n + i, v); buf.put(2 * n + i, v) }
        val p = FloatArray(n)
        OnnxTensor.createTensor(env, buf, longArrayOf(1, 3, h.toLong(), w.toLong())).use { t -> finder.run(mapOf(finder.inputNames.first() to t)).use { r -> (r[0] as OnnxTensor).floatBuffer.get(p) } }
        // Zones de texte, épaissies d'un point : une lettre isolée reste attachée à sa ligne.
        val on = BooleanArray(n)
        for (y in 0 until h) for (x in 0 until w) if (p[y * w + x] > 0.3f) for (b in 0..1) for (a in 0..1) if (x + a < w && y + b < h) on[(y + b) * w + x + a] = true
        val out = mutableListOf<Box>(); val stack = IntArray(n)
        for (s in 0 until n) if (on[s]) {
            var top = 0; stack[top++] = s; on[s] = false
            val lo = HashMap<Int, Int>(); val hi = HashMap<Int, Int>(); var sum = 0f; var count = 0
            while (top > 0) {
                val i = stack[--top]; val x = i % w; val y = i / w
                lo.merge(y, x, ::minOf); hi.merge(y, x, ::maxOf); sum += p[i]; count++
                for (dy in -1..1) for (dx in -1..1) { val a = x + dx; val b = y + dy; if (a in 0 until w && b in 0 until h && on[b * w + a]) { on[b * w + a] = false; stack[top++] = b * w + a } }
            }
            if (count < 12 || sum / count < 0.5f) continue
            val pts = lo.flatMap { (y, x) -> listOf(floatArrayOf(x * kx, y * ky), floatArrayOf((hi.getValue(y) + 1) * kx, y * ky), floatArrayOf(x * kx, (y + 1) * ky), floatArrayOf((hi.getValue(y) + 1) * kx, (y + 1) * ky)) }
            val b = around(hull(pts))
            if (minOf(b.w, b.h) < 3 * ky) continue
            // Près de la reliure la ligne est courbée : on suit sa courbe au lieu de prendre un rectangle bien plus haut qu'elle.
            val m = (b.w / (1.5f * b.h.coerceAtMost(b.w / 6))).toInt().coerceIn(1, 40)
            val c = cos(b.angle); val sn = sin(b.angle)
            val low = FloatArray(m) { Float.MAX_VALUE }; val high = FloatArray(m) { -Float.MAX_VALUE }; val mass = FloatArray(m); val at = FloatArray(m)
            for ((y, x0) in lo) for (x in x0..hi.getValue(y)) {
                val dx = (x + 0.5f) * kx - b.cx; val dy = (y + 0.5f) * ky - b.cy; val v = dy * c - dx * sn
                val i = ((dx * c + dy * sn + b.w / 2) / b.w * m).toInt().coerceIn(0, m - 1); low[i] = minOf(low[i], v); high[i] = maxOf(high[i], v); mass[i]++; at[i] += v
            }
            val thick = (0 until m).filter { mass[it] > 0 }.map { high[it] - low[it] + ky }.sorted().let { it[it.size / 2] }
            // Largeur gagnée de chaque côté : le réseau trouve le cœur des lignes, il faut retrouver les hampes et les accents.
            if (m > 3 && thick < 0.8f * b.h) {
                val mid = FloatArray(m) { if (mass[it] > 0) at[it] / mass[it] else Float.NaN }
                for (i in 0 until m) if (mid[i].isNaN()) mid[i] = if (i > 0) mid[i - 1] else 0f
                val d = b.w * thick * 1.6f / (2 * (b.w + thick)); val e = d / (b.w + 2 * d) * m
                val soft = FloatArray(m) { i -> (mid[maxOf(0, i - 1)] + 2 * mid[i] + mid[minOf(m - 1, i + 1)]) / 4 }
                // Les bouts ajoutés prolongent la courbe.
                val bend = FloatArray(m) { i -> val q = (i + 0.5f) / m * (m + 2 * e) - e - 0.5f; val j = q.toInt().coerceIn(0, m - 2); soft[j] + (soft[j + 1] - soft[j]) * (q - j).coerceIn(-1f, 2f) }
                out += Box(b.cx, b.cy, b.angle, b.w + 2 * d, thick + 2 * d, d, bend)
            } else { val d = b.w * b.h * 1.6f / (2 * (b.w + b.h)); out += Box(b.cx, b.cy, b.angle, b.w + 2 * d, b.h + 2 * d, d) }
        }
        return out.sortedBy { it.cy }
    }

    private fun hull(p: List<FloatArray>): List<FloatArray> {
        val s = p.sortedWith(compareBy({ it[0] }, { it[1] }))
        fun half(l: List<FloatArray>): List<FloatArray> { val o = mutableListOf<FloatArray>()
            for (q in l) { while (o.size > 1 && o[o.size - 2].let { a -> o.last().let { b -> (b[0] - a[0]) * (q[1] - a[1]) - (b[1] - a[1]) * (q[0] - a[0]) <= 0 } }) o.removeAt(o.size - 1); o += q }
            return o.dropLast(1) }
        return half(s) + half(s.asReversed())
    }

    /** Le plus petit rectangle qui contient ces points, tourné pour que sa longueur suive la ligne. */
    private fun around(h: List<FloatArray>): Box {
        var best: Box? = null
        for (i in h.indices) {
            val a = h[i]; val b = h[(i + 1) % h.size]
            var t = atan2(b[1] - a[1], b[0] - a[0])
            val c = cos(t); val s = sin(t)
            var u0 = Float.MAX_VALUE; var u1 = -u0; var v0 = u0; var v1 = u1
            for (q in h) { val u = q[0] * c + q[1] * s; val v = q[1] * c - q[0] * s; u0 = minOf(u0, u); u1 = maxOf(u1, u); v0 = minOf(v0, v); v1 = maxOf(v1, v) }
            var w = u1 - u0; var z = v1 - v0
            if (best != null && w * z >= best.w * best.h) continue
            val um = (u0 + u1) / 2; val vm = (v0 + v1) / 2
            // Angle ramené entre -45 et 45 degrés : le texte est dans le bon sens.
            val q = Math.round(t / (Math.PI / 2)).toInt(); t -= (q * Math.PI / 2).toFloat()
            if (q % 2 != 0) { val x = w; w = z; z = x }
            best = Box(um * c - vm * s, um * s + vm * c, t, w, z, 0f)
        }
        return best!!
    }

    private fun line(g: Gray, b: Box): OcrLine? {
        if (b.h > 1.5f * b.w) return null
        val inner = ceil(H * b.w / b.h).toInt().coerceIn(8, 3200); val w = maxOf(320, inner); val n = w * H
        val c = cos(b.angle); val s = sin(b.angle); val step = b.h / H
        val buf = FloatBuffer.allocate(3 * n)
        for (y in 0 until H) for (x in 0 until inner) {
            val u = (x + 0.5f) / inner * b.w - b.w / 2; val v = (y + 0.5f) * step - b.h / 2 + b.off(u + b.w / 2)
            val px = b.cx + u * c - v * s - 0.5f; val py = b.cy + u * s + v * c - 0.5f
            val q = if (step < 1.5f) g.linear(px, py) else { val d = step / 4; (g.linear(px - d, py - d) + g.linear(px + d, py - d) + g.linear(px - d, py + d) + g.linear(px + d, py + d)) / 4 }
            val z = q / 127.5f - 1f; val i = y * w + x; buf.put(i, z); buf.put(n + i, z); buf.put(2 * n + i, z)
        }
        val steps: Int; val classes: Int; val out: FloatArray
        OnnxTensor.createTensor(env, buf, longArrayOf(1, 3, H.toLong(), w.toLong())).use { t -> reader.run(mapOf(reader.inputNames.first() to t)).use { r ->
            val o = r[0] as OnnxTensor; steps = o.info.shape[1].toInt(); classes = o.info.shape[2].toInt(); out = FloatArray(steps * classes); o.floatBuffer.get(out) } }
        class C(val s: String, val x: Float, val p: Float)
        val read = mutableListOf<C>(); var last = 0
        for (t in 0 until steps) {
            var k = 0; for (j in 1 until classes) if (out[t * classes + j] > out[t * classes + k]) k = j
            if (k != 0 && k != last) read += C(chars.getOrElse(k) { "" }, ((t + 0.5f) * w / steps / inner * b.w).coerceIn(b.grown, b.w - b.grown), out[t * classes + k])
            last = k
        }
        if (read.none { it.s.isNotBlank() } || read.filter { it.s.isNotBlank() }.let { r -> r.sumOf { it.p.toDouble() } / r.size } < 0.5) return null
        val half = maxOf(b.h * 0.12f, (b.w - 2 * b.grown) / maxOf(1, read.size) / 2)
        val words = mutableListOf<OcrWord>(); var from = 0; var end = 0f
        for (i in 0..read.size) if (i == read.size || read[i].s.isBlank()) {
            if (i > from) {
                val ws = read.subList(from, i)
                val l = if (words.isEmpty()) minOf(b.grown, ws.first().x - 1) else maxOf(end + 1, ws.first().x - half); val r = maxOf(l + 1, if (i == read.size) b.w - b.grown else ws.last().x + half); end = r
                val u = (l + r) / 2 - b.w / 2; val v = b.off(u + b.w / 2); val x = b.cx + u * c - v * s; val y = b.cy + u * s + v * c; val z = b.h * 0.42f
                words += OcrWord(ws.joinToString("") { it.s }, (ws.sumOf { it.p.toDouble() } / ws.size).toFloat(), x - (r - l) / 2 * c, y - z, x + (r - l) / 2 * c, y + z)
            }
            from = i + 1
        }
        return OcrLine(words)
    }

    override fun close() { finder.close(); reader.close(); opt.close() }

    companion object { private const val SIDE = 1280f; private const val H = 48 }
}
