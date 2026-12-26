package com.discolow.echo.work

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

class RemoteFile(val url: String, val size: Long) { val name get() = url.substringAfterLast('/') }

/** Le moteur de voix, téléchargé une fois pour toutes. */
object Pack {
    // Des versions publiées qui ne changent plus : le même modèle que les voix naturelles de Conteur…
    private const val VOICE = "https://github.com/DisColow/mes-applis/releases/download/conteur-voix-1"
    // … et ce qui permet de cloner, fabriqué par le workflow « Écho, empreinte de voix ».
    private const val PRINT = "https://github.com/DisColow/mes-applis/releases/download/echo-empreinte-1"

    val FILES = listOf(
        RemoteFile("$PRINT/empreinte.onnx", 46_217_131),
        RemoteFile("$VOICE/pas.onnx", 134_037), RemoteFile("$VOICE/pas.bin", 522_047_488),
        RemoteFile("$VOICE/tete.onnx", 689), RemoteFile("$VOICE/tete.bin", 47_208_960),
        RemoteFile("$VOICE/son.onnx", 391_893), RemoteFile("$VOICE/son.bin", 249_172_608),
        RemoteFile("$VOICE/tokenizer.json", 572_140))
    val SIZE = FILES.sumOf { it.size }

    class Progress(val done: Long, val note: String? = null)
    val progress = MutableStateFlow<Progress?>(null)
    val error = MutableStateFlow<String?>(null)
    val ready = MutableStateFlow(false)

    fun dir(c: Context) = File(c.getExternalFilesDir(null) ?: c.filesDir, "moteur").apply { mkdirs() }
    /** Le graphe qui accepte un ton : livré avec l'appli, il se sert des poids téléchargés (pas.bin). */
    fun dress(c: Context) { val f = File(dir(c), "pas-ton.onnx"); val b = c.assets.open("pas-ton.onnx").use { it.readBytes() }; if (f.length() != b.size.toLong()) f.writeBytes(b) }
    fun check(c: Context) { val d = dir(c); ready.value = FILES.all { File(d, it.name).length() == it.size } }
    fun done(c: Context): Long { val d = dir(c); return FILES.sumOf { f -> File(d, f.name).let { if (it.exists()) it.length() else File(it.path + ".part").length() } } }

    fun download(c: Context) { error.value = null; c.startForegroundService(Intent(c, DownloadService::class.java).setAction(DownloadService.START)) }
    fun pause(c: Context) { c.startService(Intent(c, DownloadService::class.java).setAction(DownloadService.PAUSE)) }
    fun delete(c: Context) { Studio.release(); dir(c).deleteRecursively(); check(c) }

    fun size(b: Long) = if (b >= 1_000_000_000) "%.1f Go".format(java.util.Locale.FRANCE, b / 1e9) else "${b / 1_000_000} Mo"
}
