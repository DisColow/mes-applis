package com.discolow.neant.son

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import java.lang.reflect.InvocationTargetException
import kotlin.system.exitProcess

/**
 * Tourne dans un processus à part, lancé par Shizuku avec les droits du shell.
 * Si ce processus meurt (ou l'appli avec lui), Android retire la redirection tout seul :
 * le son ne peut pas rester coincé dans le vide.
 */
@Keep
class ServiceVide @Keep constructor(contexte: Context) : IVide.Stub() {
    private var vide: Politique? = null

    init {
        ContexteShell.installer(contexte)
    }

    @Synchronized
    override fun demarrer(): String? {
        if (vide != null) return null
        return try {
            vide = Politique(versLeVide = true).apply { demarrer() }
            null
        } catch (e: Throwable) {
            Log.e("Neant", "Redirection impossible", e)
            val cause = (e as? InvocationTargetException)?.targetException ?: e
            cause.message ?: cause.javaClass.simpleName
        }
    }

    override fun destroy() {
        runCatching { vide?.arreter() }
        exitProcess(0)
    }
}
