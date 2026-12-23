package com.huss.valley

import org.junit.Assert.assertEquals
import org.junit.Test

class GameTest {
    @Test fun saveRoundTrip() {
        val s = Save(aura = 100, ranged = 7)
        s.buy("TWIN SPORKS", 40)
        val t = Save.decode(s.encode())
        assertEquals(60, t.aura)
        assertEquals(7, t.ranged)
    }
}
