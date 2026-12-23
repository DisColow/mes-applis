package com.discolow.conteur.text

/** Un mot lu dans l'image, avec sa position et la confiance de l'OCR (0 = inconnue). */
data class OcrWord(val text: String, val conf: Float, val l: Float, val t: Float, val r: Float, val b: Float)

/** Une ligne lue, ses mots dans l'ordre de lecture. */
data class OcrLine(val words: List<OcrWord>) {
    /** Inclinaison en degrés (sens des aiguilles d'une montre), mesurée du premier au dernier mot : l'angle donné par l'OCR n'est pas fiable. */
    val angle: Float get() {
        if (words.size < 2) return 0f
        val a = words.first(); val b = words.last()
        return Math.toDegrees(kotlin.math.atan2((b.t + b.b - a.t - a.b).toDouble(), (b.l + b.r - a.l - a.r).toDouble())).toFloat()
    }
    val text get() = words.joinToString(" ") { it.text }
}

enum class Side { LEFT, RIGHT, SINGLE }

/** Une ligne remise à sa place dans la page. */
data class PageLine(val words: List<OcrWord>, val start: Boolean, val title: Boolean = false)

/** Ce qui a été lu d'une page sur une image. [box] : la zone de la page dans l'image d'origine (gauche, haut, droite, bas).
 * [exact] : texte sûr, tiré d'un PDF et non de l'OCR. */
data class PageRead(val side: Side, val lines: List<PageLine>, val number: Int?, val box: FloatArray, val exact: Boolean = false) {
    val words get() = lines.flatMap { it.words }
    val text get() = lines.joinToString("\n") { l -> l.words.joinToString(" ") { it.text } }
}

/** Un mot retenu après comparaison de toutes les images d'une page. */
data class Token(val text: String, val start: Boolean, val title: Boolean, val doubtful: Boolean, val lineEnd: Boolean = false, val exact: Boolean = false)
