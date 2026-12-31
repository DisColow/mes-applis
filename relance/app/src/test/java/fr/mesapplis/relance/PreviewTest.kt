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
                task("z", "Rappeler le plombier", "Perso", day.minusDays(9)),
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
        MainActivity.testTasks = null
        MainActivity.testEvents = null
        MainActivity.testPending = null
        MainActivity.testNow = null
        MainActivity.testTab = null
        MainActivity.testCalendars = null
        RitualTest.reset()
        BriefActivity.testData = null
        BriefActivity.testRemaining = null
        BriefActivity.testNow = null
        BriefActivity.testDone = null
    }

    private fun save(bmp: Bitmap, name: String) {
        val small = Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
        File(out, "$name.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun <A : Activity> shoot(name: String, cls: Class<A>, overlay: ((Canvas) -> Unit)? = null,
                                     prepare: (A) -> Unit = {}) {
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
        overlay?.invoke(Canvas(bmp))
        save(bmp, name)
        ctl.pause().stop().destroy()
    }

    private fun findEdit(v: View): android.widget.EditText? {
        if (v is android.widget.EditText) return v
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) findEdit(v.getChildAt(i))?.let { return it }
        return null
    }

    private fun scrollOf(v: View): ScrollView? {
        if (v is ScrollView) return v
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) scrollOf(v.getChildAt(i))?.let { return it }
        return null
    }

    @Test fun captures() {
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.setPriorities(day, setOf("c"))
        prefs.setPostponeCounts(mapOf("b" to 3, "a" to 1))
        // Un créneau calé demain à 9h (en vrai temps : le badge se calcule par rapport à maintenant).
        val tomorrow9 = LocalDate.now(zone).plusDays(1).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        prefs.linkTask("e", Question("9@$tomorrow9", "Réserver le train pour Noël", "", tomorrow9, tomorrow9 + 1_800_000))
        BriefActivity.testData = data()
        BriefActivity.testNow = LocalTime.of(7, 42)
        BriefActivity.testRemaining = 23
        BriefActivity.testDone = setOf("a", "d")
        shoot("matin-haut", BriefActivity::class.java)

        BriefActivity.testRemaining = 0
        shoot("matin-bas", BriefActivity::class.java) { a ->
            val s = scrollOf(a.window.decorView)!!
            s.scrollTo(0, s.getChildAt(0).height)
            // Simule la fin du défilement (dans l'appli, c'est l'écouteur de défilement qui le fait).
            a.javaClass.getDeclaredMethod("checkEnd").apply { isAccessible = true }.invoke(a)
        }

        val d = data()
        Prefs(RuntimeEnvironment.getApplication()).apply {
            morningEnabled = true
            tasksConnected = true
            account = "moi@gmail.com"
            addAnswer(Answer("x3", "Sport", at(19, d = day.minusDays(2)), done = true, taskCreated = false, ticked = true))
            addAnswer(Answer("x2", "Préparer le devis Martin", at(16, d = day.minusDays(1)), done = false, taskCreated = true))
            addAnswer(Answer("x1", "Réunion budget", at(11, d = day.minusDays(1)), done = true, taskCreated = false, ticked = true))
        }
        MainActivity.testTasks = d.tasks
        MainActivity.testEvents = d.events
        MainActivity.testPending = d.unanswered
        MainActivity.testNow = day.atTime(10, 40)
        MainActivity.testCalendars = listOf(
            CalendarInfo(1, "Perso", "moi@gmail.com", true),
            CalendarInfo(2, "Travail", "moi@gmail.com", true),
            CalendarInfo(3, "Jours fériés en France", "moi@gmail.com", false),
        )
        MainActivity.testTab = MainActivity.TAB_TODAY
        shoot("accueil", MainActivity::class.java)
        shoot("accueil-bas", MainActivity::class.java) { a ->
            val s = scrollOf(a.window.decorView)!!
            s.scrollTo(0, s.getChildAt(0).height)
        }
        // « Et ensuite ? » après avoir coché une tâche (la fenêtre est dessinée par-dessus l'écran).
        var dialog: android.app.Dialog? = null
        shoot("suite", MainActivity::class.java, overlay = { c ->
            val dlg = dialog!!
            val v = dlg.window!!.decorView
            val w = (c.width * 0.9f).toInt()
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(c.height, View.MeasureSpec.AT_MOST))
            v.layout(0, 0, v.measuredWidth, v.measuredHeight)
            c.drawRect(0f, 0f, c.width.toFloat(), c.height.toFloat(), android.graphics.Paint().apply { color = 0x8C000000.toInt() })
            c.save()
            c.translate((c.width - v.measuredWidth) / 2f, c.height * 0.30f)
            v.draw(c)
            c.restore()
        }) { a ->
            FollowUp.ask(a, "Préparer le devis Martin", "Travail", force = true)
            dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
            // Laisse jouer l'arrivée de la fenêtre et la coche.
            repeat(3) { org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS) }
            (findEdit(dialog!!.window!!.decorView))?.apply { setText("Relancer Martin pour la signature"); clearFocus() }
        }
        MainActivity.testTab = MainActivity.TAB_SETTINGS
        shoot("reglages", MainActivity::class.java)
        shoot("reglages-rituels", MainActivity::class.java) { a ->
            val s = scrollOf(a.window.decorView)!!
            s.scrollTo(0, (s.getChildAt(0).height * 0.475).toInt())
        }

        // Rituels
        RitualTest.tasks = d.tasks
        RitualTest.pending = d.unanswered
        RitualTest.doneToday = listOf("Acheter le cadeau de Léa", "Envoyer le bilan mensuel")
        RitualTest.now = day.atTime(20, 45)
        prefs.setPriorities(day.plusDays(1), setOf("a", "e"))
        shoot("soir", EveningActivity::class.java)
        shoot("soir-bas", EveningActivity::class.java) { a ->
            val s = scrollOf(a.window.decorView)!!
            s.scrollTo(0, s.getChildAt(0).height)
        }
        RitualTest.now = day.minusDays(1).atTime(18, 10)
        RitualTest.events = { dd ->
            when (dd) {
                day -> d.events
                day.plusDays(1) -> listOf(CalendarRepo.DayEvent("Réunion projet", at(10, d = dd), at(11, d = dd), false))
                day.plusDays(3) -> listOf(CalendarRepo.DayEvent("Dîner chez Paul", at(20, d = dd), at(22, d = dd), false))
                else -> emptyList()
            }
        }
        RitualTest.forced = true
        shoot("revue", WeekActivity::class.java)
        shoot("revue-bas", WeekActivity::class.java) { a ->
            val s = scrollOf(a.window.decorView)!!
            s.scrollTo(0, s.getChildAt(0).height)
        }
        RitualTest.forced = false
        RitualTest.now = day.atTime(9, 5)
        shoot("escalade", EscalationActivity::class.java)
    }
}
