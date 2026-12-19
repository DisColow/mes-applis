package com.discolow.elan.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import com.discolow.elan.data.DayEntry
import com.discolow.elan.data.Experiment
import com.discolow.elan.data.Level
import com.discolow.elan.data.Program
import com.discolow.elan.data.Rule
import com.discolow.elan.data.Store
import com.discolow.elan.data.Verdict
import com.discolow.elan.data.Wish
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

    private fun store() = Store(RuntimeEnvironment.getApplication())

    /** Un utilisateur au jour 23, avec un règlement, des envies et un carnet déjà remplis. */
    private fun sample(onboarded: Boolean = true): Store {
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val s = store()
        s.clear()
        s.onboarded = onboarded
        s.nudges = 2
        if (!onboarded) return s
        val today = Store.today()
        for (n in 1..22) s.saveEntry(n, DayEntry(done = n % 6 != 0, closedOn = today - 23 + n))
        s.saveEntry(1, DayEntry(true, today - 22, answer = "17 « il faut » rien que ce matin. Le plus fréquent : « il faut que je réponde tout de suite »."))
        s.compass = "Vivre plus léger, oser proposer, et garder du temps pour moi sans me justifier."
        s.values = listOf("Liberté", "Curiosité", "Humour")
        s.rights = listOf("J'ai le droit de changer d'avis.", "J'ai le droit de me reposer sans l'avoir mérité.", "J'ai le droit de dire non.")
        for ((i, v) in listOf(3, 7, 5, 9, 6, 4, 8, 5, 3, 4, 2, 3, 1, 2).withIndex()) s.setCount(today - 13 + i, v)
        s.rules = listOf(
            Rule(text = "répondre tout de suite à chaque message", author = "Le travail", origin = "Une règle que j'ai inventée", want = "Pas du tout", reframe = "Je n'ai pas besoin de répondre tout de suite. Je réponds quand je suis disponible.", verdict = Verdict.ABOLISHED),
            Rule(text = "finir toutes mes tâches avant de me reposer", author = "Mes parents", origin = "Une règle que j'ai inventée", want = "Un peu", reframe = "Je peux me reposer quand j'en ai besoin, même si tout n'est pas fini.", verdict = Verdict.SOFTENED),
            Rule(text = "ne jamais déranger les autres", author = "Mes parents", origin = "Une norme partagée par presque tous", verdict = Verdict.TODO),
            Rule(text = "être à l'heure", author = "L'école", origin = "Une norme partagée par presque tous", want = "Oui, vraiment", reframe = "Je choisis d'être à l'heure, parce que je respecte le temps des autres.", verdict = Verdict.KEPT),
        )
        s.wishes = listOf(
            Wish(text = "Manger une glace en plein hiver", done = 1), Wish(text = "Chanter fort dans la voiture", done = 3),
            Wish(text = "Prendre un cours de poterie"), Wish(text = "Aller au cinéma seul·e en pleine journée"),
            Wish(text = "Appeler Léa juste pour discuter"), Wish(text = "Rester en pyjama un dimanche entier"),
        )
        s.experiments = listOf(
            Experiment(source = "Jour 10 · Personne ne te regarde", what = "Porter des chaussettes dépareillées", fear = "Tout le monde va me trouver bizarre.", fearBefore = 6, outcome = "Une seule collègue l'a remarqué, elle a trouvé ça drôle.", fearAfter = 2, happened = 0),
            Experiment(source = "Jour 16 · Sans mériter", what = "Aller au cinéma avant d'avoir fini le ménage", fear = "Je vais culpabiliser toute la séance.", fearBefore = 7, outcome = "Un peu de culpabilité au début, puis j'ai oublié.", fearAfter = 3, happened = 1),
            Experiment(source = "Jour 20 · Interdit de dire « comme tu veux »", what = "Choisir le restaurant", fear = "Ils vont trouver que j'impose.", fearBefore = 5, outcome = "Soulagement général, personne n'avait d'idée.", fearAfter = 1, happened = 0),
            Experiment(source = "Jour 22 · La petite infraction", what = "Laisser la vaisselle jusqu'au lendemain", fear = "Je ne vais pas dormir.", fearBefore = 6, outcome = "J'ai dormi. La vaisselle aussi.", fearAfter = 2, happened = 0),
            Experiment(source = "Le dé · Moyen", what = "Dire non à une petite demande", fear = "Il va m'en vouloir.", fearBefore = 8),
        )
        s.addTest(68)
        return s
    }

    private fun activity(): MainActivity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun save(bmp: Bitmap, name: String) {
        val out = File("build/preview").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Rend tout le contenu (même ce qui dépasse de l'écran) d'une page qui défile. */
    private fun render(a: MainActivity, name: String, maxHeight: Int = 4400, scrollTo: Int = 0) {
        val content = a.window.decorView.findViewById<ViewGroup>(android.R.id.content)
        val root = (content.getChildAt(0) as ViewGroup).getChildAt(0)
        val w = 1200
        val target: View
        var h: Int
        if (root is ScrollView) {
            target = root.getChildAt(0)
            target.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2580, View.MeasureSpec.AT_MOST.let { View.MeasureSpec.UNSPECIFIED }))
            h = target.measuredHeight.coerceAtLeast(2580)
            target.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        } else {
            target = root
            h = 2580
            target.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        }
        target.layout(0, 0, w, target.measuredHeight)
        h = (h - scrollTo).coerceAtMost(maxHeight)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Palette.of(a).bg)
        canvas.translate(0f, -scrollTo.toFloat())
        target.draw(canvas)
        save(bmp, name)
    }

    private fun screen(name: String, maxHeight: Int = 4400, scrollTo: Int = 0, setup: (MainActivity) -> Unit) {
        val a = activity()
        setup(a)
        render(a, name, maxHeight, scrollTo)
    }

    @Test fun bienvenue() { sample(onboarded = false); screen("bienvenue") { } }

    @Test fun regleNumeroUn() {
        sample(onboarded = false)
        screen("regle-1") { a ->
            val w = a.top as WelcomeScreen
            val f = WelcomeScreen::class.java.getDeclaredField("step"); f.isAccessible = true; f.setInt(w, 1)
            a.render()
        }
    }

    @Test fun accueil() { sample(); screen("accueil") { } }

    @Test fun accueilSombre() {
        RuntimeEnvironment.setQualifiers("+night")
        sample(); screen("accueil-sombre") { }
    }

    @Test fun jour() {
        sample()
        store().saveEntry(23, DayEntry())
        screen("jour") { a -> a.go(DayScreen(23)) }
    }

    @Test fun jourUn() {
        sample(onboarded = true).apply { (1..42).forEach { saveEntry(it, DayEntry()) } }
        screen("jour-1") { a -> a.go(DayScreen(1)) }
    }

    @Test fun experience() {
        sample()
        val s = store()
        val x = Experiment(source = "Jour 22 · La petite infraction", what = "", fear = "Je ne vais pas réussir à dormir en sachant que la vaisselle traîne.", fearBefore = 7,
            outcome = "J'y ai pensé dix minutes, puis j'ai dormi normalement.", fearAfter = 2, happened = 0, learned = "L'envie de ranger redescend toute seule.")
        s.saveExperiment(x)
        s.saveEntry(22, DayEntry(level = Level.MOYEN, experimentId = x.id, answer = "Rien ne s'est passé. Rien du tout."))
        screen("experience", scrollTo = 0) { a -> a.go(DayScreen(22)) }
    }

    @Test fun bravo() {
        sample()
        screen("bravo") { a -> a.go(CelebrateScreen(22, true, Experiment(fearBefore = 7, fearAfter = 2))) }
    }

    @Test fun programme() { sample(); screen("programme", maxHeight = 3800) { a -> a.go(ProgramScreen()) } }

    @Test fun traducteur() {
        sample()
        screen("traducteur") { a ->
            val t = TranslatorScreen()
            val f = TranslatorScreen::class.java.getDeclaredField("rule"); f.isAccessible = true
            f.set(t, Rule(text = "finir toutes mes tâches avant de me reposer", author = "Mes parents", threat = "Je vais prendre du retard, et on va penser que je suis paresseux·se.", origin = "Une règle que j'ai inventée", want = "Pas du tout"))
            a.go(t)
        }
    }

    @Test fun reglement() { sample(); screen("reglement") { a -> a.go(RulesScreen()) } }

    @Test fun de() {
        sample()
        screen("de") { a ->
            val d = DiceScreen()
            DiceScreen::class.java.getDeclaredField("current").apply { isAccessible = true }.set(d, "Envoie un message à quelqu'un que tu n'as pas contacté depuis longtemps.")
            DiceScreen::class.java.getDeclaredField("face").apply { isAccessible = true }.setInt(d, 4)
            a.go(d)
        }
    }

    @Test fun envies() {
        sample()
        screen("envies") { a ->
            val w = WishesScreen()
            WishesScreen::class.java.getDeclaredField("picked").apply { isAccessible = true }.set(w, "Prendre un cours de poterie")
            a.go(w)
        }
    }

    @Test fun carnet() { sample(); screen("carnet") { a -> a.go(JournalScreen()) } }

    @Test fun boussole() { sample(); screen("boussole") { a -> a.go(CompassScreen()) } }

    @Test fun questionnaire() {
        sample(onboarded = false)
        screen("questionnaire", maxHeight = 2580) { a -> a.replace(TestScreen(onboarding = true)) }
    }

    @Test fun resultat() {
        sample().apply { addTest(41) }
        screen("resultat") { a ->
            val t = TestScreen()
            TestScreen::class.java.getDeclaredField("result").apply { isAccessible = true }.set(t, 41)
            a.go(t)
        }
    }

    @Test fun reglages() { sample(); screen("reglages", maxHeight = 3600) { a -> a.go(SettingsScreen()) } }

    /** Reconstitution des notifications (le volet du système ne peut pas être rendu ici). */
    @Test
    fun notifications() {
        sample()
        val a = activity()
        val ui = a.ui
        val day = Program.day(23)
        val box = ui.vertical { setPadding(ui.dp(14), ui.dp(18), ui.dp(14), ui.dp(18)); setBackgroundColor(0xFF2B2930.toInt()) }
        fun notif(title: String, text: String) {
            val card = ui.vertical { background = ui.rounded(0xFFECE6F0.toInt(), 22); setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(16)) }
            val head = ui.horizontal()
            head.addView(IconView(a, Icon.PROGRAM, ui.c), LinearLayout.LayoutParams(ui.dp(22), ui.dp(22)))
            head.addView(ui.text("Élan · maintenant", 12.5f, 0xFF49454F.toInt()), ui.lp(0, weight = 1f).apply { leftMargin = ui.dp(8) })
            card.addView(head)
            card.addView(ui.text(title, 15.5f, 0xFF1D1B20.toInt(), bold = true), ui.lp(top = 8))
            card.addView(ui.text(text, 14f, 0xFF49454F.toInt()), ui.lp(top = 2))
            box.addView(card, ui.lp(top = 10))
        }
        notif("Jour 23 · ${day.title}", day.defi + "\n\nRien d'obligatoire : c'est toi qui choisis.")
        notif("Élan", "Là, maintenant : qu'est-ce que tu veux, toi ?")
        notif("Élan", "Un « il faut » vient de passer ? Qui l'a écrit ?")
        val w = 1200
        box.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        box.layout(0, 0, w, box.measuredHeight)
        val bmp = Bitmap.createBitmap(w, box.measuredHeight, Bitmap.Config.ARGB_8888)
        box.draw(Canvas(bmp))
        save(bmp, "notifications")
    }

    @Test
    fun logo() {
        val ctx = RuntimeEnvironment.getApplication()
        val size = 432
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val d = ctx.getDrawable(com.discolow.elan.R.mipmap.ic_launcher)!!
        d.setBounds(0, 0, size, size)
        d.draw(Canvas(bmp))
        save(bmp, "logo")
    }
}
