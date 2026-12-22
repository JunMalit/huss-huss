package com.huss.valley
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameTest {
    @Test fun gapsAreJumpable() {
        for (seed in 0..200) {
            var gap = 0
            for (h in Level.generate(Random(seed), seed % 5).ground) {
                gap = if (h >= ROWS) gap + 1 else 0
                assertTrue(gap <= 3)
            }
        }
    }
    @Test fun buyingAndSaving() {
        val s = Save(aura = 100)
        assertTrue(s.buy("Foil Wrap", 60))
        assertFalse(s.buy("Airhorn", 900))
        val t = Save.decode(s.encode())
        assertEquals(40, t.aura)
        assertTrue(t.has("Foil Wrap", 60))
    }
    @Test fun idleRunEventuallyEnds() {
        val g = Game(Save(), Random(1))
        g.startRun()
        repeat(60 * 120) { g.step(1f / 60) }
        assertEquals(Screen.OVER, g.screen)
    }
}
