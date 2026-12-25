package com.discolow.conteur

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.discolow.conteur.data.*
import com.discolow.conteur.text.*
import com.discolow.conteur.tts.Player
import com.discolow.conteur.ui.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** Dessine les écrans dans build/captures, pour les vérifier sans téléphone. Lancer avec PREVIEW=1. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xhdpi", application = App::class)
class CapturesTest {
    @get:Rule val rule = createComposeRule()

    private fun demo(): Book {
        val f = FauxLivre(resource("livre.txt")); val r = Random(2); val t = PageTracker(FR); var n = 0
        for (l in f.pages.indices step 2) repeat(3) { t.add(n++, Layout.pages(f.shot(l, l + 1, r, 0.03f), f.width, f.height)) }
        val pages = Reading.pages(t.finish(), FR, emptyList(), { null }) { "p$it" }
        val cast = Cast(emptyList()); val sp = Speakers(cast); val truth = "Élise,Mme Kerbrat,Morvan,Mme Kerbrat,Morvan,Élise,Morvan,Jonas,Mme Kerbrat,Jonas,Morvan,Élise,Morvan".split(",")
        val out = Reading.mapParas(pages) { p -> runBlocking { sp.load(p); sp.written(); sp.withAi({ _, _, _ -> truth.withIndex().joinToString("\n") { "${it.index + 1} = ${it.value}" } + "\nÉlise | femme | enfant | curieuse\nMme Kerbrat | femme | adulte | douce\nMorvan | homme | âgé | taciturne\nJonas | homme | jeune | effrayé" }); sp.alternate(); sp.result(p) } }
        return Casting.assign(Book("demo", "Les Brumes de Port-Maudit", "Exemple de démonstration", "fr", 5, sessions = listOf(
            Session("s1", 1_766_000_000_000, "x", "VID_2041.mp4", Stage.DONE, aiDone = true, pages = out, method = Method.OCR, engine = Decode.PADDLE),
            Session("s2", 1_766_300_000_000, "x", "Port-Maudit.pdf", Stage.DONE, aiDone = true, pdf = true, pages = List(24) { Page("pdf$it", 15 + it) }, method = Method.EYES, engine = Decode.PADDLE, model = "e2b")), characters = cast.list))
    }

    private fun shot(name: String, dark: Boolean = false, before: () -> Unit = {}, act: () -> Unit = {}, ui: @Composable () -> Unit) {
        Player.init(App.app)
        before()
        rule.setContent { ConteurTheme(dark) { ui() } }
        rule.waitForIdle(); act(); rule.waitForIdle()
        val b = Bitmap.createBitmap(800, 1720, Bitmap.Config.ARGB_8888)
        rule.runOnIdle {
            // Toutes les fenêtres, de l'écran aux feuilles et dialogues posés par-dessus.
            for (v in android.view.inspector.WindowInspector.getGlobalWindowViews()) {
                val at = IntArray(2).also { v.getLocationOnScreen(it) }
                android.graphics.Canvas(b).apply { if (at[1] == 0 && v.height < 1720 && v.height > 0) translate((800f - v.width) / 2, (1720f - v.height) / 2); v.draw(this) }
            }
        }
        File("build/captures").apply { mkdirs() }.resolve("$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun fill() { Library.add(Book("b2", "Vingt mille lieues sous les mers", "Jules Verne", created = 1)); Library.add(Book("b3", "Emma", "Jane Austen", "en", 2)); Library.add(demo()); App.settings.position("demo", "p1", 3, 0) }

    @Test fun vide() = shot("vide") { Root() }
    @Test fun bibliotheque() = shot("bibliotheque", before = ::fill) { Root() }
    /** Comme si les voix et l'IA étaient téléchargées. */
    private fun installed() { fill(); for (p in listOf(com.discolow.conteur.ai.Packs.E2B, com.discolow.conteur.ai.Packs.NATURAL)) (p.files.map { it.name } + "ok").forEach { File(com.discolow.conteur.ai.Packs.dir(App.app, p), it).writeText("") } }
    @Test fun livre() = shot("livre", before = ::installed) { Root(listOf("library", "book:demo")) }
    @Test fun methode() = shot("methode", before = ::installed,
        act = { rule.onNodeWithText("Relire ce livre avec l'IA").performScrollTo().performClick() }) { Root(listOf("library", "book:demo")) }
    @Test fun ajouter() = shot("ajouter", before = ::fill) { Root(listOf("library", "book:b2")) }
    @Test fun lecture() = shot("lecture", before = ::fill) { Root(listOf("library", "read:demo")) }
    /** Une petite pièce inventée. */
    private fun play() {
        val p = listOf("Le bal du phare", "La salle des machines, à marée haute. Lina graisse un rouage.", "TIBOR, essoufflé. — Du courrier ! Et pas des factures, pour une fois.",
            "LINA, sans se retourner. — Pose ça sur l'établi. Et essuie tes pieds.", "Mme Corvol entre, trempée, une valise à la main.", "MME CORVOL, très digne. — Je cherche le bal.",
            "LINA, bas. — Elle a bien dit « le bal » ?", "TIBOR. — Soixante marches pour danser, c'est qu'elle y tient.", "MME CORVOL. — Jeune homme, j'en ai monté davantage pour moins que ça.", "Tibor regarda la valise, puis la mer. Alors il alluma la grande lampe.")
            .mapIndexed { i, t -> Para(listOf(Seg(t)), i == 0) }
        Library.add(Theatre.recast(Book("piece", "Le bal du phare", sessions = listOf(Session("s", 1_766_000_000_000, "x", "phare.pdf", Stage.DONE, pdf = true, pages = listOf(Page("p", 1, paras = p, exact = true))))), "s"))
        App.settings.position("piece", "p", 5, 0)
    }
    @Test fun theatre() = shot("theatre", before = ::play) { Root(listOf("library", "read:piece")) }
    @Test fun lectureNuit() = shot("lecture_nuit", true, before = ::fill) { Root(listOf("library", "read:demo")) }
    @Test fun personnages() = shot("personnages", before = ::fill) { Root(listOf("library", "cast:demo")) }
    @Test fun fiche() = shot("fiche", before = ::fill, act = { rule.onNodeWithText("Morvan").performClick() }) { Root(listOf("library", "cast:demo")) }
    @Test fun corriger() = shot("corriger", before = ::fill, act = { rule.onAllNodesWithText("Une promesse", substring = true)[0].performTouchInput { longClick(center) } }) { Root(listOf("library", "read:demo")) }
    /** Coulisses d'une page : une image fabriquée avec le texte de démonstration, lue pour de bon par PaddleOCR. */
    private fun behind() {
        fill(); App.settings.aiEyes = true
        val b = Library.get("demo")!!; val p = b.sessions[0].pages[0]; val dir = Library.dir("demo")
        val bmp = Bitmap.createBitmap(1000, 1500, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(bmp); c.drawColor(0xFFE9E4D8.toInt())
        val paint = android.text.TextPaint().apply { textSize = 34f; color = 0xFF2A2620.toInt(); isAntiAlias = true; typeface = android.graphics.Typeface.SERIF }
        c.translate(80f, 70f); android.text.StaticLayout.Builder.obtain(p.paras.joinToString("\n") { it.text }, 0, minOf(1100, p.paras.joinToString("\n") { it.text }.length), paint, 840).setLineSpacing(8f, 1f).build().draw(c)
        val g = com.discolow.conteur.ocr.Pictures.gray(bmp)
        val ocr = com.discolow.conteur.ocr.Paddle(File("src/main/assets/ocr/lignes.onnx").readBytes(), File("src/main/assets/ocr/lettres.onnx").readBytes())
        Decode.flat(dir, "p0.jpg").writeBytes(com.discolow.conteur.ocr.Pictures.jpeg(g, 90)); File(dir, "p0.jpg").writeBytes(com.discolow.conteur.ocr.Pictures.jpeg(g, 90))
        val lines = ocr.read(g); val cut = Eyes.cuts(g)
        Decode.save(dir, "p0.jpg", Decode(Decode.PADDLE, Decode.raw(lines), cut.take(2).map { r -> Exchange(Decode.LOOK, Eyes.PROMPT, lines.filter { l -> l.words[0].let { (it.t + it.b) / 2 } in r.first.toFloat()..r.last.toFloat() }.joinToString("\n") { it.text }, r.first / g.height.toFloat(), r.last / g.height.toFloat()) }))
        Library.update("demo") { x -> x.copy(sessions = x.sessions.mapIndexed { i, s -> if (i == 0) s.copy(pages = s.pages.mapIndexed { k, q -> if (k == 0) q.copy(image = "p0.jpg") else q }) else s }) }
    }
    @Test fun decodage() = shot("decodage", before = ::behind, act = { Thread.sleep(1500) }) { Root(listOf("library", "decode:demo|p0")) }
    @Test fun decodageIa() = shot("decodage_ia", before = ::behind, act = { Thread.sleep(1500); rule.waitForIdle(); rule.onNode(hasScrollAction()).performScrollToIndex(3) }) { Root(listOf("library", "decode:demo|p0")) }
    @Test fun options() = shot("options", before = ::fill, act = { rule.onNodeWithContentDescription("Options de lecture").performClick() }) { Root(listOf("library", "read:demo")) }
    @Test fun reglages() = shot("reglages") { Root(listOf("library", "settings")) }
}
