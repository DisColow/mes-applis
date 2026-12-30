package com.discolow.priorite.conduite

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import com.discolow.priorite.ui.MainActivity
import kotlin.math.roundToInt

/** Le panneau qui se pose par-dessus Waze ou Maps pendant une alerte. */
class Bulle(private val contexte: Context) {
    private val fenetres = contexte.getSystemService(WindowManager::class.java)
    private var vue: Vue? = null

    fun montrer(velo: Boolean, distance: Int) {
        val v = vue ?: run {
            if (!Settings.canDrawOverlays(contexte)) return
            val d = contexte.resources.displayMetrics.density
            val nouvelle = Vue(contexte)
            val place = WindowManager.LayoutParams(
                (300 * d).toInt(), (104 * d).toInt(),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = (110 * d).toInt()
            }
            try {
                fenetres.addView(nouvelle, place)
            } catch (_: WindowManager.BadTokenException) {
                return // autorisation retirée entre-temps
            }
            nouvelle.setOnClickListener {
                contexte.startActivity(
                    Intent(contexte, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            nouvelle.scaleX = 0.4f
            nouvelle.scaleY = 0.4f
            nouvelle.alpha = 0f
            nouvelle.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(350)
                .setInterpolator(OvershootInterpolator(1.6f)).start()
            vue = nouvelle
            nouvelle
        }
        v.changer(velo, distance)
    }

    fun cacher() {
        val v = vue ?: return
        vue = null
        v.animate().alpha(0f).scaleX(0.7f).scaleY(0.7f).setDuration(200)
            .withEndAction { fenetres.removeView(v) }.start()
    }

    fun fermer() {
        vue?.let { fenetres.removeViewImmediate(it) }
        vue = null
    }

    class Vue(contexte: Context) : View(contexte) {
        private val d = resources.displayMetrics.density
        private val panneau = Panneau()
        private val fond = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(24, 26, 34) }
        private val bord = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 35, 42)
            style = Paint.Style.STROKE
            strokeWidth = 3 * d
        }
        private val titre = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 21 * d
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        private val detail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 190, 70)
            textSize = 18 * d
        }
        private var pouls = 1f
        private var velo = false
        private var distance = 0
        private val battement = ValueAnimator.ofFloat(0.93f, 1.05f).apply {
            duration = 450
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                pouls = it.animatedValue as Float
                invalidate()
            }
        }

        fun changer(velo: Boolean, distance: Int) {
            this.velo = velo
            this.distance = distance
            contentDescription = "${texte()}, ${proximite(distance)}"
            invalidate()
        }

        private fun texte() = if (velo) "Vélos à droite" else "Priorité à droite"

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            battement.start()
        }

        override fun onDetachedFromWindow() {
            battement.cancel()
            super.onDetachedFromWindow()
        }

        override fun onDraw(c: Canvas) {
            val m = 4 * d
            c.drawRoundRect(m, m, width - m, height - m, 28 * d, 28 * d, fond)
            c.drawRoundRect(m, m, width - m, height - m, 28 * d, 28 * d, bord)
            panneau.dessiner(c, 58 * d, height / 2f, 74 * d * pouls)
            c.drawText(texte(), 108 * d, 47 * d, titre)
            c.drawText(proximite(distance), 108 * d, 75 * d, detail)
        }
    }
}

/** Une distance facile à lire d'un coup d'œil. */
fun proximite(metres: Int) = if (metres < 15) "maintenant" else "dans ${(metres / 10f).roundToInt() * 10} m"
