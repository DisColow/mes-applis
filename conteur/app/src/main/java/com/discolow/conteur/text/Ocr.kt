package com.discolow.conteur.text

/** Un mot lu dans l'image, avec sa position et la confiance de l'OCR (0 = inconnue). */
data class OcrWord(val text: String, val conf: Float, val l: Float, val t: Float, val r: Float, val b: Float)

/** Une ligne lue. [angle] : inclinaison en degrés (sens des aiguilles d'une montre). */
data class OcrLine(val words: List<OcrWord>, val angle: Float) {
    val text get() = words.joinToString(" ") { it.text }
}

enum class Side { LEFT, RIGHT, SINGLE }

/** Une ligne remise à sa place dans la page. */
data class PageLine(val words: List<OcrWord>, val start: Boolean, val title: Boolean = false)

/** Ce qui a été lu d'une page sur une image. [box] : la zone de la page dans l'image d'origine (gauche, haut, droite, bas). */
data class PageRead(val side: Side, val lines: List<PageLine>, val number: Int?, val box: FloatArray) {
    val words get() = lines.flatMap { it.words }
    val text get() = lines.joinToString("\n") { l -> l.words.joinToString(" ") { it.text } }
}

/** Un mot retenu après comparaison de toutes les images d'une page. */
data class Token(val text: String, val start: Boolean, val title: Boolean, val doubtful: Boolean, val lineEnd: Boolean = false)
