package com.discolow.pilote.service

import android.accessibilityservice.AccessibilityService
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.discolow.pilote.ui.MainActivity

/** Tuile des réglages rapides : ouvre le panneau de Pilote et écoute. */
class PiloteTile : TileService() {

    override fun onStartListening() {
        qsTile?.apply {
            state = if (PiloteService.instance != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            subtitle = if (PiloteService.instance != null) "Parler" else "À activer"
            updateTile()
        }
    }

    override fun onClick() {
        // Depuis l'écran de verrouillage : il faut d'abord déverrouiller le téléphone.
        if (isLocked) unlockAndRun { open() } else open()
    }

    private fun open() {
        val svc = PiloteService.instance
        if (svc != null) {
            svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            svc.mainExecutor.execute { svc.summon(listen = true) }
        } else {
            val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
            } else {
                @Suppress("DEPRECATION") startActivityAndCollapse(intent)
            }
        }
    }
}
