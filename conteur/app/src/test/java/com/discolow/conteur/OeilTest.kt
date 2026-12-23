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
            val t = PageTracker(lex); val t0 = System.currentTimeMillis()
            set.split('+').forEachIndexed { i, v ->
                val (lines, w, h) = bench.shot("$dir/r/$v-base.ocr")
                val seen = eye.look(Gray(w, h, File("$dir/$v.raw").readBytes()), lines, Layout.pages(lines, w, h))
                if (System.getenv("OEIL_VOIR") != null) seen.forEach { s -> println("== $v ${s.read.side} ${s.read.number}"); s.lines.forEach { l -> println("~ " + l.words.joinToString(" ") { it.text }) } }
                t.add(i, seen.map { it.read })
            }
            val pages = Reading.pages(t.finish(), lex, emptyList(), { null }) { "$it" }
            println("OEIL $set : " + bench.score(pages, System.getenv("BANC_REF")!!) + " ${(System.currentTimeMillis() - t0) / 1000} s")
            if (System.getenv("OEIL_VOIR") != null) pages.forEach { p -> println("== ${p.number}"); p.paras.forEach { println("| ${it.text}") } }
        }
    }
}
