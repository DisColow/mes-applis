package com.discolow.jeveux.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object Biometric {
    private const val AUTH = BIOMETRIC_STRONG or BIOMETRIC_WEAK

    enum class State { OK, NONE_ENROLLED, UNAVAILABLE }

    fun state(context: Context): State = when (BiometricManager.from(context).canAuthenticate(AUTH)) {
        BiometricManager.BIOMETRIC_SUCCESS -> State.OK
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> State.NONE_ENROLLED
        else -> State.UNAVAILABLE
    }

    /** Affiche la demande d'empreinte. « Code de secours » ferme la fenêtre et passe au code. */
    fun prompt(activity: FragmentActivity, onSuccess: () -> Unit, onFallback: () -> Unit) {
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onFallback()
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Je veux")
            .setSubtitle("Pose ton doigt pour ouvrir")
            .setNegativeButtonText("Code de secours")
            .setAllowedAuthenticators(AUTH)
            .build()
        prompt.authenticate(info)
    }
}
