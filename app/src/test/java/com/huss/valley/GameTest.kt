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

    @Test fun oldSaveStillLoads() {
        val s = Save.decode("v2;500,4,1,0,0,0,3,9,0,120,1,8,1,7;TWIN SPORKS;0,0,0,0,0;")
        assertEquals(500, s.aura)
        assertEquals(4, s.weapon)
        assertEquals(Content.firstShield, s.shield)
    }

    @Test fun replacedWeaponIsDropped() {
        val g = Game(Save())
        g.startRun()
        g.loot.clear()
        g.take(Loot(g.p.cx, g.p.y + g.p.h, Drop.GEAR, gear = Gear(3)))
        assertEquals(3, g.melee.id)
        assertEquals(1, g.loot.single().gear!!.id)
    }
}
