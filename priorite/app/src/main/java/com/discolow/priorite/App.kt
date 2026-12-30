package com.discolow.priorite

import android.app.Application
import com.discolow.priorite.donnees.Cartes
import com.discolow.priorite.donnees.Memoire
import com.discolow.priorite.donnees.Preparation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

class App : Application() {
    val memoire by lazy { Memoire(this) }
    val cartes by lazy { Cartes(File(filesDir, "cartes")) }
    val preparation by lazy { Preparation(cartes, CoroutineScope(SupervisorJob() + Dispatchers.Default)) }
}
