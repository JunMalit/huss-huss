package com.huss.valley

import kotlin.math.*
import kotlin.random.Random

/** Towns: a small map of streets joined by crossroads, with dead ends and one or two ways out. */

const val TOWNS = 5

class TownDef(val name: String, val line: String, val mod: Mod, val biome: Int)

object Towns {
    val first = TownDef("HUSS VALLEY", "YOU ARE LATE TO THE PARTY! GET THERE BEFORE FOMO.", Mod.NONE, 0)
    val party = TownDef("THE PARTY", "THE PARTY IS JUST PAST ONE VERY LOUD DJ.", Mod.NONE, 4)
    val pool = listOf(
        TownDef("MOONPIE HEIGHTS", "GRAVITY CALLED IN SICK. EVERY JUMP IS A LIFESTYLE.", Mod.MOON, 2),
        TownDef("LOW BATTERY FALLS", "NOBODY PAID THE POWER BILL. MIND THE DARK.", Mod.BLACKOUT, 1),
        TownDef("FLAME WAR JUNCTION", "HOT TAKES ARE LEGAL. EVERYONE HITS HARDER, YOU TOO.", Mod.GLASS, 1),
        TownDef("HAPPY HOUR HOLLOW", "IT IS ALWAYS 5PM. EXTRA LOOT, EXTRA CROWD.", Mod.HAPPY, 1),
        TownDef("VELVET ROPE", "EVERYONE IS A VIP AND ACTS LIKE IT.", Mod.ELITE, 3),
        TownDef("DEADLINE DOCKS", "EVERYTHING WAS DUE YESTERDAY. FOMO RUNS FAST.", Mod.RUSH, 2),
        TownDef("SLOW SUNDAY", "NOTHING IS WEIRD, AND THAT IS SUSPICIOUS.", Mod.NONE, 2),
        TownDef("SWOLEBURG", "LEG DAY IS MANDATORY. NOBODY WILL TAKE THE STAIRS.", Mod.ELITE, 3),
        TownDef("BOUNCY CASTLETON", "THE MAYOR IS A TRAMPOLINE. VOTERS SEEM FINE.", Mod.MOON, 3))
}

/** A way out of a street: to another street of this town, or (to = -1) out to the next town. */
class Door(var x: Float, val to: Int, val town: TownDef? = null)

class Area(val cellX: Int, val cellY: Int, val parent: Int) {
    lateinit var level: Level
    val kids = mutableListOf<Int>()
    val doors = mutableListOf<Door>()
    val enemies = mutableListOf<Enemy>()
    val loot = mutableListOf<Loot>()
    var exit: TownDef? = null
    var visited = false
    /** The far end of the street has been reached: the FOMO gives up and dead ends are marked. */
    var explored = false
    val leaf get() = kids.isEmpty()
}

class Town(val def: TownDef, val tier: Int, val areas: List<Area>) {
    var bossDown = false

    /** Nothing but dead ends this way, as far as the hero has found out. */
    fun dead(i: Int): Boolean {
        val a = areas[i]
        if (a.exit != null || !a.visited) return false
        return if (a.leaf) a.explored else a.kids.all { dead(it) }
    }

    /** Streets that belong on the minimap: visited ones and the ones seen signposted from them. */
    fun known(i: Int) = areas[i].visited || areas[i].parent.let { it >= 0 && areas[it].visited }

    companion object {
        private class Cell(val x: Int, val y: Int, val parent: Int) { val kids = mutableListOf<Int>() }

        private fun grow(cells: MutableList<Cell>, from: Int, rng: Random): Int? {
            val c = cells[from]
            if (c.kids.size >= 3) return null
            val spots = listOf(0 to -1, 0 to 1, 1 to 0).shuffled(rng)
            for ((dx, dy) in spots) {
                val x = c.x + dx
                val y = c.y + dy
                if (abs(y) > 2 || cells.any { it.x == x && it.y == y }) continue
                cells.add(Cell(x, y, from))
                c.kids.add(cells.lastIndex)
                return cells.lastIndex
            }
            return null
        }

        fun generate(rng: Random, def: TownDef, tier: Int, seen: Set<String>): Town {
            // Where the exits lead. The last town leads to the party itself.
            val next = when {
                tier >= TOWNS - 1 -> listOf(def)
                tier == TOWNS - 2 -> listOf(Towns.party)
                else -> {
                    val fresh = Towns.pool.filter { it.name !in seen && it.name != def.name }.shuffled(rng)
                    fresh.take(if (rng.nextFloat() < .55f) 2 else 1)
                }
            }
            // The main street runs east from the start to the first exit.
            val cells = mutableListOf(Cell(0, 0, -1))
            val length = if (tier >= 2) 3 else 2
            for (i in 1..length) {
                cells.add(Cell(i, 0, i - 1))
                cells[i - 1].kids.add(i)
            }
            val exits = mutableListOf(length)
            val forks = (0 until length).toList()
            if (next.size > 1) {
                for (from in forks.shuffled(rng)) {
                    val made = grow(cells, from, rng) ?: continue
                    exits.add(made)
                    break
                }
            }
            // Then the side streets, all dead ends.
            var deadEnds = 0
            var tries = 0
            while (deadEnds < 2 && tries++ < 20) {
                val from = cells.indices.filter { it !in exits }.random(rng)
                if (grow(cells, from, rng) != null) deadEnds++
            }

            val areas = cells.map { Area(it.x, it.y, it.parent) }
            for ((i, c) in cells.withIndex()) areas[i].kids.addAll(c.kids)
            exits.forEachIndexed { n, i -> areas[i].exit = next[min(n, next.lastIndex)] }

            for ((i, a) in areas.withIndex()) {
                val boss = a.exit != null
                val chunks = if (boss) 2 else if (a.leaf) 2 + rng.nextInt(2) else 3 + tier / 2
                val mids = max(0, a.kids.size - 1)
                a.level = Level.generate(rng, tier * 2 + if (boss) 1 else 0, def.mod, chunks, boss, mids)
                if (i > 0) a.doors.add(Door(40f, a.parent))
                val kids = a.kids.shuffled(rng)
                // One side street waits at the far end, the others are crossroads along the way.
                kids.forEachIndexed { n, k ->
                    a.doors.add(Door(if (n < a.level.crossroads.size) a.level.crossroads[n] else a.level.exitX, k))
                }
                a.exit?.let { a.doors.add(Door(a.level.exitX, -1, it)) }
            }
            return Town(def, tier, areas)
        }
    }
}

// ---- walking the town ----

fun Game.enterTown(def: TownDef) {
    seenTowns.add(def.name)
    town = Town.generate(rng, def, tier, seenTowns)
    mod = def.mod
    townTime = 0f
    populateTown()
    areaIndex = 0
    enterArea(0, -2)
    introT = INTRO_TIME
}

/** Moves to a street. [from] is the street walked in from, so the hero appears at the matching crossroad. */
fun Game.enterArea(i: Int, from: Int) {
    val old = town.areas.getOrNull(areaIndex)
    if (old != null && old.visited) {
        old.enemies.clear(); old.enemies.addAll(enemies.filter { !it.dead })
        old.loot.clear(); old.loot.addAll(loot)
    }
    areaIndex = i
    val a = town.areas[i]
    level = a.level
    depth = town.tier * 2 + if (level.boss) 1 else 0
    resetStreet()
    enemies.addAll(a.enemies)
    if (town.bossDown) enemies.removeAll { it.kind == Kind.BOSS }
    loot.addAll(a.loot)
    val door = a.doors.firstOrNull { it.to == from }
    p.x = (door?.x ?: 32f) - p.w / 2 + 4f
    p.y = FLOOR * TILE - p.h
    safeSpot()
    camX = (p.cx - viewWidth / 2f).coerceIn(0f, max(0f, level.pixelWidth - viewWidth))
    // The FOMO only chases through streets being walked for the first time.
    wallActive = !a.visited
    a.visited = true
    if (a.leaf && a.exit == null && a.explored) announce("DEAD END")
}

fun Game.nearbyDoor(): Door? {
    if (!p.ground || abs(p.y + p.h - FLOOR * TILE) > 6f) return null
    return town.areas[areaIndex].doors.firstOrNull { abs(it.x + 4f - p.cx) < 16f }
}

fun Game.doorLabel(d: Door): String = when {
    d.to < 0 && !exitOpen -> "LOCKED"
    d.to < 0 && town.tier == TOWNS - 1 -> "THE PARTY"
    d.to < 0 -> "TO ${d.town!!.name}"
    d.to == town.areas[areaIndex].parent -> "BACK"
    town.dead(d.to) -> "DEAD END"
    town.areas[d.to].visited -> "BEEN THERE"
    else -> "? ? ?"
}

fun Game.useDoor(d: Door) {
    if (d.to >= 0) {
        sound(Snd.PICK)
        enterArea(d.to, areaIndex)
    } else if (exitOpen) leaveTown(d.town!!)
    else announce("BEAT THE BOSS FIRST")
}

/** Marks the street explored once its far end is reached. */
fun Game.explore() {
    val a = town.areas[areaIndex]
    if (a.explored || p.x < level.exitX - 60f) return
    a.explored = true
    if (a.leaf && a.exit == null) announce("DEAD END")
}

private fun Game.populateTown() {
    var shard = true
    for ((i, a) in town.areas.withIndex()) {
        level = a.level
        depth = town.tier * 2 + if (level.boss) 1 else 0
        enemies.clear(); loot.clear()
        populate()
        // Dead ends pay for the detour.
        if (a.leaf && a.exit == null && i > 0) {
            val x = level.exitX - 40f
            level.chests.add(Spawn(x, FLOOR * TILE.toFloat(), false))
            if (shard) { loot.add(Loot(x - 30f, FLOOR * TILE.toFloat(), Drop.SHARD)); shard = false }
            else loot.add(Loot(x - 30f, FLOOR * TILE.toFloat(), Drop.GEAR, gear = randomGear(town.tier + 1, .12f)))
        }
        a.enemies.addAll(enemies)
        a.loot.addAll(loot)
    }
    enemies.clear(); loot.clear()
}
