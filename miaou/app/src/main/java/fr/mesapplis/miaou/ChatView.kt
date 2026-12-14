package fr.mesapplis.miaou

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Le chat qui « parle » : sa bouche suit le son, ses oreilles se plaquent quand il grogne ou feule,
 * ses yeux se ferment doucement pour le clignement lent et à moitié quand il ronronne.
 */
class ChatView(ctx: Context, private val lecteur: Lecteur) : View(ctx) {
    private val ui = Ui(ctx)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val chemin = Path()

    /** L'humeur de la dernière traduction : l'expression du chat au repos. */
    var humeur: Humeur? = null
        set(v) { field = v; invalidate() }

    // Couleurs du chat (un chat roux tigré).
    private val roux = 0xFFF0A04B.toInt()
    private val rouxFonce = 0xFFD9802E.toInt()
    private val rose = 0xFFF5A3A8.toInt()
    private val nez = 0xFFE5707E.toInt()
    private val brun = 0xFF3A2A1E.toInt()
    private val oeil = 0xFF9BCB4A.toInt()
    private val creme = 0xFFFFF1DE.toInt()

    override fun onDraw(c: Canvas) {
        val pos = lecteur.position()
        val rendu = lecteur.rendu
        val note = if (pos >= 0 && rendu != null) rendu.noteA(pos) else -1
        val son: Son? = if (note >= 0) humeurNotes?.getOrNull(note)?.son else null
        val vol = if (pos >= 0 && rendu != null) rendu.volumeA(pos) else 0f
        val progres = if (note >= 0 && rendu != null) {
            val debut = rendu.debuts[note]
            val fin = rendu.debuts.getOrElse(note + 1) { rendu.pcm.size }
            ((pos - debut).toFloat() / max(1, fin - debut)).coerceIn(0f, 1f)
        } else 0f

        // Expression du chat.
        var bouche = 0f
        var oreilles = 0f   // 0 : droites, 1 : plaquées
        var yeux = 1f       // 1 : ouverts, 0 : fermés
        var pupille = 0.35f // largeur de la pupille
        var tremble = 0f
        when (son) {
            Son.MIAOU, Son.MIAULEMENT_PLAINTIF -> { bouche = min(1f, vol * 1.25f); if (son == Son.MIAULEMENT_PLAINTIF) { oreilles = 0.45f; pupille = 0.6f } }
            Son.TRILLE -> { yeux = 0.75f; tremble = vol }
            Son.RONRON, Son.RONRON_DEMANDE -> { yeux = 0.2f; tremble = vol * 0.6f; bouche = if (son == Son.RONRON_DEMANDE) vol * 0.25f else 0f }
            Son.PEPIEMENT -> { bouche = vol * 0.7f; pupille = 0.75f }
            Son.CLAQUETTEMENT -> { bouche = vol * 0.55f; pupille = 0.8f; oreilles = -0.2f }
            Son.GROGNEMENT -> { bouche = 0.25f + vol * 0.2f; oreilles = 1f; pupille = 0.2f; yeux = 0.7f }
            Son.FEULEMENT -> { bouche = 0.6f + vol * 0.4f; oreilles = 1f; pupille = 0.15f; yeux = 0.65f }
            Son.CLIGNEMENT -> { yeux = 1f - sin(PI * progres).toFloat().coerceIn(0f, 1f) * 1f }
            null -> when (humeur) {
                Humeur.COLERE -> { oreilles = 0.7f; pupille = 0.22f; yeux = 0.8f }
                Humeur.DETRESSE -> { oreilles = 0.45f; pupille = 0.65f }
                Humeur.SOMMEIL -> yeux = 0.15f
                Humeur.AFFECTION -> yeux = 0.35f
                Humeur.JEU -> { pupille = 0.8f; oreilles = -0.2f }
                else -> {}
            }
        }
        // Au repos, le chat cligne des yeux de temps en temps.
        if (son == null && pos < 0 && !enTest) {
            val t = SystemClock.uptimeMillis() % 4200
            if (t < 160) yeux = min(yeux, (kotlin.math.abs(t - 80f) / 80f))
        }

        val w = width.toFloat()
        val h = height.toFloat()
        val s = min(w, h * 1.1f) / 260f  // le dessin est prévu pour 260 × 236
        c.save()
        c.translate(w / 2f + tremble * 2f * sin(SystemClock.uptimeMillis() / 9.0).toFloat(), h / 2f + 10f * s)
        c.scale(s, s)

        // Ondes sonores, de la couleur du son.
        if (son != null && son != Son.CLIGNEMENT && vol > 0.05f) {
            p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = 6f
            p.color = ui.teinte(son.couleur)
            for (k in 0..2) {
                p.alpha = (255 * min(1f, vol * 1.6f) * (1f - k * 0.28f)).toInt()
                val r = 26f + k * 20f
                c.drawArc(RectF(90f - r, 8f - r, 90f + r, 8f + r), -40f, 80f, false, p)
                c.drawArc(RectF(-90f - r, 8f - r, -90f + r, 8f + r), 140f, 80f, false, p)
            }
            p.alpha = 255
        }
        p.style = Paint.Style.FILL

        // Oreilles (elles pivotent vers l'extérieur et s'aplatissent).
        for (cote in listOf(-1f, 1f)) {
            c.save()
            c.translate(cote * 52f, -58f)
            c.rotate(cote * (12f + 48f * oreilles))
            c.scale(1f, 1f - 0.35f * max(0f, oreilles))
            chemin.reset()
            chemin.moveTo(-34f, 26f); chemin.lineTo(cote * 4f, -60f); chemin.lineTo(34f, 26f); chemin.close()
            p.color = roux; c.drawPath(chemin, p)
            chemin.reset()
            chemin.moveTo(-20f, 18f); chemin.lineTo(cote * 3f, -40f); chemin.lineTo(20f, 18f); chemin.close()
            p.color = rose; c.drawPath(chemin, p)
            c.restore()
        }

        // Tête.
        p.color = roux
        c.drawOval(RectF(-108f, -92f, 108f, 92f), p)
        // Rayures sur le front.
        p.color = rouxFonce
        for (k in -1..1) c.drawRoundRect(RectF(k * 20f - 5f, -90f, k * 20f + 5f, -58f + (if (k == 0) 8f else 0f)), 5f, 5f, p)
        for (cote in listOf(-1f, 1f)) for (k in 0..1) {
            c.drawRoundRect(RectF(cote * 108f - (if (cote < 0) 0f else 26f), -8f + k * 20f, cote * 108f + (if (cote < 0) 26f else 0f), -1f + k * 20f), 4f, 4f, p)
        }
        // Museau.
        p.color = creme
        c.drawOval(RectF(-50f, 8f, 4f, 58f), p)
        c.drawOval(RectF(-4f, 8f, 50f, 58f), p)

        // Yeux.
        for (cote in listOf(-1f, 1f)) {
            val cx = cote * 44f
            val cy = -18f
            if (yeux < 0.12f) {
                // Yeux fermés : un trait arrondi, comme un sourire.
                p.style = Paint.Style.STROKE; p.strokeWidth = 6f; p.strokeCap = Paint.Cap.ROUND; p.color = brun
                c.drawArc(RectF(cx - 18f, cy - 10f, cx + 18f, cy + 12f), 20f, 140f, false, p)
                p.style = Paint.Style.FILL
            } else {
                val hy = 20f * yeux
                p.color = oeil
                c.drawOval(RectF(cx - 19f, cy - hy, cx + 19f, cy + hy), p)
                p.color = brun
                c.drawOval(RectF(cx - 19f * pupille, cy - hy * 0.92f, cx + 19f * pupille, cy + hy * 0.92f), p)
                p.color = Color.WHITE
                c.drawCircle(cx + 6f, cy - hy * 0.45f, 4f * min(1f, yeux * 1.5f), p)
                // Paupière : le haut de l'œil coupé quand il est mi-clos.
                if (yeux < 0.95f) {
                    p.color = roux
                    c.drawRect(RectF(cx - 22f, cy - 24f, cx + 22f, cy - hy * 0.75f), p)
                }
            }
        }

        // Nez.
        chemin.reset()
        chemin.moveTo(-11f, 10f); chemin.lineTo(11f, 10f); chemin.lineTo(0f, 22f); chemin.close()
        p.color = nez; c.drawPath(chemin, p)

        // Bouche : fermée, un petit « w » ; ouverte, une bouche sombre avec la langue (et les crocs pour le feulement).
        if (bouche < 0.06f) {
            p.style = Paint.Style.STROKE; p.strokeWidth = 4.5f; p.strokeCap = Paint.Cap.ROUND; p.color = brun
            c.drawLine(0f, 22f, 0f, 30f, p)
            c.drawArc(RectF(-20f, 18f, 0f, 38f), 10f, 160f, false, p)
            c.drawArc(RectF(0f, 18f, 20f, 38f), 10f, 160f, false, p)
            p.style = Paint.Style.FILL
        } else {
            val bh = 8f + 44f * bouche
            val bw = 16f + 14f * bouche
            p.color = 0xFF5A2430.toInt()
            c.drawOval(RectF(-bw, 26f, bw, 26f + bh), p)
            p.color = rose
            c.drawOval(RectF(-bw * 0.6f, 26f + bh * 0.55f, bw * 0.6f, 26f + bh * 1.02f), p)
            if (son == Son.FEULEMENT || son == Son.GROGNEMENT) {
                p.color = Color.WHITE
                for (cote in listOf(-1f, 1f)) {
                    chemin.reset()
                    chemin.moveTo(cote * (bw * 0.55f) - 5f, 28f); chemin.lineTo(cote * (bw * 0.55f) + 5f, 28f)
                    chemin.lineTo(cote * (bw * 0.55f), 28f + 12f); chemin.close()
                    c.drawPath(chemin, p)
                }
            }
        }

        // Moustaches.
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = if (ui.nuit) 0xFFFFF6EA.toInt() else 0xFF7A5634.toInt()
        for (cote in listOf(-1f, 1f)) for (k in -1..1) {
            c.drawLine(cote * 48f, 32f + k * 9f, cote * 128f, 22f + k * 20f + (if (oreilles > 0.5f) 6f else 0f), p)
        }
        p.style = Paint.Style.FILL
        c.restore()

        // Pendant la lecture : on redessine à chaque image. Au repos : seulement pour le prochain clignement.
        if (pos >= 0) postInvalidateOnAnimation()
        else if (!enTest && isAttachedToWindow) {
            val t = SystemClock.uptimeMillis() % 4200
            postInvalidateDelayed(if (t < 160) 16 else 4200 - t)
        }
    }

    /** Les notes de la traduction en cours (pour savoir quel son est joué). */
    var humeurNotes: List<Note>? = null

    /** Pour les captures d'écran : pas de clignement au hasard. */
    var enTest = false
}
