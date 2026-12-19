package com.discolow.jeveux

import android.app.Application
import androidx.work.Configuration
import com.discolow.jeveux.data.AppDatabase
import com.discolow.jeveux.data.Content
import com.discolow.jeveux.data.Repo
import com.discolow.jeveux.data.SettingsRepository
import com.discolow.jeveux.notif.Notifs

/** WorkManager s'initialise à la demande (Configuration.Provider), ce qui marche aussi dans les tests. */
class JeVeuxApp : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration get() = Configuration.Builder().build()

    val repo: Repo by lazy {
        Repo(this, AppDatabase.get(this), SettingsRepository(this), Content.load(this))
    }

    override fun onCreate() {
        super.onCreate()
        Notifs.createChannels(this)
    }
}

val android.content.Context.repo: Repo get() = (applicationContext as JeVeuxApp).repo
