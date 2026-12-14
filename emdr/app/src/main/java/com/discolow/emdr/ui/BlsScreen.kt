package com.discolow.emdr.ui

import android.content.Context
import android.graphics.Color
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.discolow.emdr.bls.BlsConfig
import com.discolow.emdr.bls.BlsPlayer
import com.discolow.emdr.bls.BlsView
import com.discolow.emdr.bls.Tones

/**
 * Une série de stimulation bilatérale, en plein écran sur fond sombre.
 * Avant de démarrer, rappelle sur quoi se concentrer ([cue]) ; pendant la série, boutons Pause et Arrêter.
 */
class BlsScreen(
    private val cue: String,
    private val config: BlsConfig,
    private val onDone: (MainActivity) -> Unit,
    private val onStop: (MainActivity) -> Unit,
) : Screen(), BlsPlayer.Listener {

    override val immersive = true

    private var player: BlsPlayer? = null
    private var activity: MainActivity? = null
    private var blsView: BlsView? = null
    private var counter: TextView? = null
    private var pauseBtn: TextView? = null
    private var startBox: View? = null
    private var cueView: TextView? = null
    private var finished = false

    override fun build(a: MainActivity): View {
        activity = a
        val ui = a.ui
        val root = FrameLayout(a)
        val view = BlsView(a, config).also { blsView = it }
        player?.let { view.position = it.lastPosition }
        root.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // En haut : compteur et consigne.
        val topBox = ui.vertical { gravity = Gravity.CENTER_HORIZONTAL; setPadding(ui.dp(24), ui.dp(20), ui.dp(24), 0) }
        counter = ui.text("", 13f, 0x99FFFFFF.toInt()).apply { gravity = Gravity.CENTER }
        topBox.addView(counter)
        cueView = ui.text(cue, 17f, 0xEEFFFFFF.toInt()).apply { gravity = Gravity.CENTER }
        topBox.addView(cueView, ui.lp(top = 8))
        root.addView(topBox, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP))

        // Au centre (avant de commencer) : bouton Commencer et conseils.
        val start = ui.vertical { gravity = Gravity.CENTER_HORIZONTAL; setPadding(ui.dp(32), 0, ui.dp(32), 0) }
        start.addView(ui.primaryButton("Commencer la série") { begin() }, LinearLayout.LayoutParams(ui.dp(260), ViewGroup.LayoutParams.WRAP_CONTENT))
        val tips = ArrayList<String>()
        tips.add("${config.passes} allers-retours · environ ${config.seconds.toInt()} secondes")
        when (config.visual) {
            BlsConfig.VISUAL_BALL -> tips.add("Suivez la boule des yeux, sans bouger la tête.")
            BlsConfig.VISUAL_SIDES -> tips.add("Croisez les bras, les mains sur les épaules, et tapotez du côté qui s'allume (câlin papillon).")
            else -> tips.add("Vous pouvez fermer les yeux et suivre le son.")
        }
        if (config.sound != Tones.NONE && !hasHeadphones(a)) tips.add("🎧 Mettez un casque ou des écouteurs : le son doit passer d'une oreille à l'autre.")
        for (t in tips) start.addView(ui.text(t, 14f, 0xCCFFFFFF.toInt()).apply { gravity = Gravity.CENTER }, ui.lp(top = 12))
        startBox = start
        root.addView(start, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        // En bas : pause et arrêt.
        val bottom = ui.horizontal { gravity = Gravity.CENTER; setPadding(ui.dp(16), 0, ui.dp(16), ui.dp(22)) }
        pauseBtn = darkButton(ui, "Pause") { togglePause() }
        bottom.addView(pauseBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = ui.dp(10) })
        bottom.addView(darkButton(ui, "Arrêter, c'est trop") { stopNow() }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(bottom, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))

        refresh()
        return root
    }

    private fun darkButton(ui: Ui, t: String, onClick: () -> Unit) = ui.text(t, 14.5f, 0xDDFFFFFF.toInt(), bold = true).apply {
        gravity = Gravity.CENTER
        background = ui.rounded(0x22FFFFFF, 24, 0x33FFFFFF)
        setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12))
        setOnClickListener { onClick() }
    }

    private fun begin() {
        val a = activity ?: return
        if (player == null) player = BlsPlayer(a, config, this)
        player?.start()
        refresh()
    }

    private fun togglePause() {
        val p = player ?: return
        when (p.state) {
            BlsPlayer.State.RUNNING, BlsPlayer.State.WAITING_AUDIO -> p.pause()
            BlsPlayer.State.PAUSED -> p.resume()
            else -> {}
        }
        refresh()
    }

    private fun stopNow() {
        player?.stop()
        activity?.let { onStop(it) }
    }

    private fun refresh() {
        val state = player?.state ?: BlsPlayer.State.READY
        val ready = state == BlsPlayer.State.READY
        startBox?.visibility = if (ready) View.VISIBLE else View.GONE
        pauseBtn?.visibility = if (ready) View.INVISIBLE else View.VISIBLE
        pauseBtn?.text = if (state == BlsPlayer.State.PAUSED) "Reprendre" else "Pause"
        cueView?.apply {
            textSize = if (ready || state == BlsPlayer.State.PAUSED) 17f else 13f
            alpha = if (ready || state == BlsPlayer.State.PAUSED) 1f else 0.45f
            if (config.visual == BlsConfig.VISUAL_NONE && !ready && state != BlsPlayer.State.PAUSED) text = "Yeux fermés… laissez venir ce qui vient."
            else text = cue
        }
        if (finished) counter?.text = "Série terminée · respirez"
        else if (config.counter && !ready) counter?.text = "${(player?.lastPasses ?: 0)} / ${config.passes}"
        else counter?.text = if (state == BlsPlayer.State.PAUSED) "En pause" else ""
        if (state == BlsPlayer.State.PAUSED) counter?.text = "En pause"
    }

    override fun onFrame(position: Double, edge: Long, passesDone: Int) {
        blsView?.position = position
        if (config.counter) counter?.text = "${passesDone.coerceAtMost(config.passes)} / ${config.passes}"
    }

    override fun onFinished() {
        finished = true
        refresh()
        Handler(Looper.getMainLooper()).postDelayed({
            val a = activity ?: return@postDelayed
            if (a.top === this) onDone(a)
        }, 900)
    }

    override fun onPause(a: MainActivity) {
        player?.pause()
        refresh()
    }

    override fun onBack(a: MainActivity): Boolean {
        stopNow()
        return true
    }

    override fun onLeave(a: MainActivity) {
        player?.stop()
        activity = null
    }

    companion object {
        fun hasHeadphones(ctx: Context): Boolean {
            val am = ctx.getSystemService(AudioManager::class.java) ?: return false
            val types = mutableSetOf(
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_USB_HEADSET,
            )
            if (Build.VERSION.SDK_INT >= 31) { types.add(AudioDeviceInfo.TYPE_BLE_HEADSET) }
            return am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in types }
        }
    }
}
