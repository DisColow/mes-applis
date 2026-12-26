package com.discolow.echo

import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.core.content.FileProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.discolow.echo.audio.Audio
import com.discolow.echo.audio.Files
import com.discolow.echo.audio.Player
import com.discolow.echo.audio.Recorder
import com.discolow.echo.audio.Sound
import com.discolow.echo.data.*
import com.discolow.echo.ui.Draft
import com.discolow.echo.ui.MainActivity
import com.discolow.echo.voice.Numbers
import com.discolow.echo.voice.Printer
import com.discolow.echo.voice.Prints
import com.discolow.echo.voice.Song
import com.discolow.echo.voice.Tone
import com.discolow.echo.work.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** De bout en bout dans un émulateur : téléchargement du moteur, import de fichiers, clonage, traduction, parole, export. */
@RunWith(AndroidJUnit4::class)
class EssaiCompletTest {
    private val ins = InstrumentationRegistry.getInstrumentation()
    private val c = ins.targetContext
    private fun log(s: String) { Log.i("ESSAI", s) }
    private fun wait(what: String, seconds: Int, ok: () -> Boolean) { val end = System.currentTimeMillis() + seconds * 1000; while (!ok()) { if (System.currentTimeMillis() > end) { shot("bloque"); fail("trop long : $what") }; Thread.sleep(100) } }
    private fun shot(name: String) { val b = ins.uiAutomation.takeScreenshot() ?: return; File(c.getExternalFilesDir(null), "captures").apply { mkdirs() }.resolve("$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }

    @Test fun toutLeParcours() {
        for (p in listOf("POST_NOTIFICATIONS", "RECORD_AUDIO")) ins.uiAutomation.grantRuntimePermission(c.packageName, "android.permission.$p")

        // Trois fichiers partagés vers Écho, comme depuis une messagerie.
        val dir = File(c.cacheDir, "partage").apply { mkdirs() }
        val uris = listOf("voix.mp3", "vocal.ogg", "video.mp4").map { n -> File(dir, n).also { f -> ins.context.assets.open(n).use { i -> f.outputStream().use { i.copyTo(it) } } }.let { FileProvider.getUriForFile(c, "com.discolow.echo.sons", it) } }
        c.startActivity(Intent(c, MainActivity::class.java).setAction(Intent.ACTION_SEND_MULTIPLE).setType("audio/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        wait("lecture des fichiers", 60) { Draft.takes.size == 3 && Draft.takes.none { it.loading } }
        for (t in Draft.takes) { log("${t.name} : ${t.seconds} s, écart ${t.clean} dB, ${t.error}"); assertNull(t.name, t.error); assertTrue(t.name, t.seconds > 6) }
        Thread.sleep(1500); shot("sources")

        ins.runOnMainSync { Pack.download(c) }
        wait("début du téléchargement", 60) { (Pack.progress.value?.done ?: 0) > 30_000_000 || Pack.ready.value }
        ins.uiAutomation.executeShellCommand("cmd statusbar expand-notifications").close(); Thread.sleep(2500); shot("notification_telechargement")
        ins.uiAutomation.executeShellCommand("cmd statusbar collapse").close()
        wait("téléchargement du moteur", 900) { assertNull(Pack.error.value); Pack.ready.value }
        log("moteur téléchargé")

        var t = System.currentTimeMillis()
        val v = runBlocking { Studio.clone(c, null, "Essai", Draft.good) {} }
        log("clonage en ${System.currentTimeMillis() - t} ms, ${v.sources.sumOf { it.prints.size }} morceaux")
        assertTrue(Store.original(v.id).exists()); assertEquals(listOf(1f, 1f, 1f), Prints.blend(v.sources).shares)

        // Le micro, puis la plus longue lecture possible : six minutes à 44 100 Hz tiennent en mémoire et servent toutes au clonage.
        val r = Recorder(); assertTrue(r.start()); Thread.sleep(3000); val heard = r.stop(); log("micro : ${heard.seconds} s"); assertTrue(heard.seconds in 2f..4f)
        t = System.currentTimeMillis()
        val one = Sound.resample(Draft.good.first().sound, Prints.RATE, Recorder.RATE)
        val long = Studio.listen("long", "Longue lecture", Audio(FloatArray(Recorder.RATE * Recorder.MOST) { one[it % one.size] }, Recorder.RATE))
        log("longue lecture : ${long.seconds} s gardées en ${System.currentTimeMillis() - t} ms"); assertNull(long.error); t = System.currentTimeMillis()
        val w = runBlocking { Studio.clone(c, null, "Longue", listOf(long)) {} }
        log("clonage long en ${System.currentTimeMillis() - t} ms, ${w.sources.single().prints.size} morceaux"); assertEquals(50, w.sources.single().prints.size)
        assertTrue(Prints.likeness(v.print, w.print) > 0.8f)

        assertEquals("quatorze heures trente", Numbers.spell("14h30", "fr"))
        assertEquals("tres millones doscientos mil", Numbers.spell("3200000", "es")); assertFalse(Numbers.spell("27", "ja").any { it.isDigit() })

        val said = runBlocking { Translate.run("Bonjour, il fait très beau aujourd'hui.\nÀ demain !", Langs["fr"], Langs["en"]) }
        log("traduction : $said"); assertTrue(said, said.contains("today", true) && said.contains("\n"))

        for ((lang, text, strong) in listOf(Triple("en", said, false), Triple("ja", Langs["ja"].sample, false), Triple("es", "Tengo 21 años.", true))) {
            t = System.currentTimeMillis(); val before = Store.clips.value.size
            ins.runOnMainSync { Studio.speak(c, v, Langs[lang], text, 1f, strong) }
            if (lang == "ja") { wait("progression", 120) { (Studio.job.value?.part ?: 0f) > 0.2f }; ins.uiAutomation.executeShellCommand("cmd statusbar expand-notifications").close(); Thread.sleep(2000); shot("notification_parole"); ins.uiAutomation.executeShellCommand("cmd statusbar collapse").close() }
            wait("parole en $lang", 400) { assertNull(Studio.error.value); Store.clips.value.size > before && Studio.job.value == null }
            val k = Store.clips.value.first(); log("$lang : ${k.seconds} s de voix en ${System.currentTimeMillis() - t} ms")
            assertTrue(k.seconds in 0.8f..15f)
            val x = Sound.loadWav(Store.sound(k)).let { s -> FloatArray(s.size) { s[it] / 32768f } }
            val same = Printer(File(Pack.dir(c), "empreinte.onnx")).use { Prints.likeness(it.print(Sound.resample(x, Studio.RATE, Prints.RATE)).toList(), v.print) }
            log("$lang : ressemblance $same"); assertTrue("$same", same > 0.55f)
        }
        // Compléter la voix : un passage en colère et un passage chanté, rangés à part de la voix ordinaire.
        val some = Draft.good.first()
        val more = runBlocking { Studio.clone(c, v, v.name, listOf(some.on("colere"), some.on(SUNG))) {} }
        assertEquals(v.id, more.id); assertEquals(v.sources.size + 2, more.sources.size); assertEquals(v.print, more.print); assertTrue("${more.sources.last().pitch}", more.sources.last().pitch in 65f..500f)
        assertEquals(1, Store.voices.value.count { it.id == v.id })
        for ((what, tone, song) in listOf(Triple("colère", Tone.ANGRY, null), Triple("chant", Tone.PLAIN, Song["jacques"]))) {
            t = System.currentTimeMillis(); val before = Store.clips.value.size
            ins.runOnMainSync { Studio.speak(c, more, Langs["fr"], if (song != null) song.lyrics("fr")!! else "Mais qui a mangé mon gâteau ?", 1f, false, tone, 1f, song) }
            if (song != null) { wait("chant en route", 200) { (Studio.job.value?.part ?: 0f) > 0.3f }; ins.uiAutomation.executeShellCommand("cmd statusbar expand-notifications").close(); Thread.sleep(2000); shot("notification_chant"); ins.uiAutomation.executeShellCommand("cmd statusbar collapse").close() }
            wait(what, 600) { assertNull(Studio.error.value); Store.clips.value.size > before && Studio.job.value == null }
            val k = Store.clips.value.first(); log("$what : ${k.seconds} s en ${System.currentTimeMillis() - t} ms"); assertTrue(k.seconds in if (song != null) 16f..24f else 0.8f..8f)
            assertEquals(song?.name, k.song)
        }
        val k = Store.clips.value.first(); val m = File(dir, "essai.m4a"); Files.m4a(Store.sound(k), m, Studio.RATE, "essai"); Files.publish(c, m, "essai.m4a")
        val back = Files.open(c, FileProvider.getUriForFile(c, "com.discolow.echo.sons", m)); log("m4a relu : ${back.seconds} s"); assertEquals(k.seconds, back.seconds, 0.2f)
        ins.runOnMainSync { Player.play(k.id, Store.sound(k)) }; Thread.sleep(300); log("lecteur : ${Player.now.value?.playing}")
        shot("fin")
        // Annuler en route ne laisse ni travail ni création.
        val count = Store.clips.value.size
        ins.runOnMainSync { Studio.speak(c, v, Langs["fr"], Langs["fr"].sample.repeat(5), 1f, false) }
        wait("départ", 60) { (Studio.job.value?.part ?: 0f) > 0.02f }; ins.runOnMainSync { Studio.cancel(c) }; Thread.sleep(3000)
        assertNull(Studio.job.value); assertEquals(count, Store.clips.value.size)
    }
}
