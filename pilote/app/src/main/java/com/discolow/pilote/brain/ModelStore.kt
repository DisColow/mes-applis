package com.discolow.pilote.brain

import android.content.Context
import android.content.Intent
import com.discolow.pilote.Settings
import java.io.File

/**
 * Emplacement et état des modèles d'IA locale (plusieurs Go, dans le stockage de l'appli).
 * Le téléchargement est fait par Pilote lui-même ([ModelDownloadService]) : le gestionnaire de téléchargements
 * du téléphone (remplacé par celui de HyperOS sur Xiaomi) bloque ou met en pause les très gros fichiers.
 */
object ModelStore {

    fun dir(context: Context): File = File(context.getExternalFilesDir(null) ?: context.filesDir, "models").apply { mkdirs() }

    fun file(context: Context, m: Settings.LocalModel) = File(dir(context), m.file)
    fun partFile(context: Context, m: Settings.LocalModel) = File(dir(context), m.file + ".part")

    enum class Status { ABSENT, DOWNLOADING, PAUSED, READY, FAILED }
    class Progress(val status: Status, val done: Long, val total: Long, val error: String? = null)

    /** Erreur du dernier téléchargement, gardée jusqu'au prochain essai. */
    private fun prefs(context: Context) = context.getSharedPreferences("models", Context.MODE_PRIVATE)
    fun setError(context: Context, m: Settings.LocalModel, error: String?) =
        prefs(context).edit().apply { if (error == null) remove("err_" + m.id) else putString("err_" + m.id, error) }.apply()

    fun progress(context: Context, m: Settings.LocalModel): Progress {
        ModelDownloadService.current(m.id)?.let { return Progress(Status.DOWNLOADING, it.done, it.total) }
        val f = file(context, m)
        if (f.exists() && f.length() > m.sizeBytes * 9 / 10) return Progress(Status.READY, f.length(), f.length())
        val part = partFile(context, m)
        val error = prefs(context).getString("err_" + m.id, null)
        if (error != null) return Progress(Status.FAILED, part.length(), m.sizeBytes, error)
        if (part.exists() && part.length() > 0) return Progress(Status.PAUSED, part.length(), m.sizeBytes)
        return Progress(Status.ABSENT, 0, m.sizeBytes)
    }

    fun download(context: Context, m: Settings.LocalModel) {
        setError(context, m, null)
        context.startForegroundService(Intent(context, ModelDownloadService::class.java)
            .setAction(ModelDownloadService.ACTION_START).putExtra(ModelDownloadService.EXTRA_MODEL, m.id))
    }

    fun cancel(context: Context, m: Settings.LocalModel) {
        if (ModelDownloadService.current(m.id) != null) {
            context.startService(Intent(context, ModelDownloadService::class.java)
                .setAction(ModelDownloadService.ACTION_CANCEL).putExtra(ModelDownloadService.EXTRA_MODEL, m.id))
        }
    }

    fun delete(context: Context, m: Settings.LocalModel) {
        cancel(context, m)
        setError(context, m, null)
        partFile(context, m).delete()
        file(context, m).delete()
        LocalBrain.release()
    }

    /** Le modèle à utiliser : celui importé à la main, sinon celui choisi, sinon n'importe quel modèle téléchargé. */
    fun activeModel(context: Context, settings: Settings): File? {
        settings.importedModelPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }?.let { return it }
        val chosen = Settings.LOCAL_MODELS.firstOrNull { it.id == settings.localModel }
        val order = listOfNotNull(chosen) + Settings.LOCAL_MODELS.filter { it != chosen }
        return order.firstOrNull { progress(context, it).status == Status.READY }?.let { file(context, it) }
    }
}
