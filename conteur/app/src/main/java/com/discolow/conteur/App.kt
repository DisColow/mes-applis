package com.discolow.conteur

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.discolow.conteur.data.Library
import com.discolow.conteur.data.Settings
import com.discolow.conteur.text.Lexicon

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        app = this
        settings = Settings(this)
        Library.init(this)
        getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(
            NotificationChannel(CH_SCAN, "Lecture des vidéos et des PDF", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(CH_DONE, "Pages prêtes", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CH_DOWNLOAD, "Téléchargements", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(CH_PLAY, "Lecture à voix haute", NotificationManager.IMPORTANCE_LOW)))
    }

    companion object {
        const val CH_SCAN = "scan"; const val CH_DONE = "done"; const val CH_DOWNLOAD = "download"; const val CH_PLAY = "play"
        lateinit var app: App private set
        lateinit var settings: Settings private set

        private val lexicons = HashMap<String, Lexicon>()
        /** Le dictionnaire de la langue (chargé une fois, environ une seconde). */
        @Synchronized fun lexicon(context: Context, lang: String): Lexicon {
            val l = if (lang == "en") "en" else "fr"
            return lexicons.getOrPut(l) { Lexicon.load(context.assets.open("$l.dicz"), l) }
        }
    }
}
