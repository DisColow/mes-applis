package com.discolow.defile.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.discolow.defile.ui.MainActivity

/** Tuile des réglages rapides : met Défile en marche ou en pause d'un geste. */
class ToggleTile : TileService() {

    override fun onStartListening() = refresh()

    override fun onClick() {
        if (!Journal.running) {
            // Service d'accessibilité pas encore activé : on ouvre l'appli qui explique comment faire.
            val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
            return
        }
        val prefs = Prefs(this)
        prefs.enabled = !prefs.enabled
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val on = Journal.running && Prefs(this).enabled
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = when {
                !Journal.running -> "À activer"
                on -> "En marche"
                else -> "En pause"
            }
        }
        tile.updateTile()
    }
}
