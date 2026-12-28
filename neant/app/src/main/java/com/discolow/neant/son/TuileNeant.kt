package com.discolow.neant.son

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Bouton des réglages rapides : son normal / dans le néant. */
class TuileNeant : TileService() {
    private var suivi: Job? = null

    override fun onStartListening() {
        suivi?.cancel()
        suivi = CoroutineScope(Dispatchers.Main).launch {
            Etat.situation.collect { s ->
                val tuile = qsTile ?: return@collect
                tuile.state = if (s.phase == Phase.ETEINT) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
                tuile.subtitle = when {
                    s.phase == Phase.ACTIF -> "Son avalé"
                    s.phase == Phase.DEMARRAGE -> "Un instant…"
                    s.erreur != null -> "Échec : ouvre l'appli"
                    else -> "Son normal"
                }
                tuile.updateTile()
            }
        }
    }

    override fun onStopListening() {
        suivi?.cancel()
    }

    override fun onClick() = NeantService.basculer(this)
}
