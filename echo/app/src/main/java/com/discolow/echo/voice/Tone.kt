package com.discolow.echo.voice

import com.discolow.echo.data.Source
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Les intonations. Chacune pousse le modèle de deux façons (directions de Zyphra, voir outils/tons.py) : [inner] pendant qu'il
 * parle, [print] sur l'empreinte de la voix. Si la personne s'est enregistrée sur ce ton, son vrai ton s'y ajoute.
 */
enum class Tone(val id: String, val label: String, val inner: Map<Int, Float> = emptyMap(), val print: Map<Int, Float> = emptyMap(), /** Tenue du début à la fin de la phrase. */ val steady: Boolean = false) {
    PLAIN("neutre", "Naturel"),
    LIVELY("vivant", "Expressif", mapOf(0 to 1.1f, 4 to 0.8f), mapOf(Tones.RANGE to 2f)),
    JOY("joie", "Joyeux", mapOf(0 to 2.5f)),
    CALM("calme", "Calme", mapOf(3 to 4f), mapOf(Tones.PITCH to -0.7f, Tones.SOFT to 0.7f)),
    SAD("triste", "Triste", mapOf(1 to 5f), mapOf(Tones.PITCH to -1.4f, Tones.RANGE to -1.2f)),
    ANGRY("colere", "En colère", mapOf(2 to 1.7f)),
    SURPRISE("surprise", "Étonné", mapOf(4 to 2f)),
    SOFT("murmure", "Voix basse", mapOf(5 to 1.9f), mapOf(Tones.SOFT to 1.5f), steady = true);

    companion object { operator fun get(id: String?) = entries.firstOrNull { it.id == id } ?: PLAIN }
}

/** Ce qu'il faut au moteur pour dire une phrase sur un ton. */
class Mood(val print: FloatArray, val push: FloatArray? = null, val steady: Boolean = false) {
    /** Le même ton, plus léger : poussé trop fort, le modèle peut perdre sa phrase. */
    fun softer(k: Float) = Mood(print, push?.let { p -> FloatArray(p.size) { k * p[it] } }, steady)
}

/** Les directions, lues dans tons.bin. */
class Tones(data: InputStream) {
    private val all = data.use { ByteBuffer.wrap(it.readBytes()).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer() }.let { b -> FloatArray(b.remaining()).also { b.get(it) } }
    init { require(all.size == INNER * WIDE + 3 * PRINT) }

    /** [plain] : l'empreinte de la voix. [own] : la même personne enregistrée sur ce ton, ou rien. [force] : 1 pour un ton net. */
    fun mood(tone: Tone, plain: List<Float>, own: List<Float>? = null, force: Float = 1f): Mood {
        val p = plain.toFloatArray(); val size = Prints.size(plain)
        if (own != null) for (i in p.indices) p[i] += OWN * force.coerceAtMost(1.3f) * (own[i] - plain[i])
        for ((k, dose) in tone.print) { val o = INNER * WIDE + (k - PITCH) * PRINT; for (i in p.indices) p[i] += dose * force * all[o + i] }
        val k = size / maxOf(1e-6f, Prints.size(p.asList())); for (i in p.indices) p[i] *= k
        if (tone.inner.isEmpty()) return Mood(p)
        // Avec un vrai enregistrement, il faut pousser moins fort pour le même effet.
        val much = force * if (own != null) 0.75f else 1f
        val push = FloatArray(WIDE); for ((d, dose) in tone.inner) for (i in 0 until WIDE) push[i] += dose * much * all[d * WIDE + i]
        return Mood(p, push, tone.steady)
    }

    companion object {
        const val PITCH = 10; const val RANGE = 11; const val SOFT = 12
        const val WIDE = 1024
        private const val INNER = 6; private const val PRINT = 192
        private const val OWN = 0.5f

        /** Les morceaux enregistrés sur un ton donné, réduits à une empreinte. Ceux d'une autre personne que [plain] sont écartés. */
        fun own(sources: List<Source>, tone: String, plain: List<Float>): List<Float>? {
            // Une voix en colère ou chantée s'éloigne de la voix posée : la barre est plus basse qu'entre deux morceaux neutres.
            val near = sources.filter { it.tone == tone }.map { s -> s.copy(prints = s.prints.filter { Prints.likeness(it, plain) > 0.3f }) }.filter { it.prints.isNotEmpty() }
            return if (near.isEmpty()) null else Prints.blend(near).print
        }
    }
}
