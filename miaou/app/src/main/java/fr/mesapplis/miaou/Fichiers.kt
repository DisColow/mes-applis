package fr.mesapplis.miaou

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File

/**
 * Donne accès au dernier son traduit (miaou.wav) à l'appli choisie pour le partager
 * (messagerie, mail…), et seulement à elle, le temps du partage.
 */
class Fichiers : ContentProvider() {
    companion object {
        const val AUTORITE = "fr.mesapplis.miaou.fichiers"
        const val NOM = "miaou.wav"
        fun fichier(ctx: Context) = File(File(ctx.cacheDir, "partage").apply { mkdirs() }, NOM)
        fun uri(): Uri = Uri.parse("content://$AUTORITE/$NOM")
    }

    override fun onCreate() = true

    override fun getType(uri: Uri) = "audio/wav"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
        ParcelFileDescriptor.open(fichier(context!!), ParcelFileDescriptor.MODE_READ_ONLY)

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor {
        val cols = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val f = fichier(context!!)
        return MatrixCursor(cols, 1).apply {
            addRow(cols.map { if (it == OpenableColumns.SIZE) f.length() else if (it == OpenableColumns.DISPLAY_NAME) NOM else null })
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
}
