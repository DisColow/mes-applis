package fr.mesapplis.miaou

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Captures d'écran de l'appli (pour le README).
 * Lancer avec : PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'
 * Les images sont écrites dans app/build/preview.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-xxhdpi")
class PreviewTest {
    private val out = File("build/preview").apply { mkdirs() }
    private val ctx get() = RuntimeEnvironment.getApplication()

    @Before fun setUp() {
        MainActivity.testFige = true
        Memoire(ctx).historique = listOf("Coucou mon minou !", "Tu veux jouer avec la souris ?", "Bonne nuit")
    }

    @After fun tearDown() {
        MainActivity.testOnglet = null
        MainActivity.testPhrase = null
        MainActivity.testPosition = null
        MainActivity.testEcoute = null
    }

    private fun find(v: View, pred: (View) -> Boolean): View? {
        if (pred(v)) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), pred)?.let { return it }
        return null
    }

    private fun shoot(name: String, scrollDp: Int = 0) {
        val ctl = Robolectric.buildActivity(MainActivity::class.java).setup()
        val act = ctl.get()
        val root = act.window.decorView
        val dm = act.resources.displayMetrics
        fun layout() {
            root.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY))
            root.layout(0, 0, dm.widthPixels, dm.heightPixels)
        }
        layout()
        if (scrollDp > 0) {
            (find(root) { it is ScrollView } as ScrollView).scrollTo(0, (scrollDp * dm.density).toInt())
        }
        val bmp = Bitmap.createBitmap(dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        val small = Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
        File(out, "$name.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
        ctl.pause().stop().destroy()
    }

    /** Une phrase traduite, figée au moment où le chat joue la note [note] (au plus fort du son). */
    private fun traduit(name: String, phrase: String, note: Int? = null, scrollDp: Int = 0) {
        MainActivity.testPhrase = phrase
        if (note != null) MainActivity.testPosition = { r ->
            val debut = r.debuts[note]
            val fin = r.debuts.getOrElse(note + 1) { r.pcm.size }
            (debut until fin step Montage.TRANCHE).maxByOrNull { r.volumeA(it) } ?: debut
        }
        shoot(name, scrollDp)
    }

    @Test fun accueil() { Memoire(ctx).historique = emptyList(); shoot("accueil") }
    @Test fun ecoute() { Memoire(ctx).historique = emptyList(); MainActivity.testEcoute = "J'ai faim, donne-moi des croquettes"; shoot("ecoute") }
    @Test fun faim() = traduit("traduction-faim", "J'ai faim, donne-moi des croquettes !", note = 1)
    @Test fun faimSuite() = traduit("traduction-faim-suite", "J'ai faim, donne-moi des croquettes !", scrollDp = 560)
    @Test fun colere() = traduit("traduction-colere", "Arrête, dégage !", note = 1)
    @Test fun amour() = traduit("traduction-amour", "Je t'aime mon minou", note = 1)
    @Test fun question() = traduit("traduction-question", "Tu as passé une bonne journée ?", note = 1)

    @Test fun sons() { MainActivity.testOnglet = 1; shoot("les-sons") }
    @Test fun sonsSuite() { MainActivity.testOnglet = 1; shoot("les-sons-suite", scrollDp = 1300) }
    @Test fun explications() { MainActivity.testOnglet = 2; shoot("comment-ca-marche") }
    @Test fun sources() { MainActivity.testOnglet = 2; shoot("les-etudes", scrollDp = 900) }
    @Test fun enregistrements() { MainActivity.testOnglet = 2; shoot("les-enregistrements", scrollDp = 5000) }

    @Config(qualifiers = "w400dp-h860dp-night-xxhdpi")
    @Test fun sombre() = traduit("sombre", "Coucou mon minou !", note = 1)
}
