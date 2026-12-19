package com.discolow.jeveux.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner

/** L'appli se reverrouille quand elle reste plus de 30 secondes en arrière-plan. */
object LockState : DefaultLifecycleObserver {
    var unlocked by mutableStateOf(false)
    private var leftAt = 0L
    private const val GRACE_MS = 30_000L
    /** Vrai pendant qu'on choisit un fichier de sauvegarde : pas de reverrouillage au retour. */
    var pickingFile = false

    fun install() = ProcessLifecycleOwner.get().lifecycle.addObserver(this)

    override fun onStop(owner: LifecycleOwner) { leftAt = System.currentTimeMillis() }

    override fun onStart(owner: LifecycleOwner) {
        if (!pickingFile && leftAt > 0 && System.currentTimeMillis() - leftAt > GRACE_MS) unlocked = false
        pickingFile = false
    }
}
