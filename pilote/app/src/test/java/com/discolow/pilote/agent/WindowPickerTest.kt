package com.discolow.pilote.agent

import com.discolow.pilote.agent.WindowPicker.Type
import com.discolow.pilote.agent.WindowPicker.Win
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pilote ne doit jamais se voir lui-même. */
class WindowPickerTest {
    private val own = "com.discolow.pilote"

    @Test fun ignoreLePanneauLaBulleEtLeLisere() {
        val c = WindowPicker.pick(listOf(
            Win(Type.OVERLAY, own),             // liseré
            Win(Type.OVERLAY, own),             // panneau
            Win(Type.APP, "com.whatsapp", active = true, focused = true),
            Win(Type.SYSTEM, "com.android.systemui"),
        ), own)
        assertEquals(listOf(2, 3), c.indices)
    }

    @Test fun panneauActifApresSaisie() {
        // Après avoir tapé la demande, c'est le panneau de Pilote qui est actif : on lit l'appli juste dessous.
        val c = WindowPicker.pick(listOf(
            Win(Type.OVERLAY, own, active = true, focused = true),
            Win(Type.KEYBOARD, "com.google.android.inputmethod.latin"),
            Win(Type.APP, "com.whatsapp"),
            Win(Type.APP, "com.miui.home"),
        ), own)
        assertEquals(listOf(2), c.indices)
        assertFalse("le clavier est celui de Pilote", c.keyboardOpen)
    }

    @Test fun clavierDeLAppli() {
        val c = WindowPicker.pick(listOf(
            Win(Type.KEYBOARD, "com.google.android.inputmethod.latin"),
            Win(Type.APP, "com.whatsapp", active = true, focused = true),
        ), own)
        assertTrue(c.keyboardOpen)
        assertEquals(listOf(1), c.indices)
    }

    @Test fun ecranDeDicteeDePiloteIgnore() {
        // L'écran de dictée transparent (une activité de Pilote) ne doit pas masquer l'appli.
        val c = WindowPicker.pick(listOf(
            Win(Type.APP, own, active = true, focused = true),
            Win(Type.APP, "com.android.settings"),
        ), own)
        assertEquals(listOf(1), c.indices)
    }

    @Test fun rienALire() {
        assertTrue(WindowPicker.pick(listOf(Win(Type.OVERLAY, own)), own).indices.isEmpty())
    }
}
