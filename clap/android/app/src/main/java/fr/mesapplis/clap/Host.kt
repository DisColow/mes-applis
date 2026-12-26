package fr.mesapplis.clap

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.webkit.MimeTypeMap
import org.opencv.android.OpenCVLoader
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.dnn.Dnn
import org.opencv.dnn.Net
import org.opencv.imgproc.Imgproc
import org.opencv.objdetect.FaceDetectorYN
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Ce que le Python de Clap demande à Android (appelé depuis Python avec Chaquopy, toujours
 * depuis un fil de travail, jamais depuis le fil de l'interface).
 */
object Host {
    const val PICK = 41
    private const val TAG = "ClapHost"

    @Volatile
    var activity: MainActivity? = null

    /** Contexte de l'appli (reste valable quand l'écran de Clap est fermé). */
    @Volatile
    var app: Context? = null

    /** Clap est à l'écran (pas de notification « terminé » dans ce cas). */
    @Volatile
    var visible = false
    private val main = Handler(Looper.getMainLooper())
    private val ctx: Context get() = activity?.applicationContext ?: app ?: error("Clap n'est pas ouvert")

    // --- travaux en arrière-plan (notification de progression) ---------------------------------
    @JvmStatic
    fun workProgress(kind: String, title: String, text: String, frac: Double) =
        WorkService.progress(ctx, kind, title, text, frac)

    @JvmStatic
    fun workActive(): Boolean = WorkService.active()

    /** Travail interrompu au lancement précédent (rempli une fois par processus, au démarrage). */
    @Volatile
    var interrupted: String = ""

    @Volatile
    var interruptedReason: String = ""

    /** Au premier démarrage du processus : un travail était-il en cours quand Clap a été fermé ? */
    fun checkInterrupted(c: Context) {
        val prefs = c.getSharedPreferences("travaux", Context.MODE_PRIVATE)
        val was = prefs.getString("en_cours", "") ?: ""
        prefs.edit().putString("en_cours", "").commit()
        if (was.isEmpty()) return
        interrupted = was
        interruptedReason = try {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val am = c.getSystemService(android.app.ActivityManager::class.java)
                am.getHistoricalProcessExitReasons(c.packageName, 0, 1).firstOrNull()?.let { e ->
                    val why = when (e.reason) {
                        android.app.ApplicationExitInfo.REASON_LOW_MEMORY -> "le téléphone manquait de mémoire"
                        android.app.ApplicationExitInfo.REASON_SIGNALED -> "le système l'a arrêté (souvent le gestionnaire de batterie du fabricant)"
                        android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "trop de calcul en arrière-plan selon Android"
                        android.app.ApplicationExitInfo.REASON_USER_REQUESTED -> "Clap a été fermé (applis récentes, nettoyage ou réglages)"
                        android.app.ApplicationExitInfo.REASON_USER_STOPPED -> "Clap a été arrêté de force"
                        android.app.ApplicationExitInfo.REASON_CRASH, android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> "Clap a planté"
                        android.app.ApplicationExitInfo.REASON_ANR -> "Clap ne répondait plus"
                        else -> "raison n° ${e.reason}"
                    }
                    if (e.description.isNullOrBlank()) why else "$why — ${e.description}"
                } ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
        Log.w(TAG, "travail interrompu : $was ($interruptedReason)")
    }

    /** JSON : travail interrompu, raison, optimisation de batterie, fabricant. */
    @JvmStatic
    fun backgroundStatus(): String {
        val c = ctx
        val pm = c.getSystemService(android.os.PowerManager::class.java)
        return org.json.JSONObject()
            .put("interrompu", interrupted)
            .put("raison", interruptedReason)
            .put("batterie_libre", pm.isIgnoringBatteryOptimizations(c.packageName))
            .put("fabricant", android.os.Build.MANUFACTURER ?: "")
            .toString()
    }

    /**
     * Ouvre le bon réglage pour laisser Clap travailler en arrière-plan : d'abord la demande
     * « ne pas optimiser la batterie », puis chez Xiaomi / Huawei / Oppo… la page « démarrage
     * automatique », sinon la fiche de l'appli dans les réglages.
     */
    @JvmStatic
    fun openBackgroundSettings() {
        val act = activity ?: return
        val pm = act.getSystemService(android.os.PowerManager::class.java)
        val pkg = Uri.parse("package:" + act.packageName)
        val tries = mutableListOf<Intent>()
        if (!pm.isIgnoringBatteryOptimizations(act.packageName)) {
            tries.add(Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg))
        }
        val brand = (android.os.Build.MANUFACTURER ?: "").lowercase(Locale.ROOT)
        val auto = mapOf(
            "xiaomi" to listOf("com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            "redmi" to listOf("com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            "poco" to listOf("com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            "huawei" to listOf("com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            "honor" to listOf("com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            "oppo" to listOf("com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            "vivo" to listOf("com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
        )
        auto[brand]?.forEach { (p, cls) -> tries.add(Intent().setClassName(p, cls)) }
        tries.add(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg))
        main.post {
            for (i in tries) {
                try {
                    act.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    return@post
                } catch (e: Exception) {
                    Log.w(TAG, "réglage indisponible : $i", e)
                }
            }
        }
    }

    @JvmStatic
    fun workDone(kind: String, title: String, text: String, ok: Boolean) =
        WorkService.done(ctx, kind, title, text, ok)

    // --- choisir des fichiers -----------------------------------------------------------------
    private val pickLock = Any()
    private var pickLatch: CountDownLatch? = null
    private var picked: List<Uri> = emptyList()

    /**
     * Ouvre le sélecteur de fichiers d'Android et attend le choix.
     * kind : "media" (plusieurs vidéos, photos, sons), "media1" (un seul), "projet" (.clap).
     * Renvoie des chemins de fichiers lisibles par FFmpeg.
     */
    @JvmStatic
    fun pickFiles(kind: String): Array<String> {
        val act = activity ?: return emptyArray()
        synchronized(pickLock) {
            val latch = CountDownLatch(1)
            pickLatch = latch
            picked = emptyList()
            main.post {
                val tries = if (kind == "photos") photosIntents() else {
                    val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    i.type = "*/*"
                    if (kind != "projet") i.putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("video/*", "image/*", "audio/*"))
                    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, kind == "media")
                    listOf(i)
                }
                val ok = tries.any { i ->
                    try {
                        @Suppress("DEPRECATION")
                        act.startActivityForResult(i, PICK)
                        true
                    } catch (e: Exception) {  // Google Photos absent : on essaie le suivant
                        Log.w(TAG, "sélecteur ${i.action} ${i.`package`}", e)
                        false
                    }
                }
                if (!ok) latch.countDown()
            }
            latch.await()
            val list = picked
            val out = list.mapIndexedNotNull { k, uri ->
                // Copier une vidéo de Google Photos (parfois à télécharger) peut être long : progression.
                if (kind == "photos") WorkService.progress(act.applicationContext, "import", "Import depuis Google Photos",
                    "Élément ${k + 1} sur ${list.size}…", k.toDouble() / list.size)
                toPath(act, uri, kind)
            }
            if (kind == "photos" && list.isNotEmpty()) WorkService.done(act.applicationContext, "import", "", "", true)
            return if (kind == "projet") out.filter { it.endsWith(".clap", true) }.toTypedArray() else out.toTypedArray()
        }
    }

    /**
     * Import depuis Google Photos : l'appli Google Photos elle-même (albums, photos et vidéos
     * sauvegardées dans le cloud), sinon le sélecteur de photos d'Android (qui montre aussi
     * Google Photos quand il est réglé comme appli multimédia cloud).
     */
    private fun photosIntents(): List<Intent> {
        val gp = Intent(Intent.ACTION_GET_CONTENT).setPackage("com.google.android.apps.photos")
            .setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("video/*", "image/*"))
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        // Sélecteur de photos d'Android 13+ (photos et vidéos) ; avant, le sélecteur de fichiers.
        val picker = if (android.os.Build.VERSION.SDK_INT >= 33)
            Intent("android.provider.action.PICK_IMAGES").putExtra("android.provider.extra.PICK_IMAGES_MAX", 100)
        else Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("video/*", "image/*"))
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        return listOf(gp, picker)
    }

    fun onPicked(data: Intent?) {
        val uris = mutableListOf<Uri>()
        data?.clipData?.let { c -> for (k in 0 until c.itemCount) uris.add(c.getItemAt(k).uri) }
        if (uris.isEmpty()) data?.data?.let { uris.add(it) }
        picked = uris
        pickLatch?.countDown()
    }

    /** Chemin du fichier sur le téléphone ; à défaut (fichier d'une autre appli…), une copie. */
    fun toPath(c: Context, uri: Uri, kind: String): String? {
        realPath(c, uri)?.let { if (File(it).canRead()) return it }
        return try {
            val name = displayName(c, uri) ?: ("fichier-" + System.currentTimeMillis())
            val dir = File(c.filesDir, if (kind == "projet") "clap/projets-ouverts" else "clap/importes").apply { mkdirs() }
            val f = unique(File(dir, name.replace('/', '-')))
            c.contentResolver.openInputStream(uri)!!.use { inp -> f.outputStream().use { inp.copyTo(it, 1 shl 20) } }
            f.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "copie de $uri", e)
            null
        }
    }

    private fun realPath(c: Context, uri: Uri): String? = try {
        if (uri.scheme == "file") {
            uri.path
        } else if (DocumentsContract.isDocumentUri(c, uri)) {
            val id = DocumentsContract.getDocumentId(uri)
            when (uri.authority) {
                "com.android.externalstorage.documents" -> {
                    val parts = id.split(":", limit = 2)
                    if (parts.size < 2) null
                    else if (parts[0].equals("primary", true)) "${Environment.getExternalStorageDirectory()}/${parts[1]}"
                    else "/storage/${parts[0]}/${parts[1]}"
                }
                "com.android.providers.media.documents" -> {
                    val parts = id.split(":")
                    val base = when (parts[0]) {
                        "video" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        "image" -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        "audio" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                        else -> MediaStore.Files.getContentUri("external")
                    }
                    dataColumn(c, ContentUris.withAppendedId(base, parts[1].toLong()))
                }
                "com.android.providers.downloads.documents" -> when {
                    id.startsWith("raw:") -> id.removePrefix("raw:")
                    id.startsWith("msf:") -> dataColumn(c, ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), id.removePrefix("msf:").toLong()))
                    else -> null
                }
                else -> null
            }
        } else if (uri.authority == "media" || uri.authority?.endsWith(".photopicker") == true) {
            dataColumn(c, uri)
        } else if (uri.authority?.startsWith("com.google.android.apps.photos") == true) {
            // Élément déjà sur le téléphone : l'adresse contient « content://media/… » (encodée).
            uri.pathSegments.firstOrNull { it.startsWith("content://media/") }?.let { dataColumn(c, Uri.parse(it)) }
        } else null
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun dataColumn(c: Context, uri: Uri): String? =
        c.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { cur: Cursor ->
            if (cur.moveToFirst()) cur.getString(0) else null
        }

    private fun displayName(c: Context, uri: Uri): String? =
        c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
            if (cur.moveToFirst()) cur.getString(0) else null
        }

    private fun unique(f: File): File {
        if (!f.exists()) return f
        val stem = f.nameWithoutExtension
        val ext = if (f.extension.isEmpty()) "" else "." + f.extension
        for (n in 2..9999) {
            val g = File(f.parentFile, "$stem ($n)$ext")
            if (!g.exists()) return g
        }
        return f
    }

    // --- dossiers publics, galerie, partage ----------------------------------------------------
    /** Films/Clap (vidéos), Musique/Clap (sons) ou Documents/Clap (projets). */
    @JvmStatic
    fun publicDir(kind: String): String {
        val type = when (kind) {
            "videos" -> Environment.DIRECTORY_MOVIES
            "musique" -> Environment.DIRECTORY_MUSIC
            else -> Environment.DIRECTORY_DOCUMENTS
        }
        @Suppress("DEPRECATION")
        val d = File(Environment.getExternalStoragePublicDirectory(type), "Clap")
        d.mkdirs()
        if (d.isDirectory && d.canWrite()) return d.absolutePath
        // Accès refusé : dossier de l'appli (visible dans Android/data depuis un ordinateur).
        return File(ctx.getExternalFilesDir(type), "Clap").apply { mkdirs() }.absolutePath
    }

    private val scanned = ConcurrentHashMap<String, Uri>()

    /** Fait apparaître un fichier dans la galerie / le lecteur de musique. Renvoie son adresse. */
    @JvmStatic
    fun scanFile(path: String): String? {
        val latch = CountDownLatch(1)
        MediaScannerConnection.scanFile(ctx, arrayOf(path), null) { p, uri ->
            if (uri != null) scanned[p] = uri
            latch.countDown()
        }
        latch.await(5, TimeUnit.SECONDS)
        return scanned[path]?.toString()
    }

    private fun mime(path: String): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(File(path).extension.lowercase()) ?: "*/*"

    private fun uriOf(path: String): Uri? = scanned[path] ?: scanFile(path)?.let { Uri.parse(it) }

    @JvmStatic
    fun openFile(path: String) {
        val uri = uriOf(path) ?: return
        val act = activity ?: return
        main.post {
            runCatching {
                act.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime(path))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            }
        }
    }

    @JvmStatic
    fun share(path: String) {
        val uri = uriOf(path) ?: return
        val act = activity ?: return
        main.post {
            val send = Intent(Intent.ACTION_SEND).setType(mime(path)).putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            runCatching { act.startActivity(Intent.createChooser(send, "Partager")) }
        }
    }

    // --- voix du téléphone (mode fun, hors ligne) -----------------------------------------------
    /** Lit le texte avec la synthèse vocale d'Android et l'enregistre en WAV. */
    @JvmStatic
    fun speak(text: String, out: String, gender: String, rate: Double, pitch: Double): Boolean {
        val ready = CountDownLatch(1)
        var ok = false
        var tts: TextToSpeech? = null
        main.post {
            tts = TextToSpeech(ctx) { status ->
                ok = status == TextToSpeech.SUCCESS
                ready.countDown()
            }
        }
        if (!ready.await(15, TimeUnit.SECONDS) || !ok) return false
        val t = tts ?: return false
        try {
            t.language = Locale.FRANCE
            val voices = runCatching { t.voices?.toList() }.getOrNull().orEmpty()
                .filter { it.locale.language == "fr" && !it.isNetworkConnectionRequired &&
                    !(it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) ?: false) }
            // Voix de Google : fra et frc sont des femmes, frb et frd des hommes.
            val male = listOf("frb", "frd", "male", "homme")
            val female = listOf("fra", "frc", "female", "femme")
            val wanted = if (gender == "homme") male else female
            val v = voices.firstOrNull { vo -> wanted.any { vo.name.contains(it, true) } && !vo.name.contains("female", true).and(gender == "homme") }
                ?: voices.firstOrNull { it.locale.country == "FR" } ?: voices.firstOrNull()
            if (v != null) t.voice = v
            val foundGender = v != null && wanted.any { v.name.contains(it, true) }
            // Pas de voix d'homme sur ce téléphone : une voix plus grave fait l'affaire.
            t.setPitch((pitch * if (gender == "homme" && !foundGender) 0.78 else 1.0).toFloat())
            t.setSpeechRate(rate.toFloat())
            val done = CountDownLatch(1)
            t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) = done.countDown()
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) = done.countDown()
                override fun onError(id: String?, code: Int) = done.countDown()
            })
            val f = File(out)
            f.parentFile?.mkdirs()
            if (t.synthesizeToFile(text, Bundle(), f, "clap") != TextToSpeech.SUCCESS) return false
            done.await(180, TimeUnit.SECONDS)
            return f.length() > 1000
        } finally {
            main.post { t.shutdown() }
        }
    }

    // --- vision : OpenCV (mêmes modèles que sur Windows) ---------------------------------------
    @Volatile
    private var cvReady = false

    private fun cv() {
        if (!cvReady) cvReady = OpenCVLoader.initLocal()
        if (!cvReady) error("OpenCV ne se charge pas.")
    }

    /** Détecteur de visages YuNet pour des images BGR de w×h. */
    @JvmStatic
    fun faceDetector(model: String, w: Int, h: Int): FaceDet {
        cv()
        return FaceDet(model, w, h)
    }

    /** Détourage U²-Net pour des images BGR de w×h. */
    @JvmStatic
    fun segmenter(model: String, w: Int, h: Int): Segmenter {
        cv()
        return Segmenter(model, w, h)
    }

    class FaceDet(model: String, private val w: Int, private val h: Int) {
        private val det = FaceDetectorYN.create(model, "", Size(w.toDouble(), h.toDouble()), 0.55f, 0.3f, 5000)
        private val img = Mat(h, w, CvType.CV_8UC3)
        private val faces = Mat()
        private val row = FloatArray(15)

        /** [x, y, w, h, score] × nombre de visages, en pixels. */
        fun detect(buf: ByteArray): FloatArray {
            img.put(0, 0, buf)
            det.detect(img, faces)
            val n = if (faces.empty()) 0 else faces.rows()
            val out = FloatArray(n * 5)
            for (i in 0 until n) {
                faces.get(i, 0, row)
                out[i * 5] = row[0]; out[i * 5 + 1] = row[1]; out[i * 5 + 2] = row[2]; out[i * 5 + 3] = row[3]
                out[i * 5 + 4] = row[14]
            }
            return out
        }
    }

    class Segmenter(model: String, private val w: Int, private val h: Int) {
        private val net: Net = Dnn.readNetFromONNX(model)
        private val img = Mat(h, w, CvType.CV_8UC3)
        private val small = Mat()
        private val f = Mat()
        private val m = Mat(320, 320, CvType.CV_8UC1)
        private val big = Mat()

        /** Masque gris w×h (255 = sujet gardé), comme detour._predict sur Windows. */
        fun segment(buf: ByteArray): ByteArray {
            img.put(0, 0, buf)
            Imgproc.resize(img, small, Size(320.0, 320.0), 0.0, 0.0, Imgproc.INTER_LINEAR)
            Imgproc.cvtColor(small, small, Imgproc.COLOR_BGR2RGB)
            small.convertTo(f, CvType.CV_32FC3, 1.0 / 255.0)
            Core.subtract(f, Scalar(0.485, 0.456, 0.406), f)
            Core.divide(f, Scalar(0.229, 0.224, 0.225), f)
            net.setInput(Dnn.blobFromImage(f))
            val out = net.forward()
            val p = FloatArray(out.total().toInt())
            out.get(IntArray(out.dims()), p)
            var lo = Float.MAX_VALUE
            var hi = -Float.MAX_VALUE
            for (v in p) { if (v < lo) lo = v; if (v > hi) hi = v }
            val k = 255f / (hi - lo + 1e-8f)
            val bytes = ByteArray(320 * 320)
            for (i in bytes.indices) bytes[i] = ((p[i] - lo) * k).toInt().coerceIn(0, 255).toByte()
            m.put(0, 0, bytes)
            Imgproc.resize(m, big, Size(w.toDouble(), h.toDouble()), 0.0, 0.0, Imgproc.INTER_LINEAR)
            val res = ByteArray(w * h)
            big.get(0, 0, res)
            return res
        }
    }
}
