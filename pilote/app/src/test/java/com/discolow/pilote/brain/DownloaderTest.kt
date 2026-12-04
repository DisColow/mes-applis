package com.discolow.pilote.brain

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread
import kotlin.random.Random

/** Le téléchargement du modèle, contre un petit serveur local : redirection, coupure, reprise. */
class DownloaderTest {

    private val data = Random(1).nextBytes(3_000_000)
    private lateinit var server: ServerSocket
    private var cutAfter = Int.MAX_VALUE
    private var supportRange = true
    private val ranges = ArrayList<String?>()
    private lateinit var dir: File

    /** Mini serveur HTTP (le JDK d'Android n'a pas com.sun.net.httpserver). */
    @Before fun start() {
        dir = createTempDirectory()
        server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val sock = try { server.accept() } catch (_: IOException) { break }
                sock.use { handle(it) }
            }
        }
    }

    private fun handle(sock: Socket) {
        val input = sock.getInputStream().bufferedReader()
        val path = input.readLine()?.split(' ')?.getOrNull(1) ?: return
        var range: String? = null
        while (true) {
            val line = input.readLine() ?: break
            if (line.isEmpty()) break
            if (line.lowercase().startsWith("range:")) range = line.substringAfter(':').trim()
        }
        val out = sock.getOutputStream()
        fun head(status: String, vararg h: String) = out.write(("HTTP/1.1 $status\r\n" + h.joinToString("") { "$it\r\n" } + "Connection: close\r\n\r\n").toByteArray())
        when (path) {
            // Comme Hugging Face : l'adresse publique redirige vers le CDN.
            "/resolve" -> head("302 Found", "Location: /cdn", "Content-Length: 0")
            "/absent" -> head("404 Not Found", "Content-Length: 0")
            "/cdn" -> {
                ranges.add(range)
                val from = if (supportRange && range != null) range.removePrefix("bytes=").removeSuffix("-").toInt() else 0
                val body = data.copyOfRange(from, data.size)
                head(if (from > 0) "206 Partial Content" else "200 OK", "Content-Length: ${body.size}")
                // Coupure de réseau simulée : la connexion se ferme au milieu.
                val n = minOf(body.size, cutAfter)
                if (n < body.size) cutAfter = Int.MAX_VALUE
                out.write(body, 0, n)
            }
        }
        out.flush()
    }

    @After fun stop() { server.close(); dir.deleteRecursively() }

    private fun url(path: String) = "http://127.0.0.1:${server.localPort}$path"
    private fun createTempDirectory() = kotlin.io.path.createTempDirectory("pilote").toFile()

    @Test fun completAvecRedirection() {
        val part = File(dir, "m.part")
        val total = Downloader.download(url("/resolve"), part, 1)
        assertEquals(data.size.toLong(), total)
        assertArrayEquals(data, part.readBytes())
    }

    @Test fun repriseApresCoupure() {
        val part = File(dir, "m.part")
        cutAfter = 1_000_000
        try { Downloader.download(url("/resolve"), part, 1); fail("la coupure aurait dû interrompre") } catch (_: IOException) {}
        assertTrue("début gardé : ${part.length()}", part.length() in 1..2_999_999)
        Downloader.download(url("/resolve"), part, 1)
        assertArrayEquals(data, part.readBytes())
        // Le second essai ne redemande que la fin du fichier.
        assertTrue(ranges.toString(), ranges[1]!!.startsWith("bytes=") && ranges[1] != "bytes=0-")
    }

    @Test fun serveurSansRangeRepartDeZero() {
        val part = File(dir, "m.part")
        part.writeBytes(ByteArray(500) { 7 })
        supportRange = false
        Downloader.download(url("/resolve"), part, 1)
        assertArrayEquals(data, part.readBytes())
    }

    @Test(expected = Downloader.Fatal::class) fun fichierAbsent() {
        Downloader.download(url("/absent"), File(dir, "x.part"), 1)
    }

    @Test(expected = Downloader.Fatal::class) fun pasAssezDePlace() {
        Downloader.download(url("/resolve"), File(dir, "x.part"), Long.MAX_VALUE / 2)
    }
}
