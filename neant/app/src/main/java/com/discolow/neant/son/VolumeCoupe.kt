package com.discolow.neant.son

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager

/**
 * Mode Simple. On rend le flux « Média » muet plutôt que de mettre son volume à 0 : ça vaut pour
 * toutes les sorties (haut-parleur, casque, Bluetooth) et Android garde les volumes d'avant.
 */
class VolumeCoupe(private val contexte: Context) {
    private val audio = contexte.getSystemService(AudioManager::class.java)
    private val reglages = Reglages(contexte)
    private var ecoute: BroadcastReceiver? = null

    fun couper(): Boolean {
        if (!audio.isStreamMute(AudioManager.STREAM_MUSIC)) {
            reglages.volumeCoupeParNous = true
            muet()
            if (!audio.isStreamMute(AudioManager.STREAM_MUSIC)) {
                reglages.volumeCoupeParNous = false
                return false
            }
        }
        // Une touche de volume rend le son : on le recoupe tant que Néant est actif.
        ecoute = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                if (!audio.isStreamMute(AudioManager.STREAM_MUSIC)) {
                    reglages.volumeCoupeParNous = true
                    muet()
                }
            }
        }.also {
            val filtre = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
            filtre.addAction("android.media.STREAM_MUTE_CHANGED_ACTION")
            contexte.registerReceiver(it, filtre, Context.RECEIVER_NOT_EXPORTED)
        }
        return true
    }

    fun rendre() {
        ecoute?.let { contexte.unregisterReceiver(it) }
        ecoute = null
        if (reglages.volumeCoupeParNous) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            reglages.volumeCoupeParNous = false
        }
    }

    private fun muet() = audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
}
