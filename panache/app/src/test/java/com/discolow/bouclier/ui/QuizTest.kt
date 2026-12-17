package com.discolow.bouclier.ui

import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import com.discolow.bouclier.data.Escalation
import com.discolow.bouclier.data.QuizBank
import com.discolow.bouclier.data.QuizTheme
import com.discolow.bouclier.data.Store
import com.discolow.bouclier.data.agree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import android.os.Looper
import com.discolow.bouclier.data.QuizLevel
import java.time.Duration
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class QuizTest {
    @Test
    fun questionsBienFormees() {
        val all = QuizBank.all
        assertEquals(all.size, all.map { it.id }.toSet().size)
        for (q in all) {
            assertTrue(q.id, q.options.size >= 2 && q.correct in q.options.indices)
            assertEquals(q.id, q.options.size, q.options.toSet().size)
            assertTrue(q.id, q.text.isNotBlank() && q.explanation.isNotBlank() && q.context.isNotBlank())
            q.feedbacks?.let { assertEquals(q.id, q.options.size, it.size) }
            for (t in listOf(q.text, q.explanation, q.context) + q.options) assertFalse(t, agree(t, 1).contains('{') || agree(t, 1).contains('}'))
        }
    }

    @Test
    fun beaucoupDeSituations() {
        assertTrue(QuizBank.written.size >= 70)
        for (t in QuizTheme.entries) assertTrue(t.name, QuizBank.of(t).size >= 20)
        // Des lieux variés.
        val places = QuizBank.all.filter { !it.ordered }.map { it.context }.toSet()
        assertTrue(places.size >= 40)
    }

    @Test
    fun fichesLieesExistent() {
        for (q in QuizBank.all) q.ref?.let { ref ->
            val (kind, id) = ref.split("/", limit = 2)
            if (kind == "ESC") assertTrue(ref, Escalation.byId(id) != null)
            else assertTrue(ref, Kind.valueOf(kind).articles.any { it.id == id })
        }
    }

    @Test
    fun tirage() {
        for (t in QuizTheme.entries) {
            val s = QuizBank.draw(t, 10, emptySet(), Random(1))
            assertEquals(t.name, 10, s.size)
            assertEquals(t.name, 10, s.map { it.id }.toSet().size)
            assertTrue(t.name, s.count { it.ordered } <= 3)
        }
        // Les questions ratées reviennent.
        val missed = QuizBank.of(QuizTheme.LOI).take(3).map { it.id }.toSet()
        val s = QuizBank.draw(QuizTheme.LOI, 10, missed, Random(2))
        assertEquals(3, s.count { it.id in missed })
    }

    private fun scroll(v: View?): ScrollView? = when (v) {
        is ScrollView -> v
        is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { scroll(v.getChildAt(it)) }
        else -> null
    }

    @Test
    fun leScrollEstGardeAuRetour() {
        Store(RuntimeEnvironment.getApplication()).accepted = true
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().visible().get()
        a.go(ArticleListScreen(Kind.ATTITUDE))
        shadowOf(Looper.getMainLooper()).idle()
        val list = a.top
        scroll(a.shownView)!!.scrollTo(0, 400)
        val y = scroll(a.shownView)!!.scrollY
        assertTrue(y > 0)
        a.go(ArticleScreen(Kind.ATTITUDE, "groupe"))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, scroll(a.shownView)!!.scrollY)
        assertEquals(y, list.scrollY)
        a.back()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(y, scroll(a.shownView)!!.scrollY)
    }

    @Test
    fun niveauxDuChrono() {
        for (q in QuizBank.all) {
            val t = QuizLevel.entries.map { it.seconds(q) }
            // Plus le niveau est difficile, moins on a de temps ; jamais moins de 3 s.
            assertTrue(q.id, t.zipWithNext().all { (x, y) -> x > y } && t.last() >= 3)
        }
        assertEquals(20, QuizLevel.points(1f))
        assertEquals(10, QuizLevel.points(0f))
    }

    @Test
    fun leTempsSEcoule() {
        val s = Store(RuntimeEnvironment.getApplication()).apply { accepted = true; quizMissed = emptySet() }
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().visible().get()
        val quiz = QuizScreen(QuizTheme.LOI, level = QuizLevel.EXPERT)
        a.go(quiz)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(quiz.deadline > 0)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(60))
        // Sans réponse : la question est comptée comme ratée et la réponse s'affiche.
        assertEquals(1, s.quizMissed.size)
        assertTrue(text(a.shownView).contains("Temps écoulé"))
        assertEquals(0, quiz.points)
    }

    @Test
    fun animationsEntreLesEcrans() {
        val s = Store(RuntimeEnvironment.getApplication()).apply { accepted = true }
        for (m in 0..2) {
            s.motion = m
            val a = Robolectric.buildActivity(MainActivity::class.java).setup().visible().get()
            a.go(QuizHomeScreen())
            a.back()
            a.go(SettingsScreen())
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
            // À la fin de l'animation, il ne reste que l'écran affiché, net et à sa place.
            val stage = a.shownView!!.parent as ViewGroup
            assertEquals(1, stage.childCount)
            assertEquals(1f, a.shownView!!.alpha)
            assertEquals(0f, a.shownView!!.translationX)
        }
    }

    private fun text(v: View?): String = when (v) {
        is android.widget.TextView -> v.text.toString()
        is ViewGroup -> (0 until v.childCount).joinToString(" ") { text(v.getChildAt(it)) }
        else -> ""
    }
}
