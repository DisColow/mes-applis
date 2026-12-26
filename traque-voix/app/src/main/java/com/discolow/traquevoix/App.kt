package com.discolow.traquevoix

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.discolow.traquevoix.data.Store
import com.discolow.traquevoix.work.Engine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    override fun onCreate() {
        super.onCreate(); Store.init(this)
        getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(
            NotificationChannel(CH_WORK, "Écoute en cours", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(CH_DONE, "Analyse terminée", NotificationManager.IMPORTANCE_DEFAULT)))
    }
    override fun onTrimMemory(level: Int) { super.onTrimMemory(level); if (level >= TRIM_MEMORY_BACKGROUND) Engine.release() }

    companion object {
        const val CH_WORK = "travail"; const val CH_DONE = "pret"
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
