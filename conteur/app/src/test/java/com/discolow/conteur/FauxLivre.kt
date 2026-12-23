package com.discolow.conteur

import com.discolow.conteur.text.*
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Compose un livre comme un imprimeur, et simule ce que l'OCR en voit sur une image de la vidéo. */
class FauxLivre(text: String, private val perLine: Int = 46, private val perPage: Int = 22, private val firstPage: Int = 12) {
    class Line(val text: String, val indent: Boolean, val title: Boolean)
    val pages: List<List<Line>>

    init {
        val lines = mutableListOf<Line>()
        text.trim().split("\n\n").forEach { p ->
            val title = p.length < 40 && !p.startsWith("—") && !p.endsWith(".") && !p.endsWith("?")
            var cur = ""; var first = true
            fun flush(s: String) { lines += Line(s, first && !title, title); first = false }
            for (w in p.split(" ")) {
                val room = perLine - (if (first) 3 else 0) - cur.length - 1
                if (w.length <= room) cur = "$cur $w".trim()
                else {
                    // Césure des longs mots.
                    val cut = w.length / 2
                    if (w.length > 7 && cut + 1 <= room && w.all { it.isLetter() }) { flush("$cur ${w.take(cut)}-".trim()); cur = w.drop(cut) } else { flush(cur); cur = w }
                }
            }
            flush(cur)
        }
        pages = lines.chunked(perPage)
    }

    private val cw = 12f; private val lh = 34f; private val h = 22f
    val width = 1600; val height = 900

    /** Ce que l'OCR lit de la double page commençant à [left] ([right] peut être une autre page pendant qu'on la tourne). */
    fun shot(left: Int?, right: Int?, r: Random, noise: Float = 0.02f, angle: Float = 0f, hidden: IntRange = IntRange.EMPTY): List<OcrLine> {
        val out = mutableListOf<OcrLine>()
        fun put(n: Int?, x0: Float) {
            val page = pages.getOrNull(n ?: return) ?: return
            page.forEachIndexed { i, l ->
                if (i in hidden) return@forEachIndexed
                val x = x0 + when { l.title -> (perLine - l.text.length) / 2 * cw; l.indent -> 3 * cw; else -> 0f }
                out += line(l.text, x, 60 + i * lh, r, noise, angle)
            }
            out += line("${firstPage + n}", x0 + perLine / 2 * cw, 60 + (perPage + 1) * lh, r, 0f, angle)
        }
        put(left, 100f); put(right, 880f)
        return out.shuffled(r)
    }

    private fun line(s: String, x: Float, y: Float, r: Random, noise: Float, angle: Float): OcrLine {
        var cx = x
        val rad = Math.toRadians(angle.toDouble()); val c = cos(rad).toFloat(); val si = sin(rad).toFloat()
        return OcrLine(s.split(" ").map { w ->
            val ww = w.length * cw
            val mx = cx + ww / 2 - width / 2; val my = y + h / 2 - height / 2
            val nx = mx * c - my * si + width / 2; val ny = mx * si + my * c + height / 2
            val bw = ww * c + h * kotlin.math.abs(si); val bh = h * c + ww * kotlin.math.abs(si)
            cx += ww + cw
            OcrWord(garble(w, r, noise), 0.8f, nx - bw / 2, ny - bh / 2, nx + bw / 2, ny + bh / 2)
        }, angle)
    }

    private fun garble(w: String, r: Random, noise: Float): String {
        var out = w
        for ((a, b) in listOf("m" to "rn", "u" to "n", "l" to "i", "e" to "c", "h" to "b")) if (a in out && r.nextFloat() < noise) out = out.replaceFirst(a, b)
        return out
    }
}

fun resource(name: String) = FauxLivre::class.java.getResource("/$name")!!.readText()
val FR by lazy { Lexicon.load(java.io.File("src/main/assets/fr.dic.gz").inputStream(), "fr") }
val EN by lazy { Lexicon.load(java.io.File("src/main/assets/en.dic.gz").inputStream(), "en") }
