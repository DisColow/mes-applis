package com.discolow.emdr.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import com.discolow.emdr.bls.BlsConfig
import com.discolow.emdr.bls.BlsView
import com.discolow.emdr.bls.Tones
import com.discolow.emdr.data.Phases
import com.discolow.emdr.data.Session
import com.discolow.emdr.data.SetNote
import com.discolow.emdr.data.Settings
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Rend les écrans en images PNG dans build/preview (pour le README). Lancer avec PREVIEW=1. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class PreviewTest {

    @Before
    fun only() = assumeTrue(System.getenv("PREVIEW") == "1")

    private fun settings(accepted: Boolean = true) = Settings(RuntimeEnvironment.getApplication()).apply {
        this.accepted = accepted
        safeName = "La crique"
        safeDescription = "Une petite plage de sable clair entre les rochers, l'eau turquoise, des pins parasols qui font de l'ombre."
        safeSenses = "Le bruit régulier des vagues, l'odeur de la résine et du sel, le soleil tiède sur les bras."
        safeWord = "crique"
    }

    private fun sample(): Session {
        val now = System.currentTimeMillis()
        return Session(
            start = now - 38 * 60_000, title = "La remarque de mon chef en réunion",
            image = "Tout le monde me regarde, je deviens rouge",
            negative = "Je suis nul(le)", positive = "Je suis quelqu'un de bien", vocStart = 2, sudStart = 6, body = "Gorge, Ventre",
        ).apply {
            emotions.addAll(listOf("Honte", "Colère"))
            sets.add(SetNote(Phases.DESENSITIZATION, "Ma gorge se serre, je revois son visage"))
            sets.add(SetNote(Phases.DESENSITIZATION, "Colère, j'aurais voulu répondre"))
            sets.add(SetNote(Phases.DESENSITIZATION, "Je repense à l'école, au tableau"))
            sets.add(SetNote(Phases.DESENSITIZATION, "Ça s'éloigne, c'est plus flou", sud = 2))
            sets.add(SetNote(Phases.DESENSITIZATION, "Il était stressé lui aussi"))
            sets.add(SetNote(Phases.DESENSITIZATION, "Neutre", sud = 0))
            sets.add(SetNote(Phases.INSTALLATION, voc = 5))
            sets.add(SetNote(Phases.INSTALLATION, voc = 6))
            sets.add(SetNote(Phases.INSTALLATION, voc = 6))
            sets.add(SetNote(Phases.BODY_SCAN))
            bodyClear = true
        }
    }

    private fun activity(): MainActivity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun save(bmp: Bitmap, name: String) {
        val out = File("build/preview").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Rend tout le contenu (même ce qui dépasse de l'écran) d'une page qui défile. */
    private fun render(a: MainActivity, name: String, maxHeight: Int = 4200) {
        val content = a.window.decorView.findViewById<ViewGroup>(android.R.id.content)
        val root = (content.getChildAt(0) as ViewGroup).getChildAt(0)
        val w = 1200
        val target: View
        val h: Int
        if (root is ScrollView) {
            target = root.getChildAt(0)
            target.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            h = target.measuredHeight.coerceAtMost(maxHeight)
        } else {
            target = root
            h = 2580
            target.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        }
        target.layout(0, 0, w, target.measuredHeight)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Palette.of(a).bg)
        target.draw(canvas)
        save(bmp, name)
    }

    private fun screen(name: String, setup: (MainActivity) -> Unit) {
        val a = activity()
        setup(a)
        render(a, name)
    }

    @Test fun accueil() { settings(); screen("accueil") { } }

    @Test fun accueilSombre() {
        RuntimeEnvironment.setQualifiers("+night")
        settings(); screen("accueil-sombre") { }
    }

    @Test fun bienvenue() { settings(accepted = false); screen("bienvenue") { } }

    @Test fun evaluation() {
        settings()
        screen("evaluation") { a -> a.session = sample(); a.go(FeelingsScreen()) }
    }

    @Test fun penseeNegative() {
        settings()
        screen("pensee-negative") { a -> a.session = sample(); a.go(NegativeScreen()) }
    }

    @Test fun avantSerie() {
        settings()
        screen("serie-avant") { a -> a.session = sample().apply { sets.clear() }; a.go(desensitizationSet(a, first = true)) }
    }

    /** La série en cours : boule vers la droite, compteur. */
    private fun running(a: MainActivity, position: Double, count: String) {
        val root = a.window.decorView.findViewById<ViewGroup>(android.R.id.content).getChildAt(0).let { (it as ViewGroup).getChildAt(0) } as FrameLayout
        (root.getChildAt(0) as BlsView).position = position
        val top = root.getChildAt(1) as ViewGroup
        (top.getChildAt(0) as TextView).text = count
        (top.getChildAt(1) as TextView).apply { textSize = 13f; alpha = 0.45f }
        root.getChildAt(2).visibility = View.GONE
        ((root.getChildAt(3) as ViewGroup).getChildAt(0)).visibility = View.VISIBLE
    }

    @Test fun serieEnCours() {
        settings()
        screen("serie-en-cours") { a ->
            a.session = sample().apply { sets.clear() }
            a.go(desensitizationSet(a, first = true))
            running(a, 0.55, "14 / 24")
        }
    }

    @Test fun serieCotes() {
        settings().apply { visual = BlsConfig.VISUAL_SIDES; color = 1; sound = Tones.BEEPS }
        screen("serie-cotes") { a ->
            a.go(BlsScreen("Croisez les bras et tapotez du côté qui s'allume.", a.settings.config(), {}, {}))
            running(a, -0.95, "7 / 24")
        }
    }

    @Test fun apresSerie() {
        settings()
        screen("apres-serie") { a -> a.session = sample().apply { while (sets.size > 3) sets.removeAt(sets.size - 1) }; a.go(AfterSetScreen()) }
    }

    @Test fun retourAuSouvenir() {
        settings()
        screen("retour-souvenir") { a ->
            a.session = sample().apply { while (sets.size > 5) sets.removeAt(sets.size - 1) }
            val s = SudCheckScreen()
            a.go(s)
            // Simule le choix « 1 ».
            val f = SudCheckScreen::class.java.getDeclaredField("value"); f.isAccessible = true; f.setInt(s, 1)
            a.render()
        }
    }

    @Test fun cloture() {
        settings()
        screen("cloture") { a -> a.session = sample(); a.go(ClosureScreen()) }
    }

    @Test fun carnet() {
        settings()
        screen("carnet") { a ->
            val s1 = sample().apply { status = Phases.STATUS_COMPLETE }
            val s2 = Session(start = s1.start - 3 * 86_400_000L, title = "La dispute avec ma sœur", sudStart = 5, vocStart = 3, positive = "J'ai le droit de dire non").apply {
                sets.add(SetNote(Phases.DESENSITIZATION, sud = 3)); status = Phases.STATUS_PARTIAL
            }
            a.journal.save(s1); a.journal.save(s2)
            a.go(JournalScreen())
        }
    }

    @Test fun detail() {
        settings()
        screen("detail") { a -> val s = sample().apply { status = Phases.STATUS_COMPLETE }; a.journal.save(s); a.go(SessionDetailScreen(s.id)) }
    }

    @Test fun reglages() { settings(); screen("reglages") { a -> a.go(SettingsScreen()) } }

    @Test fun lieuSur() { settings(); screen("lieu-sur") { a -> a.go(SafePlaceScreen()) } }

    @Test fun stabiliser() {
        settings()
        screen("stabiliser") { a -> a.session = sample(); a.go(StabilizeScreen(true, { }, { })) }
    }

    @Test fun respirer() { settings(); screen("respirer") { a -> a.go(BreathScreen()) } }

    @Test
    fun logo() {
        val ctx = RuntimeEnvironment.getApplication()
        val size = 432
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val d = ctx.getDrawable(com.discolow.emdr.R.mipmap.ic_launcher)!!
        d.setBounds(0, 0, size, size)
        d.draw(Canvas(bmp))
        save(bmp, "logo")
    }
}
