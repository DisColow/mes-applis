package com.discolow.echo.work

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.discolow.echo.data.Lang
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Traduction dans le téléphone (ML Kit). Chaque langue se télécharge à sa première utilisation, environ 30 Mo. */
object Translate {
    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c -> addOnSuccessListener { c.resume(it) }; addOnFailureListener { c.resumeWithException(it) }; addOnCanceledListener { c.cancel() } }

    suspend fun run(text: String, from: Lang, to: Lang): String {
        val a = TranslateLanguage.fromLanguageTag(from.code); val b = TranslateLanguage.fromLanguageTag(to.code)
        if (a == null || b == null) throw IllegalStateException("pas de traduction du ${from.name.lowercase()} vers le ${to.name.lowercase()}")
        val t = Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(a).setTargetLanguage(b).build())
        try {
            try { t.downloadModelIfNeeded(DownloadConditions.Builder().build()).await() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { throw IllegalStateException("la langue « ${to.name} » n'a pas pu être téléchargée. Vérifie la connexion internet.", e) }
            // Ligne par ligne : les retours à la ligne sont gardés.
            return text.split('\n').map { if (it.isBlank()) "" else t.translate(it).await() }.joinToString("\n")
        } finally { t.close() }
    }
}
