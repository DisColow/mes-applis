package com.discolow.echo

import com.discolow.echo.audio.Sound
import com.discolow.echo.data.Langs
import com.discolow.echo.data.SUNG
import com.discolow.echo.data.Source
import com.discolow.echo.voice.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Clone et fait parler pour de bon, avec les vrais modèles : ECHO_MOTEUR=dossier des fichiers du moteur, ECHO_WAV=des
 * extraits (WAV de 16 bits, une voie, 16 000 Hz) séparés par des virgules, ECHO_LANGUES=fr,en…, ECHO_SORTIE=dossier,
 * et au besoin ECHO_TEXTE=fichier du texte à dire, ECHO_VITESSE=0.7 à 1.4, ECHO_FORT=1 pour renforcer la ressemblance, ECHO_TON=joie,colere…, ECHO_FORCE=0.6 à 1.4 et
 * ECHO_CHANSON=jacques,lune… pour chanter (ECHO_MOTEUR doit contenir pas-ton.onnx).
 */
class VoixTest {
    @Test fun cloneEtParle() {
        val dir = System.getenv("ECHO_MOTEUR"); assumeTrue(dir != null)
        val out = File(System.getenv("ECHO_SORTIE")!!).apply { mkdirs() }
        val strong = System.getenv("ECHO_FORT") == "1"
        val speed = System.getenv("ECHO_VITESSE")?.toFloat() ?: 1f
        val tones = Tones(File("src/main/assets/tons.bin").inputStream())
        Engine(File(dir!!), 1).use { e -> Printer(File(dir, "empreinte.onnx")).use { p ->
            for (f in System.getenv("ECHO_WAV")!!.split(',')) {
                val who = File(f).nameWithoutExtension
                val s = Sound.speech(Sound.loadWav(File(f)).let { x -> FloatArray(x.size) { x[it] / 32768f } }, 16000)
                val prints = Sound.pieces(s.sound, 16000).map { p.print(it).toList() }
                val r = Prints.blend(listOf(Source(who, 0f, prints)))
                println("$who : ${s.sound.size / 16000f} s de voix, écart ${s.clean} dB, ${prints.size} morceaux, part gardée ${r.shares[0]}")
                for (l in System.getenv("ECHO_LANGUES")!!.split(',').map { Langs[it] }) {
                  for (song in System.getenv("ECHO_CHANSON")?.split(',').orEmpty()) {
                    // Un extrait chanté par la même personne, s'il existe à côté : voix_chant.wav.
                    val sang = File(f.removeSuffix(".wav") + "_chant.wav").takeIf { it.exists() && System.getenv("ECHO_SANS_CHANT") == null }?.let { Sound.speech(Sound.loadWav(it).let { x -> FloatArray(x.size) { x[it] / 32768f } }, 16000).sound }
                    val own = sang?.let { x -> Tones.own(listOf(Source("chant", 0f, Sound.pieces(x, 16000).map { p.print(it).toList() }, SUNG)), SUNG, r.print) }
                    val vs = Song[song].verses(l.code, System.getenv("ECHO_TEXTE")?.let { File(it).readText() }); val said = vs.map { e.say(it.text, tones.mood(Tone.PLAIN, r.print, own), l, 0.95f, strong) }
                    val hz = said.map { Pitch.usual(Pitch.track(it, Engine.RATE)) }.sorted()[said.size / 2]; val base = Singer.key(vs, hz, sang?.let { Pitch.usual(Pitch.track(it, 16000)) } ?: 0f); val beat = Song[song].beat
                    println("$song : voix à $hz Hz, note de repos $base Hz")
                    Sound.saveWav(File(out, "${who}_${l.code}_${song}_dit.wav"), said.reduce { a, b -> a + b }, Engine.RATE)
                    Sound.saveWav(File(out, "${who}_${l.code}_${song}.wav"), Singer.join(said.mapIndexed { i, y -> Singer.sing(y, Engine.RATE, vs[i].takes, vs[i].notes, base, beat) }, vs, beat, Engine.RATE), Engine.RATE)
                  }
                  if (System.getenv("ECHO_CHANSON") == null) for (tone in (System.getenv("ECHO_TON") ?: "neutre").split(',').map { Tone[it] }) {
                    val t = System.nanoTime()
                    val mood = tones.mood(tone, r.print, force = System.getenv("ECHO_FORCE")?.toFloat() ?: 1f)
                    val y = Script.lines(System.getenv("ECHO_TEXTE")?.let { File(it).readText() } ?: l.sample, l).map { e.say(it.text, mood, l, speed, strong) }.reduce { a, b -> a + b }
                    val sec = y.size / Engine.RATE.toFloat()
                    println("$who ${l.code} ${"%.1f".format(sec)} s, calcul ${"%.1f".format((System.nanoTime() - t) / 1e9)} s")
                    Sound.saveWav(File(out, "${who}_${l.code}_${if (tone == Tone.PLAIN) (if (strong) "1.5" else "1.0") else tone.id}.wav"), Sound.resample(y, Engine.RATE, 44100), 44100)
                  }
                }
            }
        } }
    }
}
