package com.discolow.jeveux.robo

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.discolow.jeveux.JeVeuxApp
import com.discolow.jeveux.data.CustomRight
import com.discolow.jeveux.data.DayRecord
import com.discolow.jeveux.data.DayStatus
import com.discolow.jeveux.data.FirstTime
import com.discolow.jeveux.data.IlFaut
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.Source
import com.discolow.jeveux.data.Step
import com.discolow.jeveux.data.Wish
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Rend les écrans principaux en PNG dans build/preview, pour le README. Lancer avec PREVIEW=1. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class PreviewTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Before fun only() = assumeTrue(System.getenv("PREVIEW") == "1")

    private val repo get() = ApplicationProvider.getApplicationContext<JeVeuxApp>().repo
    private val today = Days.today()

    /** Quelqu'un en semaine 3, avec un peu d'historique. */
    private fun sample() = runBlocking {
        val db = repo.db
        withContext(Dispatchers.IO) {
            val ids = listOf("pf02", "es03", "di01", "pl04", "oa02", "pf05", "es06", "di04", "pl02", "pf09", "es10", "oa05", "di09", "pl12", "pf11", "es12", "oa09")
            ids.forEachIndexed { i, id ->
                val day = today - ids.size + i
                val done = i % 5 != 3
                db.days().upsert(
                    DayRecord(
                        day, id, if (done) DayStatus.FAIT else DayStatus.PAS_AUJOURDHUI,
                        fearBefore = if (done) listOf(6, 7, 5, 8, 4)[i % 5] else null,
                        fearAfter = if (done) listOf(2, 3, 2, 4, 1)[i % 5] else null,
                        feeling = if (done) listOf("Libre", "Fier·e", "Bizarre mais bien", "Soulagé·e")[i % 4] else null,
                        note = if (i % 3 == 0) listOf("J'ai demandé un autre café, sans m'excuser.", "Pris le chemin des écoliers.", "Rien, et c'est une réponse.")[i / 3 % 3] else null,
                        doneAt = if (done) (day * 86_400_000L) else null,
                    )
                )
            }
            val il = db.ilFaut()
            il.insert(IlFaut(text = "Il faut répondre tout de suite aux messages", source = Source.REGARD.name, consequence = "Quelqu'un attendra une heure. Il survivra.", want = "répondre quand je suis dispo", rewrite = "Je veux répondre quand je suis dispo.", dismantledAt = 1))
            il.insert(IlFaut(text = "Il faut finir son assiette", source = Source.FAMILLE.name, consequence = "Rien. Le reste se garde.", want = "manger à ma faim", rewrite = "Je veux manger à ma faim.", dismantledAt = 1))
            il.insert(IlFaut(text = "Je dois être productif le dimanche"))
            il.insert(IlFaut(text = "Il ne faut pas déranger", source = Source.SOCIETE.name, dismantledAt = 1, rewrite = "J'ai le droit de déranger, et je choisis si je le fais."))
            val f = db.firsts()
            f.insert(FirstTime(text = "Le petit musée derrière la gare", kind = "lieu", day = today - 9))
            f.insert(FirstTime(text = "Le curry de lentilles du traiteur", kind = "plat", day = today - 6))
            f.insert(FirstTime(text = "Rentrer à pied par le canal", kind = "trajet", day = today - 3))
            f.insert(FirstTime(text = "Un cours d'essai d'escalade", kind = "activite", day = today - 1))
            val w = db.wishes()
            val wid = w.insert(Wish(title = "Chanter en public"))
            listOf("Chanter seul·e, fort, sous la douche", "Chanter dans la voiture vitres ouvertes", "Chanter devant une personne de confiance", "Aller écouter une scène ouverte", "M'inscrire à une chorale pour un essai", "Chanter une chanson à la scène ouverte")
                .forEachIndexed { i, t -> w.upsertStep(Step(wishId = wid, position = i, text = t, doneAt = if (i < 2) 1 else null)) }
            val w2 = w.insert(Wish(title = "Partir une semaine seul·e"))
            listOf("Une après-midi seul·e dans une ville voisine", "Une nuit à l'hôtel à une heure de chez moi", "Un week-end", "La semaine")
                .forEachIndexed { i, t -> w.upsertStep(Step(wishId = w2, position = i, text = t, doneAt = if (i < 1) 1 else null)) }
            db.rights().insert(CustomRight(text = "J'ai le droit de partir avant la fin."))
        }
    }

    private fun start(onboarded: Boolean = true, settings: (Settings) -> Settings = { it }): ActivityScenario<MainActivity> {
        val sc = launch(onboarded) { settings(it.copy(programStart = if (onboarded) today - 17 else 0, lastSheetWeek = 3)) }
        if (onboarded) sample()
        org.robolectric.Shadows.shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>())
            .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        return sc
    }

    private fun waitText(t: String) =
        rule.waitUntil(8_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }

    /** Dessine toutes les fenêtres de l'appli (écran, puis feuilles et dialogues par-dessus) dans un PNG. */
    private fun shot(name: String) {
        rule.waitForIdle()
        Thread.sleep(300)
        rule.waitForIdle()
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        val global = wmg.getMethod("getInstance").invoke(null)
        @Suppress("UNCHECKED_CAST")
        val roots = (wmg.getDeclaredField("mRoots").apply { isAccessible = true }.get(global) as List<Any>)
            .map { it.javaClass.getMethod("getView").invoke(it) as android.view.View }
        val base = roots.first()
        val bmp = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        for (v in roots) {
            val lp = v.layoutParams as? android.view.WindowManager.LayoutParams
            if (lp != null && lp.dimAmount > 0f && (lp.flags and android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0)
                canvas.drawColor(android.graphics.Color.argb((lp.dimAmount * 255).toInt(), 0, 0, 0))
            canvas.save()
            canvas.translate(((base.width - v.width) / 2).toFloat(), if (v.height < base.height) ((base.height - v.height) / 2).toFloat() else 0f)
            v.draw(canvas)
            canvas.restore()
        }
        val out = File("build/preview").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun go(sc: ActivityScenario<MainActivity>, route: String) = sc.onActivity { it.pendingRoute.value = route }

    @Test fun bienvenue() { start(onboarded = false); waitText("Règle ça"); shot("bienvenue") }

    @Test fun accueil() { start(); waitText("Semaine 3"); shot("accueil") }

    @Test fun defiAccepte() {
        start(); waitText("Semaine 3")
        runBlocking { withContext(Dispatchers.IO) { repo.ensureDay(today); repo.accept(today, 6) } }
        waitText("C'est fait"); shot("defi")
    }

    @Test fun capture() { val sc = start(); waitText("Semaine 3"); go(sc, "capture"); waitText("vient de passer"); shot("capture") }

    @Test fun ilFauts() { val sc = start(); waitText("Semaine 3"); go(sc, "ilfauts"); waitText("finir son assiette"); shot("il-faut") }

    @Test fun demontage() {
        val sc = start(); waitText("Semaine 3")
        val id = runBlocking { repo.db.ilFaut().list().first { it.text.contains("productif") }.id }
        go(sc, "dismantle/$id"); waitText("Qui a dit ça"); shot("demontage")
    }

    @Test fun premieresFois() { val sc = start(); waitText("Semaine 3"); go(sc, "firsts"); waitText("musée"); shot("premieres-fois") }

    @Test fun bilan() { val sc = start(); waitText("Semaine 3"); go(sc, "bilan"); waitText("osé"); shot("bilan") }

    @Test fun journal() { val sc = start(); waitText("Semaine 3"); go(sc, "journal"); waitText("Libre"); shot("journal") }

    @Test fun programme() { val sc = start(); waitText("Semaine 3"); go(sc, "program"); waitText("Semaine 1"); shot("programme") }

    @Test fun fiche() { val sc = start(); waitText("Semaine 3"); go(sc, "sheet/3"); waitText("Semaine 3"); shot("fiche") }

    @Test fun parler() { val sc = start(); waitText("Semaine 3"); go(sc, "talk"); waitText("3114"); shot("besoin-d-en-parler") }

    @Test fun envies() { val sc = start(); waitText("Semaine 3"); go(sc, "wishes"); waitText("Chanter en public"); shot("envies") }

    @Test fun envie() {
        val sc = start(); waitText("Semaine 3")
        val id = runBlocking { repo.db.wishes().listWishes().first { it.title.startsWith("Chanter") }.id }
        go(sc, "wish/$id"); waitText("La prochaine marche"); shot("marches")
    }

    @Test fun droits() { val sc = start(); waitText("Semaine 3"); go(sc, "rights"); waitText("Tire une carte"); Thread.sleep(500); shot("j-ai-le-droit") }

    @Test fun libertes() { val sc = start(); waitText("Semaine 3"); go(sc, "freedom"); waitText("Peur prévue"); shot("carte-des-libertes") }

    @Test fun reglages() { val sc = start(); waitText("Semaine 3"); go(sc, "settings"); waitText("Coach"); shot("reglages") }

    @Test fun verrou() {
        runBlocking { repo.prefs.setPinHash(com.discolow.jeveux.security.Pin.hash("1234")) }
        launch { it.copy(lockOn = true) }
        waitText("Code"); shot("verrou")
    }

    /** Les notifications du matin, du soir et la relance, rendues avec leur vrai texte. */
    @Test fun notifications() {
        val sc = start(); waitText("Semaine 3")
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        runBlocking {
            withContext(Dispatchers.IO) { com.discolow.jeveux.notif.postMorning(ctx) }
            com.discolow.jeveux.notif.postEvening(ctx, repo.currentSettings())
        }
        val nm = org.robolectric.Shadows.shadowOf(ctx.getSystemService(android.app.NotificationManager::class.java))
        val items = nm.allNotifications.map {
            it.extras.getCharSequence(android.app.Notification.EXTRA_TITLE).toString() to
                (it.extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT) ?: it.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)).toString()
        }.sortedBy { it.first.startsWith("Qu'as") }
        check(items.size == 2) { "notifications : $items" }
        sc.onActivity { it.setContent { NotifMock(items) } }
        waitText("Je veux · "); shot("notifications")
    }

    /** Le widget, rendu par Glance lui-même (RemoteViews), posé sur un fond d'écran. */
    @OptIn(androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi::class)
    @Test fun widget() {
        val sc = start(); waitText("Semaine 3")
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        val text = runBlocking {
            val d = withContext(Dispatchers.IO) { repo.ensureDay(today) }
            repo.content.challenge(d.challengeId)!!.text(repo.currentSettings().tone)
        }
        val rv = runBlocking {
            androidx.glance.appwidget.GlanceRemoteViews().compose(ctx, androidx.compose.ui.unit.DpSize(340.dp, 170.dp)) {
                com.discolow.jeveux.widget.WidgetContent(ctx, "Défi du jour", text)
            }.remoteViews
        }
        sc.onActivity { a ->
            val frame = android.widget.FrameLayout(a)
            val d = a.resources.displayMetrics.density
            val v = rv.apply(a, frame)
            frame.addView(v, android.widget.FrameLayout.LayoutParams((340 * d).toInt(), (170 * d).toInt(), android.view.Gravity.CENTER_HORIZONTAL or android.view.Gravity.TOP).apply { topMargin = (180 * d).toInt() })
            frame.background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF6D8BC9.toInt(), 0xFFB9A3E3.toInt(), 0xFFF5C6A5.toInt()),
            )
            a.setContentView(frame)
        }
        Thread.sleep(500)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        shot("widget")
    }
}

@androidx.compose.runtime.Composable
private fun NotifMock(items: List<Pair<String, String>>) {
    androidx.compose.foundation.layout.Column(
        androidx.compose.ui.Modifier.fillMaxSize()
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color(0xFF39425A), androidx.compose.ui.graphics.Color(0xFF6D6A8F))))
            .padding(horizontal = 14.dp, vertical = 40.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
    ) {
        androidx.compose.material3.Text("9:41", color = androidx.compose.ui.graphics.Color.White, fontSize = 56.sp, modifier = androidx.compose.ui.Modifier.padding(start = 8.dp, bottom = 20.dp))
        items.forEachIndexed { i, (title, text) ->
            androidx.compose.material3.Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = androidx.compose.ui.graphics.Color(0xFFF7F2FA)) {
                androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.padding(16.dp)) {
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color(0xFFFF6B5B)),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.discolow.jeveux.R.drawable.ic_notif), null, androidx.compose.ui.Modifier.size(22.dp), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color.White))
                    }
                    androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.size(12.dp))
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.material3.Text("Je veux · " + listOf("8:00", "20:30")[i], fontSize = 12.sp, color = androidx.compose.ui.graphics.Color(0xFF6B6473))
                        androidx.compose.material3.Text(title, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = androidx.compose.ui.graphics.Color(0xFF1D1B20))
                        androidx.compose.material3.Text(text, fontSize = 14.sp, color = androidx.compose.ui.graphics.Color(0xFF49454F))
                    }
                }
            }
        }
    }
}
