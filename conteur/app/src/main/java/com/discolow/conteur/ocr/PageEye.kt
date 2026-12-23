package com.discolow.conteur.ocr

import com.discolow.conteur.text.*

/** Une page lue de près : l'image à plat qui a été donnée à lire, et les lignes brutes qui en sont sorties. */
class Seen(val read: PageRead, val flat: Flat, val lines: List<OcrLine>) {
    val image get() = flat.image
    /** Les lignes lues, replacées dans l'image d'origine. */
    fun back() = lines.map { l -> OcrLine(l.words.map(flat::back)) }
}

/** Relit chaque page repérée dans une image : découpée, remise à plat, agrandie, puis lue par [ocr]. */
class PageEye(private val ocr: Paddle) {

    /** [found] : les pages repérées dans [src], avec les lignes [lines] qui ont servi à les trouver. [want] : celles à lire. */
    fun look(src: Gray, lines: List<OcrLine>, found: List<PageRead>, want: (PageRead) -> Boolean = { true }, active: () -> Unit = {}): List<Seen> {
        val boxes = com.discolow.conteur.video.Zoom.boxes(found.map { it.box }, src.width, src.height)
        return found.sortedBy { it.box[0] }.zip(boxes).filter { want(it.first) }.mapNotNull { (page, box) ->
            val mine = lines.mapNotNull { l -> l.words.filter { (it.l + it.r) / 2 in page.box[0]..page.box[2] && (it.t + it.b) / 2 in page.box[1]..page.box[3] }.takeIf { it.isNotEmpty() }?.let(::OcrLine) }
            val flat = Flat.of(src, mine, box) ?: return@mapNotNull null
            val out = ocr.read(flat.image, active)
            val read = Layout.pages(out, flat.image.width, flat.image.height, side = page.side).firstOrNull() ?: return@mapNotNull null
            Seen(read.copy(box = page.box, number = read.number ?: page.number), flat, out)
        }
    }
}
