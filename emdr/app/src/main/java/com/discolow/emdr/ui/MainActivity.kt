package com.discolow.emdr.ui

import android.app.Activity
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.window.OnBackInvokedDispatcher
import com.discolow.emdr.bls.BlsView
import com.discolow.emdr.data.Journal
import com.discolow.emdr.data.Settings

/** Un écran de l'appli. Il garde son état ; sa vue peut être reconstruite (rotation, mode sombre). */
abstract class Screen {
    /** Plein écran, écran allumé (pour les séries de mouvements). */
    open val immersive = false
    abstract fun build(a: MainActivity): View
    /** Appelé quand l'écran est quitté pour de bon. */
    open fun onLeave(a: MainActivity) {}
    /** L'appli passe en arrière-plan. */
    open fun onPause(a: MainActivity) {}
    /** Retour : true si l'écran l'a géré lui-même. */
    open fun onBack(a: MainActivity): Boolean = false
}

/** Seule activité : une pile d'écrans, affichés l'un après l'autre. */
class MainActivity : Activity() {

    lateinit var settings: Settings
    lateinit var journal: Journal
    lateinit var ui: Ui
    private val stack = ArrayList<Screen>()

    /** La séance guidée en cours, s'il y en a une. */
    var session: com.discolow.emdr.data.Session? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(this)
        journal = Journal(settings)
        ui = Ui(this, Palette.of(this))
        stack.add(HomeScreen())
        if (!settings.accepted) stack.add(WelcomeScreen())
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
        }
        render()
    }

    val top: Screen get() = stack.last()

    fun go(s: Screen) { stack.add(s); render() }

    /** Remplace l'écran du dessus (sans pouvoir y revenir). */
    fun replace(s: Screen) { stack.removeAt(stack.size - 1).onLeave(this); stack.add(s); render() }

    /** Revient à l'écran d'accueil. */
    fun home() {
        while (stack.size > 1) stack.removeAt(stack.size - 1).onLeave(this)
        render()
    }

    /** Enlève les écrans jusqu'à en trouver un du type demandé (ou l'accueil). */
    fun popTo(match: (Screen) -> Boolean) {
        while (stack.size > 1 && !match(top)) stack.removeAt(stack.size - 1).onLeave(this)
        render()
    }

    fun back() {
        if (top.onBack(this)) return
        if (stack.size <= 1) { finish(); return }
        stack.removeAt(stack.size - 1).onLeave(this)
        render()
    }

    fun render() {
        val s = top
        // Cadre autour de l'écran : à partir d'Android 15, l'appli s'affiche sous les barres du système
        // (heure, batterie, boutons de navigation) ; on laisse leur place, ainsi que celle de l'encoche
        // et du clavier, en gardant la couleur de fond derrière elles.
        val frame = FrameLayout(this).apply {
            setBackgroundColor(if (s.immersive) BlsView.BG else ui.c.bg)
            addView(s.build(this@MainActivity), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        if (Build.VERSION.SDK_INT >= 35) {
            frame.setOnApplyWindowInsetsListener { f, insets ->
                val b = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
                f.setPadding(b.left, b.top, b.right, b.bottom)
                WindowInsets.CONSUMED
            }
        }
        setContentView(frame)
        immersive(s.immersive) // après setContentView : la fenêtre doit exister

    }

    @Suppress("DEPRECATION")
    private fun immersive(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                if (on) {
                    it.hide(WindowInsets.Type.systemBars())
                    it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                } else it.show(WindowInsets.Type.systemBars())
                // Icônes des barres foncées sur fond clair, claires sur fond sombre.
                val light = !on && !ui.c.dark
                val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                it.setSystemBarsAppearance(if (light) mask else 0, mask)
            }
        } else {
            window.decorView.systemUiVisibility = if (on)
                View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            else 0
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        ui = Ui(this, Palette.of(this))
        render()
    }

    override fun onPause() {
        super.onPause()
        top.onPause(this)
    }

    @Deprecated("Remplacé par OnBackInvokedDispatcher à partir d'Android 13")
    override fun onBackPressed() = back()
}
