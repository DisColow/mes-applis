package com.discolow.sotaque.voix

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale

fun moteurCroyable(voix: List<Locale>, langue: Int) =
    voix.none { it.language in listOf("pt", "por") } && langue >= TextToSpeech.LANG_COUNTRY_AVAILABLE

enum class EtatVoix { CHARGE, PRETE, ABSENTE }

/** Ce que l'interface sait des voix. [noms] : voix du Portugal utilisables, dans un ordre stable. */
data class InfoVoix(val etat: EtatVoix = EtatVoix.CHARGE, val noms: List<String> = emptyList())

fun estDuPortugal(l: Locale?): Boolean =
    l != null && l.language in listOf("pt", "por") && l.country.uppercase() in listOf("PT", "PRT")

/**
 * La voix du Portugal, fournie par la synthèse vocale du téléphone.
 * Règle absolue : jamais de voix brésilienne à la place. Sans voix du Portugal, l'appli se tait et explique comment l'ajouter.
 */
class Voix(private val contexte: Context) {
    val info = MutableStateFlow(InfoVoix())
    /** Numéro de ce qui se dit en ce moment, ou null. */
    val enCours = MutableStateFlow<String?>(null)
    var coupees: Set<String> = emptySet()

    private val fil = Handler(Looper.getMainLooper())
    private var moteur: TextToSpeech? = null
    private var voix: List<Voice> = emptyList()
    private var attente: Pair<String, CompletableDeferred<Boolean>>? = null
    private var numero = 0
    private var essai = 0

    /** Google télécharge souvent la voix de lui-même dès qu'on la demande : on revérifie quelque temps, sans rien afficher. */
    fun ouvrir(reste: Int = 12) {
        fermer()
        if (reste == 12) info.value = InfoVoix()
        val moi = ++essai
        // Le moteur de Google a de bonnes voix du Portugal ; sinon, celui du téléphone.
        demarrer(GOOGLE, moi) { if (!it) demarrer(null, moi) { ok -> if (!ok) {
            info.value = InfoVoix(EtatVoix.ABSENTE)
            if (reste > 0) fil.postDelayed({ if (moi == essai) ouvrir(reste - 1) }, 10_000)
        } } }
    }

    private fun demarrer(paquet: String?, moi: Int, fin: (Boolean) -> Unit) {
        var t: TextToSpeech? = null
        t = TextToSpeech(contexte, { statut ->
            fil.post { // le moteur peut répondre avant que « t » soit rempli
                val m = t
                if (moi != essai || m == null) { m?.shutdown(); return@post }
                val ok = statut == TextToSpeech.SUCCESS && brancher(m)
                if (!ok) m.shutdown()
                fin(ok)
            }
        }, paquet)
    }

    private fun brancher(m: TextToSpeech): Boolean = try {
        // Demander la langue déclenche, chez Google, le téléchargement de la voix si elle manque.
        val langue = m.setLanguage(PORTUGAL)
        val toutes = m.voices ?: emptySet()
        val trouvees = toutes.filter { v ->
            estDuPortugal(v.locale) && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in (v.features ?: emptySet())
        }
        // Hors ligne d'abord ; les voix en ligne seulement s'il n'y a rien d'autre.
        // « pt-PT-language » est, chez Google, le double d'une des autres.
        val choix = trouvees.filter { !it.isNetworkConnectionRequired }.ifEmpty { trouvees }
            .let { l -> l.filter { !it.name.endsWith("-language") }.ifEmpty { l } }.sortedBy { it.name }
        // Un moteur qui ne détaille pas ses voix portugaises est cru sur parole. S'il en montre une pas encore installée
        // ou seulement une brésilienne, non : il pourrait la remplacer sans le dire.
        val seule = choix.isEmpty() && moteurCroyable(toutes.map { it.locale }, langue)
        Log.i("Sotaque", "Voix : ${choix.map { it.name }}, langue $langue, ${toutes.size} en tout")
        if (choix.isEmpty() && !seule) false else {
            voix = choix
            moteur = m
            m.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            m.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) {}
                override fun onDone(id: String) = finir(id, true)
                @Deprecated("Ancienne signature") override fun onError(id: String) = finir(id, false)
                override fun onError(id: String, code: Int) = finir(id, false)
                override fun onStop(id: String, interrupted: Boolean) = finir(id, false)
            })
            info.value = InfoVoix(EtatVoix.PRETE, choix.map { it.name })
            true
        }
    } catch (_: Exception) { false } // certains moteurs lèvent une erreur au lieu de répondre

    private fun finir(id: String, ok: Boolean) { fil.post { conclure(id, ok) } }

    private fun conclure(id: String, ok: Boolean) {
        val a = attente ?: return
        if (a.first != id) return
        attente = null
        enCours.value = null
        Log.i("Sotaque", if (ok) "Phrase dite" else "Phrase non dite")
        a.second.complete(ok)
    }

    private fun actives() = voix.filter { it.name !in coupees }.ifEmpty { voix }
    fun nombre() = actives().size.coerceAtLeast(1)

    /** Dit [texte] et attend la fin. [qui] choisit la voix : le même numéro donne toujours la même. */
    suspend fun dire(texte: String, qui: Int = 0, vitesse: Float = 1f, nom: String? = null): Boolean {
        val m = moteur ?: return false
        taire()
        val v = nom?.let { n -> voix.find { it.name == n } } ?: actives().let { if (it.isEmpty()) null else it[Math.floorMod(qui, it.size)] }
        if (v != null) m.voice = v else m.setLanguage(PORTUGAL)
        m.setSpeechRate(vitesse)
        val id = "s${++numero}"
        val fin = CompletableDeferred<Boolean>()
        attente = id to fin
        enCours.value = texte
        if (m.speak(texte, TextToSpeech.QUEUE_FLUSH, Bundle(), id) != TextToSpeech.SUCCESS) conclure(id, false)
        return try { fin.await() } finally { if (attente?.first == id) taire() }
    }

    fun taire() {
        val a = attente
        attente = null
        enCours.value = null
        moteur?.stop()
        a?.second?.complete(false)
    }

    fun fermer() { taire(); moteur?.shutdown(); moteur = null; voix = emptyList() }

    fun volumeCoupe() = contexte.getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_MUSIC) == 0

    companion object {
        const val GOOGLE = "com.google.android.tts"
        val PORTUGAL: Locale = Locale.forLanguageTag("pt-PT")

        /** Les écrans où ajouter la voix, du plus direct au plus général. */
        fun reglages() = listOf(
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(GOOGLE),
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(android.provider.Settings.ACTION_SETTINGS),
        )
    }
}
