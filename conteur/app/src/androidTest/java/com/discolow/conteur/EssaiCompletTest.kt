package com.discolow.conteur

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.discolow.conteur.ai.Packs
import com.discolow.conteur.ai.ScanService
import com.discolow.conteur.data.*
import com.discolow.conteur.text.*
import com.discolow.conteur.tts.*
import com.discolow.conteur.ui.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File

/**
 * L'appli de bout en bout, sur un vrai Android : deux vidéos et des PDF d'essai (voir outils/video_essai.py et outils/pdf_essai.py), l'OCR, le regroupement
 * dans un même livre, les vraies voix et la lecture. Range aussi des captures d'écran pour le README.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class EssaiCompletTest {
    private val ins = InstrumentationRegistry.getInstrumentation()
    private val c get() = ins.targetContext
    private val id = "essai"

    private fun say(s: String) { Log.i("ESSAI", s) }
    private fun sh(cmd: String) = android.os.ParcelFileDescriptor.AutoCloseInputStream(ins.uiAutomation.executeShellCommand(cmd)).use { it.readBytes().toString(Charsets.UTF_8) }
    private fun wait(what: String, seconds: Int, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + seconds * 1000L
        while (!ok()) { assertTrue("trop long : $what", System.currentTimeMillis() < end); Thread.sleep(250) }
    }
    private fun shot(name: String) {
        Thread.sleep(1500)
        // L'émulateur, trop lent, se plaint parfois de son propre écran d'accueil.
        ins.uiAutomation.rootInActiveWindow?.findAccessibilityNodeInfosByText("Wait")?.firstOrNull()?.let { n ->
            generateSequence(n) { it.parent }.firstOrNull { it.isClickable }?.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK); Thread.sleep(1000)
        }
        val b = ins.uiAutomation.takeScreenshot() ?: return
        File(c.getExternalFilesDir(null), "captures").apply { mkdirs() }.resolve("$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun show(where: String, book: String = id) { c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(where, book)); Thread.sleep(1500) }
    private fun asset(n: String) = File(c.cacheDir, n).also { f -> ins.context.assets.open(n).use { i -> f.outputStream().use { i.copyTo(it) } } }
    private fun text(n: String) = ins.context.assets.open(n).reader().readText()
    private fun words(s: String) = s.replace("—", " ").replace('’', '\'').split(Regex("\\s+")).map { Lexicon.norm(Lexicon.core(it)) }.filter { it.isNotEmpty() }

    /** Nombre de mots faux, manquants ou en trop. */
    private fun errors(want: List<String>, got: List<String>): Int {
        var p = IntArray(got.size + 1) { it }; var q = IntArray(got.size + 1)
        for (i in 1..want.size) { q[0] = i; for (j in 1..got.size) q[j] = minOf(p[j] + 1, q[j - 1] + 1, p[j - 1] + if (want[i - 1] == got[j - 1]) 0 else 1); val x = p; p = q; q = x }
        return p[got.size]
    }

    @Before fun notifications() { sh("pm grant ${c.packageName} android.permission.POST_NOTIFICATIONS") }

    private fun failed(sid: String, id: String = this.id) = Library.get(id)!!.sessions.first { it.id == sid }.stage == Stage.FAILED

    private fun scan(video: String, reference: String, id: String = this.id, max: Double = 0.04): Session {
        val t0 = System.currentTimeMillis()
        ScanService.add(c, id, Uri.fromFile(asset(video)), video)
        val sid = Library.get(id)!!.sessions.last().id
        if (video == "verne.mp4") { wait("début", 60) { failed(sid) || ScanService.progress.value?.let { it.part > 0.25f } == true }; shot("lecture_video"); sh("cmd statusbar expand-notifications"); shot("notification_video"); sh("cmd statusbar collapse") }
        wait(video, 400) { Library.get(id)!!.sessions.first { it.id == sid }.stage in listOf(Stage.DONE, Stage.FAILED) }
        val s = Library.get(id)!!.sessions.first { it.id == sid }
        say("$video : ${s.stage} ${s.error} en ${(System.currentTimeMillis() - t0) / 1000} s, pages ${s.pages.map { it.number }}")
        for (p in s.pages) for (x in p.paras) say((if (x.title) "# " else if (x.cont) "… " else "") + x.segs.joinToString("|") { (if (it.dialogue) "[${it.who}/${it.by}]" else "") + it.text } + if (x.doubts.isEmpty()) "" else "   DOUTES ${x.doubts}")
        assertEquals(s.error, Stage.DONE, s.stage)
        // PaddleOCR a bien tourné : pas de repli silencieux sur ML Kit.
        for (p in s.pages) { val d = Decode.load(Library.dir(id), p.image!!); assertEquals(if (p.exact) Decode.TYPED else Decode.PADDLE, d?.engine); assertTrue(d!!.lines.isNotEmpty()); if (!p.exact && !s.pdf) assertTrue(Decode.flat(Library.dir(id), p.image!!).exists()) }
        val want = words(text(reference)); val got = words(s.pages.joinToString(" ") { p -> p.paras.joinToString(" ") { it.text } })
        val e = errors(want, got)
        say("$video : $e mots faux sur ${want.size}")
        assertTrue("$e mots faux sur ${want.size}", e <= want.size * max)
        val paras = s.pages.flatMap { it.paras }.count { !it.cont }
        say("$video : $paras paragraphes pour ${text(reference).trim().split("\n\n").size}")
        return s
    }

    /** Range ce que lit l'OCR, image par image : ces fichiers servent ensuite aux tests sur PC (src/test/resources/ocr). */
    @Test fun a0_lecture_brute() {
        val dir = File(c.getExternalFilesDir(null), "captures").apply { mkdirs() }
        for (v in listOf("livre", "verne")) File(dir, "$v.ocr").printWriter().use { out ->
            val r = com.discolow.conteur.video.BookReader(c, App.lexicon(c, "fr"))
            r.raw = { f, turn, lines ->
                val flip = (f.rotation + turn) % 180 != 0
                out.println("I ${f.index} ${if (flip) f.height else f.width} ${if (flip) f.width else f.height}")
                for (l in lines) out.println("L " + l.words.joinToString("\t") { "${it.text} ${it.conf} ${it.l.toInt()} ${it.t.toInt()} ${it.r.toInt()} ${it.b.toInt()}" })
            }
            r.read(Uri.fromFile(asset("$v.mp4")), emptyList(), c.cacheDir, "brut", { _, _ -> }, {})
        }
    }

    @Test fun a_deux_videos_dans_un_livre() {
        Library.books.value.forEach { Library.delete(it.id) }
        App.settings.useAi = false
        Library.add(Book(id, "Les Brumes de Port-Maudit", "Livre d'essai", "fr", System.currentTimeMillis()))
        show("book")
        // La suite d'abord, le début ensuite : l'appli doit remettre les pages dans l'ordre.
        val b = scan("verne.mp4", "verne.txt")
        val a = scan("livre.mp4", "livre.txt")
        assertEquals(listOf(12, 13, 14), a.pages.map { it.number })
        assertEquals((16..16 + b.pages.size - 1).toList(), b.pages.map { it.number })
        val book = Library.get(id)!!
        assertEquals(book.pages.mapNotNull { it.number }.sorted(), book.pages.mapNotNull { it.number })
        assertEquals(listOf(15..15), book.missing())
        assertTrue(book.pages.all { Library.image(id, it) != null })
        say("personnages : " + book.characters.joinToString { "${it.name} ${it.gender} ${it.voice}" })
        assertTrue(book.characters.any { "Kerbrat" in it.name } && book.characters.any { "Fogg" in it.name })
        shot("livre")
    }

    /** Lettres minuscules, pages bombées, image molle : le cas d'un livre filmé de trop loin. */
    @Test fun a2_petites_lettres() {
        Library.delete("petit"); App.settings.useAi = false
        Library.add(Book("petit", "Petites lettres", "Livre d'essai", "fr", System.currentTimeMillis()))
        val s = scan("dure.mp4", "verne.txt", "petit", 0.08)
        assertEquals(listOf(16, 17, 18, 19), s.pages.map { it.number })
        say("conseil affiché : ${s.error}")
        Library.delete("petit")
    }

    @Test fun b_voix_et_lecture() {
        if (!Packs.ready(c, Packs.VOICES)) { Packs.download(c, Packs.VOICES); wait("téléchargement des voix", 300) { Packs.error.value?.let { throw AssertionError(it.second) }; Packs.ready(c, Packs.VOICES) } }
        val speech = Speech(c)
        speech.also { say("pages lues : ${Library.get(id)?.pages?.size}") }
        for (v in listOf(Voice(8), Voice(1, 1.14f, 1.05f), Voice(29, 0.95f, 0.9f))) {
            val t0 = System.nanoTime()
            val pcm = runBlocking { speech.say("Le vieux capitaine posa sa lanterne sur la table.", v, "fr", 1f) }
            say("voix ${v.id} : %.1f s de son en %.1f s".format(pcm.seconds, (System.nanoTime() - t0) / 1e9))
            assertTrue(pcm.seconds in 1.5f..8f && pcm.samples.any { kotlin.math.abs(it.toInt()) > 3000 })
        }
        runBlocking { speech.release() }
        assertTrue("aucune page à lire", Library.get(id)!!.pages.isNotEmpty())
        show("read")
        ins.runOnMainSync { Player.open(Library.get(id)!!); Player.play() }
        wait("lecture", 180) { Player.state.value.let { it.error?.let { e -> throw AssertionError(e) }; it.index >= 6 } }
        say("lecture : phrase ${Player.state.value.index}, « ${Player.state.value.chunk?.text} »")
        shot("ecoute")
        sh("cmd statusbar expand-notifications"); shot("notification_lecture"); sh("cmd statusbar collapse")
        ins.runOnMainSync { Player.pause() }
        val at = Player.state.value.index
        Thread.sleep(1500); assertEquals(at, Player.state.value.index); assertTrue(!Player.state.value.playing)
    }

    /** Les voix naturelles, téléchargées depuis la release : elles parlent, et la lecture du livre passe par elles. */
    @Test fun bb_voix_naturelles() {
        if (!Packs.ready(c, Packs.NATURAL)) { Packs.download(c, Packs.NATURAL); wait("téléchargement des voix naturelles", 600) { Packs.error.value?.let { throw AssertionError(it.second) }; Packs.ready(c, Packs.NATURAL) } }
        App.settings.natural = true
        NaturalVoice(Packs.dir(c, Packs.NATURAL), c.assets.open("voix-naturelles.bin").use { it.readBytes() }, c.assets.open("tons-naturels.bin").use { it.readBytes() }).use { v ->
            for ((t, i) in listOf("Non." to 0, "Il gara son quatre-quatre devant le phare." to 8)) {
                val t0 = System.nanoTime(); val y = v.say(t, i, 1f, if (i == 0) Tone.SHOUT else null); val s = y.size / NaturalVoice.RATE.toFloat()
                say("voix naturelle $i : %.1f s de son en %.1f s".format(s, (System.nanoTime() - t0) / 1e9))
                assertTrue("durée $s", s in 0.3f..5f && y.any { kotlin.math.abs(it) > 0.1f })
            }
        }
        show("settings"); shot("reglages_voix")
        show("read")
        ins.runOnMainSync { Player.open(Library.get(id)!!); Player.play() }
        val from = Player.state.value.index
        wait("lecture naturelle", 300) { Player.state.value.let { it.error?.let { e -> throw AssertionError(e) }; it.index >= from + 2 } }
        ins.runOnMainSync { Player.close() }
        App.settings.natural = false
    }

    /** Un PDF de texte (lu tel quel), un PDF scanné en double page (OCR) et un PDF protégé. */
    @Test fun c1_pdf() {
        val on = App.settings.useAi; App.settings.useAi = false
        try {
            Library.add(Book("pdf", "Le Tour du monde", "Jules Verne", "fr", 1))
            val t = scan("verne.pdf", "verne.txt", "pdf")
            assertTrue(t.pdf); assertEquals((16..15 + t.pages.size).toList(), t.pages.map { it.number })
            assertEquals("texte exact", text("verne.txt").trim().split("\n\n").flatMap(::words), words(t.pages.joinToString(" ") { p -> p.paras.joinToString(" ") { it.text } }))
            assertTrue(t.pages.all { p -> p.paras.all { it.doubts.isEmpty() } } && t.pages.all { Library.image("pdf", it) != null })
            show("book", "pdf"); shot("livre_pdf")
            Library.add(Book("scan", "Les Brumes, scannées", "", "fr", 0))
            val s = scan("scan.pdf", "scan.txt", "scan")
            assertEquals((12..11 + s.pages.size).toList(), s.pages.map { it.number })
            assertTrue("titre courant lu", s.pages.none { p -> p.paras.any { "TOUR DU MONDE" in it.text } })
            assertTrue(s.pages.all { Library.image("scan", it) != null })
            for (p in t.pages.take(1).map { "pdf" to it } + s.pages.take(2).map { "scan" to it }) Library.image(p.first, p.second)!!.copyTo(File(c.getExternalFilesDir(null), "captures/page_${p.first}_${p.second.number}.jpg"), true)
            ScanService.add(c, "scan", Uri.fromFile(asset("protege.pdf")), "protege.pdf")
            wait("PDF protégé", 60) { Library.get("scan")!!.sessions.last().stage == Stage.FAILED }
            say("protégé : " + Library.get("scan")!!.sessions.last().error); assertTrue("mot de passe" in Library.get("scan")!!.sessions.last().error!!)
        } finally { listOf("pdf", "scan").forEach { Library.delete(it) }; App.settings.useAi = on }
    }

    @Test fun c_ia_locale() {
        if (InstrumentationRegistry.getArguments().getString("ia") != "oui") return
        App.settings.useAi = true; App.settings.model = "e2b"; App.settings.aiEyes = true
        if (!Packs.ready(c, Packs.E2B)) { Packs.download(c, Packs.E2B); wait("téléchargement de l'IA", 900) { Packs.error.value?.let { throw AssertionError(it.second) }; Packs.ready(c, Packs.E2B) } }
        val s = Library.get(id)!!.sessions.first { it.pages.first().number == 12 }
        assertEquals(Method.OCR, s.method); assertEquals(Decode.PADDLE, s.engine)
        val t0 = System.currentTimeMillis()
        ScanService.change(c, id, s.id, Method.EYES)
        wait("IA", 2400) { Library.get(id)!!.sessions.first { it.id == s.id }.let { it.stage == Stage.DONE && it.ask == null } }
        val r = Library.get(id)!!.sessions.first { it.id == s.id }
        say("IA : ${r.error} en ${(System.currentTimeMillis() - t0) / 1000} s")
        for (p in r.pages) for (x in p.paras) for (g in x.segs) if (g.dialogue) say("${g.who} (${g.by}) : ${g.text}")
        say("mots changés par l'IA : " + r.pages.flatMap { it.paras }.flatMap { it.doubts }.filter { it.ai && it.word != it.raw }.joinToString { "${it.raw} -> ${it.word}" })
        val e = errors(words(text("livre.txt")), words(r.pages.joinToString(" ") { p -> p.paras.joinToString(" ") { it.text } }))
        say("après relecture : $e mots faux"); assertTrue("$e mots faux après relecture", e <= 7)
        say("personnages : " + Library.get(id)!!.characters.joinToString { "${it.name} ${it.gender} ${it.age} ${it.trait} ${it.voice}" })
        assertTrue(r.error, r.aiDone); assertEquals(Method.EYES, r.method); assertEquals("e2b", r.model)
        val seen = r.pages.flatMap { p -> Decode.load(Library.dir(id), p.image!!)!!.asks }
        for (x in seen.filter { it.step == Decode.LOOK }) say("bande ${x.top}-${x.bottom} : ${x.answer?.replace('\n', '|')}")
        assertTrue("l'IA n'a vu aucune photo", seen.any { it.step == Decode.LOOK && !it.answer.isNullOrBlank() }); assertTrue(seen.any { it.step == "Relecture" })
        App.settings.aiEyes = false
        show("book"); shot("livre_ia")
        // Retour à PaddleOCR seul : le texte d'avant l'IA revient, lettre pour lettre.
        ScanService.change(c, id, s.id, Method.OCR)
        wait("retour", 60) { Library.get(id)!!.sessions.first { it.id == s.id }.let { it.stage == Stage.DONE && it.ask == null } }
        val o = Library.get(id)!!.sessions.first { it.id == s.id }
        assertEquals(s.pages.map { p -> p.paras.map { it.text } }, o.pages.map { p -> p.paras.map { it.text } }); assertEquals(Method.OCR, o.method)
        assertTrue(o.pages.all { Decode.load(Library.dir(id), it.image!!)!!.asks.isEmpty() })
    }

    @Test fun d_captures() {
        show("read"); shot("lecture")
        c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); shot("bibliotheque")
    }
}
