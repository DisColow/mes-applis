package com.discolow.neant.son

import android.content.Context
import android.os.Binder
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
        // L'appel vient de l'appli : sans ça, Android vérifie ses droits à elle, pas ceux du shell.
        val appelant = Binder.clearCallingIdentity()
        return try {
            vide = Politique(versLeVide = true).apply { demarrer() }
            null
        } catch (e: Throwable) {
            Log.e("Neant", "Redirection impossible", e)
            val cause = (e as? InvocationTargetException)?.targetException ?: e
            cause.message ?: cause.javaClass.simpleName
        } finally {
            Binder.restoreCallingIdentity(appelant)
        }
    }

    override fun destroy() {
        runCatching { vide?.arreter() }
        exitProcess(0)
    }
}
