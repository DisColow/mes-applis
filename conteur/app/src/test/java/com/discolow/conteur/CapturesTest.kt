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
            Session("s1", 1_766_000_000_000, "x", "VID_2041.mp4", Stage.DONE, aiDone = true, pages = out),
            Session("s2", 1_766_300_000_000, "x", "Port-Maudit.pdf", Stage.DONE, aiDone = true, pdf = true, pages = List(24) { Page("pdf$it", 15 + it) })), characters = cast.list))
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
    @Test fun livre() = shot("livre", before = ::fill) { Root(listOf("library", "book:demo")) }
    @Test fun ajouter() = shot("ajouter", before = ::fill) { Root(listOf("library", "book:b2")) }
    @Test fun lecture() = shot("lecture", before = ::fill) { Root(listOf("library", "read:demo")) }
    @Test fun lectureNuit() = shot("lecture_nuit", true, before = ::fill) { Root(listOf("library", "read:demo")) }
    @Test fun personnages() = shot("personnages", before = ::fill) { Root(listOf("library", "cast:demo")) }
    @Test fun fiche() = shot("fiche", before = ::fill, act = { rule.onNodeWithText("Morvan").performClick() }) { Root(listOf("library", "cast:demo")) }
    @Test fun corriger() = shot("corriger", before = ::fill, act = { rule.onAllNodesWithText("Une promesse", substring = true)[0].performTouchInput { longClick(center) } }) { Root(listOf("library", "read:demo")) }
    @Test fun options() = shot("options", before = ::fill, act = { rule.onNodeWithContentDescription("Options de lecture").performClick() }) { Root(listOf("library", "read:demo")) }
    @Test fun reglages() = shot("reglages") { Root(listOf("library", "settings")) }
}
