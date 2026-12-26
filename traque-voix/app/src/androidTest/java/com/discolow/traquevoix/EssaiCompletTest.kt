package com.discolow.traquevoix

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.FileProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.discolow.traquevoix.audio.*
import com.discolow.traquevoix.data.*
import com.discolow.traquevoix.ui.*
import com.discolow.traquevoix.work.HuntService
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** De bout en bout dans un émulateur, en touchant l'écran : extrait, traque dans une vidéo avec musique, vérification, fichier final. */
@RunWith(AndroidJUnit4::class)
class EssaiCompletTest {
    private val ins = InstrumentationRegistry.getInstrumentation(); private val c = ins.targetContext; private val ui = ins.uiAutomation
    private fun log(s: String) { Log.i("ESSAI", s) }
    private fun shot(name: String) { val b = ui.takeScreenshot() ?: return; File(c.getExternalFilesDir(null), "captures").apply { mkdirs() }.resolve("$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    private fun wait(what: String, seconds: Int, ok: () -> Boolean) { val end = System.currentTimeMillis() + seconds * 1000; while (!ok()) { if (System.currentTimeMillis() > end) { shot("bloque"); fail("trop long : $what") }; calm(); Thread.sleep(150) } }
    private fun all(n: AccessibilityNodeInfo?): List<AccessibilityNodeInfo> = if (n == null) emptyList() else listOf(n) + (0 until n.childCount).flatMap { all(n.getChild(it)) }
    /** Une alerte du téléphone virtuel (« Pixel Launcher isn't responding ») peut couvrir l'appli : on la ferme. */
    private fun calm() { val l = all(ui.rootInActiveWindow); if (l.any { it.packageName == "android" && it.text?.contains("responding") == true }) { log("alerte du système fermée"); var n = l.firstOrNull { it.text?.toString() == "Wait" }; while (n != null && !n.isClickable) n = n.parent; n?.performAction(AccessibilityNodeInfo.ACTION_CLICK); Thread.sleep(1500) } }
    private fun find(t: String) = all(ui.rootInActiveWindow).firstOrNull { it.text?.contains(t) == true || it.contentDescription?.contains(t) == true }
    private fun tap(t: String) { var n: AccessibilityNodeInfo? = null; wait("« $t »", 20) { n = find(t); n != null }; while (n != null && !n!!.isClickable) n = n!!.parent; assertNotNull("« $t » ne se touche pas", n); n!!.performAction(AccessibilityNodeInfo.ACTION_CLICK); Thread.sleep(900) }
    private fun share(vararg names: String) {
        val dir = File(c.cacheDir, "partage").apply { mkdirs() }
        val uris = names.map { n -> File(dir, n).also { f -> ins.context.assets.open(n).use { i -> f.outputStream().use { i.copyTo(it) } } }.let { FileProvider.getUriForFile(c, "com.discolow.traquevoix.sons", it) } }
        val i = Intent(c, MainActivity::class.java).setType("audio/*").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        c.startActivity(if (uris.size == 1) i.setAction(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0]) else i.setAction(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris)))
    }

    @Test fun toutLeParcours() = try { parcours() } catch (e: Throwable) { shot("echec"); throw e }

    private fun parcours() {
        ui.grantRuntimePermission(c.packageName, "android.permission.POST_NOTIFICATIONS")
        c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); Thread.sleep(2500); calm(); shot("1_accueil")

        // Un extrait partagé vers l'appli.
        share("extrait.mp3"); wait("question", 20) { find("Que faire de ce fichier") != null }; Thread.sleep(600); shot("2_partage"); tap("Extrait d'une voix"); var t = System.currentTimeMillis()
        Thread.sleep(800); shot("3_ecoute_extrait"); wait("écoute de l'extrait", 240) { Extract.state.let { it?.heard != null || it?.error != null } }
        assertNull(Extract.state!!.error); log("extrait : ${Extract.state!!.heard!!.voices.size} voix, ${Extract.state!!.seconds} s, en ${System.currentTimeMillis() - t} ms"); assertEquals(1, Extract.state!!.heard!!.voices.size); assertEquals(12.5f, Extract.state!!.seconds, 0.3f)
        var field: AccessibilityNodeInfo? = null; wait("champ du prénom", 20) { field = all(ui.rootInActiveWindow).firstOrNull { it.isEditable }; field != null }; Thread.sleep(600); field!!.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "Nath") }); Thread.sleep(600); shot("4_extrait")
        tap("Suivre cette voix"); wait("voix enregistrée", 20) { Store.people.value.size == 1 }; Thread.sleep(1200); shot("5_personne"); assertTrue(Store.clip(Store.people.value[0].samples[0]).length() > 50_000)

        // Une vidéo avec de la musique et une autre personne, plus un message vocal.
        share("video.mp4", "autre.ogg"); wait("nouvelle traque", 20) { Draft.files.size == 2 }; Thread.sleep(1200); shot("6_nouvelle"); t = System.currentTimeMillis(); tap("Lancer la traque")
        wait("départ", 60) { (HuntService.now.value?.part ?: 0f) > 0.1f }; Thread.sleep(500); shot("7_analyse"); ui.executeShellCommand("cmd statusbar expand-notifications").close(); Thread.sleep(2000); shot("8_notification"); ui.executeShellCommand("cmd statusbar collapse").close()
        wait("écoute des fichiers", 600) { Store.hunts.value[0].medias.all { it.done || it.error != null } && HuntService.now.value == null }
        val h = Store.hunts.value[0]; val p = Store.people.value[0]; log("traque en ${System.currentTimeMillis() - t} ms")
        for (m in h.medias) { assertNull(m.name, m.error); for (j in Judge.judge(h, m, p)) log("${m.name} ${"%.1f".format(j.turn.start)}-${"%.1f".format(j.turn.end)} voix ${j.turn.voice} ${"%.2f".format(j.score)} ${j.level}") }
        val v = h.medias.first { it.name == "video.mp4" }; assertEquals(45.8f, v.seconds, 0.4f); val yes = Judge.judge(h, v, p).filter { it.level == Level.YES }.map { it.turn }
        fun at(s: Float) = yes.any { s >= it.start && s <= it.end }
        for (s in listOf(3f, 6f, 9f, 22f, 25f, 28f, 40f, 43f)) assertTrue("à $s s, c'est la personne", at(s)); for (s in listOf(13f, 14.5f, 16f, 18f, 19f, 32f, 34f, 36f)) assertFalse("à $s s, c'est quelqu'un d'autre", at(s))
        Thread.sleep(1500); shot("9_traque")

        tap("video.mp4"); Thread.sleep(1200); shot("10_piste"); tap("Écouter 0:0"); wait("lecture", 10) { Player.now.value?.playing == true }; log("lecture d'un passage"); ins.runOnMainSync { Player.stop() }; tap("Retour")
        tap("Créer le fichier audio"); wait("fichier final", 120) { Store.hunts.value[0].result != null }; Thread.sleep(1200); shot("11_resultat")
        val r = Store.hunts.value[0].result!!; val f = Store.result(h, r); log("résultat : ${r.seconds} s, ${r.count} passages, ${f.length()} octets"); assertEquals(3, r.count); assertTrue("${r.seconds}", r.seconds in 22f..25f)
        // Le fichier produit se relit, avec la bonne durée et du son.
        var n = 0L; var e = 0.0; Files.open(c, FileProvider.getUriForFile(c, "com.discolow.traquevoix.sons", File(c.cacheDir, "partage/relu.m4a").also { f.copyTo(it, true) }), 600, {}) { l, _, _ -> n += l.size; for (x in l) e += x * x }
        log("relu : ${n / 44100f} s, volume ${Math.sqrt(e / n)}"); assertEquals(r.seconds, n / 44100f, 0.3f); assertTrue(Math.sqrt(e / n) > 0.03)
        tap("Enregistrer"); wait("rangé dans Musique", 20) { find("Musique/Traque-voix") != null }
        tap("Réglages"); Thread.sleep(800); shot("12_reglages"); tap("Annuler")
        // Rien ne se perd si l'appli est relancée.
        Store.init(c); assertEquals(1, Store.hunts.value.size); assertEquals(v.turns.size, Store.hunts.value[0].medias.first { it.id == v.id }.turns.size); assertNotNull(Store.hunts.value[0].result)
    }
}
