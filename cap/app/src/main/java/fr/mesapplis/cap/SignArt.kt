package fr.mesapplis.cap

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Dessine les panneaux tels qu'on les voit sur les routes françaises. Repère interne : 100 × 100. */
object SignArt {
    private const val RED = 0xFFC8102E.toInt()
    private const val BLUE = 0xFF0B4EA2.toInt()
    private const val INK = 0xFF15181C.toInt()
    private const val YELLOW = 0xFFFFC72C.toInt()
    private val cache = HashMap<String, Bitmap>()

    fun key(k: Kind, value: String? = null) = "sign-${k.name}" + if (k in VALUED && value != null) "-$value" else ""
    private val VALUED = setOf(Kind.SPEED, Kind.HEIGHT, Kind.WEIGHT, Kind.WIDTH)

    @Synchronized
    fun bitmap(k: Kind, value: String? = null, px: Int = 128): Bitmap = cache.getOrPut(key(k, value) + "@$px") {
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(b); c.scale(px / 100f, px / 100f)
        Draw(c).sign(k, value)
        b
    }

    private class Draw(val c: Canvas) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun fill(color: Int) = p.apply { style = Paint.Style.FILL; this.color = color }
        fun line(w: Float, color: Int = INK) = p.apply {
            style = Paint.Style.STROKE; strokeWidth = w; this.color = color; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }

        fun poly(vararg v: Float) = Path().apply {
            moveTo(v[0], v[1]); for (i in 2 until v.size step 2) lineTo(v[i], v[i + 1]); close() }

        fun text(t: String, x: Float, y: Float, size: Float, color: Int = INK, maxWidth: Float = 100f) {
            fill(color); p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD); p.textSize = size
            val w = p.measureText(t); if (w > maxWidth) p.textSize = size * maxWidth / w
            c.drawText(t, x, y - (p.ascent() + p.descent()) / 2, p)
        }

        private fun rounded(path: Path, width: Float, border: Int, inside: Int) {
            c.drawPath(path, line(width + 5, Color.WHITE)); c.drawPath(path, line(width, border)); c.drawPath(path, fill(inside))
        }
        fun danger() = rounded(poly(50f, 13f, 91f, 84f, 9f, 84f), 11f, RED, Color.WHITE)
        fun circle(border: Int = RED, inside: Int = Color.WHITE) {
            c.drawCircle(50f, 50f, 48f, fill(Color.WHITE)); c.drawCircle(50f, 50f, 46f, fill(border)); c.drawCircle(50f, 50f, 35f, fill(inside)) }
        fun square(color: Int) {
            c.drawRoundRect(RectF(5f, 5f, 95f, 95f), 12f, 12f, fill(Color.WHITE)); c.drawRoundRect(RectF(9f, 9f, 91f, 91f), 9f, 9f, fill(color)) }

        fun arrow(x: Float, y0: Float, y1: Float, w: Float, color: Int) {
            val d = if (y1 < y0) 1 else -1
            p.strokeCap = Paint.Cap.BUTT
            c.drawLine(x, y0, x, y1 + d * w * 1.4f, line(w, color).apply { strokeCap = Paint.Cap.BUTT })
            c.drawPath(poly(x, y1, x - w * 1.3f, y1 + d * w * 1.8f, x + w * 1.3f, y1 + d * w * 1.8f), fill(color))
        }

        fun person(x: Float, y: Float, s: Float, color: Int = INK) {
            c.drawCircle(x, y - 17 * s, 5 * s, fill(color))
            val l = line(5.5f * s, color)
            c.drawLine(x, y - 9 * s, x, y + 4 * s, l)
            c.drawLine(x, y + 4 * s, x - 7 * s, y + 18 * s, l); c.drawLine(x, y + 4 * s, x + 7 * s, y + 18 * s, l)
            c.drawLine(x, y - 7 * s, x - 8 * s, y + 3 * s, l); c.drawLine(x, y - 7 * s, x + 8 * s, y + 2 * s, l)
        }

        fun sign(k: Kind, v: String?) {
            when (k) {
                Kind.PRIORITY_RIGHT -> {
                    danger(); c.drawLine(38f, 44f, 62f, 74f, line(9f)); c.drawLine(62f, 44f, 38f, 74f, line(9f)) }
                Kind.GIVE_WAY -> rounded(poly(9f, 16f, 91f, 16f, 50f, 87f), 11f, RED, Color.WHITE)
                Kind.STOP -> {
                    fun oct(r: Float) = Path().apply {
                        for (i in 0..7) { val a = PI / 8 + i * PI / 4; val x = 50 + r * cos(a).toFloat(); val y = 50 + r * sin(a).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y) }; close() }
                    c.drawPath(oct(49f), fill(RED)); c.drawPath(oct(45f), fill(Color.WHITE)); c.drawPath(oct(42f), fill(RED))
                    text("STOP", 50f, 50f, 34f, Color.WHITE, 72f) }
                Kind.SIGNALS -> {
                    c.drawRoundRect(RectF(27f, 3f, 73f, 97f), 14f, 14f, fill(Color.WHITE)); c.drawRoundRect(RectF(30f, 6f, 70f, 94f), 12f, 12f, fill(INK))
                    c.drawCircle(50f, 22f, 11f, fill(0xFFFF3B30.toInt())); c.drawCircle(50f, 50f, 11f, fill(0xFFFFB300.toInt())); c.drawCircle(50f, 78f, 11f, fill(0xFF2ECC55.toInt())) }
                Kind.ROUNDABOUT -> {
                    danger()
                    for (i in 0..2) { c.save(); c.rotate(i * 120f, 50f, 62f)
                        c.drawArc(RectF(36f, 48f, 64f, 76f), -80f, -70f, false, line(5f))
                        c.drawPath(poly(31f, 60f, 44f, 60f, 37f, 68f), fill(INK)); c.restore() } }
                Kind.YIELD_ONCOMING -> { circle(); arrow(39f, 72f, 26f, 8f, RED); arrow(61f, 28f, 76f, 10f, INK) }
                Kind.HAS_PRIORITY -> {
                    c.drawPath(poly(50f, 3f, 97f, 50f, 50f, 97f, 3f, 50f), fill(INK)); c.drawPath(poly(50f, 6f, 94f, 50f, 50f, 94f, 6f, 50f), fill(Color.WHITE))
                    c.drawPath(poly(50f, 21f, 79f, 50f, 50f, 79f, 21f, 50f), fill(YELLOW)) }
                Kind.BUMP -> { danger()
                    c.drawPath(Path().apply { moveTo(24f, 76f); lineTo(33f, 76f); cubicTo(42f, 76f, 41f, 58f, 50f, 58f); cubicTo(59f, 58f, 58f, 76f, 67f, 76f); lineTo(76f, 76f); close() }, fill(INK)) }
                Kind.TABLE -> { danger(); c.drawPath(poly(25f, 76f, 36f, 61f, 64f, 61f, 75f, 76f), fill(INK)) }
                Kind.CUSHION -> { danger(); for (x in listOf(27f, 53f)) c.drawRoundRect(RectF(x, 60f, x + 20, 76f), 5f, 5f, fill(INK)) }
                Kind.DIP -> { danger()
                    c.drawPath(Path().apply { moveTo(25f, 62f); lineTo(36f, 62f); cubicTo(43f, 62f, 42f, 72f, 50f, 72f); cubicTo(58f, 72f, 57f, 62f, 64f, 62f); lineTo(75f, 62f); lineTo(75f, 78f); lineTo(25f, 78f); close() }, fill(INK)) }
                Kind.RUMBLE -> { danger(); for (i in 0..3) c.drawLine(30f + i * 13, 76f, 34f + i * 11, 56f, line(5f)) }
                Kind.CHICANE -> { danger(); c.drawPath(Path().apply { moveTo(42f, 77f); lineTo(42f, 68f); lineTo(57f, 58f); lineTo(57f, 44f) }, line(8f)) }
                Kind.NARROW -> { danger()
                    c.drawPath(Path().apply { moveTo(35f, 77f); lineTo(35f, 66f); lineTo(44f, 58f); lineTo(44f, 44f) }, line(5f))
                    c.drawPath(Path().apply { moveTo(65f, 77f); lineTo(65f, 66f); lineTo(56f, 58f); lineTo(56f, 44f) }, line(5f)) }
                Kind.SPEED -> { circle(); text(v ?: "?", 50f, 50f, 48f, INK, 58f) }
                Kind.HEIGHT -> { circle(); text(num(v), 50f, 50f, 28f, INK, 54f)
                    c.drawPath(poly(42f, 18f, 58f, 18f, 50f, 28f), fill(INK)); c.drawPath(poly(42f, 82f, 58f, 82f, 50f, 72f), fill(INK)) }
                Kind.WIDTH -> { circle(); text(num(v), 50f, 50f, 24f, INK, 42f)
                    c.drawPath(poly(17f, 42f, 17f, 58f, 27f, 50f), fill(INK)); c.drawPath(poly(83f, 42f, 83f, 58f, 73f, 50f), fill(INK)) }
                Kind.WEIGHT -> { circle(); text(num(v), 50f, 50f, 34f, INK, 58f) }
                Kind.DANGER_ZONE, Kind.DANGER -> { danger()
                    c.drawPath(poly(44.5f, 37f, 55.5f, 37f, 53f, 63f, 47f, 63f), fill(INK)); c.drawCircle(50f, 72f, 5f, fill(INK)) }
                Kind.CROSSING -> { square(BLUE); c.drawPath(poly(50f, 17f, 85f, 80f, 15f, 80f), fill(Color.WHITE)); person(50f, 55f, 0.95f)
                    for (i in 0..3) c.drawLine(30f + 13 * i, 78f, 33f + 11 * i, 73f, line(3f)) }
                Kind.SCHOOL -> { danger(); person(41f, 62f, 0.78f); person(60f, 65f, 0.66f) }
                Kind.CYCLISTS -> { danger(); c.drawCircle(38f, 69f, 8f, line(3.5f)); c.drawCircle(62f, 69f, 8f, line(3.5f))
                    c.drawPath(Path().apply { moveTo(38f, 69f); lineTo(45f, 56f); lineTo(57f, 56f); lineTo(62f, 69f); moveTo(45f, 56f); lineTo(51f, 69f); lineTo(57f, 56f) }, line(3.5f))
                    c.drawCircle(52f, 43f, 4.5f, fill(INK)) }
                Kind.ANIMALS -> { danger()
                    c.drawPath(poly(32f, 56f, 60f, 54f, 66f, 44f, 72f, 47f, 66f, 62f, 62f, 66f, 36f, 66f), fill(INK))
                    for (x in listOf(35f, 41f, 58f, 63f)) c.drawLine(x, 63f, x - 1, 77f, line(3.5f))
                    c.drawLine(66f, 45f, 63f, 38f, line(2.5f)); c.drawLine(68f, 45f, 70f, 38f, line(2.5f)) }
                Kind.LEVEL_CROSSING -> { danger(); for (i in 0..3) c.drawLine(33f + i * 11.3f, 50f, 33f + i * 11.3f, 76f, line(5f))
                    c.drawLine(31f, 57f, 69f, 57f, line(4f)); c.drawLine(31f, 69f, 69f, 69f, line(4f)) }
                Kind.TRAM -> { danger(); c.drawRoundRect(RectF(37f, 46f, 63f, 73f), 5f, 5f, fill(INK))
                    c.drawRect(41f, 51f, 59f, 60f, fill(Color.WHITE)); c.drawCircle(43f, 67f, 2.2f, fill(Color.WHITE)); c.drawCircle(57f, 67f, 2.2f, fill(Color.WHITE))
                    c.drawLine(50f, 46f, 50f, 38f, line(3f)); c.drawLine(38f, 78f, 62f, 78f, line(3f)) }
                Kind.CURVE -> { danger(); c.drawPath(Path().apply { moveTo(43f, 77f); lineTo(43f, 66f); cubicTo(43f, 56f, 58f, 60f, 57f, 47f) }, line(7f))
                    c.drawPath(poly(48f, 50f, 67f, 49f, 57f, 38f), fill(INK)) }
                Kind.STEEP -> { danger(); c.drawPath(poly(28f, 60f, 74f, 77f, 28f, 77f), fill(INK)); text("10%", 57f, 56f, 17f) }
                Kind.SLIPPERY -> { danger(); c.drawRoundRect(RectF(38f, 42f, 62f, 56f), 4f, 4f, fill(INK))
                    for (x in listOf(42f, 58f)) c.drawPath(Path().apply { moveTo(x, 60f); cubicTo(x - 8, 66f, x + 8, 70f, x, 77f) }, line(4f)) }
                Kind.ROCKS -> { danger(); c.drawPath(poly(28f, 77f, 28f, 54f, 38f, 58f, 46f, 77f), fill(INK))
                    c.drawCircle(52f, 56f, 4.5f, fill(INK)); c.drawCircle(60f, 66f, 4.5f, fill(INK)); c.drawCircle(56f, 76f, 4f, fill(INK)) }
                Kind.FORD -> { danger(); for (y in listOf(60f, 71f)) c.drawPath(Path().apply { moveTo(29f, y); for (i in 0..2) rQuadTo(3.5f, -7f, 7f, 0f).also { rQuadTo(3.5f, 7f, 7f, 0f) } }, line(4f)) }
                Kind.NO_OVERTAKING -> { circle(); car(33f, RED); car(55f, INK) }
                Kind.TOLL -> { square(BLUE); text("PÉAGE", 50f, 50f, 30f, Color.WHITE, 72f) }
                Kind.BARRIER -> { circle(); c.drawRoundRect(RectF(22f, 42f, 78f, 58f), 3f, 3f, fill(INK))
                    for (i in 0..2) c.drawPath(poly(28f + i * 17, 42f, 36f + i * 17, 42f, 31f + i * 17, 58f, 23f + i * 17, 58f), fill(Color.WHITE)) }
                Kind.OTHER -> { square(BLUE); text("i", 50f, 50f, 60f, Color.WHITE) }
            }
        }
        private fun num(v: String?) = v?.replace(" ", "")?.replace(".", ",")?.replace("t", " t")?.replace("m", " m") ?: ""
        private fun car(x: Float, color: Int) {
            c.drawRoundRect(RectF(x - 4, 46f, x + 16, 60f), 3f, 3f, fill(color)); c.drawRoundRect(RectF(x - 1, 39f, x + 13, 50f), 3f, 3f, fill(color))
            c.drawRect(x, 58f, x + 3.5f, 64f, fill(color)); c.drawRect(x + 9, 58f, x + 12.5f, 64f, fill(color))
        }
    }
}
