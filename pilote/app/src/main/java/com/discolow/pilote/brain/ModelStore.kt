package com.discolow.pilote.brain

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import com.discolow.pilote.Settings
import java.io.File

/** Téléchargement et emplacement des modèles d'IA locale (plusieurs Go, dans le stockage de l'appli). */
object ModelStore {

    fun dir(context: Context): File = File(context.getExternalFilesDir(null) ?: context.filesDir, "models").apply { mkdirs() }

    fun file(context: Context, m: Settings.LocalModel) = File(dir(context), m.file)

    enum class Status { ABSENT, DOWNLOADING, READY, FAILED }
    class Progress(val status: Status, val done: Long, val total: Long)

    private fun prefs(context: Context) = context.getSharedPreferences("models", Context.MODE_PRIVATE)

    fun progress(context: Context, m: Settings.LocalModel): Progress {
        val f = file(context, m)
        val id = prefs(context).getLong(m.id, -1L)
        if (id >= 0) {
            val dm = context.getSystemService(DownloadManager::class.java)
            dm.query(DownloadManager.Query().setFilterById(id))?.use { c ->
                if (c.moveToFirst()) {
                    val st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)).takeIf { it > 0 } ?: m.sizeBytes
                    return when (st) {
                        DownloadManager.STATUS_SUCCESSFUL -> { prefs(context).edit().remove(m.id).apply(); Progress(Status.READY, total, total) }
                        DownloadManager.STATUS_FAILED -> Progress(Status.FAILED, done, total)
                        else -> Progress(Status.DOWNLOADING, done, total)
                    }
                }
            }
            prefs(context).edit().remove(m.id).apply()
        }
        return if (f.exists() && f.length() > m.sizeBytes * 9 / 10) Progress(Status.READY, f.length(), f.length())
        else Progress(Status.ABSENT, 0, m.sizeBytes)
    }

    fun download(context: Context, m: Settings.LocalModel) {
        val f = file(context, m)
        if (f.exists()) f.delete()
        val req = DownloadManager.Request(Uri.parse(m.url))
            .setTitle("Pilote : ${m.name}")
            .setDescription("Modèle d'IA locale (${m.note})")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationUri(Uri.fromFile(f))
            .setAllowedOverMetered(true)
        val id = context.getSystemService(DownloadManager::class.java).enqueue(req)
        prefs(context).edit().putLong(m.id, id).apply()
    }

    fun delete(context: Context, m: Settings.LocalModel) {
        val id = prefs(context).getLong(m.id, -1L)
        if (id >= 0) context.getSystemService(DownloadManager::class.java).remove(id)
        prefs(context).edit().remove(m.id).apply()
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
