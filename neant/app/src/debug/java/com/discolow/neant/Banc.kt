package com.discolow.neant

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Looper
import com.discolow.neant.son.ContexteShell
import com.discolow.neant.son.Politique
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.system.exitProcess

/**
 * Banc d'essai lancé dans un émulateur avec les droits du shell (voir essais/emulateur.sh) :
 * joue un son et mesure ce que reçoit un enregistreur, avec et sans Néant.
 */
@SuppressLint("PrivateApi")
object Banc {
    private var echecs = 0

    private fun verifier(nom: String, ok: Boolean, mesure: Any) {
        println("${if (ok) "OK   " else "ECHEC"} $nom (mesure : $mesure)")
        if (!ok) echecs++
    }

    private fun mesurer(p: Politique): Int {
        Thread.sleep(700)
        p.relever()
        Thread.sleep(700)
        return p.relever()
    }

    @JvmStatic
    fun main(args: Array<String>) {
        @Suppress("DEPRECATION")
        Looper.prepareMainLooper()
        val fil = Class.forName("android.app.ActivityThread").getMethod("systemMain").invoke(null)!!
        ContexteShell.installer(fil.javaClass.getMethod("getSystemContext").invoke(fil) as Context)
        thread {
            try {
                essais()
            } catch (e: Throwable) {
                e.printStackTrace(System.out)
                echecs++
            }
            println(if (echecs == 0) "BANC REUSSI" else "BANC EN ECHEC : $echecs")
            exitProcess(if (echecs == 0) 0 else 1)
        }
        Looper.loop()
    }

    private fun essais() {
        val audio = ContexteShell.contexte.getSystemService(AudioManager::class.java)
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
        val fort = 5000
        val rien = 50

        val enregistreur = Politique(versLeVide = false)
        enregistreur.demarrer()
        verifier("sans son, l'enregistreur n'entend rien", mesurer(enregistreur) .let { it < rien }, "silence")
        val note = Note()
        mesurer(enregistreur).let { verifier("témoin : l'enregistreur entend le son", it > fort, it) }

        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
        verifier("mode Simple : le volume média est coupé", audio.isStreamMute(AudioManager.STREAM_MUSIC), "muet")
        mesurer(enregistreur).let { verifier("mode Simple : l'enregistreur entend toujours", it > fort, it) }
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)

        // Néant activé pendant que l'enregistrement et le son tournent déjà.
        val vide = Politique(versLeVide = true)
        vide.demarrer()
        mesurer(vide).let { verifier("mode Néant : la sortie est avalée par le vide", it > fort, it) }
        mesurer(enregistreur).let { verifier("mode Néant : l'enregistreur entend toujours", it > fort, it) }

        // Ordre habituel : Néant d'abord, puis l'enregistreur, puis le son.
        note.arreter()
        enregistreur.arreter()
        val second = Politique(versLeVide = false)
        second.demarrer()
        val note2 = Note()
        mesurer(vide).let { verifier("Néant avant l'enregistreur : sortie avalée", it > fort, it) }
        mesurer(second).let { verifier("Néant avant l'enregistreur : il entend", it > fort, it) }

        vide.arreter()
        mesurer(second).let { verifier("Néant arrêté : l'enregistreur entend encore", it > fort, it) }
        note2.arreter()
        second.arreter()
    }

    /** Un la continu, joué comme le son d'une vidéo. */
    private class Note {
        @Volatile private var joue = true
        private val piste = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(48000).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build(),
            )
            .setBufferSizeInBytes(38400)
            .build()
        private val fil = thread {
            val bloc = ShortArray(9600) { (12000 * sin(2 * PI * 440 * (it / 2) / 48000)).toInt().toShort() }
            piste.play()
            while (joue) piste.write(bloc, 0, bloc.size)
        }

        fun arreter() {
            joue = false
            fil.join()
            piste.release()
        }
    }
}
