package com.discolow.pilote.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class MemoryTest {
    private fun file() = File(Files.createTempDirectory("mem").toFile(), "lecons.json")

    @Test fun ajouteSansDoublonEtGarde() {
        val f = file()
        val m = Memory(f)
        assertTrue(m.add("Paramètres", "Le mode avion est dans Connexion et partage, pas dans Wi-Fi", now = 1))
        assertFalse(m.add("paramètres", "le mode avion est dans connexion et partage, pas dans wi-fi.", now = 2))
        assertFalse(m.add("", "court"))
        // Relu depuis le fichier par une autre instance (l'appli et le service).
        assertEquals(1, Memory(f).all().size)
    }

    @Test fun leconsUtilesSelonLAppliEtLObjectif() {
        val m = Memory(file())
        m.add("WhatsApp", "Le bouton Envoyer n'apparaît qu'après avoir écrit le message", now = 1)
        m.add("Horloge", "Les alarmes sont dans l'onglet Alarmes en bas", now = 2)
        m.add("", "Fermer les fenêtres de publicité avec la croix en haut à droite", now = 3)
        // À l'écran : WhatsApp → sa leçon d'abord, puis la générale ; pas celle de l'Horloge.
        val onWhatsApp = m.relevant("Écris à Marie", "WhatsApp", "com.whatsapp").map { it.app }
        assertEquals(listOf("WhatsApp", ""), onWhatsApp)
        // Sur l'accueil, l'appli citée dans l'objectif compte aussi.
        val fromGoal = m.relevant("Mets un réveil dans l'horloge à 7 h", "Accueil", "com.mi.android.globallauncher").map { it.app }
        assertEquals(listOf("Horloge", ""), fromGoal)
    }

    @Test fun oublieDAbordLesMoinsUtiles() {
        val m = Memory(file(), max = 2)
        m.add("A", "Leçon numéro un pour l'appli A", now = 1)
        m.add("B", "Leçon numéro deux pour l'appli B", now = 2)
        m.markUsed(m.all().filter { it.app == "A" })
        m.add("C", "Leçon numéro trois pour l'appli C", now = 3)
        assertEquals(listOf("A", "C"), m.all().map { it.app })
        m.remove(m.all().first())
        assertEquals(listOf("C"), m.all().map { it.app })
        m.clear()
        assertTrue(m.all().isEmpty())
    }

    @Test fun lectureDesLeconsDeLIA() {
        val parsed = Memory.parse("""
            Voici :
            1. Paramètres | Le mode avion se trouve dans « Connexion et partage »
            - général | Après une publicité, attendre qu'elle se ferme avant de toucher
            WhatsApp | court
        """.trimIndent())
        assertEquals(listOf("Paramètres" to "Le mode avion se trouve dans « Connexion et partage »",
            "" to "Après une publicité, attendre qu'elle se ferme avant de toucher"), parsed)
        assertTrue(Memory.parse("AUCUNE").isEmpty())
    }

    @Test fun leconDicteeParLUtilisateur() {
        assertEquals("Mon WhatsApp est le WhatsApp Business", Memory.userLesson("Retiens que mon WhatsApp est le WhatsApp Business"))
        assertEquals("Pour Marie, prendre Marie Dupont", Memory.userLesson("n'oublie pas : pour Marie, prendre Marie Dupont"))
        assertNull(Memory.userLesson("Envoie un message à Marie"))
    }
}
