package com.discolow.neant.son

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Dérivation du son des autres applis, par les classes cachées `android.media.audiopolicy`
 * (même méthode que scrcpy). Ne marche que dans un processus du shell (uid 2000), qui a la
 * permission MODIFY_AUDIO_ROUTING : voir [ServiceVide].
 *
 * - [versLeVide] = true : le son quitte la vraie sortie et n'arrive qu'ici (LOOP_BACK).
 * - [versLeVide] = false : une simple copie, comme un enregistreur d'écran (LOOP_BACK_RENDER).
 *
 * Android sert les copies indépendamment de la sortie principale : un enregistreur reçoit
 * donc toujours le son, même quand la sortie principale est le vide.
 */
@SuppressLint("PrivateApi", "SoonBlockedPrivateApi", "DiscouragedPrivateApi")
class Politique(private val versLeVide: Boolean) {
    private val classePolitique = Class.forName("android.media.audiopolicy.AudioPolicy")
    private var politique: Any? = null
    private var micro: AudioRecord? = null
    private var lecteur: Thread? = null

    @Volatile private var actif = false
    @Volatile private var crete = 0

    /** Le son le plus fort reçu depuis le dernier appel (0 à 32767). */
    fun relever(): Int = crete.also { crete = 0 }

    fun demarrer() {
        try {
            val source = creer()
            micro = source
            source.startRecording()
            check(source.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "la capture ne démarre pas" }
            actif = true
            // Il faut vider le tuyau en continu, sinon les applis se bloquent. Rien n'est gardé.
            lecteur = thread(name = "vide") {
                val tampon = ShortArray(4096)
                while (actif) {
                    val lus = source.read(tampon, 0, tampon.size)
                    if (lus < 0) break
                    var max = crete
                    for (i in 0 until lus) max = maxOf(max, abs(tampon[i].toInt()))
                    crete = minOf(max, Short.MAX_VALUE.toInt())
                }
            }
        } catch (e: Throwable) {
            arreter()
            throw e
        }
    }

    fun arreter() {
        actif = false
        // On rend d'abord la vraie sortie aux applis, puis on ferme le tuyau.
        politique?.let {
            AudioManager::class.java
                .getDeclaredMethod("unregisterAudioPolicyAsyncStatic", classePolitique)
                .apply { isAccessible = true }
                .invoke(null, it)
        }
        politique = null
        runCatching { micro?.stop() }
        lecteur?.join(1000)
        lecteur = null
        micro?.release()
        micro = null
    }

    private fun creer(): AudioRecord {
        val classeRegle = Class.forName("android.media.audiopolicy.AudioMixingRule")
        val classeRegleB = Class.forName("android.media.audiopolicy.AudioMixingRule\$Builder")
        val regleB = classeRegleB.getConstructor().newInstance()
        classeRegleB.getMethod("setTargetMixRole", Int::class.java)
            .invoke(regleB, classeRegle.getField("MIX_ROLE_PLAYERS").getInt(null))
        val parUsage = classeRegle.getField("RULE_MATCH_ATTRIBUTE_USAGE").getInt(null)
        val ajouter = classeRegleB.getMethod("addMixRule", Int::class.java, Any::class.java)
        for (usage in USAGES) {
            ajouter.invoke(regleB, parUsage, AudioAttributes.Builder().setUsage(usage).build())
        }
        val regle = classeRegleB.getMethod("build").invoke(regleB)

        val classeMix = Class.forName("android.media.audiopolicy.AudioMix")
        val classeMixB = Class.forName("android.media.audiopolicy.AudioMix\$Builder")
        val mixB = classeMixB.getConstructor(classeRegle).newInstance(regle)
        classeMixB.getMethod("setFormat", AudioFormat::class.java).invoke(
            mixB,
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(48000)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .build(),
        )
        val trajet = if (versLeVide) "ROUTE_FLAG_LOOP_BACK" else "ROUTE_FLAG_LOOP_BACK_RENDER"
        classeMixB.getMethod("setRouteFlags", Int::class.java)
            .invoke(mixB, classeMix.getField(trajet).getInt(null))
        val mix = classeMixB.getMethod("build").invoke(mixB)

        val classePolitiqueB = Class.forName("android.media.audiopolicy.AudioPolicy\$Builder")
        val politiqueB = classePolitiqueB.getConstructor(android.content.Context::class.java)
            .newInstance(ContexteShell.contexte)
        classePolitiqueB.getMethod("addMix", classeMix).invoke(politiqueB, mix)
        val nouvelle = classePolitiqueB.getMethod("build").invoke(politiqueB)!!

        val resultat = AudioManager::class.java
            .getDeclaredMethod("registerAudioPolicyStatic", classePolitique)
            .apply { isAccessible = true }
            .invoke(null, nouvelle) as Int
        check(resultat == 0) { "Android a refusé la redirection (code $resultat)" }
        politique = nouvelle

        return classePolitique.getMethod("createAudioRecordSink", classeMix)
            .invoke(nouvelle, mix) as? AudioRecord ?: error("capture indisponible")
    }

    companion object {
        /**
         * Le même périmètre que le volume « Média ». Les alarmes, la sonnerie, les notifications
         * et les appels n'y sont pas, exprès : ils continuent de s'entendre.
         */
        val USAGES = intArrayOf(
            AudioAttributes.USAGE_MEDIA,
            AudioAttributes.USAGE_GAME,
            AudioAttributes.USAGE_UNKNOWN,
            AudioAttributes.USAGE_ASSISTANT,
            AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE,
        )
    }
}
