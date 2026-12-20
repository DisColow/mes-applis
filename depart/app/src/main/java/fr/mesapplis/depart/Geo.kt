package fr.mesapplis.depart

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLng(val lat: Double, val lng: Double)

/** Position projetée sur un itinéraire : distance parcourue depuis le début et écart à la ligne. */
data class Projection(val along: Double, val offset: Double, val index: Int, val point: LatLng)

/** Calculs géographiques simples (distances en mètres, caps en degrés, 0 = nord, sens horaire). */
object Geo {
    private const val R = 6_371_000.0

    private fun rad(d: Double) = d * PI / 180.0

    fun distance(a: LatLng, b: LatLng): Double {
        val dLat = rad(b.lat - a.lat)
        val dLng = rad(b.lng - a.lng)
        val h = sin(dLat / 2) * sin(dLat / 2) + cos(rad(a.lat)) * cos(rad(b.lat)) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * R * asin(min(1.0, sqrt(h)))
    }

    fun bearing(a: LatLng, b: LatLng): Double {
        val y = sin(rad(b.lng - a.lng)) * cos(rad(b.lat))
        val x = cos(rad(a.lat)) * sin(rad(b.lat)) - sin(rad(a.lat)) * cos(rad(b.lat)) * cos(rad(b.lng - a.lng))
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    /** Angle de [to] par rapport à [from], ramené entre -180 et 180 (positif = vers la droite). */
    fun turn(from: Double, to: Double): Double {
        var d = (to - from) % 360
        if (d > 180) d -= 360
        if (d < -180) d += 360
        return d
    }

    /** Distances cumulées le long d'une ligne (même taille que [pts]). */
    fun cumulative(pts: List<LatLng>): DoubleArray {
        val out = DoubleArray(pts.size)
        for (i in 1 until pts.size) out[i] = out[i - 1] + distance(pts[i - 1], pts[i])
        return out
    }

    /**
     * Projette [p] sur la ligne [pts] ([cum] = distances cumulées). Recherche limitée à partir de
     * l'indice [from] (pour suivre la progression sans revenir en arrière), sur [window] points.
     */
    fun project(p: LatLng, pts: List<LatLng>, cum: DoubleArray, from: Int = 0, window: Int = Int.MAX_VALUE): Projection {
        if (pts.size < 2) return Projection(0.0, if (pts.isEmpty()) 0.0 else distance(p, pts[0]), 0, pts.firstOrNull() ?: p)
        var best = Projection(0.0, Double.MAX_VALUE, 0, pts[0])
        val start = from.coerceIn(0, pts.size - 2)
        val end = if (window == Int.MAX_VALUE) pts.size - 2 else min(pts.size - 2, start + window)
        val kx = 111_320.0 * cos(rad(p.lat))
        val ky = 110_540.0
        for (i in start..end) {
            val a = pts[i]; val b = pts[i + 1]
            val ax = (a.lng - p.lng) * kx; val ay = (a.lat - p.lat) * ky
            val bx = (b.lng - p.lng) * kx; val by = (b.lat - p.lat) * ky
            val dx = bx - ax; val dy = by - ay
            val len2 = dx * dx + dy * dy
            val t = if (len2 == 0.0) 0.0 else (-(ax * dx + ay * dy) / len2).coerceIn(0.0, 1.0)
            val cx = ax + t * dx; val cy = ay + t * dy
            val d = sqrt(cx * cx + cy * cy)
            if (d < best.offset) {
                val q = LatLng(a.lat + t * (b.lat - a.lat), a.lng + t * (b.lng - a.lng))
                best = Projection(cum[i] + t * (cum[i + 1] - cum[i]), d, i, q)
            }
        }
        return best
    }

    /** Point situé à [along] mètres du début de la ligne. */
    fun pointAt(pts: List<LatLng>, cum: DoubleArray, along: Double): LatLng {
        if (pts.isEmpty()) return LatLng(0.0, 0.0)
        if (along <= 0) return pts.first()
        for (i in 1 until pts.size) {
            if (cum[i] >= along) {
                val seg = cum[i] - cum[i - 1]
                val t = if (seg == 0.0) 0.0 else (along - cum[i - 1]) / seg
                return LatLng(pts[i - 1].lat + t * (pts[i].lat - pts[i - 1].lat), pts[i - 1].lng + t * (pts[i].lng - pts[i - 1].lng))
            }
        }
        return pts.last()
    }

    /** Cap de la ligne autour de la distance [along]. */
    fun bearingAt(pts: List<LatLng>, cum: DoubleArray, along: Double): Double {
        if (pts.size < 2) return 0.0
        val a = pointAt(pts, cum, (along - 10).coerceAtLeast(0.0))
        val b = pointAt(pts, cum, along + 10)
        return if (a == b) bearing(pts[pts.size - 2], pts.last()) else bearing(a, b)
    }

    /** Décode une polyligne encodée (format Google / OSRM ; [precision] 5 ou 6 décimales). */
    fun decodePolyline(s: String, precision: Int = 5): List<LatLng> {
        val factor = Math.pow(10.0, precision.toDouble())
        val out = ArrayList<LatLng>()
        var i = 0; var lat = 0L; var lng = 0L
        while (i < s.length) {
            for (k in 0..1) {
                var shift = 0; var result = 0L
                while (true) {
                    val b = s[i++].code - 63
                    result = result or ((b and 0x1f).toLong() shl shift)
                    shift += 5
                    if (b < 0x20) break
                }
                val delta = if (result and 1L != 0L) (result shr 1).inv() else result shr 1
                if (k == 0) lat += delta else lng += delta
            }
            out += LatLng(lat / factor, lng / factor)
        }
        return out
    }

    fun encodePolyline(pts: List<LatLng>, precision: Int = 5): String {
        val factor = Math.pow(10.0, precision.toDouble())
        val sb = StringBuilder()
        var pLat = 0L; var pLng = 0L
        fun enc(v: Long) {
            var x = if (v < 0) (v shl 1).inv() else v shl 1
            while (x >= 0x20) { sb.append(((0x20 or (x and 0x1f).toInt()) + 63).toChar()); x = x shr 5 }
            sb.append((x + 63).toInt().toChar())
        }
        for (p in pts) {
            val la = Math.round(p.lat * factor); val ln = Math.round(p.lng * factor)
            enc(la - pLat); enc(ln - pLng); pLat = la; pLng = ln
        }
        return sb.toString()
    }

    /** Simplifie une ligne en gardant un point tous les [step] mètres environ (pour les requêtes). */
    fun sample(pts: List<LatLng>, step: Double): List<LatLng> {
        if (pts.size <= 2) return pts
        val out = mutableListOf(pts.first())
        var acc = 0.0
        for (i in 1 until pts.size) {
            acc += distance(pts[i - 1], pts[i])
            if (acc >= step) { out += pts[i]; acc = 0.0 }
        }
        if (out.last() != pts.last()) out += pts.last()
        return out
    }

    fun nearlyEqual(a: Double, b: Double, eps: Double) = abs(a - b) <= eps
}
