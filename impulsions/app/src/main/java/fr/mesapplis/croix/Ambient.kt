package fr.mesapplis.croix

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Le fond vivant du rappel plein écran.
 *
 * Plusieurs couches, de la plus lointaine à la plus proche :
 *  1. un dégradé nuit profond ;
 *  2. trois aurores (sarcelle, violet, saumon : les couleurs du logo) qui dérivent lentement
 *     et respirent sur un cycle de 8 secondes (4 s d'inspiration, 4 s d'expiration) ;
 *  3. des particules lumineuses sur trois plans de profondeur : les lointaines sont petites et lentes,
 *     les proches plus grosses, plus vives et reliées entre elles par de fines constellations ;
 *  4. un vignettage qui ramène le regard au centre.
 *
 * Elles réagissent : le doigt les écarte en laissant une onde ; pendant « Maintiens pour fermer »,
 * elles sont aspirées en spirale vers le bouton ; « J'ai tenu bon » fait jaillir une gerbe d'étincelles.
 *
 * Les positions sont calculées à partir du temps (pas d'état qui dérive), et les écarts dus au doigt
 * reviennent en place avec un ressort amorti. Aucune allocation pendant le dessin. Si les animations
 * du téléphone sont coupées (accessibilité), le fond reste immobile.
 */
class AmbientField(ctx: Context, private val dp: Float) : View(ctx) {
    companion object {
        /** Pour les captures : instant fixe (en secondes), dessin sans animation. */
        var testTime: Float? = null

        private const val N = 150
        private const val SPARKS = 120
        private const val RIPPLES = 8
        private const val BREATH_S = 8f

        // Couleurs du logo et de l'appli, éclaircies pour briller sur la nuit.
        val MINT = 0xFF7EE8B4.toInt()
        val PEACH = 0xFFFFB38A.toInt()
        val SKY = 0xFF9DB8FF.toInt()
        val PEARL = 0xFFF4F1FF.toInt()
        val GOLD = 0xFFFFE3A3.toInt()
        val TEAL = 0xFF72DAD3.toInt()
        private val PALETTE = intArrayOf(PEARL, SKY, MINT, TEAL, PEACH, GOLD)
        // Probabilité de chaque couleur pour les particules : surtout des perles et du bleu ciel.
        private val WEIGHTS = floatArrayOf(0.34f, 0.26f, 0.16f, 0.12f, 0.08f, 0.04f)
    }

    /** Animations coupées par la personne (accessibilité) : fond immobile, pas d'effets. */
    private val still = testTime == null && !ValueAnimator.areAnimatorsEnabled()
    /** Boucle d'animation (pas pendant les captures, où l'instant est fixé à la main). */
    private val animated = testTime == null && !still
    private val rnd = Random(20261224)

    // ------------------------------------------------------------ Particules
    private val x0 = FloatArray(N)
    private val y0 = FloatArray(N)
    private val z = FloatArray(N)          // profondeur : 0,25 (loin) … 1 (près)
    private val size = FloatArray(N)       // rayon du cœur, en dp
    private val speed = FloatArray(N)      // hauteurs d'écran par seconde
    private val swayA = FloatArray(N)
    private val swayF = FloatArray(N)
    private val phase = FloatArray(N)
    private val twF = FloatArray(N)
    private val twPh = FloatArray(N)
    private val col = IntArray(N)
    // Écart dû au doigt ou au bouton, avec sa vitesse (px, px/s), ramené par un ressort.
    private val ox = FloatArray(N)
    private val oy = FloatArray(N)
    private val vx = FloatArray(N)
    private val vy = FloatArray(N)
    // Positions du dernier dessin (pour les constellations et le doigt).
    private val sx = FloatArray(N)
    private val sy = FloatArray(N)
    private val sa = FloatArray(N)

    // ------------------------------------------------------------ Étincelles (gerbe)
    private val kx = FloatArray(SPARKS)
    private val ky = FloatArray(SPARKS)
    private val kvx = FloatArray(SPARKS)
    private val kvy = FloatArray(SPARKS)
    private val klife = FloatArray(SPARKS)
    private val kmax = FloatArray(SPARKS)
    private val ksize = FloatArray(SPARKS)
    private val kcol = IntArray(SPARKS)
    private var nextSpark = 0

    // ------------------------------------------------------------ Ondes du doigt
    private val rx = FloatArray(RIPPLES)
    private val ry = FloatArray(RIPPLES)
    private val rt = FloatArray(RIPPLES) { -10f }
    private var nextRipple = 0
    private var lastRippleAt = -10f

    // Halo qui respire derrière le logo (position donnée par l'écran).
    private var hx = -1f
    private var hy = -1f
    private val haloShader = RadialGradient(0f, 0f, 1f, intArrayOf(0x907EE8B4.toInt(), 0x3872DAD3, 0), floatArrayOf(0f, 0.4f, 1f), Shader.TileMode.CLAMP)

    /** La vue au centre de laquelle respire le halo (le logo) : suivie à chaque image, même pendant son apparition. */
    var haloAnchor: View? = null

    /** Respiration imposée de l'extérieur (0 : poumons vides, 1 : pleins), par exemple celle guidée de la Pause. */
    var breathOverride: Float? = null
    private val la = IntArray(2)
    private val lb = IntArray(2)

    // Aspiration vers le bouton « Maintiens pour fermer ».
    private var ax = 0f
    private var ay = 0f
    private var ap = 0f

    // ------------------------------------------------------------ Dessin
    private val sprites = HashMap<Int, Bitmap>()
    private val src = Rect(0, 0, 64, 64)
    private val dst = RectF()
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { blendMode = BlendMode.PLUS }
    private val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { blendMode = BlendMode.PLUS }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; blendMode = BlendMode.PLUS }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val blob = Paint(Paint.ANTI_ALIAS_FLAG)
    private val m = Matrix()
    private var sky: Shader? = null
    private var vignette: Shader? = null
    private val auroraColors = intArrayOf(0x8030C9B0.toInt(), 0x706D42E0, 0x55F2A584)
    private val auroraShaders = auroraColors.map {
        RadialGradient(0f, 0f, 1f, intArrayOf(it, it and 0x00FFFFFF or ((Color.alpha(it) * 0.35f).toInt() shl 24), 0), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
    }

    private val t0 = System.nanoTime()
    private var lastT = 0f
    private var running = false

    init {
        for (i in 0 until N) {
            x0[i] = rnd.nextFloat()
            y0[i] = rnd.nextFloat()
            // Plus de particules lointaines que proches, comme un vrai champ d'étoiles.
            val d = rnd.nextFloat()
            z[i] = 0.25f + 0.75f * d * d
            size[i] = 0.8f + 2.3f * z[i] * (0.6f + 0.8f * rnd.nextFloat())
            speed[i] = (0.006f + 0.022f * rnd.nextFloat()) * (0.35f + z[i])
            swayA[i] = (4f + 14f * rnd.nextFloat()) * z[i]
            swayF[i] = 0.15f + 0.45f * rnd.nextFloat()
            phase[i] = rnd.nextFloat() * 2f * PI.toFloat()
            twF[i] = 0.6f + 2.2f * rnd.nextFloat()
            twPh[i] = rnd.nextFloat() * 2f * PI.toFloat()
            var r = rnd.nextFloat()
            var c = 0
            while (c < WEIGHTS.size - 1 && r > WEIGHTS[c]) { r -= WEIGHTS[c]; c++ }
            col[i] = PALETTE[c]
        }
        for (c in PALETTE) sprites[c] = sprite(c)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** Halo doux pré-calculé (64 px) : dessiner une image coûte bien moins qu'un dégradé par particule. */
    private fun sprite(c: Int): Bitmap {
        val b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(32f, 32f, 32f,
            intArrayOf(c, c and 0x00FFFFFF or (0x70 shl 24), c and 0x00FFFFFF or (0x18 shl 24), 0),
            floatArrayOf(0f, 0.18f, 0.5f, 1f), Shader.TileMode.CLAMP)
        Canvas(b).drawCircle(32f, 32f, 32f, p)
        return b
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        sky = LinearGradient(0f, 0f, 0f, h.toFloat(),
            intArrayOf(0xFF070B1C.toInt(), 0xFF0E1734.toInt(), 0xFF102A3A.toInt(), 0xFF0A1A24.toInt()),
            floatArrayOf(0f, 0.45f, 0.82f, 1f), Shader.TileMode.CLAMP)
        val r = hypot(w.toFloat(), h.toFloat()) * 0.62f
        vignette = RadialGradient(w / 2f, h * 0.42f, r, intArrayOf(0, 0, 0xB3030510.toInt()),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    }

    // ------------------------------------------------------------ Animation

    override fun onAttachedToWindow() { super.onAttachedToWindow(); start() }
    override fun onDetachedFromWindow() { running = false; super.onDetachedFromWindow() }

    override fun onWindowVisibilityChanged(v: Int) {
        super.onWindowVisibilityChanged(v)
        // Écran éteint ou appli en arrière-plan : on arrête de dessiner (batterie).
        if (v == VISIBLE) start() else running = false
    }

    private fun start() {
        if (!animated || running) return
        running = true
        postInvalidateOnAnimation()
    }

    private fun now(): Float = testTime ?: if (animated) (System.nanoTime() - t0) / 1e9f else 14f

    /** Le doigt touche l'écran : les particules proches s'écartent, une onde part du point touché. */
    fun touch(x: Float, y: Float, down: Boolean) {
        if (still) return
        val t = now()
        if (down || t - lastRippleAt > 0.14f) {
            rx[nextRipple] = x; ry[nextRipple] = y; rt[nextRipple] = t
            nextRipple = (nextRipple + 1) % RIPPLES
            lastRippleAt = t
        }
        val reach = 130 * dp
        for (i in 0 until N) {
            val dx = sx[i] - x
            val dy = sy[i] - y
            val d = sqrt(dx * dx + dy * dy)
            if (d < reach && d > 0.5f) {
                val f = (1f - d / reach)
                val k = f * f * 1300 * dp * (if (down) 1.4f else 0.55f) * (0.5f + z[i])
                vx[i] += dx / d * k
                vy[i] += dy / d * k
            }
        }
    }

    /** Pendant « Maintiens pour fermer » : les particules convergent en spirale vers (x, y). 0 : relâché. */
    fun attract(x: Float, y: Float, progress: Float) { ax = x; ay = y; ap = progress }

    /** Une gerbe d'étincelles qui jaillit de (x, y). */
    fun burst(x: Float, y: Float, colors: IntArray = intArrayOf(MINT, GOLD, PEARL, TEAL), count: Int = 90) {
        if (still) return
        repeat(count) {
            val i = nextSpark
            nextSpark = (nextSpark + 1) % SPARKS
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val s = (140 + 620 * rnd.nextFloat() * rnd.nextFloat()) * dp
            kx[i] = x; ky[i] = y
            kvx[i] = cos(a) * s
            kvy[i] = sin(a) * s - 90 * dp
            kmax[i] = 0.7f + 0.9f * rnd.nextFloat()
            klife[i] = kmax[i]
            ksize[i] = 1.2f + 2.6f * rnd.nextFloat()
            kcol[i] = colors[rnd.nextInt(colors.size)]
        }
        // Les particules voisines sont soufflées par l'explosion.
        for (j in 0 until N) {
            val dx = sx[j] - x
            val dy = sy[j] - y
            val d = max(1f, sqrt(dx * dx + dy * dy))
            val k = 2400 * dp * exp(-d / (160 * dp))
            vx[j] += dx / d * k
            vy[j] += dy / d * k
        }
        start()
    }

    /** Pour les captures animées : avance la physique d'un pas. */
    fun advance(dt: Float) = step(dt)

    private fun step(dt: Float) {
        // Ressort amorti : chaque particule revient doucement à sa place.
        val damp = exp(-3.2f * dt)
        val spring = 14f
        for (i in 0 until N) {
            var fx = -ox[i] * spring
            var fy = -oy[i] * spring
            if (ap > 0f) {
                val dx = ax - sx[i]
                val dy = ay - sy[i]
                val d = max(8 * dp, sqrt(dx * dx + dy * dy))
                val pull = ap * ap * 2600 * dp * (0.4f + z[i]) / (1f + d / (260 * dp))
                // Composante tangentielle : la spirale.
                fx += (dx / d) * pull - (dy / d) * pull * 0.85f
                fy += (dy / d) * pull + (dx / d) * pull * 0.85f
                fx += ox[i] * spring * 0.9f * ap
                fy += oy[i] * spring * 0.9f * ap
            }
            vx[i] = (vx[i] + fx * dt) * damp
            vy[i] = (vy[i] + fy * dt) * damp
            ox[i] += vx[i] * dt
            oy[i] += vy[i] * dt
        }
        val sdamp = exp(-2.4f * dt)
        for (i in 0 until SPARKS) {
            if (klife[i] <= 0f) continue
            klife[i] -= dt
            kvx[i] *= sdamp
            kvy[i] = kvy[i] * sdamp + 60 * dp * dt   // retombée légère
            kx[i] += kvx[i] * dt
            ky[i] += kvy[i] * dt
        }
    }

    // ------------------------------------------------------------ Dessin

    override fun onDraw(c: Canvas) {
        val t = now()
        val dt = (t - lastT).coerceIn(0f, 0.05f)
        lastT = t
        if (animated) step(dt)

        val w = width.toFloat()
        val h = height.toFloat()
        // Respiration : 0 → 1 → 0 en 8 secondes, douce aux extrémités.
        val breath = breathOverride ?: (0.5f - 0.5f * cos(2f * PI.toFloat() * t / BREATH_S))
        // Apparition en douceur pendant la première seconde et demie.
        val intro = if (animated) smooth((t / 1.5f).coerceIn(0f, 1f)) else 1f

        // 1. Le ciel.
        fill.shader = sky
        c.drawRect(0f, 0f, w, h, fill)
        fill.shader = null

        // 2. Les aurores.
        val big = max(w, h)
        for (k in auroraShaders.indices) {
            val sp = 0.045f + 0.02f * k
            val cx = w * (0.5f + 0.42f * sin(t * sp + k * 2.1f))
            val cy = h * (0.30f + 0.28f * k + 0.12f * cos(t * sp * 1.3f + k))
            val r = big * (0.48f + 0.08f * breath + 0.06f * sin(t * 0.11f + k))
            m.setScale(r, r)
            m.postTranslate(cx, cy)
            auroraShaders[k].setLocalMatrix(m)
            blob.shader = auroraShaders[k]
            blob.alpha = (255 * intro * (0.72f + 0.28f * breath)).toInt()
            c.drawCircle(cx, cy, r, blob)
        }
        // Le halo du logo, qui grandit à l'inspiration et diminue à l'expiration.
        haloAnchor?.takeIf { it.width > 0 }?.let { v ->
            v.getLocationInWindow(la)
            getLocationInWindow(lb)
            hx = la[0] - lb[0] + v.width * v.scaleX / 2f
            hy = la[1] - lb[1] + v.height * v.scaleY / 2f
        }
        if (hx >= 0f) {
            val r = (95 + 45 * breath) * dp
            m.setScale(r, r)
            m.postTranslate(hx, hy)
            haloShader.setLocalMatrix(m)
            blob.shader = haloShader
            blob.alpha = (255 * intro * (0.55f + 0.45f * breath)).toInt()
            c.drawCircle(hx, hy, r, blob)
        }
        blob.shader = null

        // 3. Les particules.
        val span = h + 40 * dp
        for (i in 0 until N) {
            var y = (y0[i] - speed[i] * t) % 1f
            if (y < 0f) y += 1f
            val px = x0[i] * w + sin(t * swayF[i] + phase[i]) * swayA[i] * dp + ox[i]
            val py = y * span - 20 * dp + oy[i]
            // Scintillement, et fondu près des bords haut et bas.
            val tw = 0.55f + 0.45f * sin(t * twF[i] + twPh[i])
            val edge = smooth((min(y, 1f - y) / 0.08f).coerceIn(0f, 1f))
            val a = (0.25f + 0.75f * z[i]) * tw * edge * intro
            sx[i] = px; sy[i] = py; sa[i] = a
            val r = size[i] * dp * (0.92f + 0.16f * breath)
            val halo = r * (6f + 3f * z[i])
            dst.set(px - halo, py - halo, px + halo, py + halo)
            glow.alpha = (255 * a * (0.7f + 0.3f * z[i])).toInt().coerceIn(0, 255)
            c.drawBitmap(sprites[col[i]]!!, src, dst, glow)
            if (z[i] > 0.62f) {
                core.color = Color.WHITE
                core.alpha = (230 * a).toInt().coerceIn(0, 255)
                c.drawCircle(px, py, r * 0.55f, core)
            }
        }

        // Constellations entre les particules proches.
        val maxD = 92 * dp
        line.strokeWidth = 0.8f * dp
        line.color = MINT
        for (i in 0 until N) {
            if (z[i] < 0.66f) continue
            for (j in i + 1 until N) {
                if (z[j] < 0.66f) continue
                val dx = sx[i] - sx[j]
                if (dx > maxD || dx < -maxD) continue
                val dy = sy[i] - sy[j]
                if (dy > maxD || dy < -maxD) continue
                val d = sqrt(dx * dx + dy * dy)
                if (d >= maxD) continue
                val f = 1f - d / maxD
                line.alpha = (95 * f * f * min(sa[i], sa[j])).toInt().coerceIn(0, 255)
                c.drawLine(sx[i], sy[i], sx[j], sy[j], line)
            }
        }

        // Les ondes du doigt.
        for (k in 0 until RIPPLES) {
            val age = t - rt[k]
            if (age < 0f || age > 1.1f) continue
            val f = age / 1.1f
            ring.strokeWidth = (2.2f * (1f - f) + 0.6f) * dp
            ring.color = MINT
            ring.alpha = (150 * (1f - f) * (1f - f)).toInt()
            c.drawCircle(rx[k], ry[k], (12 + 150 * smooth(f)) * dp, ring)
        }

        // La gerbe d'étincelles.
        for (i in 0 until SPARKS) {
            if (klife[i] <= 0f) continue
            val f = klife[i] / kmax[i]
            val r = ksize[i] * dp * (0.4f + 0.6f * f)
            val halo = r * 6f
            dst.set(kx[i] - halo, ky[i] - halo, kx[i] + halo, ky[i] + halo)
            glow.alpha = (255 * f).toInt().coerceIn(0, 255)
            c.drawBitmap(sprites[kcol[i]]!!, src, dst, glow)
            core.color = Color.WHITE
            core.alpha = (255 * f).toInt().coerceIn(0, 255)
            c.drawCircle(kx[i], ky[i], r * 0.6f, core)
        }

        // 4. Le vignettage.
        fill.shader = vignette
        c.drawRect(0f, 0f, w, h, fill)
        fill.shader = null

        if (running) postInvalidateOnAnimation()
    }

    private fun smooth(x: Float) = x * x * (3f - 2f * x)
}
