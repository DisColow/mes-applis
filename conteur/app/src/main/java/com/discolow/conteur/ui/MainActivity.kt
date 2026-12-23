package com.discolow.conteur.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.discolow.conteur.ai.ScanService
import com.discolow.conteur.data.Library
import com.discolow.conteur.tts.Player
import kotlinx.coroutines.flow.MutableStateFlow

/** Vidéos ou PDF reçus d'une autre appli par « Partager », en attente du choix d'un livre. */
val shared = MutableStateFlow<List<Uri>>(emptyList())
private val goTo = MutableStateFlow<String?>(null)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Player.init(this)
        if (savedInstanceState == null) { ScanService.repair(); receive(intent) }
        setContent { ConteurTheme { Root() } }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); receive(intent) }

    private fun receive(i: Intent?) {
        i ?: return
        @Suppress("DEPRECATION")
        when (i.action) {
            Intent.ACTION_SEND -> i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let { shared.value = listOf(it) }
            Intent.ACTION_SEND_MULTIPLE -> i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let { shared.value = it }
        }
        i.getStringExtra("book")?.let { goTo.value = "book:$it" }
        i.getStringExtra("read")?.let { goTo.value = "read:$it" }
    }
}

class Nav(private val stack: MutableState<List<String>>) {
    val top get() = stack.value.last()
    val deep get() = stack.value.size > 1
    fun open(s: String) { if (s != top) stack.value = stack.value + s }
    fun back() { if (deep) stack.value = stack.value.dropLast(1) }
    fun home(vararg s: String) { stack.value = listOf("library") + s }
}

@Composable fun Root(start: List<String> = listOf("library")) {
    val stack = rememberSaveable { mutableStateOf(start) }
    val nav = remember { Nav(stack) }
    BackHandler(nav.deep) { nav.back() }
    val go by goTo.collectAsState()
    LaunchedEffect(go) {
        val g = go ?: return@LaunchedEffect
        val id = g.substringAfter(':')
        if (Library.get(id) != null) if (g.startsWith("read")) nav.home("book:$id", g) else nav.home(g)
        goTo.value = null
    }
    val id = nav.top.substringAfter(':', "")
    when (nav.top.substringBefore(':')) {
        "book" -> BookScreen(id, nav)
        "read" -> ReaderScreen(id, nav)
        "decode" -> DecodeScreen(id, nav)
        "cast" -> CastScreen(id, nav)
        "settings" -> SettingsScreen(nav)
        else -> LibraryScreen(nav)
    }
    SharedFiles(nav)
}

/** Ajoute des vidéos ou des PDF à un livre, en gardant le droit de les lire plus tard. */
fun addFiles(c: android.content.Context, book: String, uris: List<Uri>) {
    for (u in uris) {
        runCatching { c.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        ScanService.add(c, book, u, fileName(c, u))
    }
}

fun fileName(c: android.content.Context, u: Uri) = runCatching { c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull()

/** Demande une fois le droit d'afficher des notifications (progression, pages prêtes, commandes de lecture). */
@Composable fun rememberNotificationAsk(): () -> Unit {
    val c = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
