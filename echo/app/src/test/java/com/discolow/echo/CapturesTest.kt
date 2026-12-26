package com.discolow.echo

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.discolow.echo.audio.Sound
import com.discolow.echo.data.*
import com.discolow.echo.ui.*
import com.discolow.echo.voice.Prints
import com.discolow.echo.work.Pack
import com.discolow.echo.work.Studio
import com.discolow.echo.work.Take
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Dessine les écrans dans build/captures, pour les vérifier sans téléphone. Lancer avec PREVIEW=1. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xhdpi", application = App::class)
class CapturesTest {
    @get:Rule val rule = createComposeRule()

    private fun someone(seed: Int) = Random(seed).let { r -> List(192) { (r.nextFloat() + r.nextFloat() + r.nextFloat() - 1.5f) * 0.6f } }
    private fun wave(seed: Int, n: Int = 56) = Random(seed).let { r -> List(n) { (abs(sin(it * 0.35f + seed)) * 0.55f + r.nextFloat() * 0.4f).coerceIn(0.08f, 1f) } }
    private fun fill(ready: Boolean = true) {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        if (ready) Pack.ready.value = true
        val a = someone(4); val b = someone(12); val c = someone(21)
        fun v(id: String, name: String, vararg s: Source) = Voice(id, name, 1, s.toList(), Prints.blend(s.toList()).print)
        Store.save(v("c", "Papi André", Source("Repas de Noël.mp4", 48f, List(4) { c }))); Store.save(v("b", "Voix du matin", Source("Enregistrement 1", 22f, listOf(b))))
        Store.save(v("a", "Ma voix", Source("Ta voix de tous les jours", 171f, List(3) { a }), Source("En colère", 48f, listOf(a), "colere", 210f), Source("Une chanson", 52f, listOf(a), SUNG, 190f), Source("PTT-20261218-WA0003.opus", 14f, listOf(a, a)), Source("Entretien podcast.mp3", 26f, listOf(a, a, b))))
        Sound.saveWav(Store.original("a"), FloatArray(16000), 16000)
        for ((i, l) in listOf("ja", "de", "es", "en").withIndex()) { Sound.saveWav(Store.sound("k$i"), FloatArray(4410), 44100); Store.save(Clip("k$i", "a", if (i == 1) "Papi André" else "Ma voix", l, Langs[l].sample, 5.4f + i * 2, 1, wave(i))) }
        App.settings.voice = "a"; check(ctx != null)
    }

    /** Fait avancer les animations image par image : certaines ne s'arrêtent jamais, on ne peut pas attendre leur fin. */
    private fun run(frames: Int) = repeat(frames) { rule.runOnUiThread { androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }; org.robolectric.shadows.ShadowLooper.idleMainLooper(); rule.mainClock.advanceTimeBy(32) }

    private fun shot(name: String, dark: Boolean, start: List<String>, before: () -> Unit = {}, act: () -> Unit = {}, screen: @androidx.compose.runtime.Composable () -> Unit = { Root(start) }) {
        File("build/captures").mkdirs(); File("build/captures/journal.txt").appendText("$name\n"); rule.mainClock.autoAdvance = false
        before()
        rule.setContent { EchoTheme(dark) { screen() } }
        run(40); act(); run(60)
        val b = Bitmap.createBitmap(800, 1720, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread {
            for (v in android.view.inspector.WindowInspector.getGlobalWindowViews()) {
                val at = IntArray(2).also { v.getLocationOnScreen(it) }
                android.graphics.Canvas(b).apply { val dialog = at[1] == 0 && v.height in 1..1719; if (dialog) { drawColor(0x99000000.toInt()); translate((800f - v.width) / 2, (1720f - v.height) / 2) }; v.draw(this) }
            }
        }
        File("build/captures").apply { mkdirs() }.resolve("$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val full = { fill() }
    @Test fun accueil() = shot("accueil", false, listOf("voix"))
    @Test fun voix() = shot("voix", false, listOf("voix"), full)
    @Test fun voixNuit() = shot("voix_sombre", true, listOf("voix"), full)
    @Test fun fiche() = shot("fiche", false, listOf("voix", "fiche:a"), full)
    @Test fun supprimer() = shot("supprimer", false, listOf("voix", "fiche:a"), full, { rule.onNodeWithContentDescription("Supprimer").performClick() })
    @Test fun enregistrer() = record("enregistrer", null, 74f, 1)
    @Test fun enregistrerColere() = record("enregistrer_colere", "colere", 18f, 4)
    @Test fun enregistrerChanson() = record("enregistrer_chanson", SUNG, 21f, null)
    private fun record(name: String, tone: String?, at: Float, next: Int?) = shot(name, tone == SUNG, emptyList(), screen = {
        val r = androidx.compose.runtime.remember { com.discolow.echo.audio.Recorder().apply { levels.value = wave(5, 48); seconds.value = at } }
        androidx.compose.material3.Surface { androidx.compose.foundation.layout.Column { RecordStage(r, READING.first { it.tone == tone }, next?.let { READING[it] }) {} } }
    })
    @Test fun cloner() = shot("cloner", false, listOf("voix", "cloner"), {
        Pack.ready.value = true; Draft.takes.clear()
        Draft.takes += Take("1", "Ta voix de tous les jours", 24f, FloatArray(0), 40f, false); Draft.takes += Take("2", "PTT-20261218-WA0003.opus", 11f, FloatArray(0), 14f, false); Draft.takes += Take("3", "Vacances.mp4", 0f, FloatArray(0), 0f, false, error = "Pas de son dans ce fichier")
    })
    @Test fun completer() = shot("completer", false, listOf("voix", "fiche:a", "cloner:a"), full)
    @Test fun chanter() = shot("chanter", false, listOf("parler"), { fill(); App.settings.sings = true; App.settings.song = "jacques"; App.settings.voice = "b" })
    @Test fun chanterNuit() = shot("chanter_sombre", true, listOf("parler"), { fill(); App.settings.sings = true; App.settings.song = "marseillaise"; Store.save(Clip("k0", "a", "Ma voix", "fr", "Allons enfants de la Patrie,\nle jour de gloire est arrivé !", 26f, 1, wave(3), song = "La Marseillaise")); Studio.last.value = "k0" })
    @Test fun intonation() = shot("intonation", false, listOf("parler"), { speak(); App.settings.to = "fr"; App.settings.tone = "colere" })
    private fun speak() { fill(); App.settings.text = Langs["fr"].sample; App.settings.to = "es" }
    @Test fun parler() = shot("parler", false, listOf("parler"), { fill(); App.settings.to = "es"; Studio.last.value = "k2" }, { rule.onNodeWithText("Essayer avec", substring = true).performClick() })
    @Test fun parlerNuit() = shot("parler_sombre", true, listOf("parler"), { speak(); Studio.job.value = Studio.Job("Espagnol", 0.46f) }, { rule.onNodeWithText("Vitesse", substring = true).performClick() })
    @Test fun langues() = shot("langues", false, listOf("parler"), { speak(); App.settings.recent = listOf("es", "ja") }, { rule.onNodeWithText("Elle parle en").performClick() })
    @Test fun creations() = shot("creations", false, listOf("sons"), full)
    @Test fun reglages() = shot("reglages", false, listOf("voix", "reglages"), full)
    @After fun reset() { Studio.job.value = null; Studio.last.value = null; Pack.ready.value = false; App.settings.sings = false; App.settings.tone = "neutre"; Draft.takes.clear(); Store.voices.value = emptyList(); Store.clips.value = emptyList() }
}
