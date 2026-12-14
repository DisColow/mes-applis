package com.discolow.defile.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import com.discolow.defile.service.Journal
import com.discolow.defile.service.Prefs
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Rend les écrans en images PNG dans build/preview (pour le README). Lancer avec PREVIEW=1. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class PreviewTest {

    @Before
    fun only() = assumeTrue(System.getenv("PREVIEW") == "1")

    private fun active(on: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        Settings.Secure.putString(
            app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            if (on) "com.discolow.defile/com.discolow.defile.service.ScrollService" else "",
        )
        if (on && Journal.lines().isEmpty()) {
            Journal.running = true
            Journal.status = "YouTube Shorts : vidéo à 64 %"
            Journal.log("YouTube Shorts : lecteur repéré")
            Journal.log("YouTube Shorts : fin de la barre de progression → vidéo suivante")
            Journal.log("YouTube Shorts : la vidéo recommence → vidéo suivante")
            Journal.log("Instagram Reels : lecteur repéré")
            Journal.log("Instagram Reels : la vidéo recommence → vidéo suivante")
            val p = Prefs(app)
            repeat(27) { p.countOne() }
        }
    }

    private fun render(name: String) {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val content = activity.window.decorView.findViewById<ViewGroup>(android.R.id.content)
        val scroll = content.getChildAt(0) as ViewGroup
        val inner = scroll.getChildAt(0)
        val w = 1200
        inner.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        inner.layout(0, 0, inner.measuredWidth, inner.measuredHeight)
        val bmp = Bitmap.createBitmap(inner.measuredWidth, inner.measuredHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Palette.of(activity).bg)
        inner.draw(canvas)
        val out = File("build/preview").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun ecranPrincipal() { active(true); render("ecran-principal") }

    @Test
    fun ecranPrincipalSombre() {
        RuntimeEnvironment.setQualifiers("+night")
        active(true)
        render("ecran-principal-sombre")
    }

    @Test
    fun aActiver() { active(false); render("a-activer") }

    @Test
    fun logo() {
        val ctx = RuntimeEnvironment.getApplication()
        val size = 432
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val d = ctx.getDrawable(com.discolow.defile.R.mipmap.ic_launcher)!!
        d.setBounds(0, 0, size, size)
        d.draw(Canvas(bmp))
        File(File("build/preview").apply { mkdirs() }, "logo.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
