package fr.mesapplis.croix

import android.app.Activity
import android.app.Notification
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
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
import java.time.ZoneId
import java.util.TimeZone

/**
 * Captures d'écran de l'appli (pour le README), avec un carnet fictif.
 * Lancer avec : PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'
 * Les images sont écrites dans app/build/preview.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-xxhdpi")
class PreviewTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val today = LocalDate.of(2026, 12, 5)  // un samedi : la semaine est presque pleine
    private val out = File("build/preview").apply { mkdirs() }
    private val ctx get() = RuntimeEnvironment.getApplication()

    private fun at(daysAgo: Int, h: Int, m: Int = 0) =
        today.minusDays(daysAgo.toLong()).atTime(h, m).atZone(zone).toInstant().toEpochMilli()

    @Before fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        Reminders.testNow = { at(0, 16, 40) }
        AmbientField.testTime = 14f
        val s = Store(ctx)
        s.onboarded = true
        val c = listOf(
            Croix(1, "Me moquer de quelqu'un", "Je fais rire les gens sans me moquer de personne. Si rien ne me vient, je me tais."),
            Croix(2, "Dire quelque chose de blessant", "Je respire, je compte jusqu'à trois et je me demande si ma phrase sera utile."),
            Croix(3, "Répondre sous le coup de l'énervement", "Je dis « je te réponds dans cinq minutes », puis je m'éloigne pour me calmer."),
            Croix(4, "Couper la parole", "J'attends que la personne ait fini sa phrase, puis je reformule ce qu'elle vient de dire.", active = false),
        )
        s.croix = c
        // Pour que l'impulsion du jour soit « me moquer » sur toutes les captures.
        val shift = Math.floorMod(today.toEpochDay(), 3L).toInt()
        s.croix = c.mapIndexed { i, x -> if (i < 3) x.copy(id = (Math.floorMod(i + shift, 3) + 1).toLong()) else x }
        val moquer = s.croix[0].id
        val blessant = s.croix[1].id
        val enerve = s.croix[2].id
        var id = 100L
        fun held(d: Int, h: Int, m: Int, cx: Long?) = Entry(id++, at(d, h, m), Kind.HELD, cx)
        fun slip(d: Int, h: Int, m: Int, cx: Long?, t: List<String>, note: String = "", rep: Boolean = false) =
            Entry(id++, at(d, h, m), Kind.SLIP, cx, t, note, rep)
        s.entries = listOf(
            held(6, 10, 5, moquer), slip(6, 18, 40, blessant, listOf("Fatigue", "Énervement")),
            held(5, 12, 30, moquer), held(5, 13, 10, enerve), slip(5, 19, 5, moquer, listOf("En groupe", "Pour faire rire"), rep = true),
            held(4, 9, 15, blessant), held(4, 17, 50, moquer),
            held(3, 12, 45, moquer), held(3, 14, 0, moquer), slip(3, 18, 20, enerve, listOf("Fatigue", "Faim"), rep = true),
            held(2, 11, 0, enerve), held(2, 18, 30, moquer), held(2, 21, 10, blessant),
            held(1, 12, 20, moquer), slip(1, 22, 15, moquer, listOf("Alcool", "En groupe", "Pour faire rire"), "Blague sur la coupe de Léa"),
            held(0, 9, 40, moquer), held(0, 12, 50, blessant), held(0, 13, 15, moquer),
            slip(0, 15, 30, blessant, listOf("Fatigue", "Énervement"), "Remarque sèche à Sam en réunion"),
        )
        s.situations = listOf(
            Situation(201, "Soirée entre amis", listOf(moquer, blessant), intense = true,
                slots = listOf(RiskSlot(0b0110000, 20 * 60, 23 * 60 + 59))),
            Situation(202, "Réunion de travail", listOf(4L, enerve)),
            Situation(203, "Midi avec les collègues", slots = listOf(RiskSlot(RiskSlot.WEEKDAYS, 12 * 60, 14 * 60))),
        )
        // Quelques notes prises pendant une situation, pour la rubrique « Selon la situation ».
        s.entries = s.entries.map { e ->
            val h = java.time.Instant.ofEpochMilli(e.time).atZone(zone)
            when {
                h.hour >= 20 && h.dayOfWeek.value in 5..6 -> e.copy(situationId = 201)
                h.hour in 12..13 && h.dayOfWeek.value <= 5 -> e.copy(situationId = 203)
                else -> e
            }
        }
        s.beforeEvents = true
    }

    @After fun tearDown() {
        Reminders.testNow = null
        AmbientField.testTime = null
        MainActivity.testTab = null
        PauseActivity.testStep = null
        RepairActivity.testStep = null
        InterruptActivity.testRemaining = null
        MainActivity.testIntro = null
    }

    private fun save(bmp: Bitmap, name: String) {
        val small = Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
        File(out, "$name.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun <A : Activity> shoot(name: String, cls: Class<A>, intent: Intent? = null, prepare: (A) -> Unit = {}) {
        val ctl = if (intent != null) Robolectric.buildActivity(cls, intent) else Robolectric.buildActivity(cls)
        ctl.setup()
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
        save(bmp, name)
        ctl.pause().stop().destroy()
    }

    private fun main(name: String, tab: Int, scrollDp: Int = 0) {
        MainActivity.testTab = tab
        shoot(name, MainActivity::class.java) { a ->
            if (scrollDp > 0) {
                val sv = find(a.window.decorView) { it is android.widget.ScrollView } as android.widget.ScrollView
                a.window.decorView.let { r ->
                    val dm = a.resources.displayMetrics
                    r.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY))
                    r.layout(0, 0, dm.widthPixels, dm.heightPixels)
                }
                sv.scrollTo(0, (scrollDp * a.resources.displayMetrics.density).toInt())
            }
        }
    }

    private fun find(v: View, pred: (View) -> Boolean): View? {
        if (pred(v)) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), pred)?.let { return it }
        return null
    }

    private fun all(v: View, pred: (View) -> Boolean): List<View> = buildList {
        if (pred(v)) add(v)
        if (v is ViewGroup) for (i in 0 until v.childCount) addAll(all(v.getChildAt(i), pred))
    }

    @Test fun accueil() = main("accueil", 0)
    @Test fun croix() = main("mes-impulsions", 1)
    @Test fun carnet() = main("carnet", 2)
    @Test fun accueilSuite() = main("accueil-suite", 0, scrollDp = 560)
    @Test fun accueilModeIntensif() {
        Store(ctx).boostUntil = at(0, 18, 40)
        main("accueil-mode-intensif", 0, scrollDp = 560)
    }
    @Test fun carnetSuite() = main("carnet-suite", 2, scrollDp = 560)
    @Test fun carnetSituations() = main("carnet-situations", 2, scrollDp = 690)
    @Test fun situations() = main("situations", 1, scrollDp = 760)
    @Test fun accueilSituations() = main("accueil-situations", 0, scrollDp = 430)
    @Test fun accueilSituationEnCours() {
        Reminders.startSituation(ctx, 202, 120)
        main("accueil-situation-en-cours", 0, scrollDp = 430)
    }
    @Test fun situationEdition() {
        shoot("situation", SituationActivity::class.java, Intent(ctx, SituationActivity::class.java).putExtra("id", 201L))
    }
    @Test fun situationEditionSuite() {
        shoot("situation-suite", SituationActivity::class.java, Intent(ctx, SituationActivity::class.java).putExtra("id", 201L)) { a ->
            val r = a.window.decorView
            val dm = a.resources.displayMetrics
            r.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY))
            r.layout(0, 0, dm.widthPixels, dm.heightPixels)
            (find(r) { it is android.widget.ScrollView } as android.widget.ScrollView).scrollTo(0, (560 * dm.density).toInt())
        }
    }

    @Test fun anciensMomentsARisqueDeviennentUneSituation() {
        val sp = ctx.getSharedPreferences("croix", android.content.Context.MODE_PRIVATE)
        sp.edit().remove("situations").putString("risky", "31;720;840|96;1200;1439").apply()
        val l = Store(ctx).situations
        org.junit.Assert.assertEquals(1, l.size)
        org.junit.Assert.assertEquals(listOf(RiskSlot(31, 720, 840), RiskSlot(96, 1200, 1439)), l[0].slots)
        org.junit.Assert.assertTrue(l[0].croixIds.isEmpty())
        org.junit.Assert.assertFalse(sp.contains("risky"))
        org.junit.Assert.assertEquals(l, Store(ctx).situations)  // une seule fois
    }

    @Test fun noteDuCarnetRetientLaSituation() {
        val s = Store(ctx)
        Reminders.startSituation(ctx, 202, 60)
        s.addEntry(Entry(9999, Reminders.now(), Kind.HELD))
        org.junit.Assert.assertEquals(202L, s.entries.last().situationId)
        Reminders.stopSituation(ctx)
        s.addEntry(Entry(10000, Reminders.now(), Kind.HELD))
        org.junit.Assert.assertNull(s.entries.last().situationId)
    }

    @Test fun reglagesSituations() = main("reglages-situations", 3, scrollDp = 1150)

    @Test fun accueilSituationQuestion() {
        Reminders.testNow = { at(0, 20, 3) }  // samedi 20 h 03 : « Soirée entre amis » vient de commencer
        main("accueil-situation-question", 0, scrollDp = 430)
    }

    @Test fun repondreALaQuestion() {
        val s = Store(ctx)
        Reminders.testNow = { at(0, 20, 3) }
        org.junit.Assert.assertNull(Reminders.situation(s))
        org.junit.Assert.assertEquals(201L, Reminders.pending(s)?.first?.id)
        Reminders.answerSituation(ctx, 201, at(0, 20, 0), true)
        org.junit.Assert.assertEquals(201L, Reminders.situation(s)?.id)
        // La semaine suivante, elle redemande.
        Reminders.testNow = { at(-6, 20, 3) }
        org.junit.Assert.assertNull(Reminders.situation(s))
        Reminders.answerSituation(ctx, 201, at(-6, 20, 0), false)
        org.junit.Assert.assertNull(Reminders.pending(s))
        Reminders.testNow = { at(-6, 22, 0) }
        org.junit.Assert.assertNull(Reminders.situation(s))  // « pas cette fois » : toute la soirée
    }

    @Test fun annulerLaProchaineFois() {
        val s = Store(ctx)
        val sit = s.situationById(201)!!
        val next = Reminders.nextOccurrence(sit)!!
        org.junit.Assert.assertEquals(at(0, 20, 0), next)  // samedi 20 h
        Reminders.skipOccurrence(ctx, sit, next, true)
        Reminders.testNow = { at(0, 20, 3) }
        org.junit.Assert.assertNull(Reminders.pending(s))
        Reminders.testNow = { at(0, 22, 0) }
        org.junit.Assert.assertNull(Reminders.situation(s))
        Reminders.testNow = { at(-6, 21, 0) }  // vendredi suivant : de nouveau active
        org.junit.Assert.assertEquals(201L, Reminders.situation(s)?.id)
    }

    @Test fun accueilSituationAnnulee() {
        val sit = Store(ctx).situationById(201)!!
        Reminders.skipOccurrence(ctx, sit, Reminders.nextOccurrence(sit)!!, true)
        main("accueil-situation-annulee", 0, scrollDp = 430)
    }

    @Test fun arreterUneSituationProgrammee() {
        Reminders.testNow = { at(0, 21, 0) }  // samedi 21 h : « Soirée entre amis » (vendredi et samedi soir)
        val s = Store(ctx)
        org.junit.Assert.assertEquals(201L, Reminders.situation(s)?.id)
        Reminders.stopSituation(ctx)
        org.junit.Assert.assertNull(Reminders.situation(s))
        Reminders.testNow = { at(-6, 21, 0) }  // vendredi suivant
        org.junit.Assert.assertEquals(201L, Reminders.situation(s)?.id)
    }
    @Test fun reglages() = main("reglages", 3)

    private fun intro(name: String, step: Int) {
        Store(ctx).onboarded = false
        MainActivity.testIntro = step
        main(name, 0)
    }

    @Test fun intro1() = intro("presentation-1-bienvenue", 0)
    @Test fun intro2() = intro("presentation-2-comment", 1)
    @Test fun intro3() = intro("presentation-3-la-suite", 2)
    @Test fun intro4() = intro("presentation-4-premieres-impulsions", 3)

    @Test fun accueilDebut() {
        Store(ctx).apply { entries = emptyList(); bracelet = true }
        main("accueil-bien-demarrer", 0)
    }

    private fun guide(name: String, topic: String?, scrollDp: Int = 0) {
        val i = Intent(ctx, GuideActivity::class.java).apply { if (topic != null) putExtra("topic", topic) }
        shoot(name, GuideActivity::class.java, i) { a ->
            if (scrollDp > 0) {
                val dm = a.resources.displayMetrics
                val r = a.window.decorView
                r.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY))
                r.layout(0, 0, dm.widthPixels, dm.heightPixels)
                (find(r) { it is android.widget.ScrollView } as android.widget.ScrollView).scrollTo(0, (scrollDp * dm.density).toInt())
            }
        }
    }

    @Test fun guideListe() = guide("guide", null)
    @Test fun guideCroix() = guide("guide-impulsions", Guide.CROIX)
    @Test fun guideTuile() = guide("guide-tuile", Guide.TUILE)
    @Test fun guideAutorisations() = guide("guide-autorisations", Guide.AUTORISATIONS, scrollDp = 330)

    @Config(qualifiers = "w400dp-h860dp-night-xxhdpi")
    @Test fun sombre() = main("sombre", 0)

    @Test fun pauseRespiration() { PauseActivity.testStep = 0; shoot("pause-1-respirer", PauseActivity::class.java) }
    @Test fun pauseQuestions() { PauseActivity.testStep = 1; shoot("pause-2-questions", PauseActivity::class.java) }
    @Test fun pauseBravo() { PauseActivity.testStep = 2; shoot("pause-3-bravo", PauseActivity::class.java) }

    @Test fun derapage() {
        val i = Intent(ctx, RepairActivity::class.java).putExtra("croix", Store(ctx).croix[0].id)
        shoot("derapage", RepairActivity::class.java, i) { a ->
            all(a.window.decorView) { it is android.widget.TextView && it !is EditText &&
                (it as android.widget.TextView).text.toString() in setOf("En groupe", "Pour faire rire") }.forEach { it.performClick() }
        }
    }

    @Test fun reparer() = reparer("reparer", 0)
    @Test fun reparerSuite() = reparer("reparer-suite", 640)

    private fun reparer(name: String, scrollDp: Int) {
        RepairActivity.testStep = 1
        shoot(name, RepairActivity::class.java) { a ->
            val e = all(a.window.decorView) { it is EditText }.map { it as EditText }
            e[0].setText("Léa")
            e[1].setText("ma blague sur ta coupe de cheveux")
            if (scrollDp > 0) {
                val r = a.window.decorView
                val dm = a.resources.displayMetrics
                r.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY))
                r.layout(0, 0, dm.widthPixels, dm.heightPixels)
                (find(r) { it is android.widget.ScrollView } as android.widget.ScrollView).scrollTo(0, (scrollDp * dm.density).toInt())
            }
        }
    }

    private fun interrupt(name: String, remaining: Int, body: String? = null, situation: String? = null) {
        InterruptActivity.testRemaining = remaining
        val c = Store(ctx).croix[0]
        val i = Interrupt.intent(ctx, Msg("c-0", Content.watchTitle(c), body ?: "À la place, ${Content.lowerFirst(c.instead)}", c.id, situation), 0)
        shoot(name, InterruptActivity::class.java, i)
    }

    @Test fun pleinEcranLaisseLaVeille() {
        InterruptActivity.testRemaining = 7
        try {
            val c = Store(ctx).croix[0]
            val i = Interrupt.intent(ctx, Msg("c-0", Content.watchTitle(c), c.instead, c.id), 0)
            org.robolectric.Robolectric.buildActivity(InterruptActivity::class.java, i).setup().use { ctl ->
                val flags = ctl.get().window.attributes.flags
                org.junit.Assert.assertEquals(0, flags and android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        } finally { InterruptActivity.testRemaining = null }
    }

    /** Téléphone verrouillé, pas touché : le rappel s'efface après 12 s et laisse une notification. */
    @Test fun verrouilleSansContactSEfface() {
        val km = ctx.getSystemService(android.app.KeyguardManager::class.java)
        org.robolectric.Shadows.shadowOf(km).setKeyguardLocked(true)
        val c = Store(ctx).croix[0]
        val i = Interrupt.intent(ctx, Msg("c-0", Content.watchTitle(c), c.instead, c.id), 0)
        org.robolectric.Shadows.shadowOf(ctx as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val nm = ctx.getSystemService(android.app.NotificationManager::class.java)
        org.robolectric.Robolectric.buildActivity(InterruptActivity::class.java, i).setup().use { ctl ->
            org.robolectric.shadows.ShadowLooper.idleMainLooper(9_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            org.junit.Assert.assertFalse(ctl.get().isFinishing)
            org.robolectric.shadows.ShadowLooper.idleMainLooper(6_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            org.junit.Assert.assertTrue(ctl.get().isFinishing)
            org.junit.Assert.assertNotNull(org.robolectric.Shadows.shadowOf(nm).getNotification(Reminders.ID_REMIND))
        }
    }

    /** Téléphone verrouillé, mais on touche l'écran : le rappel reste. */
    @Test fun verrouilleToucheReste() {
        val km = ctx.getSystemService(android.app.KeyguardManager::class.java)
        org.robolectric.Shadows.shadowOf(km).setKeyguardLocked(true)
        val c = Store(ctx).croix[0]
        val i = Interrupt.intent(ctx, Msg("c-0", Content.watchTitle(c), c.instead, c.id), 0)
        org.robolectric.Robolectric.buildActivity(InterruptActivity::class.java, i).setup().use { ctl ->
            val a = ctl.get()
            a.dispatchTouchEvent(android.view.MotionEvent.obtain(0, 0, android.view.MotionEvent.ACTION_DOWN, 100f, 100f, 0))
            a.dispatchTouchEvent(android.view.MotionEvent.obtain(0, 10, android.view.MotionEvent.ACTION_UP, 100f, 100f, 0))
            org.robolectric.shadows.ShadowLooper.idleMainLooper(20_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            org.junit.Assert.assertFalse(a.isFinishing)
        }
    }

    /** Une suite d'images du fond animé (assemblées en GIF pour le README) : dérive, doigt, gerbe. */
    @Test fun pleinEcranAnime() {
        if (System.getenv("PREVIEW_ANIM") == null) return
        InterruptActivity.testRemaining = 0
        val c = Store(ctx).croix[0]
        val i = Interrupt.intent(ctx, Msg("c-0", Content.watchTitle(c), "À la place, ${Content.lowerFirst(c.instead)}", c.id), 0)
        val ctl = Robolectric.buildActivity(InterruptActivity::class.java, i).setup()
        val a = ctl.get()
        val root = a.window.decorView
        val dm = a.resources.displayMetrics
        root.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, dm.widthPixels, dm.heightPixels)
        val field = find(root) { it is AmbientField } as AmbientField
        val held = find(root) { it is HoldAction }!!
        val loc = IntArray(2); held.getLocationInWindow(loc)
        val dir = File(out, "anim").apply { mkdirs() }
        val d = dm.density
        val fps = 20
        for (k in 0 until 96) {
            val t = 10f + k / fps.toFloat()
            AmbientField.testTime = t
            // Le doigt glisse en travers de l'écran, puis « J'ai tenu bon ».
            if (k in 16..34) field.touch((60 + (k - 16) * 14) * d, (720 - (k - 16) * 6) * d, k == 16)
            if (k == 50) {
                field.burst(loc[0] + held.width / 2f, loc[1] + held.height / 2f)
                field.burst(loc[0] + held.width / 2f, loc[1] + held.height / 2f,
                    intArrayOf(AmbientField.GOLD, AmbientField.PEACH, AmbientField.PEARL), 50)
            }
            field.advance(1f / fps)
            val bmp = Bitmap.createBitmap(dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bmp))
            val small = Bitmap.createScaledBitmap(bmp, bmp.width / 4, bmp.height / 4, true)
            File(dir, "f%03d.png".format(k)).outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        ctl.pause().stop().destroy()
    }

    @Test fun pleinEcranBloque() = interrupt("plein-ecran-1-decompte", 7)
    @Test fun pleinEcranLibre() = interrupt("plein-ecran-2-reponse", 0)
    @Test fun pleinEcranSituation() = interrupt("plein-ecran-5-situation", 4, situation = "Soirée entre amis")
    @Test fun pleinEcranFermeture() {
        InterruptActivity.testHold = 0.6f
        try { interrupt("plein-ecran-4-fermeture", 0) } finally { InterruptActivity.testHold = null }
    }
    @Test fun pleinEcranTenirAppuye() {
        InterruptActivity.testHoldHeld = 0.55f
        try { interrupt("plein-ecran-6-tenu-bon", 0) } finally { InterruptActivity.testHoldHeld = null }
    }
    @Test fun pleinEcranDefi() = interrupt("plein-ecran-3-defi", 6,
        "Fais un compliment sincère à la prochaine personne à qui tu parles.")
    @Test fun reglagesPleinEcran() = main("reglages-plein-ecran", 3, scrollDp = 400)

    // ------------------------------------------------------------ Notifications (dessinées comme dans le volet)

    private fun shade(name: String, notifs: List<Notification>) {
        val ui = Ui(ctx)
        val d = ui.dp
        val w = (400 * d).toInt()
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.px(12f), ui.px(16f), ui.px(12f), ui.px(16f))
        }
        notifs.forEach { n ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                background = ui.rounded(0xFFF3F4F8.toInt(), 24f)
                setPadding(ui.px(16f), ui.px(14f), ui.px(16f), ui.px(10f))
            }
            val head = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            head.addView(ImageView(ctx).apply {
                setImageResource(R.drawable.logo)
            }, LinearLayout.LayoutParams(ui.px(22f), ui.px(22f)))
            val sub = n.extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.let { "  •  $it" } ?: ""
            head.addView(ui.text("Impulsions$sub  •  maintenant", 12f, 0xFF5F6368.toInt()).apply { setPadding(ui.px(8f), 0, 0, 0) })
            card.addView(head)
            val title = n.extras.getCharSequence(Notification.EXTRA_TITLE) ?: ""
            val body = n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: n.extras.getCharSequence(Notification.EXTRA_TEXT) ?: ""
            card.addView(ui.text(title, 15f, 0xFF1F1F1F.toInt(), bold = true), ui.lp(top = 8f))
            card.addView(ui.text(body, 14f, 0xFF444746.toInt()), ui.lp(top = 2f))
            val acts = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            n.actions?.forEach { a ->
                acts.addView(ui.text(a.title, 14f, Ui.INK, bold = true).apply { setPadding(0, ui.px(10f), ui.px(22f), ui.px(4f)) })
            }
            card.addView(acts, ui.lp(top = 4f))
            col.addView(card, ui.lp(bottom = 10f))
        }
        col.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
        col.layout(0, 0, w, col.measuredHeight)
        val bmp = Bitmap.createBitmap(w, col.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRect(0f, 0f, w.toFloat(), col.measuredHeight.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), col.measuredHeight.toFloat(), 0xFF3B4A7A.toInt(), 0xFF1E2747.toInt(), Shader.TileMode.CLAMP)
        })
        col.draw(c)
        save(bmp, name)
    }

    @Test fun notifications() {
        val store = Store(ctx)
        val c = store.croix
        shade("notification-rappels", listOf(
            Reminders.reminderFor(ctx, Msg("c-1", Content.watchTitle(c[0]), "Si l'envie arrive, voici ton plan : ${Content.lowerFirst(c[0].instead)}", c[0].id, "Soirée entre amis")),
            Reminders.reminderFor(ctx, Msg("g4", Content.watchTitle(c[1]), "Dans ta prochaine conversation, pose deux questions avant de donner ton avis.", c[1].id)),
            Reminders.reminderFor(ctx, Msg("p0", Content.watchTitle(c[2]), "Cette semaine, tu as tenu bon ${Content.times(12)}. Chaque fois renforce le réflexe.", c[2].id)),
        ))
        shade("notification-autres", listOf(
            Reminders.beforeEventNotif(ctx, "Déjeuner avec l'équipe", at(0, 16, 50)),
            Reminders.eveningNotif(ctx),
            Reminders.repairNotif(ctx, store.entries.last().id, "Sam"),
        ))
        shade("notification-situation", listOf(Reminders.askNotif(ctx, store.situations[0], at(0, 20, 0))))
    }

    // ------------------------------------------------------------ Widget, sur un fond d'écran d'accueil fictif

    @Test fun widget() {
        val ui = Ui(ctx)
        val w = ui.px(400f)
        val h = ui.px(230f)
        val frame = FrameLayout(ctx)
        val v = CroixWidget.build(ctx).apply(ctx, frame)
        frame.addView(v, FrameLayout.LayoutParams(ui.px(360f), ui.px(130f), Gravity.CENTER))
        frame.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        frame.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF5C6BC0.toInt(), 0xFF26A69A.toInt(), Shader.TileMode.CLAMP)
        })
        frame.draw(c)
        save(bmp, "widget")
    }
}
