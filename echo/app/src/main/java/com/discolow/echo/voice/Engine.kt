package com.discolow.echo.voice

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.discolow.echo.audio.Sound
import com.discolow.echo.data.Lang
import java.io.Closeable
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Fait parler une voix : ZONOS3-Mini (Zyphra), converti pour le téléphone. Un modèle de langue écrit le son trame par
 * trame (15 par seconde, 10 codes chacune) à partir de l'empreinte de la voix et du texte, puis un décodeur en fait de
 * l'audio. Le texte porte à lui seul la langue : la même empreinte les parle toutes.
 */
class Engine(dir: File, threads: Int = 2) : Closeable {
    private val env = OrtEnvironment.getEnvironment()
    private val words = VoiceWords(File(dir, "tokenizer.json").readText())
    private val opt = OrtSession.SessionOptions().apply { setIntraOpNumThreads(threads) }
    // Le décodeur travaille par à-coups : il rend sa mémoire entre deux phrases.
    private val optSound = OrtSession.SessionOptions().apply { setIntraOpNumThreads(maxOf(threads, 4)); setCPUArenaAllocator(false) }
    private val step = env.createSession(File(dir, "pas-ton.onnx").path, opt)
    private val head = env.createSession(File(dir, "tete.onnx").path, opt)
    private val sound = env.createSession(File(dir, "son.onnx").path, optSound)
    private val pool = Executors.newSingleThreadExecutor()

    /**
     * Dit [text] dans la langue [lang] avec la voix et le ton de [mood]. [strong] : accentue ce qui distingue cette voix d'une voix
     * quelconque, en calculant les deux. [alive] reçoit l'avancement (0 à 1) et peut lever une exception pour abandonner.
     */
    fun say(text: String, mood: Mood, lang: Lang, speed: Float = 1f, strong: Boolean = false, seed: Int = text.hashCode(), alive: (Float) -> Unit = {}): FloatArray {
        val t = if (text.last().isLetterOrDigit()) "$text." else text
        val size = t.toByteArray().size
        // Pressé, le modèle saute des mots ou abandonne ; trop lent, il en invente. Hors de ces débits, c'est le son fini qui est étiré ou resserré.
        val pace = (speed * EASE).coerceIn(0.8f, EASE)
        var best: FloatArray? = null; var least = Float.MAX_VALUE; var room = 1f
        for (attempt in 0..5) {
            // Durée annoncée au modèle. Trop large, il brode à la fin ; trop juste, il la coupe.
            val length = (0.5f + size / lang.rate) * room / pace
            val codes = frames(t, if (attempt < 2) mood else mood.softer(0.65f), Random(seed + attempt * 7919), if (strong) 1.5f else 1f, maxOf(7f, size / length), (7f * length).toInt(), (15 * (1.6f * length + 0.8f)).toInt()) { alive(minOf(0.95f, it / (15 * length))) }
            if (codes == null) { room *= 0.88f; continue }
            val y = decode(codes); val e = levels(y); val end = ending(e)
            // Il arrive aussi que le modèle abandonne la phrase en route et se taise : trop peu de voix pour ce texte.
            val short = told(e) < 0.55f * size / lang.rate / pace
            val fault = if (short) 1000f - told(e) else end
            if (fault < least) { best = y; least = fault }
            if (short) continue
            // La phrase s'éteint : elle est finie. Sinon elle est coupée, et on la redit plus lentement.
            if (end < 0.18f) break
            room *= 1.08f
        }
        return Sound.stretch(trim(best ?: throw IllegalStateException("la voix s'est emballée sur cette phrase")), speed * EASE / pace, RATE)
    }

    /** Force du son par tranches de 20 ms, 1 pour les passages forts. */
    private fun levels(y: FloatArray): FloatArray {
        val n = RATE / 50
        val e = FloatArray(y.size / n) { k -> var s = 0f; for (i in k * n until (k + 1) * n) s += y[i] * y[i]; sqrt(s / n) }
        val loud = if (e.isEmpty()) 0f else e.sortedArray()[(e.size * 9) / 10]
        return if (loud <= 0f) FloatArray(0) else FloatArray(e.size) { e[it] / loud }
    }

    /** Secondes de voix, silences exclus. */
    private fun told(e: FloatArray) = e.count { it > 0.05f } / 50f

    /** Force du son dans les derniers 40 ms : proche de 0 si la phrase est finie. */
    private fun ending(e: FloatArray) = if (e.size < 5) 999f else maxOf(e[e.size - 1], e[e.size - 2])

    /** Les trames de codes, ou rien si le modèle ne s'arrête pas. Le code n d'une trame décrit le son n trames plus tôt. */
    private fun frames(text: String, mood: Mood, dice: Random, push: Float, rate: Float, least: Int, most: Int, alive: (Int) -> Unit): Array<IntArray>? {
        val out = ArrayList<IntArray>()
        val said = intArrayOf(2) + words.encode(text) + 3
        // Avec la voix : volume régulier, bande passante entière, débit, puis le texte. Sans : les mêmes, « inconnus ».
        val states = listOfNotNull(State(mood, intArrayOf(VOICE, 8204, 8218, 8220 + RATES.count { it <= rate }) + said), if (push != 1f) State(mood, intArrayOf(8208, 8219, 8250) + said) else null)
        try {
            fun <T> both(f: (State) -> T): List<T> {
                val other = states.getOrNull(1)?.let { s -> pool.submit(Callable { f(s) }) }
                val a = try { f(states[0]) } catch (e: Throwable) { runCatching { other?.get() }; throw e }
                return try { listOfNotNull(a, other?.get()) } catch (e: ExecutionException) { throw e.cause ?: e }
            }
            alive(0)
            both { s -> for (t in s.prompt) s.next(if (t == VOICE) 1 else 0, t, null) }
            for (i in 0..2) { val f = IntArray(BOOKS) { if (it <= i) SILENCE[it] else BOS }; out += f; both { it.next(2, 0, f) } }
            var end = Int.MAX_VALUE
            for (n in 0 until most) {
                alive(n)
                val all = both { it.scores() }
                val scores = all[0]
                if (all.size > 1) { val plain = all[1]; for (i in scores.indices) scores[i] = plain[i] + push * (scores[i] - plain[i]) }
                val f = IntArray(BOOKS) { q -> pick(scores, q, out, n >= least, dice) }
                for (q in f.indices) if (f[q] == EOS) end = minOf(end, out.size - q)
                out += f
                if (out.size > BOOKS + 1 && EOS in out[out.size - BOOKS - 1]) {
                    val size = minOf(out.size - BOOKS + 1, end)
                    return Array(size) { i -> IntArray(BOOKS) { q -> out[i + q][q] } }
                }
                both { it.next(2, 0, f) }
            }
        } finally { states.forEach { it.close() } }
        return null
    }

    private val order = LongArray(EOS + 1)
    private val chance = FloatArray(TOP)

    /** Tire le code [q] de la trame parmi les plus probables. */
    private fun pick(scores: FloatArray, q: Int, past: List<IntArray>, mayEnd: Boolean, dice: Random): Int {
        val o = q * CODES
        // Les codes déjà entendus depuis peu deviennent moins probables : pas de son qui bégaie.
        if (q < 6) {
            val seen = HashSet<Int>()
            for (i in maxOf(3, past.size - 96) until past.size) { val c = past[i][q]; if (c < EOS && seen.add(c)) scores[o + c] = scores[o + c].let { if (it > 0) it / 2.4f else it * 2.4f } }
        }
        val n = if (mayEnd) EOS + 1 else EOS
        // Tri par score décroissant : le score dans les bits de poids fort, le code dans les autres.
        for (i in 0 until n) order[i] = ((1000f - scores[o + i]).toDouble() * 1e6).toLong() shl 16 or i.toLong()
        java.util.Arrays.sort(order, 0, n)
        val best = scores[o + (order[0] and 0xffff).toInt()]
        var sum = 0f
        for (i in 0 until TOP) { chance[i] = exp((scores[o + (order[i] and 0xffff).toInt()] - best) / 0.75f); sum += chance[i] }
        var kept = 0f; var k = 0
        while (k < TOP) { kept += chance[k++]; if (kept >= 0.69f * sum) break }
        var x = dice.nextFloat() * kept
        for (i in 0 until k) { x -= chance[i]; if (x < 0) return (order[i] and 0xffff).toInt() }
        return (order[0] and 0xffff).toInt()
    }

    /** L'état du modèle : ce qui sort d'un pas rentre dans le suivant, sans copie. */
    private inner class State(private val mood: Mood, val prompt: IntArray) : Closeable {
        private val voiceT = OnnxTensor.createTensor(env, FloatBuffer.wrap(mood.print), longArrayOf(1, mood.print.size.toLong()))
        private val push = FloatArray(Tones.WIDE)
        private var heard = 0
        // Les deux mémoires qui s'allongent partent vides.
        private val first = listOf(zeros(9, 1536, 3), zeros(9, 4, 128, 128), zeros(2, 4, 0, 32), zeros(2, 4, 0, 32))
        private var last: OrtSession.Result? = null
        private var at = 0L

        private fun zeros(vararg d: Long) = d.fold(1L) { a, b -> a * b }.toInt().let { OnnxTensor.createTensor(env, ByteBuffer.allocateDirect(it * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(), d) }
        private fun ints(x: LongArray) = OnnxTensor.createTensor(env, LongBuffer.wrap(x), longArrayOf(x.size.toLong()))

        fun next(kind: Int, token: Int, frame: IntArray?) {
            val old = last
            // Le ton ne pousse que les trames de son : à plein pendant quatre secondes, puis juste de quoi le tenir.
            if (kind == 2 && mood.push != null) { val s = (heard++ - 3) / 15f; val k = if (heard < 3) 0f else if (mood.steady || s < 4) 1f else maxOf(0.35f, 1 - 0.65f * (s - 4)); for (i in push.indices) push[i] = k * mood.push[i] }
            val inputs = arrayOf(ints(longArrayOf(kind.toLong())), ints(longArrayOf(token.toLong())), ints(LongArray(BOOKS) { (frame?.get(it) ?: BOS).toLong() }), ints(longArrayOf(at++)), OnnxTensor.createTensor(env, FloatBuffer.wrap(push), longArrayOf(1, push.size.toLong())))
            try {
                val state = if (old == null) first else (1..4).map { old[it] as OnnxTensor }
                last = step.run(mapOf("sorte" to inputs[0], "jeton" to inputs[1], "trame" to inputs[2], "position" to inputs[3], "voix" to voiceT, "elan" to inputs[4],
                    "conv" to state[0], "memoire" to state[1], "cles" to state[2], "valeurs" to state[3]))
                old?.close()
            } finally { inputs.forEach { it.close() } }
        }

        fun scores(): FloatArray = head.run(mapOf("etat" to last!![0] as OnnxTensor)).use { r -> FloatArray(BOOKS * CODES).also { (r[0] as OnnxTensor).floatBuffer.get(it) } }

        override fun close() { last?.close(); first.forEach { it.close() }; voiceT.close() }
    }

    private fun decode(codes: Array<IntArray>): FloatArray {
        val x = LongBuffer.allocate(codes.size * BOOKS)
        for (f in codes) for (c in f) x.put(minOf(c, EOS - 1).toLong())
        x.rewind()
        val y = OnnxTensor.createTensor(env, x, longArrayOf(codes.size.toLong(), BOOKS.toLong())).use { t -> sound.run(mapOf("codes" to t)).use { r -> (r[0] as OnnxTensor).floatBuffer.let { b -> FloatArray(b.remaining()).also { b.get(it) } } } }
        // Toutes les phrases au même volume, et les crêtes arrondies au lieu d'être coupées.
        var power = 0.0; var n = 0
        for (v in y) if (abs(v) > 0.01f) { power += v * v; n++ }
        val gain = if (n == 0) 1f else (LOUD / sqrt(power / n).toFloat()).coerceIn(0.4f, 2.5f)
        for (i in y.indices) { val v = y[i] * gain; val a = abs(v); y[i] = if (a <= KNEE) v else sign(v) * (KNEE + (1 - KNEE) * tanh((a - KNEE) / (1 - KNEE))) }
        return y
    }

    /** Retire les silences du début et de la fin, en gardant un souffle. */
    private fun trim(y: FloatArray): FloatArray {
        val a = maxOf(0, y.indexOfFirst { abs(it) > 0.012f } - RATE / 25); val b = minOf(y.size, y.indexOfLast { abs(it) > 0.012f } + RATE / 12)
        return if (b <= a) y else y.copyOfRange(a, b)
    }

    override fun close() { pool.shutdown(); step.close(); head.close(); sound.close(); opt.close(); optSound.close() }

    companion object {
        const val RATE = 44_160
        private const val BOOKS = 10
        private const val CODES = 4098
        private const val EOS = 4096
        private const val BOS = 4097
        private const val VOICE = 8197
        private const val TOP = 80
        private const val KNEE = 0.891f
        private const val LOUD = 0.12f
        private val SILENCE = intArrayOf(1918, 746, 3544, 234, 1267, 2914, 3944, 2849, 326, 1337)
        /** Bornes des débits que le modèle connaît, en octets de texte par seconde. */
        /** Part du débit de Langs : à 1, 3 phrases sur 24 étaient abandonnées et 13,5 % des lettres fausses ; à 0,9, aucune et 3 %. */
        private const val EASE = 0.9f
        private val RATES = floatArrayOf(6.546f, 8.182f, 9.273f, 10.31f, 11.054f, 11.667f, 12.193f, 12.656f, 13.083f, 13.476f, 13.846f, 14.196f, 14.53f, 14.887f, 15.193f, 15.517f, 15.865f, 16.208f, 16.579f, 16.972f, 17.411f, 17.898f, 18.434f, 19.069f, 19.818f, 20.816f, 22.286f, 24.722f, 29.25f)
    }
}
