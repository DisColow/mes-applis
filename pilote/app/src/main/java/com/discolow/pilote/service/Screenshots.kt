package com.discolow.pilote.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.Display
import com.discolow.pilote.agent.ScreenState
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume

/** Capture JPEG de l'écran, réduite, avec les numéros des éléments dessinés dessus (pour les IA qui voient). */
class Screenshots(private val service: AccessibilityService) {

    class Shot(val jpeg: ByteArray, val width: Int, val height: Int)

    suspend fun capture(state: ScreenState, maxSide: Int = 1280): Shot? {
        val bmp = grab() ?: return null
        val scale = minOf(1f, maxSide.toFloat() / maxOf(bmp.width, bmp.height))
        val w = (bmp.width * scale).toInt(); val h = (bmp.height * scale).toInt()
        val out = Bitmap.createScaledBitmap(bmp, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
        if (out !== bmp) bmp.recycle()
        annotate(out, state, w.toFloat() / state.width)
        val bytes = ByteArrayOutputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 75, it); it.toByteArray() }
        out.recycle()
        return Shot(bytes, w, h)
    }

    private suspend fun grab(): Bitmap? = suspendCancellableCoroutine { cont ->
        try {
            service.takeScreenshot(Display.DEFAULT_DISPLAY, service.mainExecutor, object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                    val hw = Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace)
                    val soft = hw?.copy(Bitmap.Config.ARGB_8888, false)
                    hw?.recycle(); result.hardwareBuffer.close()
                    if (cont.isActive) cont.resume(soft)
                }
                override fun onFailure(errorCode: Int) { if (cont.isActive) cont.resume(null) }
            })
        } catch (e: Exception) { if (cont.isActive) cont.resume(null) }
    }

    companion object {
        /** Dessine un cadre et le numéro de chaque élément (« set-of-marks »). */
        fun annotate(bmp: Bitmap, state: ScreenState, k: Float) {
            val c = Canvas(bmp)
            val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
            val tagBg = Paint(Paint.ANTI_ALIAS_FLAG)
            val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 15f; isFakeBoldText = true }
            for (e in state.elements) {
                if (!(e.clickable || e.editable || e.scrollable || e.checked != null)) continue
                val color = PALETTE[e.id % PALETTE.size]
                box.color = color; tagBg.color = color
                val r = RectF(e.left * k, e.top * k, e.right * k, e.bottom * k)
                c.drawRect(r, box)
                val label = e.id.toString()
                val tw = text.measureText(label) + 6
                val tx = r.left.coerceAtLeast(0f); val ty = r.top.coerceAtLeast(0f)
                c.drawRect(tx, ty, tx + tw, ty + 18, tagBg)
                c.drawText(label, tx + 3, ty + 14, text)
            }
        }
        private val PALETTE = intArrayOf(
            0xFFE03131.toInt(), 0xFF1971C2.toInt(), 0xFF2F9E44.toInt(), 0xFFE8590C.toInt(),
            0xFF7048E8.toInt(), 0xFFC2255C.toInt(), 0xFF0C8599.toInt(), 0xFF5C940D.toInt(),
        )
    }
}
