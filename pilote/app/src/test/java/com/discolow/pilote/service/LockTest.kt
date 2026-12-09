package com.discolow.pilote.service

import android.app.KeyguardManager
import android.content.Intent
import com.discolow.pilote.overlay.Overlay
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** Pilote ne doit rien faire tant que le téléphone est verrouillé. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LockTest {
    private val ctx = RuntimeEnvironment.getApplication()
    private fun keyguard(locked: Boolean) = shadowOf(ctx.getSystemService(KeyguardManager::class.java)).setKeyguardLocked(locked)

    private fun service(): PiloteService = Robolectric.buildService(PiloteService::class.java).create().get().also {
        val m = android.accessibilityservice.AccessibilityService::class.java.getDeclaredMethod("onServiceConnected")
        m.isAccessible = true
        m.invoke(it)
    }

    private fun overlay(s: PiloteService) = PiloteService::class.java.getDeclaredField("overlay").apply { isAccessible = true }.get(s) as Overlay

    @Test fun rienQuandVerrouille() {
        keyguard(true)
        val s = service()
        s.summon(listen = true)
        s.startTask("Ouvre les messages")
        assertFalse(overlay(s).isPanelShown)
        assertFalse(s.running)
    }

    @Test fun verrouillageCacheToutEtArrete() {
        keyguard(false)
        val s = service()
        s.summon(listen = false)
        assertTrue(overlay(s).isPanelShown)
        keyguard(true)
        ctx.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
        ShadowLooper.idleMainLooper()
        assertFalse(overlay(s).isPanelShown)
        // Après déverrouillage, on peut de nouveau l'ouvrir.
        keyguard(false)
        ctx.sendBroadcast(Intent(Intent.ACTION_USER_PRESENT))
        ShadowLooper.idleMainLooper()
        s.summon(listen = false)
        assertTrue(overlay(s).isPanelShown)
    }
}
