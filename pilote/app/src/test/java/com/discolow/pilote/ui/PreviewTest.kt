package com.discolow.pilote.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.discolow.pilote.agent.Action
import com.discolow.pilote.agent.UiElement
import com.discolow.pilote.overlay.GlowView
import com.discolow.pilote.overlay.Overlay
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Rend les écrans de Pilote en PNG dans build/preview, pour le README. Lancer avec PREVIEW=1. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class PreviewTest {

    private val out = File("build/preview").apply { mkdirs() }
    private fun save(bmp: Bitmap, name: String) = File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

    /** Une consommation d'exemple pour les captures. */
    private fun sampleUsage() {
        val s = com.discolow.pilote.Settings(RuntimeEnvironment.getApplication())
        s.resetUsage()
        s.addUsage(com.discolow.pilote.brain.Usage(18_400, 2_150, 96_000, 9_000, 0.1135), true)
        s.addUsage(com.discolow.pilote.brain.Usage(6_200, 640, 31_000, 0, 0.0251), true)
        s.lastTaskUsage = "9 appels aux IA · 37 200 → 640 tokens (31 000 en cache) · 2,51 ¢"
        val m = com.discolow.pilote.agent.Memory(File(RuntimeEnvironment.getApplication().filesDir, "lecons.json"))
        m.clear()
        m.add("Paramètres", "Le mode avion est dans « Connexion et partage », pas dans « Wi-Fi »", now = 1)
        m.add("WhatsApp", "Pour trouver un contact, utiliser la loupe en haut plutôt que de faire défiler", now = 2)
        m.add("", "Mon WhatsApp est le WhatsApp Business", fromUser = true, now = 3)
        m.markUsed(m.all().take(1))
    }

    private fun renderMain(name: String) = renderActivity(name, Robolectric.buildActivity(MainActivity::class.java).also { sampleUsage() }.setup().get())

    private fun renderActivity(name: String, activity: android.app.Activity) {
        assumeTrue(System.getenv("PREVIEW") == "1")
        val scroll = activity.window.decorView.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ViewGroup
        val inner = scroll.getChildAt(0)
        val w = 1200
        inner.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        inner.layout(0, 0, inner.measuredWidth, inner.measuredHeight)
        val bmp = Bitmap.createBitmap(inner.measuredWidth, inner.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        (scroll.background)?.let { it.setBounds(0, 0, bmp.width, bmp.height); it.draw(c) }
        inner.draw(c)
        save(bmp, name)
    }

    @Test fun reglages() = renderMain("reglages")

    @Test fun journal() {
        assumeTrue(System.getenv("PREVIEW") == "1")
        val ctx = RuntimeEnvironment.getApplication()
        val f = com.discolow.pilote.debug.TaskTrace.newJournal(File(ctx.filesDir, com.discolow.pilote.debug.JournalProvider.DIR))
        val t = com.discolow.pilote.debug.TaskTrace(f)
        t.header(listOf("Date : 9 décembre 2026, 18:42:07", "Demande : Écris « j'arrive » à Marie sur WhatsApp",
            "Cerveau : IA locale (gemma-4-E4B-it) (secours : Claude (sonnet-5-5))", "Mode : autonome, 20 actions max, annonce 2000 ms, plan oui"))
        t.event("Étape 3/20 — écran lu : WhatsApp, 14 éléments · cerveau : Claude (sonnet-5-5)",
            "Appli : WhatsApp\n[1] texte « Marie »\n[2] bouton « Retour » (60,150)\n[7] champ « Message » (520,2380) modifiable\n[8] bouton « Envoyer » (1110,2380)")
        t.call(com.discolow.pilote.agent.ModelCall("Claude (sonnet-5-5)", "étape",
            "BUT : Écris « j'arrive » à Marie sur WhatsApp\nPLAN PRÉVU :\n1. Ouvrir WhatsApp\n2. Ouvrir la conversation avec Marie\n3. Écrire le message\nDÉJÀ FAIT :\n1. Ouvrir l'appli WhatsApp\n2. Toucher « Marie »\nÉCRAN ACTUEL : …",
            true, "outil ecrire {\"vu\":\"La conversation avec Marie est ouverte\",\"intention\":\"Je vais écrire le message dans le champ\",\"element\":7,\"texte\":\"j'arrive\"}\n[fin : tool_use]",
            2340, com.discolow.pilote.brain.Usage(812, 96, 3_420, 0, 0.00230)))
        t.event("Décision (Claude (sonnet-5-5))", "vu : La conversation avec Marie est ouverte\nintention : Je vais écrire le message dans le champ\naction : Écrire « j'arrive » dans « Message »")
        t.event("Résultat : fait")
        val intent = android.content.Intent(ctx, JournalActivity::class.java).putExtra(JournalActivity.EXTRA_FILE, JournalActivity.LAST)
        renderActivity("journal", Robolectric.buildActivity(JournalActivity::class.java, intent).setup().get())
    }

    @Test @Config(sdk = [34], qualifiers = "+night")
    fun reglagesSombre() = renderMain("reglages_sombre")

    // ------------------------------------------------ Surimpression, par-dessus une fausse appli de messagerie

    private val W = 1200; private val H = 2580

    private fun fakeApp(ctx: Context): View = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(0xFFEFEAE2.toInt())
        addView(TextView(ctx).apply {
            text = "←   Marie"; textSize = 20f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(0xFF075E54.toInt()); setPadding(48, 150, 48, 48)
        })
        fun bubble(t: String, mine: Boolean) = addView(TextView(ctx).apply {
            text = t; textSize = 16f; setTextColor(0xFF111111.toInt()); setPadding(36, 24, 36, 24)
            background = GradientDrawable().apply { setColor(if (mine) 0xFFD9FDD3.toInt() else Color.WHITE); cornerRadius = 30f }
        }, LinearLayout.LayoutParams(-2, -2).apply { gravity = if (mine) Gravity.END else Gravity.START; setMargins(40, 24, 40, 0) })
        bubble("Tu arrives à quelle heure ce soir ?", false)
        bubble("Vers 20 h je pense", true)
        bubble("Ok, dis-moi quand tu pars 😊", false)
        addView(View(ctx), LinearLayout.LayoutParams(-1, 0, 1f))
        addView(LinearLayout(ctx).apply {
            setPadding(24, 24, 24, 60); gravity = Gravity.CENTER_VERTICAL
            addView(TextView(ctx).apply {
                text = "Message"; textSize = 17f; setTextColor(0xFF888888.toInt()); setPadding(40, 32, 40, 32)
                background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 80f }
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(TextView(ctx).apply {
                text = "➤"; textSize = 22f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = GradientDrawable().apply { setColor(0xFF00A884.toInt()); shape = GradientDrawable.OVAL }
            }, LinearLayout.LayoutParams(140, 140).apply { leftMargin = 20 })
        })
    }

    private fun field(o: Any, name: String): Any = o.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(o)

    @OptIn(DelicateCoroutinesApi::class)
    private fun renderOverlay(name: String, panelOnTop: Boolean = false, setup: (Overlay) -> Unit) {
        assumeTrue(System.getenv("PREVIEW") == "1")
        val ctx = RuntimeEnvironment.getApplication()
        val overlay = Overlay(ctx, object : Overlay.Callbacks {
            override fun onSubmit(goal: String) {}
            override fun onMic() {}
            override fun onStop() {}
            override fun onModeChanged(stepByStep: Boolean) {}
            override fun onBubbleMoved(x: Int, y: Int) {}
            override fun onClosed() {}
        })
        overlay.suggestionsProvider = { listOf("Envoie « j'arrive » à Marie sur WhatsApp", "Mets le mode avion", "Mets un réveil à 7 h") }
        overlay.showPanel()
        setup(overlay)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        fun draw(v: View, height: Int?, y: Int = 0) {
            v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                if (height != null) View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY) else View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            v.layout(0, 0, v.measuredWidth, v.measuredHeight)
            val top = if (y < 0) H + y - v.measuredHeight else y
            c.save(); c.translate(0f, top.toFloat()); v.draw(c); c.restore()
        }
        draw(fakeApp(ctx), H)
        draw(field(overlay, "glow") as View, H)
        val frame = field(overlay, "panelFrame") as FrameLayout
        (frame.getChildAt(0)).apply { alpha = 1f; translationY = 0f; animate().cancel() }
        // En vrai, le panneau passe en haut quand il cache l'élément visé.
        draw(frame, null, if (panelOnTop) 120 else -48)
        save(bmp, name)
    }

    @Test fun panneauAccueil() = renderOverlay("panneau") { }

    @Test fun panneauEcoute() = renderOverlay("ecoute") { it.setListening(true, "Envoie j'arrive à Marie sur") }

    @OptIn(DelicateCoroutinesApi::class)
    @Test fun panneauValidation() = renderOverlay("pas_a_pas", panelOnTop = true) { o ->
        o.taskStarted("Envoie « j'arrive dans 10 minutes » à Marie sur WhatsApp")
        o.log("🧠 IA locale (gemma-4-E2B-it) (secours : Claude (opus-5-5))")
        o.log("▶ Ouvrir l'appli WhatsApp")
        o.log("▶ Toucher « Marie »")
        o.log("▶ Écrire « J'arrive dans 10 minutes » dans « Message »")
        o.highlight(UiElement(9, "Envoyer", UiElement.Kind.BUTTON, 1046, 2262, 1186, 2402, clickable = true))
        GlobalScope.launch(Dispatchers.Unconfined) { o.confirm(Action.Tap(9, null, null), "Toucher « Envoyer »", "action sensible (« envoyer »)") }
    }

    @OptIn(DelicateCoroutinesApi::class)
    @Test fun panneauPlan() = renderOverlay("plan") { o ->
        o.taskStarted("Réponds à Marie que j'arrive à 20 h")
        o.log("🧠 IA locale (gemma-4-E4B-it) (secours : Claude (sonnet-5-5))")
        GlobalScope.launch(Dispatchers.Unconfined) {
            o.showPlan("1. Ouvrir WhatsApp\n2. Ouvrir la conversation avec Marie\n3. Écrire « J'arrive à 20 h »\n4. Envoyer (après ton accord)", true)
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    @Test fun panneauAutonome() = renderOverlay("autonome") { o ->
        o.setMode(false)
        o.taskStarted("Écris « j'arrive » à Marie sur WhatsApp (sans l'envoyer)")
        o.log("🧠 Claude (sonnet-5-5)")
        o.log("▶ Ouvrir l'appli WhatsApp")
        o.log("▶ Toucher « Marie »")
        o.thought("La conversation avec Marie est ouverte, le champ « Message » est vide", "écrire le message dans le champ")
        GlobalScope.launch(Dispatchers.Unconfined) { o.announce("Écrire « j'arrive » dans « Message »", "écrire le message dans le champ", 2_000) }
    }

    @OptIn(DelicateCoroutinesApi::class)
    @Test fun panneauQuestion() = renderOverlay("question") { o ->
        o.taskStarted("Écris à Marie que je suis en retard")
        o.log("▶ Ouvrir l'appli WhatsApp")
        GlobalScope.launch(Dispatchers.Unconfined) { o.ask("Il y a deux Marie : Marie Dupont ou Marie (Travail) ?") }
    }

    @Test fun panneauDebug() = renderOverlay("debug") { o ->
        o.debug = true
        o.taskStarted("Écris « j'arrive » à Marie sur WhatsApp", journal = true)
        o.log("🧠 IA locale (gemma-4-E4B-it) (secours : Claude (sonnet-5-5))")
        o.log("🔧 IA locale (gemma-4-E4B-it) · GPU · plan · 3,1 s · 1 240 → 38 tokens · gratuit")
        o.log("📋 Mon plan :\n1. Ouvrir WhatsApp\n2. Ouvrir la conversation avec Marie\n3. Écrire « j'arrive »")
        o.log("🔧 IA locale (gemma-4-E4B-it) · GPU · étape · 4,8 s · 2 310 → 61 tokens · gratuit")
        o.log("🔧 ↳ {\"vu\":\"Écran d'accueil\",\"intention\":\"ouvrir WhatsApp\",\"action\":\"ouvrir_appli\",\"appli\":\"WhatsApp\"}")
        o.log("▶ Ouvrir l'appli WhatsApp")
        o.log("🔧 Claude (sonnet-5-5) · étape · 2,3 s · 4 232 → 96 tokens (3 420 en cache) · 0,23 ¢")
        o.log("🔧 ↳ outil ecrire {\"vu\":\"La conversation avec Marie est ouverte\",\"element\":7,\"texte\":\"j'arrive\"} [fin : tool_use]")
        o.log("▶ Écrire « j'arrive » dans « Message »")
        o.log("Σ 4 appels aux IA · 11 020 → 250 tokens (3 420 en cache) · 0,23 ¢")
        o.finished("Message « j'arrive » écrit dans la conversation avec Marie.", true)
    }

    @Test fun panneauMemoire() = renderOverlay("memoire") { o ->
        o.taskStarted("Active le mode avion")
        o.log("📚 Je me souviens : Paramètres : Le mode avion est dans « Connexion et partage », pas dans « Wi-Fi »")
        o.log("▶ Toucher « Connexion et partage », puis « Mode avion »")
        o.finished("Le mode avion est activé.", true)
        o.log("🧠 Retenu pour la prochaine fois : Paramètres : Le bouton « Mode avion » est un interrupteur, un seul appui suffit")
    }

    @Test fun panneauFini() = renderOverlay("fini") { o ->
        o.taskStarted("Envoie « j'arrive » à Marie sur WhatsApp")
        o.log("▶ Ouvrir l'appli WhatsApp")
        o.log("▶ Toucher « Marie »")
        o.log("▶ Écrire « j'arrive » dans « Message »")
        o.log("▶ Toucher « Envoyer »")
        o.finished("Message « j'arrive » envoyé à Marie sur WhatsApp.", true)
    }

    @Test fun icone() {
        assumeTrue(System.getenv("PREVIEW") == "1")
        val ctx = RuntimeEnvironment.getApplication()
        val size = 432
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val d = ctx.getDrawable(com.discolow.pilote.R.mipmap.ic_launcher)!!
        d.setBounds(0, 0, size, size); d.draw(Canvas(bmp))
        save(bmp, "icone")
    }
}
