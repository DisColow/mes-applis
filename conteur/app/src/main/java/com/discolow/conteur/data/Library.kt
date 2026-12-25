package com.discolow.conteur.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher

/** Les livres, enregistrés sur le téléphone : un dossier par livre, avec le texte (JSON) et les photos des pages. */
object Library {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    private lateinit var root: File
    private val flow = MutableStateFlow<List<Book>>(emptyList())
    val books: StateFlow<List<Book>> get() = flow
    private val disk = CoroutineScope(SupervisorJob() + Executors.newSingleThreadExecutor { Thread(it, "bibliotheque").apply { isDaemon = true } }.asCoroutineDispatcher())

    fun init(context: Context) {
        root = File(context.filesDir, "livres").apply { mkdirs() }
        flow.value = root.listFiles().orEmpty().mapNotNull { d ->
            listOf(File(d, "livre.json"), File(d, "livre.json.bak")).firstNotNullOfOrNull { f -> runCatching { json.decodeFromString<Book>(f.readText()) }.getOrNull() }
        }.sortedByDescending { it.created }
        disk.launch {
            for (b in books.value) for (s in b.sessions) if (s.method == null && s.pages.any { !it.exact }) {
                val known = Decode.identify(dir(b.id), s)
                session(b.id, s.id) { if (it.method == null && it.pages.isNotEmpty()) it.copy(method = known.method, engine = known.engine) else it }
            }
            // Les pièces importées avant que l'appli sache les lire : les personnages sont retrouvés sans rien réimporter.
            for (b in books.value) for (s in b.sessions) if (!s.played && s.stage == Stage.DONE && s.pages.isNotEmpty()) update(b.id) { com.discolow.conteur.text.Theatre.recast(it, s.id) }
        }
    }

    fun newId() = UUID.randomUUID().toString().take(8)
    fun get(id: String?) = flow.value.firstOrNull { it.id == id }
    fun dir(book: String) = File(root, book).apply { mkdirs() }
    fun image(book: String, page: Page) = page.image?.let { File(dir(book), it) }?.takeIf { it.exists() }

    @Synchronized fun add(b: Book) { flow.value = listOf(b) + flow.value; save(b) }

    /** Modifie un livre. Toujours à partir de sa version actuelle, pour ne rien perdre de ce qui a changé entre-temps. */
    @Synchronized fun update(id: String, f: (Book) -> Book): Book? {
        val old = get(id) ?: return null
        val new = f(old)
        if (new != old) { flow.value = flow.value.map { if (it.id == id) new else it }; save(new) }
        return new
    }

    fun session(book: String, session: String, f: (Session) -> Session) = update(book) { b -> b.copy(sessions = b.sessions.map { if (it.id == session) f(it) else it }) }

    @Synchronized fun delete(id: String) {
        flow.value = flow.value.filter { it.id != id }
        disk.launch { File(root, id).deleteRecursively() }
    }

    fun deleteSession(book: String, session: String) {
        val images = get(book)?.sessions?.firstOrNull { it.id == session }?.pages.orEmpty().mapNotNull { it.image }
        update(book) { b -> b.copy(sessions = b.sessions.filter { it.id != session }) }
        disk.launch { images.forEach { Decode.delete(dir(book), it) } }
    }

    /** Oublie les pages lues dans une vidéo, pour la relire. */
    fun dropPages(book: String, session: String) {
        val images = get(book)?.sessions?.firstOrNull { it.id == session }?.pages.orEmpty().mapNotNull { it.image }
        session(book, session) { it.copy(pages = emptyList(), aiDone = false, aiPages = 0, stage = Stage.WAITING, error = null, method = null, engine = null, model = null, ask = null) }
        // Tout de suite : la relecture écrira des fichiers du même nom.
        images.forEach { Decode.delete(dir(book), it) }
    }

    private fun save(b: Book) = disk.launch {
        // Une version plus récente attend déjà : inutile d'écrire celle-ci.
        if (get(b.id) !== b) return@launch
        val d = dir(b.id); val f = File(d, "livre.json"); val tmp = File(d, "livre.json.tmp")
        tmp.writeText(json.encodeToString(Book.serializer(), b))
        if (f.exists()) f.copyTo(File(d, "livre.json.bak"), overwrite = true)
        tmp.renameTo(f)
    }
}
