package com.discolow.pilote.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppMatcherTest {
    private val apps = listOf(
        AppMatcher.App("WhatsApp", "com.whatsapp"),
        AppMatcher.App("Paramètres", "com.android.settings"),
        AppMatcher.App("Messages", "com.google.android.apps.messaging"),
        AppMatcher.App("Google Maps", "com.google.android.apps.maps"),
        AppMatcher.App("Appareil photo", "com.android.camera"),
        AppMatcher.App("Gmail", "com.google.android.gm"),
        AppMatcher.App("YouTube Music", "com.google.android.apps.youtube.music"),
        AppMatcher.App("YouTube", "com.google.android.youtube"),
    )

    private fun best(q: String) = AppMatcher.best(q, apps)?.label

    @Test fun nomExactSansCasse() = assertEquals("WhatsApp", best("whatsapp"))
    @Test fun accents() = assertEquals("Paramètres", best("parametres"))
    @Test fun anglais() = assertEquals("Paramètres", best("Settings"))
    @Test fun sms() = assertEquals("Messages", best("SMS"))
    @Test fun motDuNom() = assertEquals("Google Maps", best("maps"))
    @Test fun camera() = assertEquals("Appareil photo", best("caméra"))
    @Test fun faute() = assertEquals("WhatsApp", best("whatsap"))
    @Test fun exactAvantPrefixe() = assertEquals("YouTube", best("YouTube"))
    @Test fun inconnue() = assertNull(best("Snapchat"))
}
