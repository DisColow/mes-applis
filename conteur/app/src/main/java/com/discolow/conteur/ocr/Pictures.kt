package com.discolow.conteur.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File

/** Le passage entre les images d'Android et celles données à lire. */
object Pictures {
    fun bitmap(g: Gray): Bitmap = Bitmap.createBitmap(IntArray(g.px.size) { val v = g.px[it].toInt() and 255; -0x1000000 or (v shl 16) or (v shl 8) or v }, g.width, g.height, Bitmap.Config.ARGB_8888)
    fun gray(b: Bitmap): Gray {
        val p = IntArray(b.width * b.height); b.getPixels(p, 0, b.width, 0, 0, b.width, b.height)
        return Gray(b.width, b.height, ByteArray(p.size) { val c = p[it]; (((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29) shr 8).toByte() })
    }
    fun jpeg(g: Gray, quality: Int): ByteArray = ByteArrayOutputStream().also { o -> bitmap(g).let { it.compress(Bitmap.CompressFormat.JPEG, quality, o); it.recycle() } }.toByteArray()
    fun load(f: File): Gray? = BitmapFactory.decodeFile(f.path)?.let { b -> gray(b).also { b.recycle() } }

    /** Le lecteur PaddleOCR, livré dans l'appli. null si ce téléphone ne peut pas l'exécuter : ML Kit prend alors le relais. */
    fun reader(c: Context): Paddle? = try {
        fun model(n: String) = c.assets.open("ocr/$n.onnx").use { it.readBytes() }
        Paddle(model("lignes"), model("lettres"), Runtime.getRuntime().availableProcessors().div(2).coerceIn(2, 4))
    } catch (e: Throwable) { Log.w("ConteurOcr", "PaddleOCR indisponible", e); null }
}
