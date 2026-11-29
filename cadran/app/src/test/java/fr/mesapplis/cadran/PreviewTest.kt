package fr.mesapplis.cadran

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone

/**
 * Captures d'écran de l'appli (pour le README), avec une journée fictive.
 * Lancer avec : PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'
 * Les images sont écrites dans app/build/preview.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-xxhdpi")
class PreviewTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val today = LocalDate.of(2026, 11, 30)
    private val out = File("build/preview").apply { mkdirs() }

    private fun at(d: LocalDate, h: Int, m: Int = 0) =
        LocalDateTime.of(d, LocalTime.of(h, m)).atZone(zone).toInstant().toEpochMilli()

    private val blue = 0xFF039BE5.toInt()
    private val green = 0xFF33B679.toInt()
    private val orange = 0xFFF4511E.toInt()
    private val purple = 0xFF8E24AA.toInt()
    private val yellow = 0xFFF6BF26.toInt()
    private val grey = 0xFF616161.toInt()

    private fun sample(d: LocalDate): List<Event> = when (d) {
        today -> listOf(
            Event(1, "Sommeil", at(d.minusDays(1), 23), at(d, 7), grey),
            Event(2, "Sport", at(d, 7, 15), at(d, 8, 15), green, location = "Salle"),
            Event(3, "Réunion d'équipe", at(d, 9), at(d, 10, 30), blue, location = "Bureau 2"),
            Event(4, "Point projet", at(d, 10), at(d, 11), purple),
            Event(5, "Déjeuner avec Léa", at(d, 12, 30), at(d, 14), orange, location = "Le Bistrot"),
            Event(6, "Appel client", at(d, 15), at(d, 15, 45), blue),
            Event(7, "Dentiste", at(d, 17, 30), at(d, 18, 15), yellow),
            Event(8, "Cinéma", at(d, 20, 30), at(d, 23), purple),
            Event(9, "Anniversaire de Paul", d.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli(),
                d.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli(), green, allDay = true),
        )
        today.plusDays(1) -> listOf(
            Event(10, "Train pour Lyon", at(d, 8), at(d, 10, 5), orange),
            Event(11, "Visite du chantier", at(d, 11), at(d, 16), blue, location = "Lyon"),
            Event(12, "Retour", at(d, 18), at(d, 20), orange),
        )
        else -> emptyList()
    }

    @Before fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        MainActivity.testSource = ::sample
        MainActivity.testNow = { at(today, 11, 20) }
        DayWidget.testSource = ::sample
        DayWidget.testNow = { at(today, 11, 20) }
    }

    @After fun tearDown() {
        MainActivity.testSource = null
        MainActivity.testNow = null
        DayWidget.testSource = null
        DayWidget.testNow = null
    }

    private fun shoot(name: String, prepare: (MainActivity) -> Unit = {}) {
        val ctl = Robolectric.buildActivity(MainActivity::class.java).setup()
        val act = ctl.get()
        prepare(act)
        val root = act.window.decorView
        val dm = act.resources.displayMetrics
        root.measure(
            View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, dm.widthPixels, dm.heightPixels)
        val bmp = Bitmap.createBitmap(dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        // Réduite de moitié pour le README.
        val small = Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
        File(out, "$name.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
        ctl.pause().stop().destroy()
    }

    private fun clockOf(a: MainActivity): ClockView {
        fun find(v: View): ClockView? = when (v) {
            is ClockView -> v
            is android.view.ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { find(v.getChildAt(it)) }
            else -> null
        }
        return find(a.window.decorView)!!
    }

    @Test fun aujourdhui() = shoot("aujourdhui")

    @Test fun evenementTouche() = shoot("evenement-touche") { a ->
        val c = clockOf(a)
        c.selected = c.placed.first { it.event.id == 5L }
        a.onEventTapped(c.selected)
    }

    @Test fun demain() = shoot("demain") { a -> a.onSwipe(1) }

    @Test fun jourLibre() = shoot("jour-libre") { a -> a.onSwipe(-1) }

    @Test fun midiEnHaut() {
        Prefs(RuntimeEnvironment.getApplication()).noonTop = true
        shoot("midi-en-haut")
        Prefs(RuntimeEnvironment.getApplication()).noonTop = false
    }

    /** Le widget, posé sur un fond d'écran d'accueil fictif (taille 3 × 3 cases). */
    @Test fun widget() {
        val ctx = RuntimeEnvironment.getApplication()
        val d = ctx.resources.displayMetrics.density
        val side = (220 * d).toInt()
        val dial = DayWidget.render(ctx, side)
        val w = (300 * d).toInt()
        val h = (300 * d).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
                0xFF5C6BC0.toInt(), 0xFF26A69A.toInt(), android.graphics.Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        c.drawBitmap(dial, (w - side) / 2f, (h - side) / 2f, null)
        val small = Bitmap.createScaledBitmap(bmp, w / 2, h / 2, true)
        File(out, "widget.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Config(qualifiers = "w400dp-h860dp-night-xxhdpi")
    @Test fun sombre() = shoot("sombre")
}
