package com.discolow.jeveux.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReframeTest {
    @Test fun infinitive() {
        val s = Reframe.suggestions("Il faut ranger la cuisine avant de sortir")
        assertTrue(s.toString(), "Je choisis de ranger la cuisine avant de sortir." in s)
    }

    @Test fun elision() {
        val s = Reframe.suggestions("Je dois appeler ma tante")
        assertTrue(s.toString(), "Je choisis d'appeler ma tante." in s)
    }

    @Test fun subjunctive() {
        val s = Reframe.suggestions("Il faut que je finisse ce dossier.")
        assertTrue(s.toString(), "Si je finisse ce dossier, c'est parce que je le choisis." in s)
    }

    @Test fun negativeBecomesARight() {
        val s = Reframe.suggestions("Il ne faut pas se plaindre")
        assertEquals("J'ai le droit de me plaindre, et je choisis si je le fais.", s.first())
    }

    @Test fun wantComesFirst() {
        val s = Reframe.suggestions("Je devrais faire du sport", "me promener le soir")
        assertEquals("Je veux me promener le soir.", s.first())
    }

    @Test fun wantAlreadyPhrased() {
        val s = Reframe.suggestions("Je devrais faire du sport", "je veux bouger un peu")
        assertEquals("Je veux bouger un peu.", s.first())
    }

    @Test fun pronominal() {
        val s = Reframe.suggestions("Je ne devrais pas m'arrêter")
        assertTrue(s.toString(), s.isNotEmpty())
        val t = Reframe.suggestions("Il faut s'habiller correctement")
        assertTrue(t.toString(), "Je choisis de m'habiller correctement." in t)
    }

    @Test fun unknownPhrase() {
        val s = Reframe.suggestions("Être toujours disponible")
        assertTrue(s.toString(), s.any { it.startsWith("Je choisis d'être") })
    }
}
