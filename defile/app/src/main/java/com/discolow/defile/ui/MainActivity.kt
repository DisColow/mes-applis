package com.discolow.defile.ui

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.discolow.defile.R
import com.discolow.defile.service.Journal
import com.discolow.defile.service.Prefs
import com.discolow.defile.service.ScrollService
import com.discolow.defile.service.Target

/** Écran principal : activer le service, marche / pause, applis gérées, réglages et journal. */
class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private val main = Handler(Looper.getMainLooper())
    private var statusView: TextView? = null
    private var countView: TextView? = null
    private var journalView: TextView? = null

    private val refresher = object : Runnable {
        override fun run() {
            refreshLive()
            main.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
    }

    override fun onResume() {
        super.onResume()
        build()
        main.post(refresher)
    }

    override fun onPause() {
        main.removeCallbacks(refresher)
        super.onPause()
    }

    /** Le service d'accessibilité est-il activé dans les réglages d'Android ? */
    private fun serviceEnabled(): Boolean {
        val me = ComponentName(this, ScrollService::class.java)
        val list = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return list.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun build() {
        val c = Palette.of(this)
        val ui = Ui(this, c)
        window.statusBarColor = c.bg
        window.navigationBarColor = c.bg
        if (!c.dark) window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = ui.vertical { setPadding(ui.dp(18), ui.dp(22), ui.dp(18), ui.dp(28)) }

        // En-tête : logo, nom, phrase d'accroche.
        val head = ui.horizontal()
        head.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_foreground)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, Palette.BRAND).apply { cornerRadius = ui.dp(18).toFloat() }
            scaleX = 1f
        }, LinearLayout.LayoutParams(ui.dp(60), ui.dp(60)).apply { rightMargin = ui.dp(14) })
        val titles = ui.vertical()
        titles.addView(ui.text("Défile", 26f, bold = true))
        titles.addView(ui.muted("Passe au Short ou au Reel suivant quand la vidéo est finie.", 14f))
        head.addView(titles, ui.lp(0, weight = 1f))
        root.addView(head)

        // État.
        val enabled = serviceEnabled()
        val state = ui.card(root, "État")
        if (!enabled) {
            state.addView(ui.chip("● Service à activer", c.orange), ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, top = 2))
            state.addView(ui.text(
                "Défile a besoin du service d'accessibilité pour voir la vidéo et glisser à ta place.\n\n" +
                    "1. Appuie sur le bouton ci-dessous.\n" +
                    "2. Choisis « Défile » (parfois dans « Applis téléchargées »), puis active-le.\n" +
                    "3. Si c'est grisé : Réglages → Applis → Défile → menu ⋮ → « Autoriser les paramètres restreints », puis recommence.",
                14f,
            ), ui.lp(top = 10))
            state.addView(ui.primaryButton("Ouvrir les réglages d'accessibilité") {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }, ui.lp(top = 14))
        } else {
            state.addView(ui.chip("● Service actif", c.green), ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, top = 2))
            state.addView(ui.switchRow(
                "Défilement automatique",
                "Aussi dans les réglages rapides (volet des notifications) : tuile « Défile ».",
                prefs.enabled, big = true,
            ) { prefs.enabled = it }, ui.lp(top = 6))
            statusView = ui.text("", 14f).apply {
                background = ui.rounded(c.codeBg, 14)
                setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
            }
            state.addView(statusView, ui.lp(top = 6))
        }
        countView = ui.muted("", 13.5f)
        state.addView(countView, ui.lp(top = 10))

        // Applis.
        val apps = ui.card(root, "Applis", "Défile n'agit que sur le lecteur plein écran de ces applis.")
        for (t in Target.entries) {
            val help = when (t) {
                Target.YOUTUBE -> "Onglet Shorts et Shorts ouverts depuis une chaîne ou une recherche."
                Target.INSTAGRAM -> "Onglet Reels et Reels ouverts depuis le fil ou les messages."
                Target.TIKTOK -> "Fil « Pour toi », « Abonnements » et vidéos ouvertes depuis un profil."
            }
            apps.addView(ui.switchRow(t.label, help, prefs.appOn(t)) { prefs.setAppOn(t, it) })
        }

        // Réglages.
        val settings = ui.card(root, "Réglages")
        settings.addView(ui.choices(
            "Attendre après la fin",
            "Le temps de lire la fin ou de liker avant de passer à la suivante.",
            listOf(0 to "Non", 1 to "1 s", 2 to "2 s", 3 to "3 s", 5 to "5 s"),
            prefs.delaySec,
        ) { prefs.delaySec = it })
        settings.addView(ui.choices(
            "Durée maximale d'une vidéo",
            "Passe quand même à la suivante au bout de ce temps (utile pour les images fixes, " +
                "dont on ne peut pas voir la fin).",
            listOf(0 to "Jamais", 30 to "30 s", 60 to "1 min", 90 to "90 s", 180 to "3 min"),
            prefs.maxSec,
        ) { prefs.maxSec = it })

        // Comment ça marche.
        val how = ui.card(root, "Comment Défile sait que c'est fini")
        how.addView(ui.text(
            "• Barre de progression : quand la vidéo en a une (en bas), Défile la suit et passe à la " +
                "suivante au moment où elle arrive au bout.\n" +
                "• Sinon, retour au début : les Shorts et les Reels tournent en boucle. Défile mémorise " +
                "les premières secondes et, quand elles repassent, glisse vers le haut.\n" +
                "• Si tu touches l'écran (pause, commentaires…), Défile attend : une vidéo en pause " +
                "n'avance pas, donc ne finit pas.\n\n" +
                "Les captures d'écran servent seulement à cette analyse, sur le téléphone : rien n'est " +
                "enregistré ni envoyé.",
            14f,
        ))

        // Journal.
        val journal = ui.card(root, "Journal", "Ce que Défile a fait récemment.")
        journalView = ui.text("", 13f, c.muted)
        journal.addView(journalView)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(c.bg)
            isFillViewport = true
            addView(root)
        }
        setContentView(scroll)
        refreshLive()
    }

    private fun refreshLive() {
        statusView?.text = if (!prefs.enabled) "⏸ En pause" else if (Journal.running) Journal.status else "Service en cours de démarrage…"
        val today = prefs.countToday
        countView?.text = when (today) {
            0 -> "Aucune vidéo passée aujourd'hui · ${prefs.countTotal} au total"
            1 -> "1 vidéo passée aujourd'hui · ${prefs.countTotal} au total"
            else -> "$today vidéos passées aujourd'hui · ${prefs.countTotal} au total"
        }
        val lines = Journal.lines()
        journalView?.text = if (lines.isEmpty()) "Rien pour l'instant." else lines.joinToString("\n")
        journalView?.gravity = Gravity.START
    }
}
