package com.discolow.defile.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.discolow.defile.vision.BarScanner
import com.discolow.defile.vision.Fingerprint
import com.discolow.defile.vision.LoopDetector
import com.discolow.defile.vision.Pixels
import com.discolow.defile.vision.ProgressTracker
import java.util.concurrent.Executor
import kotlin.math.roundToInt

/**
 * Service d'accessibilité : quand YouTube Shorts, Instagram Reels ou TikTok est à l'écran, prend
 * une capture toutes les [PERIOD] ms, repère la fin de la vidéo (barre de progression arrivée au
 * bout, ou vidéo qui recommence) et glisse vers le haut pour passer à la suivante.
 *
 * Toute la logique tourne sur un fil à part ([h]) ; les captures ne sont jamais enregistrées.
 */
class ScrollService : AccessibilityService() {

    private lateinit var prefs: Prefs
    private lateinit var thread: HandlerThread
    private lateinit var h: Handler
    private lateinit var exec: Executor

    private val loop = LoopDetector()
    private val progress = ProgressTracker()

    private var session: Target? = null
    private var sessionStart = 0L
    private var cooldownUntil = 0L
    private var shotPending = false
    private var swipeAt = 0L
    private var swipeWhy = ""
    private var screenW = 0
    private var screenH = 0
    private var barBuf = IntArray(0)

    override fun onServiceConnected() {
        prefs = Prefs(this)
        thread = HandlerThread("defile").apply { start() }
        h = Handler(thread.looper)
        exec = Executor { h.post(it) }
        val dm = resources.displayMetrics
        screenW = dm.widthPixels
        screenH = dm.heightPixels
        Journal.running = true
        Journal.status = "En attente d'une vidéo"
        Journal.log("Service démarré")
        h.post(::tick)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return
        // Défilement du lecteur plein écran par l'utilisateur : c'est une nouvelle vidéo.
        val r = Rect()
        event.source?.getBoundsInScreen(r) ?: return
        if (r.height() < screenH * 0.5f) return
        if (!::h.isInitialized) return
        h.post {
            if (session != null && SystemClock.uptimeMillis() > cooldownUntil) {
                newVideo()
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        Journal.running = false
        Journal.status = "Service arrêté"
        if (::thread.isInitialized) thread.quitSafely()
        super.onDestroy()
    }

    // --- Boucle principale -------------------------------------------------------------------

    private fun tick() {
        h.postDelayed(::tick, PERIOD)
        val now = SystemClock.uptimeMillis()
        if (!prefs.enabled) return leave("En pause (réactiver dans l'appli ou les réglages rapides)")
        val root = try { rootInActiveWindow } catch (_: Exception) { null }
        val target = Target.of(root?.packageName)
        if (root == null || target == null) return leave("En attente d'une vidéo (YouTube Shorts, Instagram Reels, TikTok)")
        if (!prefs.appOn(target)) return leave("${target.label} : désactivé dans Défile")
        val insp = inspect(root, target)
        if (!insp.player) {
            // Diagnostic : une fois par appli, noter les grandes vues affichées, pour corriger la reconnaissance.
            if (diagDone.add(target) && insp.bigIds.isNotEmpty()) {
                Journal.log("${target.label} : écran sans lecteur reconnu (vues : ${insp.bigIds.take(6).joinToString()})")
            }
            return leave("${target.label} ouvert, mais pas sur le lecteur de vidéos")
        }
        if (session != target) {
            session = target
            newVideo()
            Journal.log("${target.label} : lecteur repéré")
            Journal.status = "${target.label} : vidéo en cours"
        }
        if (swipeAt > 0 && now >= swipeAt) return swipe()
        if (now < cooldownUntil) return
        val max = prefs.maxSec
        if (max > 0 && now - sessionStart >= max * 1000L) schedule(now, "durée maximale (${max} s) atteinte")
        if (!shotPending) shoot(insp.range)
    }

    /** Hors du lecteur : on oublie la vidéo en cours. */
    private fun leave(status: String) {
        if (session != null) {
            session = null
            newVideo()
        }
        Journal.status = status
    }

    private fun newVideo() {
        loop.reset()
        progress.reset()
        sessionStart = SystemClock.uptimeMillis()
        swipeAt = 0L
    }

    private fun schedule(at: Long, why: String) {
        if (swipeAt == 0L || at < swipeAt) {
            swipeAt = at
            swipeWhy = why
        }
    }

    private class Inspection(val player: Boolean, val range: Float?, val bigIds: List<String>)

    private val diagDone = HashSet<Target>()

    /** Le lecteur plein écran est-il affiché ? L'appli donne-t-elle l'avancement (barre accessible) ? */
    private fun inspect(root: AccessibilityNodeInfo, target: Target): Inspection {
        val win = Rect()
        root.getBoundsInScreen(win)
        val ww = win.width().coerceAtLeast(1)
        val wh = win.height().coerceAtLeast(1)
        var player = target.viewIdParts == null
        var range: Float? = null
        val bigIds = ArrayList<String>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var seen = 0
        val r = Rect()
        while (queue.isNotEmpty() && seen < 900) {
            val n = queue.removeFirst()
            seen++
            if (!player) {
                val id = n.viewIdResourceName
                if (id != null && n.isVisibleToUser) {
                    n.getBoundsInScreen(r)
                    val big = r.height() >= wh * 0.6f && r.width() >= ww * 0.85f
                    if (big && target.viewIdParts!!.any { id.contains(it, ignoreCase = true) }) player = true
                    if (big && bigIds.size < 12) bigIds.add(id.substringAfter(":id/"))
                }
            }
            val ri = n.rangeInfo
            if (range == null && ri != null && ri.max > ri.min && n.isVisibleToUser) {
                n.getBoundsInScreen(r)
                if (r.centerY() > win.top + wh / 2 && r.width() >= ww * 0.5f) {
                    range = ((ri.current - ri.min) / (ri.max - ri.min)).coerceIn(0f, 1f)
                }
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { queue.add(it) }
        }
        return Inspection(player, range, bigIds)
    }

    // --- Analyse de l'image ------------------------------------------------------------------

    private fun shoot(range: Float?) {
        shotPending = true
        try {
            takeScreenshot(Display.DEFAULT_DISPLAY, exec, object : TakeScreenshotCallback {
                override fun onSuccess(result: ScreenshotResult) {
                    shotPending = false
                    try {
                        analyze(result, range)
                    } catch (e: Exception) {
                        Journal.log("Erreur d'analyse : ${e.message}")
                    } finally {
                        result.hardwareBuffer.close()
                    }
                }

                override fun onFailure(errorCode: Int) {
                    shotPending = false
                }
            })
        } catch (e: Exception) {
            shotPending = false
        }
    }

    private fun analyze(result: ScreenshotResult, range: Float?) {
        val target = session ?: return
        val now = SystemClock.uptimeMillis()
        if (now < cooldownUntil) return
        val hw = Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace) ?: return
        val bmp = hw.copy(Bitmap.Config.ARGB_8888, false)
        hw.recycle()
        val w = bmp.width
        val hgt = bmp.height
        screenW = w
        screenH = hgt

        // Barre de progression : bas de l'écran, en pleine résolution (elle ne fait que quelques pixels).
        val y0 = (hgt * 0.68f).toInt()
        val bh = hgt - y0
        if (barBuf.size != w * bh) barBuf = IntArray(w * bh)
        bmp.getPixels(barBuf, 0, w, 0, y0, w, bh)
        val candidates = BarScanner.scan(Pixels(w, bh, barBuf)).map { (y, f) -> (y + y0) to f }.toMutableList()
        if (range != null) candidates.add(-1 to range)

        // Empreinte de l'image, pour repérer le retour au début.
        val sw = 180
        val sh = (sw.toLong() * hgt / w).toInt()
        val small = Bitmap.createScaledBitmap(bmp, sw, sh, true)
        bmp.recycle()
        val px = IntArray(sw * sh)
        small.getPixels(px, 0, sw, 0, 0, sw, sh)
        small.recycle()
        val fp = Fingerprint.of(Pixels(sw, sh, px))

        val delay = prefs.delaySec * 1000L
        when (val ev = progress.feed(now, candidates)) {
            is ProgressTracker.Event.Ended -> schedule(now + delay, "fin de la barre de progression")
            is ProgressTracker.Event.Progress -> {
                Journal.status = "${target.label} : vidéo à ${(ev.fraction * 100).roundToInt()} %"
                val eta = ev.etaMs
                if (eta != null && eta <= PERIOD * 3) schedule(now + eta + 250 + delay, "fin de la barre de progression")
            }
            null -> {}
        }
        val looped = loop.feed(now, fp)
        if (!progress.following) {
            if (looped) schedule(now + delay, "la vidéo recommence")
            Journal.status = if (loop.moving) "${target.label} : vidéo en cours, j'attends qu'elle recommence"
            else "${target.label} : vidéo en cours"
        }
    }

    // --- Passer à la suivante ----------------------------------------------------------------

    private fun swipe() {
        val target = session
        swipeAt = 0L
        val w = screenW.toFloat()
        val hh = screenH.toFloat()
        val path = Path().apply {
            moveTo(w * 0.45f, hh * 0.72f)
            lineTo(w * 0.45f, hh * 0.28f)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 220))
            .build()
        dispatchGesture(gesture, null, null)
        prefs.countOne()
        Journal.log("${target?.label ?: "Vidéo"} : $swipeWhy → vidéo suivante")
        Journal.status = "${target?.label ?: "Vidéo"} : vidéo suivante"
        cooldownUntil = SystemClock.uptimeMillis() + COOLDOWN
        newVideo()
    }

    companion object {
        /** Intervalle entre deux captures (Android en accepte une toutes les ~333 ms). */
        const val PERIOD = 400L
        /** Après un glissement : le temps que la nouvelle vidéo arrive. */
        const val COOLDOWN = 1200L
    }
}
