package com.discolow.pilote.debug

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File

/** Donne accès en lecture à un journal, le temps de le partager (mail, Drive, messagerie…). */
class JournalProvider : ContentProvider() {
    override fun onCreate() = true

    private fun file(uri: Uri): File {
        val dir = File(context!!.filesDir, DIR)
        val f = File(dir, uri.lastPathSegment ?: throw IllegalArgumentException())
        require(f.canonicalFile.parentFile == dir.canonicalFile && f.exists()) { "journal inconnu" }
        return f
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
        ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.MODE_READ_ONLY)

    override fun getType(uri: Uri) = "text/plain"

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor {
        val f = file(uri)
        return MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)).apply { addRow(arrayOf<Any>("pilote_${f.name}", f.length())) }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0

    companion object {
        const val DIR = "journaux"
        const val AUTHORITY = "com.discolow.pilote.journaux"
        fun uri(f: File): Uri = Uri.parse("content://$AUTHORITY/${f.name}")
    }
}
