package com.discolow.neant.son

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.discolow.neant.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

enum class EtatShizuku { ABSENT, ARRETE, A_AUTORISER, PRET }

/** Mode Néant : fait tourner [ServiceVide] avec les droits du shell. */
class LienShizuku(contexte: Context, private val perdu: () -> Unit) {
    private val args = Shizuku.UserServiceArgs(ComponentName(contexte.packageName, ServiceVide::class.java.name))
        .daemon(false) // meurt avec l'appli : le son revient tout seul
        .processNameSuffix("vide")
        .version(BuildConfig.VERSION_CODE)
    private val arrivee = CompletableDeferred<IBinder>()
    private var lie = false

    private val connexion = object : ServiceConnection {
        override fun onServiceConnected(nom: ComponentName, binder: IBinder) {
            arrivee.complete(binder)
        }

        override fun onServiceDisconnected(nom: ComponentName) {
            if (lie) perdu()
        }
    }

    /** Renvoie null si le son part bien dans le vide. */
    suspend fun ouvrir(contexte: Context): Erreur? {
        // Appli tout juste réveillée (bouton rapide) : Shizuku met un instant à se présenter.
        withTimeoutOrNull(2500) { while (!Shizuku.pingBinder()) delay(50) }
        when (etat(contexte)) {
            EtatShizuku.ABSENT, EtatShizuku.ARRETE -> return Erreur(Probleme.SHIZUKU_ARRETE)
            EtatShizuku.A_AUTORISER -> return Erreur(Probleme.SHIZUKU_A_AUTORISER)
            EtatShizuku.PRET -> {}
        }
        return try {
            lie = true
            Shizuku.bindUserService(args, connexion)
            val binder = withTimeoutOrNull(15_000) { arrivee.await() }
                ?: return Erreur(Probleme.REDIRECTION_REFUSEE, "Shizuku n'a pas répondu")
            withContext(Dispatchers.IO) { IVide.Stub.asInterface(binder).demarrer() }
                ?.let { Erreur(Probleme.REDIRECTION_REFUSEE, it) }
        } catch (e: android.os.RemoteException) {
            Erreur(Probleme.REDIRECTION_REFUSEE, e.message)
        } catch (e: RuntimeException) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Erreur(Probleme.REDIRECTION_REFUSEE, e.message)
        }
    }

    fun fermer() {
        if (!lie) return
        lie = false
        // « true » arrête le processus : la redirection disparaît avec lui.
        runCatching { Shizuku.unbindUserService(args, connexion, true) }
    }

    companion object {
        const val PAQUET = "moe.shizuku.privileged.api"

        fun etat(contexte: Context): EtatShizuku = when {
            Shizuku.pingBinder() -> {
                val accorde = runCatching {
                    !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                }.getOrDefault(false)
                if (accorde) EtatShizuku.PRET else EtatShizuku.A_AUTORISER
            }
            contexte.packageManager.getLaunchIntentForPackage(PAQUET) != null -> EtatShizuku.ARRETE
            else -> EtatShizuku.ABSENT
        }
    }
}
