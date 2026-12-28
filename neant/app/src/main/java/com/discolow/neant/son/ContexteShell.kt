package com.discolow.neant.son

import android.annotation.SuppressLint
import android.app.Application
import android.content.AttributionSource
import android.content.Context
import android.content.ContextWrapper
import android.os.Process
import android.system.Os

/**
 * Android vérifie que l'appli qui capture le son correspond bien à l'utilisateur du processus.
 * Dans le processus du shell, on se présente donc comme « com.android.shell », pas comme Néant.
 */
@SuppressLint("PrivateApi", "DiscouragedPrivateApi", "StaticFieldLeak")
object ContexteShell {
    lateinit var contexte: Context
        private set

    fun installer(base: Context) {
        // Shizuku lancé en root : on redevient le shell, qui a exactement les droits qu'il faut.
        if (Process.myUid() == 0) {
            Os.setgid(Process.SHELL_UID)
            Os.setuid(Process.SHELL_UID)
        }
        contexte = Shell(base)
        val appli = Application()
        ContextWrapper::class.java.getDeclaredMethod("attachBaseContext", Context::class.java)
            .apply { isAccessible = true }
            .invoke(appli, contexte)
        val classe = Class.forName("android.app.ActivityThread")
        val fil = classe.getMethod("currentActivityThread").invoke(null)
        classe.getDeclaredField("mInitialApplication").apply { isAccessible = true }.set(fil, appli)
    }

    private class Shell(base: Context) : ContextWrapper(base) {
        override fun getPackageName() = "com.android.shell"
        override fun getOpPackageName() = "com.android.shell"
        override fun getApplicationContext(): Context = this
        override fun getAttributionSource(): AttributionSource =
            AttributionSource.Builder(Process.SHELL_UID).setPackageName("com.android.shell").build()
    }
}
