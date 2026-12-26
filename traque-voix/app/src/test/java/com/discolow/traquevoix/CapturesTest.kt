package com.discolow.traquevoix

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.discolow.traquevoix.data.*
import com.discolow.traquevoix.ia.*
import com.discolow.traquevoix.ui.*
import com.discolow.traquevoix.work.HuntService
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

    private fun vec(a: Float, i: Int) = Models.unit(FloatArray(256) { if (it == 0) a else if (it == i) kotlin.math.sqrt(1 - a * a) else 0f })
    private fun wave(seed: Int, n: Int = 160) = Random(seed).let { r -> List(n) { (abs(sin(it * 0.13f + seed) * sin(it * 0.041f + 1)) * 0.6f + r.nextFloat() * 0.38f).coerceIn(0.03f, 1f) } }
    private fun media(id: String, name: String, seconds: Float, seed: Int, vararg voices: Float): Media {
        val r = Random(seed); val g = voices.mapIndexed { i, a -> vec(a, i + 1) }; val turns = ArrayList<Turn>(); var t = 4f; var v = 0
        while (t < seconds - 12) { val d = 1.2f + r.nextFloat() * r.nextFloat() * 28; turns += Turn(t, minOf(seconds, t + d), v, g[v], if (r.nextInt(9) == 0) 0.6f else 0f); t += d + 0.6f + r.nextFloat() * seconds / 40; v = if (r.nextInt(3) == 0) v else r.nextInt(voices.size) }
        return Media(id, "", name, true, null, seconds, wave(seed), g.mapIndexed { i, p -> Group(p, turns.filter { it.voice == i }.sumOf { it.seconds.toDouble() }.toFloat()) }, turns)
    }
    private val nath = Person("p", "Camille", 1, listOf(Sample("s1", "Anniversaire 2024.mp4", 48f, vec(1f, 9)), Sample("s2", "Karaoké chez Léa.m4a", 31f, vec(0.98f, 8)), Sample("s3", "Vacances Bretagne.mp4", 22f, vec(0.97f, 7), true)))
    private fun fill() {
        Store.save(Person("q", "Papi André", 1, listOf(Sample("t1", "Repas de Noël.mp4", 64f, vec(0.1f, 30))))); Store.save(nath)
        Store.add(Hunt("h2", "Interviews de Papi", "q", 1, listOf(Media("x", "", "a.mp4"), Media("y", "", "b.mp4"))))
        Store.add(Hunt("h", "Souvenirs de Camille", "p", 2, listOf(media("a", "Mariage de Léa.mp4", 372f, 3, 0.86f, 0.12f, 0.41f), media("b", "Soirée karaoké.mp4", 214f, 5, 0.78f, 0.2f), media("c", "Réunion de famille.m4a", 655f, 8, 0.82f, 0.05f, 0.1f, 0.15f))))
    }

    /** Fait avancer les animations image par image : certaines ne s'arrêtent jamais, on ne peut pas attendre leur fin. */
    private fun run(frames: Int) = repeat(frames) { rule.runOnUiThread { androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }; org.robolectric.shadows.ShadowLooper.idleMainLooper(); rule.mainClock.advanceTimeBy(32) }

    private fun shot(name: String, dark: Boolean, start: List<String>, before: () -> Unit = {}, act: () -> Unit = {}) {
        rule.mainClock.autoAdvance = false; before()
        rule.setContent { TraqueTheme(dark) { Root(start) } }
        run(45); act(); run(60)
        val b = Bitmap.createBitmap(800, 1720, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { for (v in android.view.inspector.WindowInspector.getGlobalWindowViews()) { val at = IntArray(2).also { v.getLocationOnScreen(it) }
            android.graphics.Canvas(b).apply { val dialog = at[1] == 0 && v.height in 1..1719; if (dialog) { drawColor(0x99000000.toInt()); translate((800f - v.width) / 2, (1720f - v.height) / 2) }; v.draw(this) } } }
        File("build/captures").apply { mkdirs() }.resolve("$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun accueil() = shot("accueil", false, listOf("traques"))
    @Test fun traques() = shot("traques", false, listOf("traques"), ::fill)
    @Test fun voix() = shot("voix", false, listOf("voix"), ::fill)
    @Test fun personne() = shot("personne", false, listOf("voix", "personne:p"), ::fill)
    @Test fun nouvelle() = shot("nouvelle", false, listOf("traques", "nouvelle"), { fill(); Draft.files += android.net.Uri.parse("a:1") to "Mariage de Léa.mp4"; Draft.files += android.net.Uri.parse("a:2") to "Soirée karaoké.mp4"; Draft.files += android.net.Uri.parse("a:3") to "Réunion de famille.m4a" })
    private fun ready() { fill(); val h = Store.hunt("h")!!; Store.edit("h") { it.copy(medias = h.medias.map { m -> m.copy(choices = m.turns.indices.filter { i -> m.turns[i].voice == 2 }.associateWith { true }) }) }; val k = Store.hunt("h")!!; Store.edit("h") { it.copy(result = Result(412f, 38, wave(4, 64), "r.m4a", Judge.key(k, Store.person("p")))) } }
    @Test fun traque() = shot("traque", false, listOf("traques", "traque:h"), ::ready)
    @Test fun traqueNuit() = shot("traque_sombre", true, listOf("traques", "traque:h"), ::fill)
    @Test fun ecoute() = shot("ecoute", false, listOf("traques", "traque:h"), { fill(); Store.edit("h") { h -> h.copy(medias = h.medias.mapIndexed { i, m -> if (i == 0) m else Media(m.id, "", m.name) }) }; HuntService.now.value = HuntService.Now("h", "b", 0.46f, 130) })
    @Test fun piste() = shot("piste", false, listOf("traques", "traque:h", "piste:h/a"), ::fill)
    @Test fun pisteNuit() = shot("piste_sombre", true, listOf("traques", "traque:h", "piste:h/a"), ::fill)
    @Test fun reglages() = shot("reglages", false, listOf("traques", "traque:h"), ::fill) { rule.onNodeWithContentDescription("Réglages").performClick() }
    @Test fun supprimer() = shot("supprimer", false, listOf("voix", "personne:p"), ::fill) { rule.onNodeWithContentDescription("Supprimer").performClick() }
    private fun heard() { val m = media("e", "Karaoké chez Léa.m4a", 96f, 11, 0.9f, 0.2f, 0.1f); val f = Store.temp("extraits/t.pcm"); java.io.RandomAccessFile(f, "rw").use { it.setLength((96 * 88_200).toLong()) }
        Extract.state = Extract.State(m.name, 1f, Heard(m.voices.map { Found(it.print, it.seconds) }, m.turns.map { Passage(it.start, it.end, it.voice, it.print, it.shared) }, m.shape.map { it * it * 0.2f }.toFloatArray()), f) }
    @Test fun extrait() = shot("extrait", false, listOf("voix", "extrait"), ::heard) { rule.onNodeWithText("Voix A").performClick(); rule.onNodeWithText("Qui est-ce ?").performTextInput("Camille") }
    @Test fun passage() = shot("passage", false, listOf("voix", "extrait"), ::heard) { rule.onNodeWithText("Montrer un passage").performClick() }
    @Test fun extraitVide() = shot("extrait_vide", false, listOf("voix", "extrait"))
    @Test fun extraitEcoute() = shot("extrait_ecoute", true, listOf("voix", "extrait"), { Extract.state = Extract.State("Karaoké chez Léa.m4a", 0.38f) })
    @Test fun infos() = shot("infos", false, listOf("traques", "infos"), ::fill)
    @After fun reset() { HuntService.now.value = null; Extract.clear(); Draft.files.clear(); Store.people.value = emptyList(); Store.hunts.value = emptyList() }
}
