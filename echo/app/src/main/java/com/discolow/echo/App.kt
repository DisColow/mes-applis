package com.discolow.echo

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.discolow.echo.data.Settings
import com.discolow.echo.data.Store
import com.discolow.echo.work.Pack
import com.discolow.echo.work.Studio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        settings = Settings(this)
        Store.init(this); Pack.check(this)
        getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(
            NotificationChannel(CH_WORK, "Travail en cours", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(CH_DONE, "C'est prêt", NotificationManager.IMPORTANCE_DEFAULT)))
    }
    override fun onTrimMemory(level: Int) { super.onTrimMemory(level); if (level >= TRIM_MEMORY_BACKGROUND && Studio.job.value == null) Studio.release() }

    companion object {
        const val CH_WORK = "travail"; const val CH_DONE = "pret"
        lateinit var settings: Settings private set
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
