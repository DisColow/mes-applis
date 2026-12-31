package com.discolow.sotaque.donnees

import android.content.Context
import android.util.AtomicFile
import com.discolow.sotaque.coeur.Contenu
import com.discolow.sotaque.coeur.Etat
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.util.concurrent.Executors

/** Garde les progrès dans un seul fichier, écrit d'un bloc : une coupure ne l'abîme pas. */
class Coffre private constructor(contexte: Context) {
    private val fichier = File(contexte.filesDir, "progres.json")
    private val atomique = AtomicFile(fichier)
    private val ecrivain = Executors.newSingleThreadExecutor()
    val etat = MutableStateFlow(lire())

    private fun lire(): Etat = try {
        Etat.lire(atomique.readFully().decodeToString())
    } catch (_: java.io.FileNotFoundException) { Etat()
    } catch (_: org.json.JSONException) {
        // Fichier illisible : on le met de côté au lieu de l'écraser.
        fichier.copyTo(File(fichier.path + ".abime"), overwrite = true)
        Etat()
    }

    fun changer(f: (Etat) -> Etat) {
        val e = f(etat.value)
        if (e == etat.value) return
        etat.value = e
        ecrivain.execute {
            val sortie = atomique.startWrite()
            try { sortie.write(e.ecrire().toByteArray()); atomique.finishWrite(sortie) }
            catch (_: java.io.IOException) { atomique.failWrite(sortie) }
        }
    }

    companion object {
        @Volatile private var seul: Coffre? = null
        fun de(c: Context) = seul ?: synchronized(this) { seul ?: Coffre(c.applicationContext).also { seul = it } }
        @Volatile private var lecons: Contenu? = null
        fun contenu(c: Context) = lecons ?: synchronized(this) {
            lecons ?: Contenu.lire { nom -> c.assets.open(nom).bufferedReader().use { it.readText() } }.also { lecons = it }
        }
    }
}
