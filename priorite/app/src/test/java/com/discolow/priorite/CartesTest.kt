package com.discolow.priorite

import com.discolow.priorite.donnees.Carre
import com.discolow.priorite.donnees.Cartes
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
class CartesTest {
    @get:Rule val dossier = TemporaryFolder()
    private val reponses = HashMap<String, Pair<Int, String>>()
    private val serveur = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1")).also { s ->
        thread(isDaemon = true) {
            try {
                while (true) s.accept().use { repondre(it) }
            } catch (_: SocketException) {
                // fermé à la fin du test
            }
        }
    }
    private val carre = Carre.de(47.39, 0.69)
    private val bonne = """{"version":0.6,"elements":[{"type":"node","id":1,"lat":47.39,"lon":0.69},
        {"type":"node","id":2,"lat":47.391,"lon":0.69},
        {"type":"way","id":5,"nodes":[1,2],"tags":{"highway":"residential","name":"Rue Été"}}]}"""

    @After fun fermer() = serveur.close()

    private fun repondre(prise: java.net.Socket) {
        val entree = prise.getInputStream().bufferedReader()
        val chemin = entree.readLine().split(' ')[1]
        var taille = 0
        while (true) {
            val l = entree.readLine()
            if (l.isEmpty()) break
            if (l.startsWith("Content-Length:", true)) taille = l.substringAfter(':').trim().toInt()
        }
        repeat(taille) { entree.read() }
        val (code, corps) = reponses.getValue(chemin)
        val o = corps.toByteArray()
        prise.getOutputStream().apply {
            write("HTTP/1.1 $code X\r\nContent-Length: ${o.size}\r\nConnection: close\r\n\r\n".toByteArray() + o)
            flush()
        }
    }

    private fun adresse(chemin: String, code: Int, corps: String): String {
        reponses[chemin] = code to corps
        return "http://127.0.0.1:${serveur.localPort}$chemin"
    }

    @Test fun passeAuServeurSuivantPuisGardeLaCarte() = runBlocking {
        val c = Cartes(dossier.root, listOf(adresse("/a", 504, "occupé"), adresse("/b", 200, bonne)))
        assertEquals("Rue Été", c.telecharger(carre).voies.single().nom)
        assertEquals(2, Cartes(dossier.root, emptyList()).lire(carre)!!.noeuds.size)
    }

    /** Overpass répond 200 même quand il a manqué de temps : cette carte trouée ne doit pas être gardée. */
    @Test fun refuseUneCarteIncomplete() {
        val trouee = """{"elements":[],"remark":"runtime error: Query timed out"}"""
        for ((i, corps) in listOf(trouee, bonne.dropLast(30), "<html>", "{}").withIndex()) {
            val c = Cartes(dossier.root, listOf(adresse("/x$i", 200, corps)))
            assertThrows(corps, IOException::class.java) { runBlocking { c.telecharger(carre) } }
            assertFalse(c.present(carre))
            assertNull(c.lire(carre))
            assertTrue(dossier.root.listFiles()!!.isEmpty())
        }
    }

    @Test fun carresVoisins() {
        val l = Carre.autour(47.391, 0.689)
        assertEquals(9, l.toSet().size)
        assertEquals(carre, l.first())
        assertTrue(Cartes.requete(carre).contains("[bbox:47.3800,0.6800,47.4000,0.7000]"))
    }
}
