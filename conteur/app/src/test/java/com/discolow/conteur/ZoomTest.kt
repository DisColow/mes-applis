package com.discolow.conteur

import com.discolow.conteur.text.*
import com.discolow.conteur.video.*
import org.junit.Assert.*
import org.junit.Test

class ZoomTest {
    /** Une page claire et une tache noire : après zoom, puis retour à l'image entière, la tache est à sa place. */
    @Test fun `le zoom remet les mots à leur place dans les quatre sens`() {
        val uw = 400; val uh = 240; val spot = floatArrayOf(120f, 80f, 150f, 92f)
        for (rot in listOf(0, 90, 180, 270)) {
            val w = if (rot % 180 != 0) uh else uw; val h = if (rot % 180 != 0) uw else uh
            val g = ByteArray(w * h * 3 / 2) { 200.toByte() }
            for (y in 80 until 92) for (x in 120 until 150) {
                val (rx, ry) = when (rot) { 90 -> y to h - 1 - x; 180 -> w - 1 - x to h - 1 - y; 270 -> w - 1 - y to x; else -> x to y }
                g[ry * w + rx] = 20
            }
            val z = Zoom.of(Frame(g, w, h, 0, 0), rot, floatArrayOf(60f, 40f, 300f, 200f), 12f)!!
            var l = 1e9f; var t = 1e9f; var r = 0f; var b = 0f
            for (y in 0 until z.height) for (x in 0 until z.width) if ((z.nv21[y * z.width + x].toInt() and 255) < 90) { l = minOf(l, x.toFloat()); r = maxOf(r, x + 1f); t = minOf(t, y.toFloat()); b = maxOf(b, y + 1f) }
            assertTrue("agrandi", z.width > 600)
            val back = z.place(listOf(OcrLine(listOf(OcrWord("mot", 1f, l, t, r, b))))).single().words.single()
            for ((a, e) in listOf(back.l to spot[0], back.t to spot[1], back.r to spot[2], back.b to spot[3])) assertEquals("rot $rot", e, a, 1.5f)
        }
    }

    @Test fun `les zones de deux pages ne se chevauchent pas trop`() {
        val b = Zoom.boxes(listOf(floatArrayOf(500f, 50f, 900f, 700f), floatArrayOf(50f, 60f, 450f, 690f)), 1000, 800)
        assertTrue(b[0][2] <= 476f && b[1][0] >= 474f && b[0][0] < 50f && b[1][2] > 900f)
    }
}
