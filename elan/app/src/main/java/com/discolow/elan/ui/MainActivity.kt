package com.discolow.elan.ui

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.FrameLayout
import android.window.OnBackInvokedDispatcher
import com.discolow.elan.data.Program
import com.discolow.elan.data.Store
import com.discolow.elan.notif.Scheduler

/** Un écran de l'appli. Il garde son état ; sa vue peut être reconstruite (rotation, mode sombre). */
abstract class Screen {
    abstract fun build(a: MainActivity): View
    /** Appelé quand l'écran est quitté pour de bon. */
    open fun onLeave(a: MainActivity) {}
    /** L'appli passe en arrière-plan. */
    open fun onPause(a: MainActivity) {}
    /** Retour : true si l'écran l'a géré lui-même. */
    open fun onBack(a: MainActivity): Boolean = false
    /** Redessiner quand on revient dans l'appli (les données ont pu changer, ou la date). */
    open val refreshOnResume = false
}

/** Seule activité : une pile d'écrans, affichés l'un après l'autre. */
class MainActivity : Activity() {

    lateinit var store: Store
    lateinit var ui: Ui
    private val stack = ArrayList<Screen>()
    private var started = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        ui = Ui(this, Palette.of(this))
        Scheduler.channels(this)
        Scheduler.schedule(this)
        stack.add(HomeScreen())
        if (!store.onboarded) stack.add(WelcomeScreen()) else handle(intent, render = false)
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
        }
        render()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (store.onboarded) handle(intent, render = true)
    }

    /** Une notification touchée : ouvre le jour du programme ou le dé. */
    private fun handle(intent: Intent?, render: Boolean) {
        val what = intent?.getStringExtra(Scheduler.EXTRA_OPEN) ?: return
        intent.removeExtra(Scheduler.EXTRA_OPEN)
        while (stack.size > 1) stack.removeAt(stack.size - 1).onLeave(this)
        when (what) {
            "day" -> Program.current(store.states())?.let { stack.add(DayScreen(it)) }
            "dice" -> stack.add(DiceScreen())
        }
        if (render) render()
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

    fun back() {
        if (top.onBack(this)) return
        if (stack.size <= 1) { finish(); return }
        stack.removeAt(stack.size - 1).onLeave(this)
        render()
    }

    fun render() {
        val s = top
        // Cadre autour de l'écran : à partir d'Android 15, l'appli s'affiche sous les barres du système ;
        // on laisse leur place, ainsi que celle de l'encoche et du clavier, en gardant la couleur de fond.
        val frame = FrameLayout(this).apply {
            setBackgroundColor(ui.c.bg)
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
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                it.setSystemBarsAppearance(if (!ui.c.dark) mask else 0, mask)
            }
        }
    }

    /** Demande l'autorisation d'afficher des notifications (Android 13 et plus). */
    fun askNotifications() {
        if (!Scheduler.canNotify(this) && Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        Scheduler.schedule(this)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (started && top.refreshOnResume) render()
        started = true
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
