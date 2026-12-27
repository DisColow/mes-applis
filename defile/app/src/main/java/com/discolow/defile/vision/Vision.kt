package com.discolow.defile.vision

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** Image brute (pixels ARGB, ligne par ligne), indépendante d'Android pour être testée sur PC. */
class Pixels(val w: Int, val h: Int, val px: IntArray) {
    fun at(x: Int, y: Int) = px[y * w + x]
}

internal fun colorDiff(a: Int, b: Int): Int = max(
    abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)),
    max(abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)), abs((a and 0xFF) - (b and 0xFF))),
)

internal fun luma(c: Int): Float = 0.299f * ((c shr 16) and 0xFF) + 0.587f * ((c shr 8) and 0xFF) + 0.114f * (c and 0xFF)

/**
 * Empreinte d'une image de la vidéo : luminosité moyenne de [GX]×[GY] cases, prise au centre de
 * l'écran (sans les boutons de droite ni la barre du bas).
 */
class Fingerprint(val cells: FloatArray, val flat: Boolean) {

    companion object {
        const val GX = 18
        const val GY = 28

        fun of(p: Pixels): Fingerprint {
            val x0 = (p.w * 0.04f).toInt()
            val x1 = (p.w * 0.80f).toInt()
            val y0 = (p.h * 0.12f).toInt()
            val y1 = (p.h * 0.72f).toInt()
            val sums = FloatArray(GX * GY)
            val counts = IntArray(GX * GY)
            for (y in y0 until y1) {
                val cy = (y - y0) * GY / (y1 - y0)
                for (x in x0 until x1) {
                    val cx = (x - x0) * GX / (x1 - x0)
                    sums[cy * GX + cx] += luma(p.at(x, y))
                    counts[cy * GX + cx]++
                }
            }
            for (i in sums.indices) sums[i] /= max(1, counts[i])
            val mean = sums.average().toFloat()
            var varSum = 0f
            for (v in sums) varSum += (v - mean) * (v - mean)
            // Écran noir ou uni : inutilisable.
            return Fingerprint(sums, flat = sqrt(varSum / sums.size) < 4f)
        }

        /**
         * Corrélation (entre -1 et 1) de deux empreintes, sur les seules cases [mask] : celles où
         * la vidéo bouge. Le titre fixe, les bandes noires et les boutons ne comptent pas.
         */
        fun corr(a: Fingerprint, b: Fingerprint, mask: BooleanArray): Float {
            var n = 0
            var ma = 0f
            var mb = 0f
            for (i in mask.indices) if (mask[i]) { n++; ma += a.cells[i]; mb += b.cells[i] }
            if (n == 0) return 0f
            ma /= n; mb /= n
            var sab = 0f
            var saa = 0f
            var sbb = 0f
            for (i in mask.indices) if (mask[i]) {
                val da = a.cells[i] - ma
                val db = b.cells[i] - mb
                sab += da * db; saa += da * da; sbb += db * db
            }
            if (saa / n < 9f || sbb / n < 9f) return 0f // presque uni sur ces cases
            return sab / sqrt(saa * sbb)
        }
    }
}

/**
 * Repère le moment où la vidéo recommence depuis le début (Shorts, Reels et TikTok tournent en boucle).
 *
 * On mémorise les images du début de la vidéo (de [REF_FROM] à [REF_TO] ms). Plus tard, si la vidéo
 * a bougé entre-temps (elle n'est pas une image fixe) et qu'on retrouve ces images du début, à la
 * suite et au même rythme, [MATCHES] fois d'affilée, c'est qu'elle a bouclé.
 *
 * Les comparaisons ne portent que sur les cases qui ont changé depuis le début de la vidéo : dans
 * un Short au format paysage, seule la bande du milieu bouge, le reste (titre, fond) est fixe.
 */
class LoopDetector {
    private val refs = ArrayList<Pair<Long, Fingerprint>>()
    private val lo = FloatArray(Fingerprint.GX * Fingerprint.GY)
    private val hi = FloatArray(Fingerprint.GX * Fingerprint.GY)
    private var start = -1L
    private var diverged = false
    private var chain = 0
    private var lastRefT = 0L
    private var lastT = 0L

    fun reset() {
        refs.clear(); start = -1L; diverged = false; chain = 0
        lo.fill(Float.MAX_VALUE); hi.fill(-Float.MAX_VALUE)
    }

    init { reset() }

    /** @param t heure de l'image (ms). @return vrai si la vidéo vient de recommencer. */
    fun feed(t: Long, fp: Fingerprint): Boolean {
        if (start < 0) start = t
        val e = t - start
        if (fp.flat) return false
        if (e < REF_FROM) return false
        for (i in fp.cells.indices) {
            if (fp.cells[i] < lo[i]) lo[i] = fp.cells[i]
            if (fp.cells[i] > hi[i]) hi[i] = fp.cells[i]
        }
        if (e <= REF_TO) { refs.add(e to fp); return false }
        if (refs.size < 3) return false
        val mask = BooleanArray(lo.size) { hi[it] - lo[it] >= ACTIVE }
        if (mask.count { it } < MIN_ACTIVE) { chain = 0; return false } // presque rien ne bouge
        var best = -1
        var bestC = -2f
        for (i in refs.indices) {
            val c = Fingerprint.corr(fp, refs[i].second, mask)
            if (c > bestC) { bestC = c; best = i }
        }
        if (bestC < DIVERGE) diverged = true
        if (!diverged || e < MIN_ELAPSED) { chain = 0; return false }
        if (bestC >= MATCH) {
            val refT = refs[best].first
            chain = if (chain > 0 && refT > lastRefT && abs((refT - lastRefT) - (t - lastT)) <= SLACK) chain + 1 else 1
            lastRefT = refT
            lastT = t
            return chain >= MATCHES
        }
        chain = 0
        return false
    }

    /** La vidéo a-t-elle bougé depuis son début (sinon : image fixe, pause…) ? */
    val moving get() = diverged

    companion object {
        const val REF_FROM = 300L
        const val REF_TO = 4500L
        const val MIN_ELAPSED = 5500L
        /** Écart de luminosité (0-255) à partir duquel une case « bouge ». */
        const val ACTIVE = 14f
        const val MIN_ACTIVE = 12
        const val DIVERGE = 0.70f
        const val MATCH = 0.93f
        const val MATCHES = 3
        const val SLACK = 450L
    }
}

/**
 * Cherche une barre de progression dans le bas de l'écran : une ligne fine, d'une couleur unie
 * depuis le bord gauche (la partie déjà vue), puis d'une autre couleur jusqu'au bord droit.
 */
object BarScanner {
    /** Partie vue : écart toléré d'un pixel au suivant (YouTube fait un dégradé rouge → rose). */
    private const val STEP = 20
    /** Partie vue : écart maximal avec la couleur du bord gauche. */
    private const val DRIFT = 90
    /** Écart minimal entre partie vue et partie restante. */
    private const val TOL = 34

    /** @return pour chaque ligne qui ressemble à une barre : (y, fraction vue entre 0 et 1). */
    fun scan(p: Pixels, yFrom: Int = 0, yStep: Int = 2, xStep: Int = 2): List<Pair<Int, Float>> {
        val out = ArrayList<Pair<Int, Float>>()
        var y = yFrom
        while (y < p.h) {
            rowFraction(p, y, xStep)?.let { out.add(y to it) }
            y += yStep
        }
        return out
    }

    fun rowFraction(p: Pixels, y: Int, xStep: Int = 2): Float? {
        val w = p.w
        val c1 = p.at(1, y)
        // Partie vue : unie ou en léger dégradé depuis la gauche, jusqu'à une cassure nette.
        var b = -1
        var x = 0
        var prev = c1
        while (x < w) {
            val c = p.at(x, y)
            if (colorDiff(c, prev) > STEP || colorDiff(c, c1) > DRIFT) { b = x; break }
            prev = c
            x += xStep
        }
        // Partie vue trop courte : impossible de la distinguer d'un bout de vidéo uni (début de vidéo).
        if (b < 0 || b < max(8 * xStep, (w * 0.015f).toInt()) || b > w * 0.995f) return null
        // Partie restante : d'une autre couleur presque partout jusqu'au bord droit.
        // (On saute le petit rond qui marque la position, quand il est affiché.)
        var diff = 0
        var n = 0
        x = b + (w * 0.03f).toInt()
        while (x < w) {
            n++
            val c = p.at(x, y)
            if (colorDiff(c, prev) > TOL && colorDiff(c, c1) > TOL) diff++
            x += xStep
        }
        if (n > 0 && diff < n * 0.8f) return null
        // Barre fine : au-dessus et au-dessous, ce n'est plus la même couleur (sinon c'est un aplat).
        val gap = max(6, p.h / 120)
        for (yy in intArrayOf(y - gap, y + gap)) {
            if (yy < 0 || yy >= p.h) continue
            var same = 0
            var m = 0
            x = 0
            while (x < b) {
                m++
                if (colorDiff(p.at(x, yy), c1) <= TOL) same++
                x += xStep * 2
            }
            if (same > m * 0.5f) return null
        }
        return b.toFloat() / w
    }
}

/**
 * Suit l'avancement de la vidéo (barre de progression vue à l'écran, ou donnée par l'appli via
 * l'accessibilité) et annonce la fin. Une barre n'est retenue que si elle avance régulièrement.
 */
class ProgressTracker {
    sealed interface Event {
        /** Barre suivie ; [etaMs] = temps estimé avant la fin (null si on ne sait pas encore). */
        data class Progress(val fraction: Float, val etaMs: Long?) : Event
        /** La barre est revenue au début (la vidéo a bouclé) ou a atteint le bout. */
        data object Ended : Event
    }

    private data class Obs(val t: Long, val f: Float)

    private val hist = HashMap<Int, ArrayDeque<Obs>>()
    private var bar: Int? = null
    private var lastF = 0f
    private var missing = 0
    private var lastT = 0L
    private var lastEta: Long? = null

    fun reset() {
        hist.clear(); bar = null; lastF = 0f; missing = 0; lastEta = null
    }

    val following get() = bar != null

    /** @param candidates (clé, fraction) : la clé distingue les barres (ligne de l'écran, ou -1). */
    fun feed(t: Long, candidates: List<Pair<Int, Float>>): Event? {
        val seen = HashMap<Int, Float>()
        for ((y, f) in candidates) {
            val key = if (y < 0) y else y / 8
            if (key !in seen) seen[key] = f
        }
        for ((k, f) in seen) {
            val q = hist.getOrPut(k) { ArrayDeque() }
            q.addLast(Obs(t, f))
            while (q.size > 8 || (q.size > 1 && t - q.first().t > 6000)) q.removeFirst()
        }
        hist.entries.removeAll { (_, q) -> t - q.last().t > 6000 }

        val current = bar
        if (current == null) {
            bar = hist.entries.filter { regular(it.value) }.maxByOrNull { it.value.size }?.key
            val k = bar ?: return null
            lastF = hist[k]!!.last().f
            lastT = t
            lastEta = eta(hist[k]!!)
            missing = 0
            return Event.Progress(lastF, lastEta)
        }
        val f = seen[current]
        if (f == null) {
            missing++
            // Barre disparue juste avant la fin prévue : la vidéo est finie (elle est repartie de 0).
            val left = lastEta?.let { it - (t - lastT) }
            val nearEnd = lastF >= 0.985f || (left != null && left <= 2500)
            if (nearEnd && missing >= 2) return Event.Ended.also { reset() }
            if (missing >= 6) reset()
            return null
        }
        missing = 0
        if (lastF >= 0.75f && f < 0.2f) return Event.Ended.also { reset() }
        if (f >= 0.995f) return Event.Ended.also { reset() }
        if (f + 0.15f < lastF) { reset(); return null } // retour en arrière (l'utilisateur a déplacé la barre)
        lastF = f
        lastT = t
        lastEta = hist[current]?.let { eta(it) }
        return Event.Progress(f, lastEta)
    }

    /** Barre crédible : au moins 3 mesures, qui avancent sans reculer ni sauter. */
    private fun regular(q: ArrayDeque<Obs>): Boolean {
        if (q.size < 3) return false
        val l = q.toList().takeLast(4)
        for (i in 1 until l.size) {
            val d = l[i].f - l[i - 1].f
            if (d < -0.004f || d > 0.2f) return false
        }
        val total = l.last().f - l.first().f
        if (total <= 0.002f) return false
        val rate = total / ((l.last().t - l.first().t).coerceAtLeast(1) / 1000f) // fraction par seconde
        return rate in (1f / 900f)..(1f / 1.5f)
    }

    private fun eta(q: ArrayDeque<Obs>): Long? {
        if (q.size < 2) return null
        val a = q.first()
        val z = q.last()
        val dt = z.t - a.t
        val df = z.f - a.f
        if (dt <= 0 || df <= 0f) return null
        return ((1f - z.f) / df * dt).toLong()
    }
}
