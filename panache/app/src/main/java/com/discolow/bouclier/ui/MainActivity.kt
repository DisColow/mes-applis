package com.discolow.bouclier.ui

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
import android.widget.ScrollView
import android.window.OnBackInvokedDispatcher
import com.discolow.bouclier.data.Store

/** Un écran de l'appli. Il garde son état ; sa vue peut être reconstruite (rotation, thème). */
abstract class Screen {
    abstract fun build(a: MainActivity): View
    /** Appelé quand l'écran est quitté pour de bon. */
    open fun onLeave(a: MainActivity) {}
    /** Retour : true si l'écran l'a géré lui-même. */
    open fun onBack(a: MainActivity): Boolean = false
    /** Position de défilement, gardée quand on ouvre un autre écran puis qu'on revient. */
    var scrollY = 0
}

/** La première vue qui défile dans [v] (la page d'un écran). */
private fun findScroll(v: View?): ScrollView? = when (v) {
    is ScrollView -> v
    is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { findScroll(v.getChildAt(it)) }
    else -> null
}

/** Le sens d'un changement d'écran, pour l'animation. */
enum class Transition { NONE, FORWARD, BACK, FADE }

/** La racine : elle empile les écrans pendant qu'ils s'animent, et bloque le toucher pendant ce temps. */
private class Stage(context: android.content.Context) : FrameLayout(context) {
    var busy = false
    override fun onInterceptTouchEvent(ev: android.view.MotionEvent): Boolean = busy || super.onInterceptTouchEvent(ev)
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: android.view.MotionEvent): Boolean = busy || super.onTouchEvent(ev)
}

/** Seule activité : une pile d'écrans, affichés l'un après l'autre. */
class MainActivity : Activity() {

    lateinit var store: Store
    lateinit var ui: Ui
    private val stack = ArrayList<Screen>()
    /** L'écran affiché et sa vue, pour mémoriser où on en était avant de changer d'écran. */
    private var shown: Screen? = null
    /** La vue de l'écran affiché. */
    var shownView: View? = null
        private set
    private var stage: Stage? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        restyle()
        stack.add(HomeScreen())
        if (!store.accepted) stack.add(WelcomeScreen())
        else if (intent?.action == ACTION_URGENCE) stack.add(EmergencyScreen())
        else if (intent?.action == ACTION_MEMOIRE) stack.add(MemoryScreen())
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
        }
        render()
    }

    /** Raccourci « Urgence » (appui long sur l'icône) alors que l'appli est déjà ouverte. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_URGENCE && store.accepted) {
            while (stack.size > 1) stack.removeAt(stack.size - 1).onLeave(this)
            go(EmergencyScreen())
        } else if (intent.action == ACTION_MEMOIRE && store.accepted) {
            while (stack.size > 1) stack.removeAt(stack.size - 1).onLeave(this)
            go(MemoryScreen())
        }
    }

    fun restyle() { ui = Ui(this, Palette.of(this, store.theme), store.gender) }

    val top: Screen get() = stack.last()

    fun go(s: Screen) { stack.add(s); render(transition = Transition.FORWARD) }

    /** Remplace l'écran du dessus (sans pouvoir y revenir). */
    fun replace(s: Screen) { stack.removeAt(stack.size - 1).onLeave(this); stack.add(s); render(transition = Transition.FADE) }

    fun home() {
        while (stack.size > 1) stack.removeAt(stack.size - 1).onLeave(this)
        render(transition = Transition.BACK)
    }

    fun back() {
        if (top.onBack(this)) return
        if (stack.size <= 1) { finish(); return }
        stack.removeAt(stack.size - 1).onLeave(this)
        render(transition = Transition.BACK)
    }

    /** Redessine l'écran du dessus. [toTop] : revenir en haut (par exemple pour passer à la question suivante). */
    fun render(toTop: Boolean = false, transition: Transition = if (toTop) Transition.FADE else Transition.NONE) {
        // On note où était l'écran qu'on quitte (ou qu'on redessine), pour y revenir au même endroit.
        shown?.let { old -> findScroll(shownView)?.let { old.scrollY = it.scrollY } }
        if (toTop) top.scrollY = 0
        val s = top
        // À partir d'Android 15, l'appli s'affiche sous les barres du système : on laisse leur place
        // (et celle de l'encoche et du clavier), avec la couleur de fond derrière.
        val frame = FrameLayout(this).apply {
            setBackgroundColor(ui.c.bg)
            addView(s.build(this@MainActivity), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val root = stage ?: Stage(this).also { st ->
            stage = st
            if (Build.VERSION.SDK_INT >= 35) {
                st.setOnApplyWindowInsetsListener { f, insets ->
                    val b = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
                    f.setPadding(b.left, b.top, b.right, b.bottom)
                    WindowInsets.CONSUMED
                }
            }
            setContentView(st)
        }
        root.setBackgroundColor(ui.c.bg)
        show(root, shownView, frame, transition)
        shown = s; shownView = frame
        val y = s.scrollY
        if (y > 0) findScroll(frame)?.let { sv ->
            sv.viewTreeObserver.addOnPreDrawListener(object : android.view.ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    sv.viewTreeObserver.removeOnPreDrawListener(this)
                    sv.scrollTo(0, y)
                    return true
                }
            })
        }
        systemBars()
    }

    /** Remplace [old] par [new] dans [root], avec l'animation choisie dans les réglages. */
    private fun show(root: Stage, old: View?, new: View, transition: Transition) {
        // Une animation encore en cours est terminée tout de suite.
        for (i in root.childCount - 1 downTo 0) root.getChildAt(i).let { if (it !== old) { it.animate().cancel(); root.removeView(it) } }
        old?.animate()?.cancel()
        val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        val motion = store.motion
        if (old == null || transition == Transition.NONE || motion == 2 || !android.animation.ValueAnimator.areAnimatorsEnabled()) {
            root.removeAllViews(); root.addView(new, lp); root.busy = false
            return
        }
        val w = resources.displayMetrics.widthPixels.toFloat()
        val slide = motion == 0
        val ease = android.view.animation.DecelerateInterpolator(2f)
        val done = Runnable { root.removeView(old); old.alpha = 1f; old.translationX = 0f; new.alpha = 1f; new.translationX = 0f; root.busy = false }
        root.busy = true
        when (transition) {
            Transition.BACK -> {
                // L'écran qu'on quitte part vers la droite, celui d'avant revient de la gauche.
                root.addView(new, 0, lp)
                new.alpha = 0.6f
                if (slide) new.translationX = -w * 0.25f
                new.animate().alpha(1f).translationX(0f).setDuration(DURATION).setInterpolator(ease).start()
                old.animate().alpha(0f).translationX(if (slide) w * 0.35f else 0f).setDuration(DURATION).setInterpolator(ease).withEndAction(done).start()
            }
            else -> {
                // Le nouvel écran arrive de la droite (ou en fondu), par-dessus l'ancien.
                root.addView(new, lp)
                new.alpha = 0f
                if (slide && transition == Transition.FORWARD) new.translationX = w * 0.3f
                old.animate().alpha(if (transition == Transition.FADE) 0f else 0.4f).translationX(if (slide && transition == Transition.FORWARD) -w * 0.12f else 0f)
                    .setDuration(DURATION).setInterpolator(ease).start()
                new.animate().alpha(1f).translationX(0f).setDuration(DURATION).setInterpolator(ease).withEndAction(done).start()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun systemBars() {
        if (Build.VERSION.SDK_INT < 35) {
            window.statusBarColor = ui.c.bg
            window.navigationBarColor = ui.c.bg
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                it.setSystemBarsAppearance(if (!ui.c.dark) mask else 0, mask)
            }
        } else {
            window.decorView.systemUiVisibility = if (!ui.c.dark)
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or (if (Build.VERSION.SDK_INT >= 27) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0)
            else 0
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        restyle()
        render()
    }

    @Deprecated("Remplacé par OnBackInvokedDispatcher à partir d'Android 13")
    override fun onBackPressed() = back()

    /** Micro accordé (ou refusé) pour s'enregistrer pendant le coaching : on redessine l'écran. */
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_MIC) {
            val ok = grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED
            android.widget.Toast.makeText(this, if (ok) "Micro autorisé : appuie sur « Enregistrer »." else "Sans le micro, tu peux quand même t'entraîner à voix haute.", android.widget.Toast.LENGTH_LONG).show()
            render()
        }
        if (requestCode == REQUEST_NOTIF) {
            val ok = grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!ok) {
                store.reminderHour = -1
                com.discolow.bouclier.Reminder.schedule(this, -1)
                android.widget.Toast.makeText(this, "Sans l'autorisation des notifications, le rappel ne peut pas s'afficher. Tu peux réviser quand tu veux depuis l'accueil.", android.widget.Toast.LENGTH_LONG).show()
                render()
            }
        }
    }

    companion object {
        const val REQUEST_MIC = 7
        /** Durée d'un changement d'écran, en millisecondes : assez vite pour ne pas faire attendre. */
        const val DURATION = 260L
        const val ACTION_URGENCE = "com.discolow.bouclier.URGENCE"
        const val ACTION_MEMOIRE = "com.discolow.bouclier.MEMOIRE"
        const val REQUEST_NOTIF = 8
    }
}
