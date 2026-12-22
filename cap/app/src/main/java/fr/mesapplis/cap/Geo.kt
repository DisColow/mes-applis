package fr.mesapplis.cap

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sinh
import kotlin.math.tan

data class LatLon(val lat: Double, val lon: Double)

const val METERS_PER_DEG = 111_195.0

/** Distance en mètres (approximation plane, exacte à mieux que 0,5 % aux échelles d'une route). */
fun dist(a: LatLon, b: LatLon): Double {
    val k = cos((a.lat + b.lat) / 2 * PI / 180)
    return hypot((b.lon - a.lon) * k, b.lat - a.lat) * METERS_PER_DEG
}

/** Cap de a vers b, en degrés (0 = nord, 90 = est). */
fun bearing(a: LatLon, b: LatLon): Double {
    val k = cos((a.lat + b.lat) / 2 * PI / 180)
    return (atan2((b.lon - a.lon) * k, b.lat - a.lat) * 180 / PI + 360) % 360
}

/** Écart signé entre deux caps, entre -180 et 180 (positif = vers la droite). */
fun turn(from: Double, to: Double): Double = ((to - from) % 360 + 540) % 360 - 180

data class Projection(val point: LatLon, val t: Double, val distance: Double)

/** Projette p sur le segment [a, b]. */
fun project(p: LatLon, a: LatLon, b: LatLon): Projection {
    val k = cos(p.lat * PI / 180)
    val bx = (b.lon - a.lon) * k; val by = b.lat - a.lat
    val px = (p.lon - a.lon) * k; val py = p.lat - a.lat
    val l2 = bx * bx + by * by
    val t = if (l2 == 0.0) 0.0 else ((px * bx + py * by) / l2).coerceIn(0.0, 1.0)
    return Projection(
        LatLon(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t), t,
        hypot(px - bx * t, py - by * t) * METERS_PER_DEG
    )
}

/** Décode une polyligne encodée (précision 6 chez Valhalla). */
fun decodePolyline(s: String, precision: Double = 1e6): List<LatLon> {
    val out = ArrayList<LatLon>()
    var i = 0; var lat = 0L; var lon = 0L
    fun next(): Long {
        var shift = 0; var r = 0L
        while (true) {
            val b = s[i++].code - 63
            r = r or ((b and 31).toLong() shl shift)
            shift += 5
            if (b < 32) break
        }
        return if (r and 1L == 1L) (r shr 1).inv() else r shr 1
    }
    while (i < s.length) {
        lat += next(); lon += next()
        out += LatLon(lat / precision, lon / precision)
    }
    return out
}

/** Une ligne avec les distances cumulées depuis son début. */
class Line(val points: List<LatLon>) {
    val cum = DoubleArray(points.size)
    init { for (i in 1 until points.size) cum[i] = cum[i - 1] + dist(points[i - 1], points[i]) }
    val length: Double get() = if (cum.isEmpty()) 0.0 else cum.last()

    /** Indice du segment qui contient l'abscisse s. */
    fun segmentAt(s: Double): Int {
        val i = cum.binarySearch(s)
        return (if (i >= 0) i else -i - 2).coerceIn(0, maxOf(0, points.size - 2))
    }

    fun at(s: Double): LatLon {
        if (points.size < 2) return points.first()
        val i = segmentAt(s)
        val d = cum[i + 1] - cum[i]
        val t = if (d == 0.0) 0.0 else ((s - cum[i]) / d).coerceIn(0.0, 1.0)
        val a = points[i]; val b = points[i + 1]
        return LatLon(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
    }

    fun bearingAt(s: Double): Double {
        if (points.size < 2) return 0.0
        val a = at(maxOf(0.0, s - 2)); val b = at(minOf(length, s + 8))
        return if (dist(a, b) < 0.1) 0.0 else bearing(a, b)
    }

    /** Portion entre deux abscisses. */
    fun slice(from: Double, to: Double): List<LatLon> {
        val a = from.coerceIn(0.0, length); val b = to.coerceIn(a, length)
        val out = arrayListOf(at(a))
        for (i in points.indices) if (cum[i] > a && cum[i] < b) out += points[i]
        out += at(b)
        return out
    }

    class Hit(val s: Double, val distance: Double, val point: LatLon)

    /** Point le plus proche de p entre deux abscisses. */
    fun nearest(p: LatLon, from: Double = 0.0, to: Double = length): Hit {
        var best: Hit? = null
        for (i in segmentAt(from)..segmentAt(to)) {
            if (i + 1 >= points.size) break
            val pr = project(p, points[i], points[i + 1])
            if (best == null || pr.distance < best.distance)
                best = Hit(cum[i] + pr.t * (cum[i + 1] - cum[i]), pr.distance, pr.point)
        }
        return best ?: Hit(0.0, dist(p, points.first()), points.first())
    }
}

/** Tuile « web » : le découpage du monde utilisé pour télécharger et garder les données. */
data class Tile(val z: Int, val x: Int, val y: Int) {
    val north: Double get() = lat(y)
    val south: Double get() = lat(y + 1)
    val west: Double get() = x * 360.0 / (1 shl z) - 180
    val east: Double get() = (x + 1) * 360.0 / (1 shl z) - 180
    val center: LatLon get() = LatLon((north + south) / 2, (west + east) / 2)
    private fun lat(y: Int) = atan(sinh(PI * (1 - 2.0 * y / (1 shl z)))) * 180 / PI

    companion object {
        fun of(p: LatLon, z: Int): Tile {
            val n = 1 shl z
            val x = floor((p.lon + 180) / 360 * n).toInt().coerceIn(0, n - 1)
            val r = p.lat.coerceIn(-85.0, 85.0) * PI / 180
            val y = floor((1 - asinh(tan(r)) / PI) / 2 * n).toInt().coerceIn(0, n - 1)
            return Tile(z, x, y)
        }

        fun covering(south: Double, west: Double, north: Double, east: Double, z: Int): List<Tile> {
            val a = of(LatLon(north, west), z); val b = of(LatLon(south, east), z)
            return (a.y..b.y).flatMap { y -> (a.x..b.x).map { x -> Tile(z, x, y) } }
        }
    }
}

/** Le soleil est-il couché ? (thème nuit automatique ; précision d'environ 5 minutes) */
fun isNight(p: LatLon, epochMs: Long): Boolean {
    val days = epochMs / 86_400_000.0 + 2440587.5 - 2451545.0
    val rad = PI / 180
    val g = (357.529 + 0.98560028 * days) * rad
    val l = (280.459 + 0.98564736 * days + 1.915 * kotlin.math.sin(g) + 0.02 * kotlin.math.sin(2 * g)) * rad
    val e = 23.439 * rad
    val dec = kotlin.math.asin(kotlin.math.sin(e) * kotlin.math.sin(l))
    val ra = atan2(cos(e) * kotlin.math.sin(l), cos(l))
    val gmst = (18.697374558 + 24.06570982441908 * days) % 24
    val h = (gmst * 15 + p.lon) * rad - ra
    val alt = kotlin.math.asin(
        kotlin.math.sin(p.lat * rad) * kotlin.math.sin(dec) + cos(p.lat * rad) * cos(dec) * cos(h))
    return alt < -3 * rad
}

fun formatDistance(m: Double): String = when {
    m < 1000 -> "${roundNice(m)} m"
    m < 10_000 -> "%.1f km".format(java.util.Locale.FRANCE, m / 1000)
    else -> "${Math.round(m / 1000)} km"
}

fun spokenDistance(m: Double): String = when {
    m < 950 -> "${roundNice(m)} mètres"
    m < 1500 -> "un kilomètre"
    else -> "${Math.round(m / 1000)} kilomètres"
}

private fun roundNice(m: Double): Int = when {
    abs(m) < 100 -> (Math.round(m / 10) * 10).toInt()
    abs(m) < 500 -> (Math.round(m / 50) * 50).toInt()
    else -> (Math.round(m / 100) * 100).toInt().coerceAtMost(950)
}

fun formatDuration(sec: Double): String {
    val min = Math.round(sec / 60).toInt()
    return if (min < 60) "${maxOf(1, min)} min" else "${min / 60} h ${"%02d".format(min % 60)}"
}
