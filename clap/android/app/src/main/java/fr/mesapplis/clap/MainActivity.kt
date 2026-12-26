package fr.mesapplis.clap

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowInsets
import android.view.WindowManager
import android.webkit.ConsoleMessage
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import kotlin.concurrent.thread

/**
 * Clap : l'interface de montage (la même page HTML que sur Windows) dans une WebView.
 *
 * Au lancement, Python (Chaquopy) démarre le serveur local de Clap (clap/android.py) ; la page
 * dialogue ensuite avec lui comme dans la version Windows. Ce qui est propre à Android (choisir
 * des fichiers, partager, visages, voix du téléphone) passe par [Host].
 */
class MainActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var root: FrameLayout
    private var url: String? = null
    private val pendingShared = mutableListOf<Uri>()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Host.activity = this
        Host.app = applicationContext
        if (processStarted.compareAndSet(false, true)) Host.checkInterrupted(applicationContext)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        root = FrameLayout(this)
        root.setBackgroundColor(FOND)
        web = makeWeb()
        root.addView(web, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        // Android 15 affiche l'appli sous les barres du système : on laisse la place qu'il faut
        // (barre d'état, barre de navigation, clavier).
        root.setOnApplyWindowInsetsListener { v, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime() or WindowInsets.Type.displayCutout())
                v.setPadding(i.left, i.top, i.right, i.bottom)
            } else {
                @Suppress("DEPRECATION")
                v.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            WindowInsets.CONSUMED
        }

        web.loadDataWithBaseURL(null, SPLASH, "text/html", "utf-8", null)

        askPermissions()
        collectShared(intent)
        val selftest = intent.getStringExtra("selftest")
        thread(name = "clap-demarrage") {
            if (!Python.isStarted()) Python.start(AndroidPlatform(applicationContext))
            val clap = Python.getInstance().getModule("clap.android")
            if (selftest != null && BuildConfig.DEBUG) {
                if (!selftestStarted.compareAndSet(false, true)) return@thread  // activité recréée : déjà lancé
                // Auto-test lancé par la CI : adb shell am start … --es selftest <dossier des fichiers de test>
                val code = runCatching {
                    clap.callAttr("selftest", selftest, filesDir.absolutePath, applicationInfo.nativeLibraryDir).toInt()
                }.getOrElse { Log.e("ClapTest", "auto-test", it); 1 }
                Log.i("ClapTest", "FIN code=$code")
                return@thread
            }
            val u = runCatching {
                clap.callAttr("start", filesDir.absolutePath, applicationInfo.nativeLibraryDir).toString()
            }.getOrElse {
                Log.e("Clap", "démarrage", it)
                val msg = android.text.Html.escapeHtml(it.message ?: it.toString())
                runOnUiThread {
                    web.loadDataWithBaseURL(null, SPLASH.replace("Clap démarre…",
                        "Clap n'a pas pu démarrer :<br><small>$msg</small>"), "text/html", "utf-8", null)
                }
                return@thread
            }
            runOnUiThread {
                url = u
                web.loadUrl(u)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun makeWeb(): WebView {
        val w = WebView(this)
        w.setBackgroundColor(FOND)
        with(w.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            textZoom = 100
            setSupportZoom(false)
        }
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        w.webChromeClient = object : WebChromeClient() {
            override fun onJsAlert(view: WebView, url: String, message: String, result: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity).setMessage(message)
                    .setPositiveButton("OK") { _, _ -> result.confirm() }
                    .setOnCancelListener { result.confirm() }.show()
                return true
            }

            override fun onJsConfirm(view: WebView, url: String, message: String, result: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity).setMessage(message)
                    .setPositiveButton("OK") { _, _ -> result.confirm() }
                    .setNegativeButton("Annuler") { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }.show()
                return true
            }

            override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                Log.i("ClapWeb", "${m.message()} (${m.sourceId()}:${m.lineNumber()})")
                return true
            }
        }
        w.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val u = request.url
                if (u.host == "127.0.0.1") return false
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, u)) }  // liens externes : navigateur
                return true
            }

            // Si le moteur de la page plante (manque de mémoire…), on la recharge au lieu de
            // fermer l'appli ; le montage est sauvegardé automatiquement.
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                Log.e("ClapWeb", "moteur de la page arrêté (plantage : ${detail.didCrash()}) : on le relance")
                if (view === web) {
                    root.removeView(web)
                    web.destroy()
                    web = makeWeb()
                    root.addView(web, 0, FrameLayout.LayoutParams(-1, -1))
                    val u = url
                    if (u != null) web.loadUrl(u) else web.loadDataWithBaseURL(null, SPLASH, "text/html", "utf-8", null)
                }
                return true
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (url.startsWith("http://127.0.0.1")) {
                    flushShared()
                    debugScript()
                }
            }
        }
        return w
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        collectShared(intent)
        if (url != null) flushShared()
    }

    /** Vidéos, photos ou sons partagés vers Clap depuis une autre appli (galerie…). */
    private fun collectShared(i: Intent?) {
        if (i == null) return
        when (i.action) {
            Intent.ACTION_SEND -> @Suppress("DEPRECATION") (i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))?.let { pendingShared.add(it) }
            Intent.ACTION_SEND_MULTIPLE -> @Suppress("DEPRECATION") i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let { pendingShared.addAll(it) }
        }
    }

    private fun flushShared() {
        if (pendingShared.isEmpty()) return
        val uris = pendingShared.toList()
        pendingShared.clear()
        thread {
            val paths = uris.mapNotNull { Host.toPath(this, it, "media") }
            if (paths.isEmpty()) return@thread
            val js = paths.joinToString(",", "[", "]") { "\"" + it.replace("\\", "\\\\").replace("\"", "\\\"") + "\"" }
            runOnUiThread {
                web.evaluateJavascript(
                    "(async()=>{for(let i=0;i<50&&!(typeof api!=='undefined'&&api&&S.base);i++)await new Promise(r=>setTimeout(r,200));" +
                        "handleImport(await api.import_paths($js),null)})()", null
                )
            }
        }
    }

    /** Version de test (CI) : script de démonstration exécuté dans la page, pour les captures d'écran. */
    private fun debugScript() {
        if (!BuildConfig.DEBUG) return
        val f = File(filesDir, "demo.js")
        if (f.isFile) web.evaluateJavascript(f.readText(), null)
    }

    private fun askPermissions() {
        val wanted = if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.POST_NOTIFICATIONS)  // progression des travaux en arrière-plan
        } else if (Build.VERSION.SDK_INT >= 30) {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        val missing = wanted.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 7)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == Host.PICK) Host.onPicked(if (resultCode == RESULT_OK) data else null)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Une fenêtre ou un panneau ouvert dans la page se ferme d'abord.
        if (url == null) return super.onBackPressed()
        web.evaluateJavascript("window.clapBack ? clapBack() : false") { r ->
            if (r != "true") @Suppress("DEPRECATION") super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        Host.visible = true
        WorkService.resume(applicationContext)
    }

    override fun onPause() {
        super.onPause()
        Host.visible = false
        // Sauvegarde automatique du montage quand on quitte l'appli.
        if (url != null) web.evaluateJavascript("try{api&&api.autosave(S.P)}catch(e){}", null)
    }

    override fun onDestroy() {
        if (Host.activity === this) Host.activity = null
        super.onDestroy()
    }

    companion object {
        const val FOND = 0xFF111318.toInt()
        private val selftestStarted = java.util.concurrent.atomic.AtomicBoolean(false)
        private val processStarted = java.util.concurrent.atomic.AtomicBoolean(false)
        private const val SPLASH = """<html><body style="margin:0;background:#111318;color:#8b93a5;font:16px sans-serif;
            display:flex;align-items:center;justify-content:center;height:100vh">
            <div style="text-align:center"><div style="font-size:42px">🎬</div>Clap démarre…</div></body></html>"""
    }
}
