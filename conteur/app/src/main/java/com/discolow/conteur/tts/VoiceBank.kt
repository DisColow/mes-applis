package com.discolow.conteur.tts

import com.discolow.conteur.text.Casting
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Le modèle est livré avec 10 voix. On en fabrique 20 autres en mélangeant deux voix du même genre
 * (moyenne de leurs « styles »), pour que chaque personnage ait la sienne.
 * Format du fichier : deux blocs de 3 dimensions (6 entiers de 64 bits), puis les nombres des deux blocs.
 */
object VoiceBank {
    fun build(source: File, target: File) {
        val b = ByteBuffer.wrap(source.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        val dims = LongArray(6) { b.long }
        val n = dims[0].toInt()
        val sizes = intArrayOf((dims[1] * dims[2]).toInt(), (dims[4] * dims[5]).toInt())
        require(n == 10 && dims[3].toInt() == n) { "fichier de voix inattendu" }
        val blocks = sizes.map { s -> Array(n) { FloatArray(s) { b.float } } }
        val total = n + Casting.PAIRS.size
        val out = ByteBuffer.allocate(48 + 4 * total * sizes.sum()).order(ByteOrder.LITTLE_ENDIAN)
        dims[0] = total.toLong(); dims[3] = total.toLong()
        dims.forEach { out.putLong(it) }
        for (v in blocks) {
            v.forEach { s -> s.forEach { out.putFloat(it) } }
            for ((x, y) in Casting.PAIRS) for (i in v[x].indices) out.putFloat((v[x][i] + v[y][i]) / 2)
        }
        target.writeBytes(out.array())
    }
}
