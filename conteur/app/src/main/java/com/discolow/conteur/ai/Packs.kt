package com.discolow.conteur.ai

import android.content.Context
import android.content.Intent
import com.discolow.conteur.tts.VoiceBank
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

class RemoteFile(val url: String, val name: String, val size: Long)

/** Quelque chose à télécharger une fois pour toutes : les voix, ou un modèle d'IA. */
class Pack(val id: String, val name: String, val about: String, val files: List<RemoteFile>) {
    val size = files.sumOf { it.size }
}

object Packs {
    // Versions figées (identifiant de commit) : le fichier téléchargé est toujours celui qui a été testé.
    private const val VOICES_URL = "https://huggingface.co/csukuangfj2/sherpa-onnx-supertonic-3-tts-int8-2026-05-11/resolve/cca5a0e6c96e1d2c720986bf7e75fcc81dee3ae4"
    private const val HF = "https://huggingface.co/litert-community"

    val VOICES = Pack("voix", "Voix légères", "30 voix hors ligne, prêtes tout de suite, qui fatiguent peu la batterie.", listOf(
        RemoteFile("$VOICES_URL/duration_predictor.int8.onnx", "duration_predictor.onnx", 3_700_147),
        RemoteFile("$VOICES_URL/text_encoder.int8.onnx", "text_encoder.onnx", 36_416_150),
        RemoteFile("$VOICES_URL/vector_estimator.int8.onnx", "vector_estimator.onnx", 78_400_833),
        RemoteFile("$VOICES_URL/vocoder.int8.onnx", "vocoder.onnx", 25_991_073),
        RemoteFile("$VOICES_URL/tts.json", "tts.json", 8_253),
        RemoteFile("$VOICES_URL/unicode_indexer.bin", "unicode_indexer.bin", 262_144),
        RemoteFile("$VOICES_URL/voice.bin", "voice.bin", 517_168)))

    // Fabriqués à partir de ZONOS3-Mini par le workflow « Conteur, voix naturelles ».
    private const val NATURAL_URL = "https://github.com/DisColow/mes-applis/releases/download/conteur-voix-1"
    val NATURAL = Pack("naturelles", "Voix naturelles", "30 voix d'IA, à l'intonation plus vivante. Conseillées sur un téléphone récent (6 Go de mémoire ou plus) ; la première phrase met quelques secondes à venir.", listOf(
        RemoteFile("$NATURAL_URL/pas.onnx", "pas.onnx", 134_037),
        RemoteFile("$NATURAL_URL/pas.bin", "pas.bin", 522_047_488),
        RemoteFile("$NATURAL_URL/tete.onnx", "tete.onnx", 689),
        RemoteFile("$NATURAL_URL/tete.bin", "tete.bin", 47_208_960),
        RemoteFile("$NATURAL_URL/son.onnx", "son.onnx", 391_893),
        RemoteFile("$NATURAL_URL/son.bin", "son.bin", 249_172_608),
        RemoteFile("$NATURAL_URL/tokenizer.json", "tokenizer.json", 572_140)))

    val E2B = Pack("e2b", "Gemma 4 E2B", "Le plus rapide. Conseillé pour la plupart des téléphones (6 Go de mémoire ou plus).", listOf(
        RemoteFile("$HF/gemma-4-E2B-it-litert-lm/resolve/c6a1202a829ddd234650c1adaebfa7215c935c8b/gemma-4-E2B-it.litertlm", "gemma-4-E2B-it.litertlm", 2_481_831_936)))
    val E4B = Pack("e4b", "Gemma 4 E4B", "Plus fin pour deviner qui parle, mais plus lent. Pour les téléphones avec 12 Go de mémoire.", listOf(
        RemoteFile("$HF/gemma-4-E4B-it-litert-lm/resolve/b36a48015f01c40eb6f973fc4dd3b7e67d1f734e/gemma-4-E4B-it.litertlm", "gemma-4-E4B-it.litertlm", 3_486_040_064)))

    val MODELS = listOf(E2B, E4B)
    val ALL = MODELS + VOICES + NATURAL
    fun byId(id: String?) = ALL.firstOrNull { it.id == id }

    fun dir(c: Context, p: Pack) = File(File(c.getExternalFilesDir(null) ?: c.filesDir, "modeles"), p.id).apply { mkdirs() }

    /** Change à chaque téléchargement ou suppression, pour rafraîchir l'écran. */
    val version = MutableStateFlow(0)

    class Progress(val pack: String, val done: Long, val total: Long, val note: String? = null)
    val progress = MutableStateFlow<Progress?>(null)
    val error = MutableStateFlow<Pair<String, String>?>(null)

    fun ready(c: Context, p: Pack) = File(dir(c, p), "ok").exists() && p.files.all { File(dir(c, p), it.name).exists() }
    fun done(c: Context, p: Pack) = p.files.sumOf { f -> File(dir(c, p), f.name).let { if (it.exists()) it.length() else File(dir(c, p), f.name + ".part").length() } }

    fun finish(c: Context, p: Pack) {
        if (p === VOICES) VoiceBank.build(File(dir(c, p), "voice.bin"), File(dir(c, p), "voix30.bin"))
        File(dir(c, p), "ok").writeText("ok")
        version.value++
    }

    fun download(c: Context, p: Pack) {
        error.value = null
        c.startForegroundService(Intent(c, DownloadService::class.java).setAction(DownloadService.START).putExtra("pack", p.id))
    }
    fun pause(c: Context) { c.startService(Intent(c, DownloadService::class.java).setAction(DownloadService.PAUSE)) }

    fun delete(c: Context, p: Pack) {
        dir(c, p).deleteRecursively()
        if (p in MODELS) LocalAi.release()
        version.value++
    }

    /** Le modèle à utiliser : celui choisi, sinon un autre déjà téléchargé. */
    fun chosen(c: Context, chosen: String): Pack? = MODELS.sortedByDescending { it.id == chosen }.firstOrNull { ready(c, it) }
    fun model(c: Context, chosen: String): File? = chosen(c, chosen)?.let { File(dir(c, it), it.files[0].name) }
}
