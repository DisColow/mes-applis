package fr.mesapplis.miaou

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** La voix du chat : change la hauteur et la longueur des sons. */
enum class Voix(val nom: String, val hauteur: Float, val duree: Float) {
    CHATON("Chaton", 1.5f, 0.8f),
    CHAT("Chat", 1f, 1f),
    MATOU("Gros matou", 0.7f, 1.15f),
}

/** Le son prêt à jouer, avec de quoi animer le chat pendant la lecture. */
class Rendu(
    val pcm: ShortArray,
    /** Échantillon où commence chaque note. */
    val debuts: IntArray,
    /** Volume par tranche de [Synthe.TRANCHE] échantillons (0 à 1), pour ouvrir la bouche du chat. */
    val volume: FloatArray,
) {
    val ms get() = pcm.size * 1000L / Synthe.FREQ

    /** La note jouée à l'échantillon [pos] (ou -1 avant/après). */
    fun noteA(pos: Int): Int {
        if (pos < 0 || pos >= pcm.size) return -1
        var i = debuts.size - 1
        while (i >= 0 && debuts[i] > pos) i--
        return i
    }

    fun volumeA(pos: Int): Float = volume.getOrElse(pos / Synthe.TRANCHE) { 0f }

    /** Le son au format WAV (pour le partager). */
    fun wav(): ByteArray {
        val data = pcm.size * 2
        val out = ByteArrayOutputStream(44 + data)
        val d = DataOutputStream(out)
        fun i32(v: Int) { d.writeByte(v and 0xFF); d.writeByte(v shr 8 and 0xFF); d.writeByte(v shr 16 and 0xFF); d.writeByte(v shr 24 and 0xFF) }
        fun i16(v: Int) { d.writeByte(v and 0xFF); d.writeByte(v shr 8 and 0xFF) }
        d.writeBytes("RIFF"); i32(36 + data); d.writeBytes("WAVE")
        d.writeBytes("fmt "); i32(16); i16(1); i16(1); i32(Synthe.FREQ); i32(Synthe.FREQ * 2); i16(2); i16(16)
        d.writeBytes("data"); i32(data)
        for (s in pcm) i16(s.toInt())
        d.flush()
        return out.toByteArray()
    }
}

/**
 * Fabrique les sons du chat de toutes pièces (aucun enregistrement) : une voix faite d'harmoniques,
 * filtrée par la « bouche » du chat (formants), comme le fait la phonétique pour la voix humaine.
 *
 * - Miaou : la bouche s'ouvre puis se referme, les voyelles glissent de [i] à [a] puis [u] ;
 *   la mélodie fait un arc, qui finit en montant ou en descendant selon [Note.debut] et [Note.fin].
 * - Trille : bouche fermée, son roulé (le volume vibre environ 25 fois par seconde).
 * - Ronronnement : bouffées de bruit grave environ 25 fois par seconde, à l'expiration puis à l'inspiration.
 * - Grognement : voix très grave et rauque. Feulement : souffle sans voix.
 */
object Synthe {
    const val FREQ = 22050
    const val TRANCHE = 256
    /** Hauteur habituelle d'un miaou d'adulte, en hertz. */
    const val F0 = 560f

    fun rendre(notes: List<Note>, voix: Voix = Voix.CHAT): Rendu {
        val r = Random(notes.hashCode())
        val morceaux = mutableListOf<FloatArray>()
        val debuts = IntArray(notes.size)
        var pos = FREQ / 20
        morceaux += FloatArray(pos)
        notes.forEachIndexed { i, n ->
            debuts[i] = pos
            val ms = (n.ms * voix.duree).toInt()
            val f0 = F0 * voix.hauteur
            val s = when (n.son) {
                Son.MIAOU -> miaou(ms, f0 * n.debut, f0 * n.fin, plaintif = false, r)
                Son.MIAULEMENT_PLAINTIF -> miaou(ms, f0 * n.debut, f0 * n.fin, plaintif = true, r)
                Son.TRILLE -> trille(ms, f0 * 0.75f * n.debut, f0 * 0.75f * n.fin)
                Son.RONRON -> ronron(n.ms, false, f0, r)
                Son.RONRON_DEMANDE -> ronron(n.ms, true, f0, r)
                Son.PEPIEMENT -> pepiement(ms, f0 * 1.9f * n.debut)
                Son.CLAQUETTEMENT -> claquetement(n.ms, f0 * 1.6f, r)
                Son.GROGNEMENT -> grognement(ms, 95f * voix.hauteur.pow(0.5f), r)
                Son.FEULEMENT -> feulement(ms, r)
                Son.CLIGNEMENT -> FloatArray(ms * FREQ / 1000)
            }
            for (k in s.indices) s[k] *= n.fort
            morceaux += s
            val pause = FloatArray(n.pause * FREQ / 1000)
            morceaux += pause
            pos += s.size + pause.size
        }
        morceaux += FloatArray(FREQ / 10)
        val total = morceaux.sumOf { it.size }
        val mix = FloatArray(total)
        var o = 0
        for (m in morceaux) { m.copyInto(mix, o); o += m.size }
        // Volume : le plus fort à 90 % du maximum, sans saturer.
        val crete = mix.maxOfOrNull { abs(it) }?.takeIf { it > 0f } ?: 1f
        val gain = 0.9f / crete
        val pcm = ShortArray(total) { (mix[it] * gain * 32767f).toInt().coerceIn(-32767, 32767).toShort() }
        val volume = FloatArray((total + TRANCHE - 1) / TRANCHE) { t ->
            var m = 0f
            for (k in t * TRANCHE until min(total, (t + 1) * TRANCHE)) m = max(m, abs(mix[k] * gain))
            m
        }
        return Rendu(pcm, debuts, volume)
    }

    private fun n(ms: Int) = max(1, ms * FREQ / 1000)

    /** Attaque et extinction douces (en secondes). */
    private fun enveloppe(i: Int, n: Int, attaque: Float, fin: Float): Float {
        val t = i.toFloat() / FREQ
        val reste = (n - i).toFloat() / FREQ
        return min(1f, t / attaque) * min(1f, reste / fin)
    }

    private fun lisse(t: Float) = t * t * (3f - 2f * t)

    private fun resonance(f: Float, centre: Float, largeur: Float): Float {
        val x = (f - centre) / largeur
        return exp(-x * x)
    }

    /** Voyelles d'un miaou : m → i → a → ou (F1, F2 en hertz, ouverture de 0 à 1). */
    private val voyelles = arrayOf(
        floatArrayOf(0f, 500f, 1500f, 0.25f),
        floatArrayOf(0.15f, 950f, 2700f, 0.8f),
        floatArrayOf(0.45f, 1400f, 2100f, 1f),
        floatArrayOf(0.8f, 800f, 1200f, 0.6f),
        floatArrayOf(1f, 550f, 900f, 0.3f),
    )

    private fun voyelle(t: Float): FloatArray {
        var k = 0
        while (k < voyelles.size - 2 && t > voyelles[k + 1][0]) k++
        val a = voyelles[k]; val b = voyelles[k + 1]
        val u = lisse(((t - a[0]) / (b[0] - a[0])).coerceIn(0f, 1f))
        return FloatArray(3) { j -> a[j + 1] + (b[j + 1] - a[j + 1]) * u }
    }

    fun miaou(ms: Int, f0Debut: Float, f0Fin: Float, plaintif: Boolean, r: Random): FloatArray {
        val n = n(ms)
        val out = FloatArray(n)
        var phase = 0.0
        val vib = if (plaintif) 0.025f else 0.012f
        val vibF = if (plaintif) 5f else 6f
        var bruit = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            // Mélodie : de début vers fin, avec un arc au milieu (le miaou « chante »).
            val base = f0Debut + (f0Fin - f0Debut) * lisse(t)
            val arc = 1f + (if (plaintif) 0.1f else 0.16f) * sin(PI * t).toFloat()
            val f = base * arc * (1f + vib * sin(2 * PI * vibF * i / FREQ).toFloat())
            phase += 2 * PI * f / FREQ
            val v = voyelle(if (plaintif) 0.1f + t * 0.85f else t)
            var s = 0f
            var k = 1
            while (k * f < 6000f && k <= 14) {
                val fk = k * f
                val g = (resonance(fk, v[0], 380f) + 0.75f * resonance(fk, v[1], 500f) + 0.25f * resonance(fk, 3600f, 700f) +
                    0.05f) / k.toFloat().pow(0.9f)
                s += g * sin(k * phase).toFloat()
                k++
            }
            bruit = 0.7f * bruit + 0.3f * (r.nextFloat() * 2f - 1f)
            s = s * (0.35f + 0.65f * v[2]) + 0.02f * bruit
            out[i] = s * enveloppe(i, n, 0.04f, 0.12f)
        }
        return out
    }

    fun trille(ms: Int, f0Debut: Float, f0Fin: Float): FloatArray {
        val n = n(ms)
        val out = FloatArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val f = f0Debut + (f0Fin - f0Debut) * lisse(t)
            phase += 2 * PI * f / FREQ
            // Le « rrr » : le volume vibre 27 fois par seconde.
            val r = 0.55f + 0.45f * sin(2 * PI * 27 * i / FREQ).toFloat()
            // Bouche fermée : surtout les premières harmoniques ; elle s'entrouvre à la fin (« p »).
            val ouvert = if (t > 0.7f) (t - 0.7f) / 0.3f else 0f
            val s = sin(phase).toFloat() + 0.45f * sin(2 * phase).toFloat() + (0.15f + 0.3f * ouvert) * sin(3 * phase).toFloat() +
                0.12f * ouvert * sin(4 * phase).toFloat()
            out[i] = s * r * r * enveloppe(i, n, 0.025f, 0.06f) * 0.8f
        }
        return out
    }

    fun ronron(ms: Int, demande: Boolean, f0: Float, r: Random): FloatArray {
        val n = n(ms)
        val out = FloatArray(n)
        var b1 = 0f; var b2 = 0f; var b3 = 0f
        var phase = 0.0
        var cri = 0.0
        val souffle = 1.9f  // une expiration + une inspiration, en secondes
        for (i in 0 until n) {
            val sec = i.toFloat() / FREQ
            val cycle = sec % souffle
            val expire = cycle < 1.1f
            val dansSouffle = if (expire) cycle / 1.1f else (cycle - 1.1f) / 0.8f
            val ampSouffle = sin(PI * dansSouffle).toFloat().pow(0.6f) * (if (expire) 1f else 0.7f)
            val rythme = if (expire) 26f else 23f
            phase += rythme / FREQ
            val dansImpulsion = (phase % 1.0).toFloat()
            val impulsion = exp(-dansImpulsion * 7f)
            val bruit = r.nextFloat() * 2f - 1f
            b1 += 0.18f * (bruit - b1); b2 += 0.18f * (b1 - b2); b3 += 0.25f * (b2 - b3)
            var s = (b3 * 3.2f + 0.5f * sin(2 * PI * rythme * 4 * sec).toFloat() * 0.3f) * impulsion
            if (demande && expire) {
                // Le petit cri caché dans le ronron de sollicitation (vers 380 à 450 Hz chez McComb).
                val fc = 0.72f * f0 * (1f + 0.15f * sin(PI * dansSouffle).toFloat())
                cri += 2 * PI * fc / FREQ
                s += 0.22f * sin(PI * dansSouffle).toFloat() * (sin(cri).toFloat() + 0.3f * sin(2 * cri).toFloat()) * (0.6f + 0.4f * impulsion)
            }
            out[i] = s * ampSouffle * enveloppe(i, n, 0.05f, 0.15f)
        }
        return out
    }

    fun pepiement(ms: Int, f0: Float): FloatArray {
        val n = n(ms)
        val out = FloatArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val f = f0 * (0.85f + 0.5f * t)
            phase += 2 * PI * f / FREQ
            out[i] = (sin(phase) + 0.3 * sin(2 * phase)).toFloat() * sin(PI * t).toFloat()
        }
        return out
    }

    fun claquetement(ms: Int, f0: Float, r: Random): FloatArray {
        val n = n(ms)
        val out = FloatArray(n)
        val periode = FREQ / 9  // 9 claquements par seconde
        val duree = (0.04f * FREQ).toInt()
        var debut = 0
        while (debut + duree < n) {
            val f = f0 * (0.9f + 0.2f * r.nextFloat())
            var phase = 0.0
            for (j in 0 until duree) {
                val t = j.toFloat() / duree
                phase += 2 * PI * f * (1f + 0.3f * t) / FREQ
                // Un petit cri, et le « clic » des dents au début.
                val clic = if (j < 60) (r.nextFloat() * 2f - 1f) * (1f - j / 60f) * 0.8f else 0f
                out[debut + j] += (sin(phase).toFloat() * 0.6f + clic) * sin(PI * t).toFloat()
            }
            debut += periode + r.nextInt(-200, 200)
        }
        return out
    }

    fun grognement(ms: Int, f0: Float, r: Random): FloatArray {
        val n = n(ms)
        val out = FloatArray(n)
        var phase = 0.0
        var rugosite = 1f
        var b = 0f
        for (i in 0 until n) {
            val sec = i.toFloat() / FREQ
            // Hauteur instable et voix « cassée » : c'est ce qui rend le grognement rauque.
            val f = f0 * (1f + 0.08f * sin(2 * PI * 3.1 * sec).toFloat() + 0.04f * (r.nextFloat() - 0.5f))
            phase += 2 * PI * f / FREQ
            if (i % 600 == 0) rugosite = 0.6f + 0.4f * r.nextFloat()
            var s = 0f
            var k = 1
            while (k * f < 2200f) {
                s += resonance(k * f, 450f, 300f).plus(0.25f) / k.toFloat().pow(0.4f) * sin(k * phase).toFloat()
                k++
            }
            val am = 0.6f + 0.4f * sin(2 * PI * 31 * sec).toFloat()
            b += 0.3f * ((r.nextFloat() * 2f - 1f) - b)
            out[i] = (s * 0.5f * am * rugosite + 0.2f * b) * enveloppe(i, n, 0.12f, 0.2f)
        }
        return out
    }

    fun feulement(ms: Int, r: Random): FloatArray {
        val n = n(ms)
        val out = FloatArray(n)
        var avant = 0f
        var b = 0f
        for (i in 0 until n) {
            val bruit = r.nextFloat() * 2f - 1f
            // Bruit blanc dont on garde les aigus : un souffle.
            val aigu = bruit - avant
            avant = bruit
            b += 0.6f * (aigu - b)
            // Départ explosif (le « crachat »), puis le souffle s'épuise.
            val t = i.toFloat() / n
            val attaque = if (t < 0.06f) 1.6f else 1f
            out[i] = b * attaque * (1f - 0.35f * t) * enveloppe(i, n, 0.01f, 0.18f)
        }
        return out
    }
}
