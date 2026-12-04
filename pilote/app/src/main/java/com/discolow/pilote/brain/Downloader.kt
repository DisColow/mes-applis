package com.discolow.pilote.brain

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL

/** Téléchargement HTTP qui reprend là où il s'était arrêté (en-tête Range), dans un fichier « .part ». */
object Downloader {

    /** Erreur qu'un nouvel essai ne réglera pas (fichier refusé, plus de place…). */
    class Fatal(message: String) : IOException(message)

    /**
     * Complète [part] avec le contenu de [url]. [expected] : taille attendue si le serveur ne la donne pas.
     * [onProgress] reçoit (octets reçus, total). [checkActive] lève une exception pour interrompre.
     * Renvoie la taille totale.
     */
    fun download(url: String, part: File, expected: Long, onProgress: (Long, Long) -> Unit = { _, _ -> }, checkActive: () -> Unit = {}): Long {
        val start = part.length()
        val free = part.absoluteFile.parentFile?.usableSpace ?: Long.MAX_VALUE
        if (free < expected - start + 200_000_000L) throw Fatal("pas assez de place (il faut %.1f Go libres)".format(expected / 1e9))
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000; readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Pilote/1.0 (Android)")
            if (start > 0) setRequestProperty("Range", "bytes=$start-")
        }
        try {
            val code = conn.responseCode
            val append = code == HttpURLConnection.HTTP_PARTIAL
            when {
                code == 416 && start > 0 -> return start // déjà complet
                code == HttpURLConnection.HTTP_OK || append -> {}
                code in 400..499 -> throw Fatal("le serveur refuse le téléchargement (erreur $code)")
                else -> throw IOException("erreur du serveur ($code)")
            }
            val length = conn.getHeaderField("Content-Length")?.toLongOrNull() ?: -1L
            val total = if (length > 0) (if (append) start + length else length) else expected
            var done = if (append) start else 0L
            onProgress(done, total)
            RandomAccessFile(part, "rw").use { out ->
                if (!append) out.setLength(0)
                out.seek(done)
                conn.inputStream.use { input ->
                    val buf = ByteArray(1 shl 16)
                    var last = 0L
                    while (true) {
                        checkActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        val now = System.currentTimeMillis()
                        if (now - last > 500) { last = now; onProgress(done, total) }
                    }
                }
            }
            onProgress(done, total)
            if (done < total) throw IOException("téléchargement incomplet ($done / $total octets)")
            return total
        } finally {
            conn.disconnect()
        }
    }
}
