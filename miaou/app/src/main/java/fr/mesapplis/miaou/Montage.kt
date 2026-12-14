package fr.mesapplis.miaou

import android.content.res.AssetManager
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** La voix du chat : les enregistrements sont joués plus vite et plus aigus (chaton) ou plus lents et plus graves (matou). */
enum class Voix(val nom: String, val vitesse: Float) {
    CHATON("Chaton", 1.3f),
    CHAT("Chat", 1f),
    MATOU("Gros matou", 0.8f),
}

/** Le son prêt à jouer, avec de quoi animer le chat pendant la lecture. */
class Rendu(
    val pcm: ShortArray,
    /** Échantillon où commence chaque note. */
    val debuts: IntArray,
    /** Volume par tranche de [Montage.TRANCHE] échantillons (0 à 1), pour ouvrir la bouche du chat. */
    val volume: FloatArray,
) {
    val ms get() = pcm.size * 1000L / Montage.FREQ

    /** La note jouée à l'échantillon [pos] (ou -1 avant/après). */
    fun noteA(pos: Int): Int {
        if (pos < 0 || pos >= pcm.size) return -1
        var i = debuts.size - 1
        while (i >= 0 && debuts[i] > pos) i--
        return i
    }

    fun volumeA(pos: Int): Float = volume.getOrElse(pos / Montage.TRANCHE) { 0f }

    /** Le son au format WAV (pour le partager). */
    fun wav(): ByteArray = Wav.ecrire(pcm, Montage.FREQ)
}

/**
 * Les enregistrements de vrais chats (dossier assets/sons), rangés par famille :
 * miaou_montant, miaou_neutre, miaou_descendant, plaintif, trille, pepiement,
 * claquetement, ronron, grognement, feulement. Voir assets/sons/CREDITS.tsv.
 */
class Banque(val familles: Map<String, List<FloatArray>>) {
    fun famille(nom: String): List<FloatArray> = familles[nom].orEmpty()

    companion object {
        const val DOSSIER = "sons"

        fun depuisAssets(am: AssetManager): Banque {
            val f = mutableMapOf<String, List<FloatArray>>()
            // Sur Android, list() donne les sous-dossiers ; certains outils de test donnent directement « famille/01.wav ».
            val familles = am.list(DOSSIER).orEmpty().mapNotNull { e ->
                when {
                    '/' in e -> e.substringBefore('/')
                    '.' !in e -> e
                    else -> null
                }
            }.distinct()
            for (fam in familles) {
                f[fam] = am.list("$DOSSIER/$fam").orEmpty().filter { it.endsWith(".wav") }.sorted()
                    .map { n -> am.open("$DOSSIER/$fam/$n").use { Wav.lire(it) } }
            }
            return Banque(f)
        }

        /** Pour les tests sur PC : lit directement src/main/assets/sons. */
        fun depuisDossier(dossier: File): Banque = Banque(
            dossier.listFiles().orEmpty().filter { it.isDirectory }.associate { d ->
                d.name to d.listFiles().orEmpty().filter { it.name.endsWith(".wav") }.sortedBy { it.name }
                    .map { f -> f.inputStream().use { Wav.lire(it) } }
            })
    }
}

/** Lecture et écriture de WAV mono 16 bits. */
object Wav {
    fun lire(entree: InputStream): FloatArray {
        val b = entree.readBytes()
        fun i32(o: Int) = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8) or
            ((b[o + 2].toInt() and 0xFF) shl 16) or ((b[o + 3].toInt() and 0xFF) shl 24)
        var o = 12
        while (o + 8 <= b.size) {
            val id = String(b, o, 4, Charsets.US_ASCII)
            val taille = i32(o + 4)
            if (id == "data") {
                val n = min(taille, b.size - o - 8) / 2
                return FloatArray(n) { k ->
                    val p = o + 8 + 2 * k
                    ((b[p].toInt() and 0xFF) or (b[p + 1].toInt() shl 8)).toShort() / 32768f
                }
            }
            o += 8 + taille + (taille and 1)
        }
        return FloatArray(0)
    }

    fun ecrire(pcm: ShortArray, freq: Int): ByteArray {
        val data = pcm.size * 2
        val out = ByteArrayOutputStream(44 + data)
        val d = DataOutputStream(out)
        fun i32(v: Int) { d.writeByte(v and 0xFF); d.writeByte(v shr 8 and 0xFF); d.writeByte(v shr 16 and 0xFF); d.writeByte(v shr 24 and 0xFF) }
        fun i16(v: Int) { d.writeByte(v and 0xFF); d.writeByte(v shr 8 and 0xFF) }
        d.writeBytes("RIFF"); i32(36 + data); d.writeBytes("WAVE")
        d.writeBytes("fmt "); i32(16); i16(1); i16(1); i32(freq); i32(freq * 2); i16(2); i16(16)
        d.writeBytes("data"); i32(data)
        for (s in pcm) i16(s.toInt())
        d.flush()
        return out.toByteArray()
    }
}

/**
 * Assemble la traduction à partir des enregistrements : pour chaque note, un extrait de la bonne famille
 * (un miaou qui monte pour une demande, qui descend pour une fin de phrase, un miaulement plaintif pour la peur…),
 * de la durée la plus proche de celle voulue. La même phrase donne toujours les mêmes extraits,
 * et un même extrait n'est pas répété deux fois de suite.
 */
object Montage {
    const val FREQ = 22050
    const val TRANCHE = 256

    fun famille(n: Note): String = when (n.son) {
        Son.MIAOU -> when {
            n.montant -> "miaou_montant"
            n.descendant -> "miaou_descendant"
            else -> "miaou_neutre"
        }
        Son.MIAULEMENT_PLAINTIF -> "plaintif"
        Son.TRILLE -> "trille"
        Son.PEPIEMENT -> "pepiement"
        Son.CLAQUETTEMENT -> "claquetement"
        Son.RONRON, Son.RONRON_DEMANDE -> "ronron"
        Son.GROGNEMENT -> "grognement"
        Son.FEULEMENT -> "feulement"
        Son.CLIGNEMENT -> ""
    }

    /** Ces sons durent le temps voulu (coupés, ou répétés en boucle) ; les autres gardent leur durée naturelle. */
    private fun etire(s: Son) = s == Son.RONRON || s == Son.RONRON_DEMANDE || s == Son.CLAQUETTEMENT || s == Son.GROGNEMENT

    fun rendre(notes: List<Note>, voix: Voix, banque: Banque): Rendu {
        var graine = notes.hashCode()
        fun hasard(n: Int): Int { graine = graine * 1103515245 + 12345; return ((graine ushr 8) and 0x7FFFFF) % max(1, n) }
        val derniers = mutableMapOf<String, Int>()
        /** Choisit un extrait proche de la durée voulue, différent du précédent de la même famille. */
        fun choisir(fam: String, ms: Int): FloatArray? {
            val l = banque.famille(fam)
            if (l.isEmpty()) return null
            val cible = ms * FREQ / 1000 * voix.vitesse
            val proches = l.indices.sortedBy { abs(l[it].size - cible) }.filter { it != derniers[fam] || l.size == 1 }.take(3)
            val i = proches[hasard(proches.size)]
            derniers[fam] = i
            return l[i]
        }

        val morceaux = mutableListOf<FloatArray>()
        val debuts = IntArray(notes.size)
        var pos = FREQ / 20
        morceaux += FloatArray(pos)
        notes.forEachIndexed { k, n ->
            debuts[k] = pos
            val fam = famille(n)
            val s: FloatArray = if (n.son == Son.CLIGNEMENT) FloatArray(n.ms * FREQ / 1000) else {
                val brut = choisir(fam, n.ms)?.let { vitesse(it, voix.vitesse) } ?: FloatArray(n.ms * FREQ / 1000)
                var x = if (etire(n.son)) longueur(brut, n.ms * FREQ / 1000) else brut.copyOf()
                if (n.son == Son.RONRON_DEMANDE) {
                    // Le ronron qui réclame : un petit miaou de demande, discret, mêlé au ronronnement (McComb, 2009).
                    choisir("miaou_montant", 700)?.let { m ->
                        val cri = vitesse(m, voix.vitesse)
                        val o = x.size / 3
                        for (j in cri.indices) if (o + j < x.size) x[o + j] += 0.35f * cri[j]
                    }
                }
                x
            }
            for (j in s.indices) s[j] *= n.fort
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
        val crete = mix.maxOfOrNull { abs(it) }?.takeIf { it > 0f } ?: 1f
        // Le plus fort à 95 % du maximum (les extraits sont enregistrés un peu bas pour garder de la marge).
        val gain = min(3f, 0.95f / crete)
        val pcm = ShortArray(total) { (mix[it] * gain * 32767f).toInt().coerceIn(-32767, 32767).toShort() }
        // Volume pour animer la bouche : rapporté au plus fort de la traduction.
        val volume = FloatArray((total + TRANCHE - 1) / TRANCHE) { t ->
            var m = 0f
            for (j in t * TRANCHE until min(total, (t + 1) * TRANCHE)) m = max(m, abs(mix[j]))
            m / crete
        }
        return Rendu(pcm, debuts, volume)
    }

    /** Rejoue un extrait plus vite (plus aigu) ou plus lentement (plus grave). */
    fun vitesse(x: FloatArray, v: Float): FloatArray {
        if (v == 1f) return x.copyOf()
        val n = (x.size / v).toInt()
        return FloatArray(n) { i ->
            val p = i * v
            val a = p.toInt()
            val f = p - a
            if (a + 1 < x.size) x[a] * (1 - f) + x[a + 1] * f else x.getOrElse(a) { 0f }
        }
    }

    /** Coupe (avec un fondu) ou répète en boucle (avec un fondu enchaîné) pour obtenir [n] échantillons. */
    fun longueur(x: FloatArray, n: Int): FloatArray {
        if (x.isEmpty()) return FloatArray(n)
        val out = FloatArray(n)
        val fondu = min(FREQ / 10, x.size / 4)
        var o = 0
        while (o < n) {
            for (j in x.indices) {
                if (o + j >= n) break
                val g = if (o > 0 && j < fondu) j.toFloat() / fondu else 1f
                val h = if (j >= x.size - fondu && o + x.size < n) (x.size - j).toFloat() / fondu else 1f
                out[o + j] += x[j] * g * h
            }
            o += x.size - fondu
        }
        val fin = min(n, FREQ / 6)
        for (j in 0 until fin) out[n - 1 - j] *= j.toFloat() / fin
        return out
    }
}
