package com.discolow.emdr.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolTest {

    private fun session(vararg sets: SetNote) = Session(start = 0).apply { this.sets.addAll(sets) }

    @Test
    fun proposeDeRevenirALaCibleApresPlusieursSeries() {
        val s = session()
        repeat(Protocol.CHECK_EVERY - 1) { s.sets.add(SetNote(Phases.DESENSITIZATION)) }
        assertEquals(Protocol.Advice.CONTINUE, Protocol.afterDesensitizationSet(s, 60_000))
        s.sets.add(SetNote(Phases.DESENSITIZATION))
        assertEquals(Protocol.Advice.CHECK_TARGET, Protocol.afterDesensitizationSet(s, 60_000))
        // Une mesure remet le compteur à zéro.
        s.sets.last().sud = 4
        s.sets.add(SetNote(Phases.DESENSITIZATION))
        assertEquals(Protocol.Advice.CONTINUE, Protocol.afterDesensitizationSet(s, 60_000))
    }

    @Test
    fun proposeDeRefermerQuandLaSeanceEstTropLongue() {
        val s = session(SetNote(Phases.DESENSITIZATION))
        assertEquals(Protocol.Advice.CLOSE, Protocol.afterDesensitizationSet(s, Protocol.MAX_MINUTES * 60_000L))
    }

    @Test
    fun suiteSelonLaPerturbation() {
        assertEquals(Protocol.AfterSud.INSTALLATION, Protocol.afterSudCheck(0))
        assertEquals(Protocol.AfterSud.ASK_ECOLOGICAL, Protocol.afterSudCheck(1))
        assertEquals(Protocol.AfterSud.CONTINUE, Protocol.afterSudCheck(4))
    }

    @Test
    fun installationFinieAQuandLaPhraseEstVraie() {
        assertTrue(Protocol.installationDone(session(SetNote(Phases.INSTALLATION, voc = 7))))
        assertFalse(Protocol.installationDone(session(SetNote(Phases.INSTALLATION, voc = 6))))
        assertTrue(Protocol.installationDone(session(SetNote(Phases.INSTALLATION, voc = 6), SetNote(Phases.INSTALLATION, voc = 6))))
        assertFalse(Protocol.installationDone(session(SetNote(Phases.INSTALLATION, voc = 5), SetNote(Phases.INSTALLATION, voc = 6))))
        val many = session(*Array(Protocol.MAX_INSTALLATION_SETS) { SetNote(Phases.INSTALLATION, voc = 3) })
        assertTrue(Protocol.installationDone(many))
    }

    @Test
    fun statutDeCloture() {
        val s = session(SetNote(Phases.DESENSITIZATION, sud = 0), SetNote(Phases.INSTALLATION, voc = 7)).apply { sudStart = 5; bodyClear = true }
        assertEquals(Phases.STATUS_COMPLETE, Protocol.closingStatus(s))
        s.bodyClear = false
        assertEquals(Phases.STATUS_PARTIAL, Protocol.closingStatus(s))
        val early = session(SetNote(Phases.DESENSITIZATION, sud = 4)).apply { sudStart = 6 }
        assertEquals(Phases.STATUS_PARTIAL, Protocol.closingStatus(early))
    }

    @Test
    fun croyancePositiveSuggeree() {
        assertEquals("J'ai des choix maintenant", Protocol.positiveFor("je suis impuissant(e) "))
        assertNull(Protocol.positiveFor("Je n'aime pas les lundis"))
        assertTrue(Protocol.isHeavy(8)); assertFalse(Protocol.isHeavy(7))
    }
}
