package com.discolow.conteur

import com.discolow.conteur.data.*
import com.discolow.conteur.text.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Essais avec le vrai modèle Gemma, sur PC : IA_CMD est une commande qui reçoit {"s": consigne, "p": question, "m": longueur}
 * en JSON sur son entrée et écrit la réponse. Sans elle, ces tests sont ignorés.
 */
class VraieIaTest {
    private val cmd = System.getenv("IA_CMD")
    private val ask = Ask { s, p, m ->
        val pr = ProcessBuilder(cmd!!.split(" ")).redirectError(File("/dev/null")).start()
        pr.outputStream.use { it.write(buildJsonObject { put("s", s); put("p", p); put("m", m) }.toString().toByteArray()) }
        val out = pr.inputStream.readBytes().toString(Charsets.UTF_8)
        pr.waitFor(60, TimeUnit.SECONDS)
        if (System.getenv("IA_VOIR") == "1") println("<<<\n$p\n>>>\n$out")
        out
    }

    private fun show(text: List<Para>, cast: Cast) = text.flatMap { it.segs }.filter { it.dialogue }.forEach { println("${cast.byId(it.who)?.name ?: "?"} (${it.by}) : ${it.text.take(90)}") }

    @Test fun locuteurs() = runBlocking {
        assumeTrue(cmd != null)
        val p = resource("livre.txt").trim().split("\n\n").mapIndexed { i, s -> Para(listOf(Seg(s)), title = i < 2) }
        val cast = Cast(emptyList()); val sp = Speakers(cast)
        sp.load(p); sp.written(); sp.withAi(ask); sp.alternate()
        show(sp.result(p), cast); cast.list.forEach { println("$it") }
        val truth = listOf("elise", "kerbrat", "morvan", "kerbrat", "morvan", "elise", "morvan", "jonas", "kerbrat", "jonas", "morvan", "elise", "morvan")
        val ok = truth.zip(sp.turns).count { (t, x) -> t in Cast.plain(cast.byId(x.who)?.name ?: "") }
        println("IA : $ok / ${truth.size}")
        assertTrue(ok >= 12)
    }

    @Test fun roman() = runBlocking {
        assumeTrue(cmd != null && File(System.getenv("ROMAN") ?: "").exists())
        val (a, b) = System.getenv("ROMAN_LIGNES").split("-").map { it.toInt() }
        val p = File(System.getenv("ROMAN")).readLines().subList(a, b).joinToString("\n").split(Regex("\n\\s*\n")).map { Corrector.typography(it.replace("\n", " ").replace("--", "— "), "fr") }.filter { it.isNotBlank() }.map { Para(listOf(Seg(it))) }
        val r = Cast(emptyList()).let { c -> Speakers(c).run { load(p); written(); alternate(); println("--- règles seules"); show(result(p), c) } }
        val cast = Cast(emptyList()); val sp = Speakers(cast)
        sp.load(p); sp.written(); sp.withAi(ask); sp.alternate()
        println("--- avec IA"); show(sp.result(p), cast); cast.list.forEach { println("$it") }
    }

    /** RELECTURE : fichiers « lu=vrai » séparés par des virgules, un paragraphe par ligne. Compte les mots faux avant et après la relecture. */
    @Test fun relecture() = runBlocking {
        assumeTrue(cmd != null && System.getenv("RELECTURE") != null)
        fun words(l: List<String>) = l.flatMap { t -> Regex("[\\p{L}\\d'-]+").findAll(t.replace('’', '\'')).map { it.value.lowercase() } }
        fun wrong(a: List<String>, b: List<String>): Int {
            var p = IntArray(b.size + 1) { it }
            for (i in 1..a.size) { val q = IntArray(b.size + 1); q[0] = i; for (j in 1..b.size) q[j] = minOf(p[j] + 1, q[j - 1] + 1, p[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1); p = q }
            return p[b.size]
        }
        for (pair in System.getenv("RELECTURE")!!.split(',')) {
            val (read, truth) = pair.split('=').map { f -> File(f).readLines().filter { it.isNotBlank() } }
            val p = read.map { Para(listOf(Seg(it))) }
            val r = Proofreader(FR).read(p, ask)
            println("RELECTURE ${File(pair.substringBefore('=')).name} : ${wrong(words(truth), words(read))} -> ${wrong(words(truth), words(r.map { it.text }))} faux sur ${words(truth).size}")
            r.forEach { x -> x.doubts.forEach { println("   ${it.raw} => ${it.word}      ${x.text.substringBefore(it.word).takeLast(30)}[]") } }
        }
    }

    @Test fun mots() = runBlocking {
        assumeTrue(cmd != null)
        val s = "La pluie tornbait sur Port-Maudit depuis trois jours. Au bout du qnai, derrière les vitres embnées de l'aubcrge, une seule larnpe brûlait encore. Élise colla son ncz contre le carreau et compta les batcanx. Le verre se brlsa sur les dallcs. Dans le coin le plus sornbre de la sallc, le vicux capitaine leva la têtc. Il avait la voix donce mais ses rnains trcmblaicnt."
        val para = Corrector(FR).paragraphs(s.split(" ").mapIndexed { i, w -> Token(w, i == 0, false, !FR.known(w)) })
        println(para.single().text); println(para.single().doubts)
        val r = Guesser(FR).solve(para, ask).single()
        println(r.text); println(r.doubts.joinToString("\n"))
        assertTrue(listOf("tombait", "quai", "auberge", "lampe", "nez", "bateaux", "brisa", "dalles", "sombre", "salle", "vieux", "tête", "douce", "mains", "tremblaient").count { it in r.text } >= 13)
    }
}
