package com.discolow.pilote.voice

import android.app.Activity
import android.os.Bundle
import com.discolow.pilote.service.PiloteService

/**
 * Écran de dictée transparent, utilisé seulement si le téléphone refuse le micro au service en arrière-plan :
 * une appli au premier plan a toujours le droit d'écouter. Il se ferme dès que la phrase est reconnue.
 */
class VoiceActivity : Activity() {
    private var voice: Voice? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val v = Voice(this); voice = v
        v.listen(object : Voice.Listener {
            override fun onPartial(text: String) { PiloteService.instance?.onVoicePartial(text) }
            override fun onFinal(text: String) { PiloteService.instance?.onVoiceFinal(text) }
            override fun onError(message: String, needsForeground: Boolean) { PiloteService.instance?.onVoiceError(message) }
            override fun onEnd() { finish() }
        })
    }

    override fun onDestroy() { voice?.destroy(); super.onDestroy() }
}
