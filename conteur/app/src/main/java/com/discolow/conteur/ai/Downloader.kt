package com.discolow.conteur.ai

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL

/** Téléchargement HTTP qui reprend là où il s'était arrêté, dans un fichier « .part ». */
object Downloader {
    /** Erreur qu'un nouvel essai ne réglera pas. */
    class Fatal(message: String) : IOException(message)

    fun fetch(url: String, target: File, size: Long, onBytes: (Long) -> Unit, active: () -> Unit) {
        if (target.exists() && target.length() == size) { onBytes(size); return }
        val part = File(target.path + ".part")
        if (part.length() > size) part.delete()
        val start = part.length()
        if (start < size) {
            val free = target.absoluteFile.parentFile?.usableSpace ?: Long.MAX_VALUE
            if (free < size - start + 150_000_000L) throw Fatal("pas assez de place : il faut %.1f Go libres".format(java.util.Locale.FRANCE, (size - start) / 1e9 + 0.2))
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000; readTimeout = 60_000
                setRequestProperty("User-Agent", "Conteur/1.0 (Android)")
                if (start > 0) setRequestProperty("Range", "bytes=$start-")
            }
            try {
                val code = conn.responseCode
                val append = code == HttpURLConnection.HTTP_PARTIAL
                when {
                    code == HttpURLConnection.HTTP_OK || append -> {}
                    code == 429 || code >= 500 -> throw IOException("serveur occupé ($code)")
                    else -> throw Fatal("le serveur refuse le téléchargement (erreur $code)")
                }
                var done = if (append) start else 0L
                RandomAccessFile(part, "rw").use { out ->
                    if (!append) out.setLength(0)
                    out.seek(done)
                    conn.inputStream.use { input ->
                        val buf = ByteArray(1 shl 16)
                        while (true) {
                            active()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n); done += n
                            onBytes(done)
                        }
                    }
                }
            } finally { conn.disconnect() }
        }
        if (part.length() < size) throw IOException("téléchargement incomplet")
        if (part.length() != size) { part.delete(); throw IOException("fichier inattendu") }
        if (!part.renameTo(target)) throw Fatal("impossible d'enregistrer le fichier")
    }
}
