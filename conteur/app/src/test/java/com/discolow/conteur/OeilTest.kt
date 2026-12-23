package com.discolow.conteur

import com.discolow.conteur.ocr.*
import com.discolow.conteur.text.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Banc d'essai de PP-OCRv5 sur de vraies images, sur PC. OEIL = dossier avec, pour chaque image, <nom>.raw (niveaux de gris),
 * et r/<nom>-base.ocr (le repérage, voir [BancTest]). OEIL_V = images, « a+b » pour réunir plusieurs vues de la même page.
 */
class OeilTest {
    @Test fun oeil() {
        val dir = System.getenv("OEIL"); assumeTrue(dir != null)
        val eye = PageEye(Paddle(File("src/main/assets/ocr/lignes.onnx").readBytes(), File("src/main/assets/ocr/lettres.onnx").readBytes()))
        val bench = BancTest(); val lex = Lexicon.load(File("src/main/assets/fr.dicz").inputStream(), "fr")
        for (set in System.getenv("OEIL_V")!!.split(' ')) {
            val shots = mutableListOf<Seen>(); val t = PageTracker(lex); val t0 = System.currentTimeMillis()
            set.split('+').forEachIndexed { i, v ->
                val (lines, w, h) = bench.shot("$dir/r/$v-base.ocr")
                val seen = eye.look(Gray(w, h, File("$dir/$v.raw").readBytes()), lines, Layout.pages(lines, w, h))
                if (System.getenv("OEIL_VOIR") != null) seen.forEach { s -> println("== $v ${s.read.side} ${s.read.number}"); s.lines.forEach { l -> println("~ " + l.words.joinToString(" ") { it.text }) } }
                shots += seen; t.add(i, seen.map { it.read })
            }
            val best = t.finish().map { p -> shots.first { it.read === p.best.read } }
            System.getenv("OEIL_IA")?.let { d -> val f = t.finish().map { p -> p.best }; for ((n, b) in f.withIndex()) { val s = shots.first { it.read === b.read }.image; val c = Eyes.cuts(s, Flat.TARGET)
                File(d, "$set-$n.pgm").outputStream().use { it.write("P5 ${s.width} ${s.height} 255\n".toByteArray()); it.write(s.px) }; File(d, "$set-$n.cuts").writeText(c.joinToString(" ") { "${it.first} ${it.last}" }) } }
            var pages = Reading.pages(t.finish(), lex, emptyList(), { null }) { "$it" }
            println("OEIL $set : " + bench.score(pages, System.getenv("BANC_REF")!!) + " ${(System.currentTimeMillis() - t0) / 1000} s")
            System.getenv("OEIL_IA")?.takeIf { File(it, "$set-1.txt").exists() }?.let { d ->
                pages = pages.mapIndexed { n, p -> p.copy(paras = Eyes(lex).apply(p.paras, File(d, "$set-$n.txt").readText().split("\n@@\n").map { Eyes.Strip(0..0, it) }, best[n].lines.flatMap { it.words }.map { it.text to it.conf })) }
                println("OEIL IA $set : " + bench.score(pages, System.getenv("BANC_REF")!!)); pages.flatMap { it.paras }.flatMap { it.doubts }.filter { it.ai && it.raw != it.word }.forEach { println("  ${it.raw} -> ${it.word}") }
            }
            if (System.getenv("OEIL_VOIR") != null) pages.forEach { p -> println("== ${p.number}"); p.paras.forEach { println("| ${it.text}") } }
        }
    }
}
