package com.huss.valley

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    private fun rushAgainstDummy(): Game {
        val g = Game(Save(), kotlin.random.Random(1))
        g.startRun()
        g.enemies.clear()
        val e = Foes.make(g, Kind.GYMBRO, g.p.x + 40f, g.p.y + g.p.h, false)
        e.hp = 100000; e.maxHp = 100000
        g.enemies.add(e)
        g.hussTarget = e
        g.hussT = HUSS_OFFER
        g.startHuss()
        return g
    }

    private fun Game.run(seconds: Float) { repeat((seconds * 60).toInt()) { step(1f / 60f) } }

    @Test fun hussRushOnlyHitsWhenYouPress() {
        val g = rushAgainstDummy()
        g.run(1.5f)
        assertEquals(1, g.rushHits)
        g.run(1.5f)
        assertTrue(!g.rushing)
        assertEquals(1, g.rushHits)
    }

    @Test fun mashingFillsTheRushAndShouts() {
        val g = rushAgainstDummy()
        var shouts = 0
        var taps = 0
        while (g.rushing && taps < 40) {
            g.input.set(Btn.MELEE, true); g.run(.05f)
            g.input.set(Btn.MELEE, false); g.run(.05f)
            shouts += g.sounds.count { it == Snd.SHOUT1 || it == Snd.SHOUT2 || it == Snd.SHOUT3 }
            g.sounds.clear()
            taps++
        }
        assertEquals(g.rushMax, g.rushHits)
        assertEquals(g.rushMax, shouts)
    }

    @Test fun holdingThrowInMidAirAimsThenThrowsAlongTheStick() {
        val g = Game(Save(), kotlin.random.Random(1))
        g.startRun()
        g.enemies.clear()
        g.p.y = 60f; g.p.ground = false
        g.input.set(Btn.RANGED, true)
        g.input.aimX = 0f; g.input.aimY = -1f
        val from = g.p.y
        g.run(.5f)
        assertTrue(g.aiming)
        assertTrue("barely falls in bullet time", g.p.y - from < 12f)
        assertTrue(g.shots.isEmpty())
        g.input.set(Btn.RANGED, false)
        g.run(.02f)
        assertTrue(!g.aiming)
        val shot = g.shots.first()
        assertTrue(shot.vy < 0f)
    }

    @Test fun noGapIsTooTightToWalkUnder() {
        val rng = kotlin.random.Random(7)
        repeat(200) {
            val l = Level.generate(rng, it % 10, Mod.NONE, 6, it % 2 == 1, it % 3)
            for (x in 0 until l.width) {
                var room = -100
                for (y in ROWS - 1 downTo 0) if (l.tile(x, y) == SOLID) {
                    assertTrue("tight gap at $x,$y", room !in 1..2)
                    room = 0
                } else room++
            }
        }
    }

    @Test fun townsHaveDeadEndsAndCanBeWalkedToTheParty() {
        val g = Game(Save(), kotlin.random.Random(3))
        g.startRun()
        repeat(TOWNS) { n ->
            val areas = g.town.areas
            assertTrue(areas.any { it.leaf && it.exit == null })
            // Every street can be reached and left again.
            for (i in 1 until areas.size) {
                g.enterArea(i, areas[i].parent)
                assertTrue(areas[i].doors.any { it.to == areas[i].parent })
            }
            val exit = areas.indexOfFirst { it.exit != null }
            g.enterArea(exit, areas[exit].parent)
            g.enemies.clear()
            g.useDoor(areas[exit].doors.first { it.to < 0 })
            if (n < TOWNS - 1) { g.pickPerk(0); g.pickPerk(0) }
        }
        assertTrue(g.won)
    }
}
