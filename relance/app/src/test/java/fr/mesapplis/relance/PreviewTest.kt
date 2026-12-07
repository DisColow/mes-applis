package fr.mesapplis.relance

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.ScrollView
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone

/**
 * Captures d'écran pour le README, avec une journée fictive.
 * Lancer avec : PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'
 * Les images sont écrites dans app/build/preview.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-xxhdpi", application = android.app.Application::class)
class PreviewTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val day = LocalDate.of(2026, 12, 7)
    private val out = File("build/preview").apply { mkdirs() }

    private fun at(h: Int, m: Int = 0, d: LocalDate = day) = d.atTime(h, m).atZone(zone).toInstant().toEpochMilli()

    private fun data(): BriefData {
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        val ev = { t: String, b: Long, e: Long -> CalendarRepo.DayEvent(t, b, e, false) }
        fun task(id: String, t: String, list: String, due: LocalDate?) = GTask(list, list, id, t, "", due)
        return BriefData(
            day,
            events = listOf(
                CalendarRepo.DayEvent("Anniversaire de Léa", at(0), at(0, d = day.plusDays(1)), true),
                ev("Point d'équipe", at(9, 30), at(10, 15)),
                ev("Dentiste", at(12, 45), at(13, 30)),
                ev("Appel avec la banque", at(17), at(17, 30)),
            ),
            unanswered = listOf(
                Question("1@1", "Préparer le devis Martin", "", at(15, d = day.minusDays(1)), at(16, d = day.minusDays(1))),
            ),
            tasks = listOf(
                task("a", "Renvoyer le formulaire de la mutuelle", "Perso", day.minusDays(3)),
                task("b", "Relire la présentation", "Travail", day.minusDays(1)),
                task("c", "Acheter le cadeau de Léa", "Perso", day),
                task("d", "Payer la cantine", "Perso", day),
                task("e", "Réserver le train pour Noël", "Perso", day.plusDays(2)),
                task("f", "Envoyer le bilan mensuel", "Travail", day.plusDays(4)),
                task("g", "Renouveler le passeport", "Perso", day.plusDays(40)),
                task("h", "Trier les photos de vacances", "Perso", null),
                task("i", "Apprendre les bases de l'espagnol", "Perso", null),
            ),
        )
    }

    @After fun tearDown() {
        BriefActivity.testData = null
        BriefActivity.testRemaining = null
        BriefActivity.testNow = null
    }

    private fun save(bmp: Bitmap, name: String) {
        val small = Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
        File(out, "$name.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun <A : Activity> shoot(name: String, cls: Class<A>, prepare: (A) -> Unit = {}) {
        val ctl = Robolectric.buildActivity(cls)
        ctl.setup()
        val act = ctl.get()
        val root = act.window.decorView
        val dm = act.resources.displayMetrics
        fun layout() {
            root.measure(
                View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY),
            )
            root.layout(0, 0, dm.widthPixels, dm.heightPixels)
        }
        layout()
        prepare(act)
        layout()
        val bmp = Bitmap.createBitmap(dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        save(bmp, name)
        ctl.pause().stop().destroy()
    }

    private fun scrollOf(v: View): ScrollView? {
        if (v is ScrollView) return v
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) scrollOf(v.getChildAt(i))?.let { return it }
        return null
    }

    @Test fun captures() {
        BriefActivity.testData = data()
        BriefActivity.testNow = LocalTime.of(7, 42)
        BriefActivity.testRemaining = 23
        shoot("matin-haut", BriefActivity::class.java)

        BriefActivity.testRemaining = 0
        shoot("matin-bas", BriefActivity::class.java) { a ->
            val s = scrollOf(a.window.decorView)!!
            s.scrollTo(0, s.getChildAt(0).height)
            // Simule la fin du défilement (dans l'appli, c'est l'écouteur de défilement qui le fait).
            a.javaClass.getDeclaredMethod("checkEnd").apply { isAccessible = true }.invoke(a)
        }

        Prefs(RuntimeEnvironment.getApplication()).morningEnabled = true
        shoot("accueil", MainActivity::class.java)
    }
}
