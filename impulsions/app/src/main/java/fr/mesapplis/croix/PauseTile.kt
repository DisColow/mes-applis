package fr.mesapplis.croix

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService

/** Tuile « Pause » des réglages rapides : la Pause à un geste, même téléphone verrouillé. */
class PauseTile : TileService() {
    override fun onTileAdded() { super.onTileAdded(); Store(this).tileAdded = true }
    override fun onTileRemoved() { super.onTileRemoved(); Store(this).tileAdded = false }
    override fun onStartListening() { super.onStartListening(); Store(this).tileAdded = true }

    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, PauseActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 60, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
