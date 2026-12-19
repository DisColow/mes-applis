package com.discolow.elan.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ReframeTest {
    @Test
    fun retireLesIlFaut() {
        assertEquals("ranger avant de me coucher", Reframe.action("Il faut ranger avant de me coucher"))
        assertEquals("répondre tout de suite", Reframe.action("Je dois répondre tout de suite."))
        assertEquals("être parfait", Reframe.action("il faut être parfait !"))
        assertEquals("finir avant de me reposer", Reframe.action("Je devrais finir avant de me reposer"))
        assertEquals("tout contrôler", Reframe.action("Tout contrôler"))
    }

    @Test
    fun elision() {
        assertEquals("Je choisis d'arriver à l'heure, parce que…", Reframe.suggest("arriver à l'heure", Reframe.Want.YES))
        assertEquals("Je n'ai pas besoin d'être parfait.", Reframe.suggest("Il faut être parfait", Reframe.Want.NO))
        assertEquals("Je n'ai pas besoin de tout contrôler.", Reframe.suggest("tout contrôler", Reframe.Want.NO))
        assertEquals("Je peux ranger quand ça a du sens pour moi, pas toujours.", Reframe.suggest("Je dois ranger", Reframe.Want.A_BIT))
        assertEquals("", Reframe.suggest("  ", Reframe.Want.YES))
    }
}
