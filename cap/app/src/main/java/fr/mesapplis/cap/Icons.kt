package fr.mesapplis.cap

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons.Filled as M
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

object Icons {
    fun of(c: Cat): ImageVector = when (c) {
        Cat.FUEL -> M.LocalGasStation; Cat.CHARGE -> M.EvStation; Cat.PARKING -> M.LocalParking
        Cat.FOOD -> M.Restaurant; Cat.CAFE -> M.LocalCafe; Cat.BAKERY -> M.BakeryDining
        Cat.SUPERMARKET -> M.ShoppingCart; Cat.PHARMACY -> M.LocalPharmacy; Cat.TOILETS -> M.Wc
        Cat.WATER -> M.WaterDrop; Cat.CASH -> M.Euro; Cat.HEALTH -> M.LocalHospital
        Cat.HOTEL -> M.Hotel; Cat.SIGHT -> M.PhotoCamera; Cat.GARAGE -> M.Build; Cat.REST -> M.Deck
        Cat.TRANSIT -> M.DirectionsBus; Cat.SPORT -> M.SportsSoccer; Cat.EDUCATION -> M.School
        Cat.PUBLIC -> M.AccountBalance; Cat.WORSHIP -> M.Church; Cat.SHOP -> M.ShoppingBag
        Cat.OFFICE -> M.Work; Cat.NATURE -> M.Park; Cat.OTHER -> M.Place
    }

    /** Pastilles rondes de couleur pour la carte. */
    @Composable
    fun mapBitmaps(): Map<Cat, Bitmap> {
        val density = LocalDensity.current
        val painters = Cat.entries.associateWith { rememberVectorPainter(of(it)) }
        return remember(density) {
            painters.mapValues { (cat, painter) ->
                val px = with(density) { 28.dp.toPx() }
                val img = ImageBitmap(px.toInt(), px.toInt())
                CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(img), Size(px, px)) {
                    drawCircle(Color.White, px * 0.48f); drawCircle(Color(cat.color), px * 0.43f)
                    val i = px * 0.56f
                    translate((px - i) / 2, (px - i) / 2) { with(painter) { draw(Size(i, i), colorFilter = ColorFilter.tint(Color.White)) } }
                }
                img.asAndroidBitmap()
            }
        }
    }

    fun pin(ctx: Context): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val b = Bitmap.createBitmap((36 * d).toInt(), (46 * d).toInt(), Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b); c.scale(d, d)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        fun drop(r: Float) = android.graphics.Path().apply {
            addCircle(18f, 18f, r, android.graphics.Path.Direction.CW)
            val q = android.graphics.Path().apply { moveTo(18 - r * 0.86f, 18 + r * 0.5f); lineTo(18f, 27f + r); lineTo(18 + r * 0.86f, 18 + r * 0.5f); close() }
            op(q, android.graphics.Path.Op.UNION) }
        p.color = android.graphics.Color.WHITE; c.drawPath(drop(17f), p)
        p.color = 0xFFD6293E.toInt(); c.drawPath(drop(14.5f), p)
        p.color = android.graphics.Color.WHITE; c.drawCircle(18f, 18f, 5.5f, p)
        return b
    }
}

/** Flèche de manœuvre, dessinée d'après le type Valhalla. */
@Composable
fun ManeuverIcon(m: Maneuver, color: Color, modifier: Modifier) = Canvas(modifier) {
    scale(size.minDimension / 48f, Offset.Zero) {
        val st = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun head(x: Float, y: Float, angle: Float) = rotate(angle, Offset(x, y)) {
            drawPath(Path().apply { moveTo(x, y - 9); lineTo(x - 9, y + 4); lineTo(x + 9, y + 4); close() }, color) }
        /** Tourne de [a] degrés (positif : à droite). */
        fun bend(a: Float) {
            val r = Math.toRadians(a.toDouble()); val ox = 24f - (if (a > 0) 7 else if (a < 0) -7 else 0)
            val px = ox + 16 * Math.sin(r).toFloat(); val py = 24 - 16 * Math.cos(r).toFloat()
            drawPath(Path().apply { moveTo(ox, 44f); lineTo(ox, 28f); quadraticTo(ox, 24f, ox + 3 * Math.sin(r).toFloat(), 24 - 3 * Math.cos(r).toFloat()); lineTo(px, py) }, color, style = st)
            head(px, py, a)
        }
        fun fork(right: Boolean) {
            val s = if (right) 1 else -1
            drawPath(Path().apply { moveTo(24f, 44f); lineTo(24f, 32f); quadraticTo(24f, 24f, 24f - s * 9, 13f) }, color.copy(alpha = 0.4f), style = st)
            drawPath(Path().apply { moveTo(24f, 44f); lineTo(24f, 32f); quadraticTo(24f, 24f, 24f + s * 9, 15f) }, color, style = st)
            head(24f + s * 10, 12f, s * 25f)
        }
        when (m.type) {
            9 -> bend(45f); 10 -> bend(90f); 11 -> bend(135f)
            14 -> bend(-135f); 15 -> bend(-90f); 16 -> bend(-45f)
            12, 13 -> { val s = if (m.type == 13) 1 else -1
                drawPath(Path().apply { moveTo(24f + s * 9, 44f); lineTo(24f + s * 9, 20f); cubicTo(24f + s * 9, 5f, 24f - s * 9, 5f, 24f - s * 9, 20f); lineTo(24f - s * 9, 30f) }, color, style = st)
                head(24f - s * 9, 32f, 180f) }
            18, 20, 23, 37 -> fork(true)
            19, 21, 24, 38 -> fork(false)
            25 -> { drawPath(Path().apply { moveTo(36f, 44f); quadraticTo(36f, 34f, 26f, 28f) }, color.copy(alpha = 0.5f), style = st); bend(0f) }
            26, 27 -> {
                drawCircle(color.copy(alpha = 0.45f), 10f, Offset(24f, 24f), style = st)
                drawLine(color, Offset(24f, 45f), Offset(24f, 34f), 5f, StrokeCap.Round)
                // Sens antihoraire ; la sortie n° n est à environ n quarts de tour.
                val n = m.roundaboutExit.coerceIn(1, 4)
                drawArc(color, 90f, -90f * n, false, Offset(14f, 14f), Size(20f, 20f), style = st)
                val a = Math.toRadians(90.0 - 90 * n); val x = Math.cos(a).toFloat(); val y = Math.sin(a).toFloat()
                drawLine(color, Offset(24 + 10 * x, 24 + 10 * y), Offset(24 + 16 * x, 24 + 16 * y), 5f, StrokeCap.Round)
                head(24 + 17 * x, 24 + 17 * y, 180f - 90 * n)
            }
            4, 5, 6 -> {
                drawLine(color, Offset(15f, 44f), Offset(15f, 6f), 4f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(15f, 7f); lineTo(38f, 14f); lineTo(15f, 24f); close() }, color)
            }
            else -> bend(0f)
        }
    }
}
