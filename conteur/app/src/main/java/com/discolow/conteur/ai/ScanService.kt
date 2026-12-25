package com.discolow.conteur.ai

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import com.discolow.conteur.App
import com.discolow.conteur.R
import com.discolow.conteur.data.*
import com.discolow.conteur.pdf.PdfReader
import com.discolow.conteur.text.*
import com.discolow.conteur.ui.MainActivity
import com.discolow.conteur.video.BookReader
import com.discolow.conteur.video.VideoReader
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/** Traite les vidéos et les PDF l'un après l'autre : lecture des pages, mots difficiles, puis voix des personnages. */
class ScanService : Service() {
    class Job(val book: String, val session: String)
    class Progress(val session: String, val stage: Stage, val part: Float, val pages: Int)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var worker: kotlinx.coroutines.Job? = null
    private var lock: PowerManager.WakeLock? = null
    private var lastNote = 0L
    private var pdf = false
    private var redo = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            val id = intent.getStringExtra("session")
            synchronized(queue) { queue.filter { it.session == id }.also { queue.removeAll(it) } }.forEach { j -> Library.session(j.book, j.session) { if (it.pages.isEmpty()) it else it.copy(stage = Stage.DONE, ask = null) } }
            if (progress.value?.session == id || id == null) { current?.cancel() }
            if (worker?.isActive != true) end()
            return START_NOT_STICKY
        }
        startForeground(ID, note("Préparation…", 0f, true), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        val b = intent?.getStringExtra("book"); val s = intent?.getStringExtra("session")
        if (b != null && s != null) synchronized(queue) { if (queue.none { it.session == s } && progress.value?.session != s) queue += Job(b, s) }
        if (worker?.isActive != true) {
            lock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "conteur:scan").apply { setReferenceCounted(false); acquire(5 * 3600_000L) }
            worker = scope.launch {
                while (true) {
                    val j = synchronized(queue) { queue.removeFirstOrNull() } ?: break
                    current = launch { run(j) }
                    current?.join(); current = null
                    progress.value = null
                }
                LocalAi.release()
                withContext(Dispatchers.Main) { if (synchronized(queue) { queue.isEmpty() }) end() }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun run(j: Job) {
        val ctx = currentCoroutineContext()
        pdf = Library.get(j.book)?.sessions?.any { it.id == j.session && it.pdf } == true
        fun stage(s: Stage) = Library.session(j.book, j.session) { it.copy(stage = s, error = null) }
        fun report(s: Stage, part: Float, pages: Int) {
            progress.value = Progress(j.session, s, part, pages)
            val now = System.currentTimeMillis()
            if (now - lastNote > 800) { lastNote = now; getSystemService(NotificationManager::class.java).notify(ID, note(label(s, pages), part)) }
        }
        try {
            val book = Library.get(j.book) ?: return
            val session = book.sessions.firstOrNull { it.id == j.session } ?: return
            val lex = App.lexicon(this, book.lang)
            var tip: String? = null
            val pack = Packs.chosen(this, App.settings.model)
            // Ce qui a été demandé pour ces pages, sinon le réglage du moment.
            val plan = session.ask ?: if (pack == null || !App.settings.useAi) Method.OCR else if (App.settings.aiEyes) Method.EYES else Method.TEXT
            redo = session.ask != null && session.pages.isNotEmpty()
            if (session.pages.isEmpty()) {
                stage(Stage.READING); report(Stage.READING, 0f, 0)
                val uri = Uri.parse(session.video ?: throw VideoReader.Unreadable("fichier introuvable"))
                val others = book.sessions.filter { it.id != j.session }.flatMap { it.pages }
                val progress = { p: Float, n: Int -> report(Stage.READING, p, n) }; val active = { ctx.ensureActive() }
                val pages = if (session.pdf) PdfReader(this, lex).read(uri, others, Library.dir(j.book), j.session, progress, active)
                    else BookReader(this, lex).run { read(uri, others, Library.dir(j.book), j.session, progress, active).also { if (tiny) tip = SMALL } }
                if (pages.isEmpty()) throw if (session.pdf) VideoReader.Unreadable(if (others.isEmpty()) "aucun texte trouvé dans ce PDF" else "aucune nouvelle page : elles étaient déjà dans le livre, ou illisibles") else VideoReader.Unreadable(if (others.isEmpty()) "aucune page lisible. Filme plus près, bien éclairé, en t'arrêtant une à deux secondes par page" else "aucune nouvelle page : elles étaient déjà dans le livre, ou illisibles")
                // Première distribution des voix avec les seules règles : on peut écouter tout de suite.
                val engine = pages.firstOrNull { !it.exact }?.let { p -> p.image?.let { Decode.load(Library.dir(j.book), it)?.engine } ?: Decode.PADDLE }
                Library.session(j.book, j.session) { it.copy(engine = engine, method = if (engine != null) Method.OCR else null) }
                apply(j, pages) { cast, paras -> Speakers(cast).run { load(paras); written(); alternate(); result(paras) } }
                clean(session)
            }
            Library.session(j.book, j.session) { it.copy(ask = plan) }
            val model = if (plan != Method.OCR) Packs.model(this, App.settings.model) else null
            var note: String? = if (plan != Method.OCR && model == null) "Il n'y a pas de modèle d'IA installé : ces pages n'ont pas été relues." else null
            var ran: Method? = null
            if (plan == Method.OCR && redo) {
                // Retour au texte d'avant l'IA.
                val snap = Library.get(j.book)?.sessions?.firstOrNull { it.id == j.session }?.pages ?: return
                merge(j, snap, snap.map { p -> if (p.exact) p else p.copy(paras = p.paras.map(Undo::of)) })
                for (p in snap) p.image?.let { Decode.forget(Library.dir(j.book), it) }
                ran = Method.OCR
            }
            if (model != null) {
                stage(Stage.CORRECTING); report(Stage.CORRECTING, 0f, 0)
                val ai = try { LocalAi.open(this, model, plan == Method.EYES) } catch (e: CancellationException) { throw e } catch (e: Exception) { note = "L'IA locale n'a pas pu démarrer (${e.message?.take(120)}). Le texte n'a pas été relu."; null }
                if (ai != null) {
                    val eyes = plan == Method.EYES && LocalAi.sees
                    ran = if (eyes) Method.EYES else Method.TEXT
                    if (plan == Method.EYES && !eyes) tip = "Ce téléphone n'arrive pas à montrer les photos à l'IA : elle a seulement relu le texte."
                    val folder = Library.dir(j.book)
                    // Par blocs de pages : si un long PDF est interrompu, ce qui est fait est gardé.
                    fun now() = Library.get(j.book)?.sessions?.firstOrNull { it.id == j.session }
                    val total = now()?.pages?.size ?: return
                    var from = now()?.aiPages?.takeIf { it < total } ?: 0
                    while (from < total) {
                        val to = if (total - from < BLOCK * 3 / 2) total else from + BLOCK
                        fun part(p: Float) = (from + p * (to - from)) / total
                        val snap = now()?.pages?.subList(from, to) ?: return
                        if (snap.any { !it.exact }) {
                            stage(Stage.CORRECTING)
                            val e = if (eyes) 0.6f else 0f
                            // On repart toujours de ce que l'OCR a lu : l'IA ne corrige pas ses propres corrections.
                            val base = snap.map { p -> if (p.exact) p else p.copy(paras = p.paras.map(Undo::of)) }
                            for (p in base) p.image?.let { Decode.forget(folder, it) }
                            val read = if (!eyes) base else base.mapIndexed { i, p -> watch(p, folder, lex) { x -> report(Stage.LOOKING, part((i + x) / snap.size * e), 0) } }
                            val asks = HashMap<String, MutableList<Exchange>>()
                            val owner = read.flatMap { p -> p.paras.map { p.image } }
                            val log = com.discolow.conteur.text.Log { step, ps, prompt, answer -> for (n in ps.mapNotNull { owner[it] }.distinct()) asks.getOrPut(n) { mutableListOf() } += Exchange(step, prompt, answer) }
                            // D'abord les mots reconnus comme douteux, puis une relecture de tout le passage : un mot mal lu peut être un vrai mot.
                            val sure = snap.flatMap { p -> p.paras.map { p.exact || it.manual } }
                            val first = base.flatMap { it.paras }
                            merge(j, snap, Reading.mapParas(read) { ps ->
                                val g = Guesser(lex, log).solve(ps, ai) { p -> report(Stage.CORRECTING, part(e + (1 - e) * p * 0.15f), 0) }
                                Proofreader(lex, log).read(g, ai, { sure[it] }) { p -> report(Stage.CORRECTING, part(e + (1 - e) * (0.15f + p * 0.35f)), 0) }.mapIndexed { i, p -> if (sure[i]) p else Undo.remember(first[i], p) }
                            })
                            for ((n, x) in asks) Decode.add(folder, n, x)
                        }
                        stage(Stage.SPEAKERS)
                        apply(j, null, from until to) { cast, paras -> Speakers(cast).run { load(paras); written(); withAi(ai) { p -> report(Stage.SPEAKERS, part(if (eyes) 0.8f + p * 0.2f else 0.5f + p * 0.5f), 0) }; alternate(); result(paras) } }
                        Library.session(j.book, j.session) { it.copy(aiPages = to) }
                        from = to
                    }
                }
            }
            val end = Library.update(j.book) { b -> b.copy(sessions = sort(b.sessions.map { if (it.id == j.session) it.copy(stage = Stage.DONE, error = note ?: tip, aiDone = ran != null && ran != Method.OCR || it.aiDone, aiPages = 0, ask = null, played = true,
                method = if (it.exact) null else ran ?: it.method ?: Method.OCR, model = if (ran == null) it.model else if (ran == Method.OCR) null else pack?.id) else it })) }
            done(j, end)
        } catch (e: CancellationException) {
            Library.session(j.book, j.session) { it.copy(stage = if (it.pages.isEmpty()) Stage.FAILED else Stage.DONE, error = if (it.pages.isEmpty()) "Lecture arrêtée." else it.error) }
            throw e
        } catch (e: Throwable) {
            Log.e("ConteurScan", "échec", e)
            Library.session(j.book, j.session) { it.copy(stage = if (it.pages.isEmpty()) Stage.FAILED else Stage.DONE, error = message(e)) }
            notifyEnd(j, if (Library.get(j.book)?.sessions?.any { it.id == j.session && it.pdf } == true) "Un PDF n'a pas pu être lu" else "Une vidéo n'a pas pu être lue", message(e))
        }
    }

    /** L'IA regarde la photo de la page et recopie ce qu'elle voit. */
    private suspend fun watch(p: Page, folder: File, lex: Lexicon, progress: (Float) -> Unit): Page {
        val name = p.image?.takeIf { !p.exact } ?: return p
        val flat = Decode.flat(folder, name)
        val g = com.discolow.conteur.ocr.Pictures.load(if (flat.exists()) flat else File(folder, name)) ?: return p
        val eyes = Eyes(lex)
        val strips = eyes.read(g, LocalAi.look, if (flat.exists()) com.discolow.conteur.ocr.Flat.TARGET else null, progress)
        Decode.add(folder, name, strips.map { Exchange(Decode.LOOK, Eyes.PROMPT, it.answer, it.rows.first / g.height.toFloat(), (it.rows.last + 1) / g.height.toFloat()) })
        return p.copy(paras = eyes.apply(p.paras, strips, Decode.load(folder, name)?.lines.orEmpty().flatten().map { it.t to it.c }))
    }

    private fun message(e: Throwable): String = when (e) {
        is VideoReader.Unreadable -> e.message!!.replaceFirstChar { it.uppercase() } + "."
        is SecurityException -> "Le téléphone ne donne plus accès à ce fichier : ajoute-le de nouveau."
        is java.io.FileNotFoundException -> "Le fichier n'est plus sur le téléphone."
        else -> "Erreur : ${e.message ?: e.javaClass.simpleName}"
    }

    /** Range les pages (ou reprend celles du livre), attribue les répliques et donne leur voix aux nouveaux personnages. */
    private suspend fun apply(j: Job, fresh: List<Page>?, range: IntRange? = null, work: suspend (Cast, List<Para>) -> List<Para>) {
        if (fresh != null) Library.update(j.book) { b -> b.copy(sessions = sort(b.sessions.map { if (it.id == j.session) it.copy(pages = fresh) else it })) }
        val b0 = Library.get(j.book) ?: return
        val snap = b0.sessions.firstOrNull { it.id == j.session }?.pages?.let { if (range == null) it else it.subList(range.first, range.last + 1) } ?: return
        val cast = Cast(b0.characters)
        val all = work(cast, snap.flatMap { it.paras })
        val out = Reading.mapParas(snap) { all }
        merge(j, snap, out)
        Library.update(j.book) { b ->
            val used = b.pages.flatMap { it.paras }.flatMap { it.segs }.mapNotNull { it.who }.toSet()
            val known = b.characters.associateBy { it.id }
            // Ce qui a été réglé à la main pendant ce temps l'emporte, comme les personnages supprimés ou fusionnés.
            val gone = b0.characters.map { it.id }.toSet() - known.keys
            val cs = cast.list.filter { it.id !in gone && (it.id in used || known[it.id]?.manual == true) }.map { c -> known[c.id]?.let { k -> if (k.manual) k else c.copy(voice = k.voice) } ?: c }
            // Tant que l'IA n'a pas donné l'âge et le genre, la voix peut encore changer.
            val first = b0.characters.associateBy { it.id }
            val loose = cs.map { c -> val o = first[c.id]; if (o != null && !c.manual && b0.sessions.none { it.aiDone } && (o.gender != c.gender || o.age != c.age)) c.copy(voice = null) else c }
            Casting.assign(b.copy(characters = loose + b.characters.filter { k -> loose.none { it.id == k.id } && (k.manual || k.id in used) }))
        }
    }

    /** Remplace les paragraphes traités, sauf ceux que la personne a retouchés pendant ce temps. */
    private fun merge(j: Job, before: List<Page>, after: List<Page>) {
        val old = before.associateBy { it.id }; val new = after.associateBy { it.id }
        Library.session(j.book, j.session) { s ->
            s.copy(pages = s.pages.map { p ->
                val o = old[p.id]; val n = new[p.id]
                if (o == null || n == null || p.paras.size != o.paras.size) p
                else p.copy(paras = p.paras.mapIndexed { i, x -> if (x == o.paras[i]) n.paras[i] else x })
            })
        }
    }

    /** Remet les vidéos dans l'ordre du livre quand leurs pages sont numérotées. */
    private fun sort(s: List<Session>): List<Session> {
        val read = s.filter { it.pages.isNotEmpty() }
        val first = read.associate { x -> x.id to x.pages.firstNotNullOfOrNull { it.number } }
        return if (read.size > 1 && first.values.all { it != null }) read.sortedBy { first[it.id] } + s.filter { it.pages.isEmpty() } else s
    }

    /** Une vidéo filmée depuis l'appli n'est plus utile une fois lue. */
    private fun clean(s: Session) {
        val u = s.video ?: return
        if (u.startsWith("content://$packageName.films/")) {
            File(File(cacheDir, "films"), Uri.parse(u).lastPathSegment ?: return).delete()
            for (b in Library.books.value) if (b.sessions.any { it.id == s.id }) Library.session(b.id, s.id) { it.copy(video = null) }
        }
    }

    private fun done(j: Job, b: Book?) {
        val n = b?.sessions?.firstOrNull { it.id == j.session }?.pages?.size ?: return
        notifyEnd(j, b.title, if (redo) "Pages relues, prêtes à écouter" else if (n > 1) "$n nouvelles pages prêtes à écouter" else "1 nouvelle page prête à écouter")
    }

    private fun open(book: String?) = PendingIntent.getActivity(this, book.hashCode(), Intent(this, MainActivity::class.java).putExtra("book", book).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun notifyEnd(j: Job, title: String, text: String) = getSystemService(NotificationManager::class.java).notify(j.session.hashCode(),
        Notification.Builder(this, App.CH_DONE).setSmallIcon(R.drawable.ic_notif).setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setContentIntent(open(j.book)).build())

    private fun note(text: String, part: Float, wait: Boolean = false): Notification = Notification.Builder(this, App.CH_SCAN)
        .setSmallIcon(R.drawable.ic_notif).setContentTitle(if (redo) "Conteur relit ton livre" else if (pdf) "Conteur lit ton PDF" else "Conteur lit ta vidéo").setContentText(text)
        .setProgress(1000, (part * 1000).toInt(), wait).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open(null))
        .addAction(Notification.Action.Builder(null, "Arrêter", PendingIntent.getService(this, 2, Intent(this, ScanService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)).build()).build()

    private fun end() { runCatching { lock?.release() }; lock = null; stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }

    /** Android limite ce genre de service à quelques heures par jour. */
    override fun onTimeout(startId: Int, fgsType: Int) { scope.cancel(); end() }
    override fun onDestroy() { scope.cancel(); runCatching { lock?.release() }; progress.value = null; super.onDestroy() }

    companion object {
        private const val SMALL = "Lettres très petites dans cette vidéo : des mots peuvent être mal lus. Filme avec l'objectif normal (1x, pas le grand angle), en 4K si possible, le livre remplissant l'image."
        private const val STOP = "stop"
        private const val ID = 31
        /** Pages confiées à l'IA avant d'enregistrer. */
        private const val BLOCK = 30
        private val queue = ArrayDeque<Job>()
        @Volatile private var current: kotlinx.coroutines.Job? = null
        val progress = MutableStateFlow<Progress?>(null)

        fun label(s: Stage, pages: Int) = when (s) {
            Stage.WAITING -> "En attente"
            Stage.READING -> "Lecture des pages" + when { pages > 1 -> " · $pages trouvées"; pages == 1 -> " · 1 trouvée"; else -> "" }
            Stage.LOOKING -> "L'IA lit les photos des pages"
            Stage.CORRECTING -> "L'IA corrige le texte"
            Stage.SPEAKERS -> "L'IA cherche qui parle"
            Stage.DONE -> "Prêt"; Stage.FAILED -> "Échec"
        }

        /** Refait le texte de pages déjà lues avec une autre méthode, à partir de leurs photos : la vidéo ou le PDF n'est plus nécessaire. */
        fun change(c: Context, book: String, session: String, method: Method) {
            if (busy(session)) return
            Library.session(book, session) { it.copy(ask = method, aiPages = 0, stage = Stage.WAITING, error = null) }
            start(c, book, session)
        }

        /** Relit depuis le début une vidéo ou un PDF déjà lu, avec la même méthode. */
        fun again(c: Context, book: String, session: String) {
            val old = Library.get(book)?.sessions?.firstOrNull { it.id == session } ?: return
            // On vérifie d'abord que le fichier est encore là : sinon on perdrait les pages pour rien.
            val ok = runCatching { c.contentResolver.openFileDescriptor(Uri.parse(old.video), "r")!!.close() }.isSuccess
            if (!ok) { Library.session(book, session) { it.copy(video = null, error = "Le fichier n'est plus sur le téléphone, ou l'appli n'y a plus accès : ajoute-le de nouveau pour le relire.") }; return }
            Library.dropPages(book, session)
            Library.session(book, session) { it.copy(ask = old.method?.takeIf { m -> m == Method.OCR || Packs.model(c, App.settings.model) != null }) }
            start(c, book, session)
        }

        fun busy(session: String) = progress.value?.session == session || synchronized(queue) { queue.any { it.session == session } }

        /** Ajoute une vidéo ou un PDF à un livre et lance sa lecture. */
        fun add(c: Context, book: String, uri: Uri, name: String?) {
            val s = Session(Library.newId(), System.currentTimeMillis(), uri.toString(), name, pdf = name?.endsWith(".pdf", true) == true || c.contentResolver.getType(uri) == "application/pdf")
            Library.update(book) { it.copy(sessions = it.sessions + s) }
            start(c, book, s.id, uri)
        }

        fun start(c: Context, book: String, session: String, uri: Uri? = null) {
            Library.session(book, session) { if (it.pages.isEmpty()) it.copy(stage = Stage.WAITING, error = null) else it }
            val i = Intent(c, ScanService::class.java).putExtra("book", book).putExtra("session", session)
            // Un fichier reçu par « Partager » n'est accessible que si on transmet l'autorisation au service.
            if (uri != null && uri.scheme == "content") { i.clipData = ClipData.newRawUri("livre", uri); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            try { c.startForegroundService(i) } catch (e: SecurityException) { c.startForegroundService(Intent(c, ScanService::class.java).putExtra("book", book).putExtra("session", session)) }
        }

        fun stop(c: Context, session: String) { runCatching { c.startService(Intent(c, ScanService::class.java).setAction(STOP).putExtra("session", session)) } }

        /** Au démarrage : une lecture interrompue (téléphone éteint, appli tuée) est signalée au lieu de rester bloquée. */
        fun repair() {
            for (b in Library.books.value) for (s in b.sessions) if (s.stage !in listOf(Stage.DONE, Stage.FAILED) && !busy(s.id))
                Library.session(b.id, s.id) { it.copy(stage = if (it.pages.isEmpty()) Stage.FAILED else Stage.DONE, error = if (it.pages.isEmpty()) "La lecture a été interrompue." else null) }
        }
    }
}
