package com.discolow.echo.voice

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.discolow.echo.data.Source
import java.io.Closeable
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.sqrt

/** L'empreinte d'une voix : 192 nombres qui décrivent son timbre (encodeur de ZONOS3-Mini, voir outils/empreinte.py). */
class Printer(model: File) : Closeable {
    private val env = OrtEnvironment.getEnvironment()
    private val opt = OrtSession.SessionOptions().apply { setIntraOpNumThreads(4); setCPUArenaAllocator(false) }
    private val session = env.createSession(model.path, opt)

    /** [sound] : de la voix à 16 000 Hz. */
    fun print(sound: FloatArray): FloatArray = OnnxTensor.createTensor(env, FloatBuffer.wrap(sound), longArrayOf(sound.size.toLong())).use { t ->
        session.run(mapOf("son" to t)).use { r -> FloatArray(192).also { (r[0] as OnnxTensor).floatBuffer.get(it) } }
    }
    override fun close() { session.close(); opt.close() }
}

object Prints {
    const val RATE = 16_000
    /** En dessous, deux morceaux ne viennent pas de la même personne : une même voix dépasse 0,75, deux voix restent sous 0,5. */
    const val SAME = 0.6f

    fun size(a: List<Float>) = sqrt(a.sumOf { (it * it).toDouble() }).toFloat()
    fun likeness(a: List<Float>, b: List<Float>): Float { var s = 0f; for (i in a.indices) s += a[i] * b[i]; return s / maxOf(1e-6f, size(a) * size(b)) }

    class Result(val print: List<Float>, /** Pour chaque source, la part de ses morceaux qui vient de la voix retenue. */ val shares: List<Float>)

    /** La voix la plus présente dans ces sources : la moyenne des morceaux qui se ressemblent, sans ceux d'une autre personne. */
    fun blend(sources: List<Source>): Result {
        val all = sources.flatMap { it.prints }
        require(all.isNotEmpty()) { "aucune voix dans ces sources" }
        val near = all.map { a -> all.filter { likeness(a, it) >= SAME } }
        // À égalité, le morceau le plus au centre de son groupe.
        val center = all.indices.maxBy { i -> near[i].size * 10f + near[i].sumOf { likeness(all[i], it).toDouble() }.toFloat() / near[i].size }
        val kept = near[center]
        val mean = List(192) { k -> kept.sumOf { it[k].toDouble() }.toFloat() / kept.size }
        // La moyenne raccourcit un peu l'empreinte : on lui rend sa taille habituelle.
        val k = kept.map { size(it) }.average().toFloat() / size(mean)
        return Result(mean.map { it * k }, sources.map { s -> s.prints.count { p -> kept.any { it === p } } / maxOf(1, s.prints.size).toFloat() })
    }
}
