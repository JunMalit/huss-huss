package com.huss.valley

import kotlin.random.Random

const val TILE = 16
const val ROWS = 16
const val FLOOR = 12

const val AIR = 0
const val SOLID = 1
const val PLAT = 2
const val SPIKE = 3
const val PAD = 4

class Spawn(val x: Float, val y: Float, val flying: Boolean)

class Level(val width: Int, val tiles: IntArray, val spawns: List<Spawn>, val chests: MutableList<Spawn>,
            val crates: MutableList<Spawn>, val lamps: List<Spawn>, val arenaStart: Float, val boss: Boolean,
            /** Where side streets can branch off, in pixels. */
            val crossroads: List<Float> = emptyList()) {
    val pixelWidth get() = width * TILE.toFloat()
    val exitX get() = pixelWidth - 56f

    /** Outside the level counts as wall on the sides and open air above and below. */
    fun tile(tx: Int, ty: Int): Int {
        if (tx < 0 || tx >= width) return SOLID
        if (ty < 0 || ty >= ROWS) return AIR
        return tiles[ty * width + tx]
    }

    companion object {
        // Each chunk is rows 5..13. Row index 7 is street level. Every chunk starts and ends on solid street,
        // gaps are at most 4 tiles and rises at most 3, so the double jump can always get through.
        private val chunks = listOf(
            listOf("................", "................", "................", "................",
                "......L.........", "................", "....e......e....", "################", "################"),
            listOf("................", "................", "......f.........", ".....====.......",
                "..........c.....", ".........====...", "...e.........e..", "################", "################"),
            listOf("................", "................", "................", "................",
                "................", ".......e........", "..e...........e.", "#####....#######", "#####....#######"),
            listOf("................", "................", "................", "......c.e.......",
                ".....######.....", "...##########...", "..############..", "################", "################"),
            listOf("................", "........f.......", "................", "................",
                "...==......==...", "................", ".....e.bb.......", "################", "################"),
            listOf("................", "................", "................", "................",
                "................", "................", ".e....^^^^....e.", "################", "################"),
            listOf("................", ".....c..........", "....====........", "................",
                ".........====...", "..L.............", "............e.J.", "################", "################"),
            listOf("................", "................", "................", "................",
                ".......==.......", "..==........==..", ".....e....e.....", "###....##....###", "###^^^^##^^^^###"),
            listOf("................", "................", "........e.......", "......#####.....",
                "................", "..####.....####.", ".......e........", "################", "################"),
            listOf("................", "................", "....f......f....", "................",
                "................", "......====......", ".bb...e..e...bb.", "################", "################"),
            listOf(".......c........", "......===.......", "................", "..===......===..",
                "................", "......====......", ".e...........e..", "################", "################"),
            listOf("................", "................", "................", "............e...",
                "..........####..", ".......e..####..", "....##########..", "################", "################"),
            listOf("................", "................", "................", "................",
                "...##......##...", "...##......##...", "...##..ee..##...", "################", "################"),
            listOf("................", "................", "......e.........", "....======......",
                "..........f.....", "............====", "................", "####........####", "####........####"),
            listOf("................", "................", "................", ".......L........",
                "................", "....c...........", "...###....e...b.", "################", "################"),
            listOf("................", "................", ".............c..", "...........####.",
                "................", "......====......", ".J.......^^...e.", "################", "################"))

        private val start = listOf("................", "................", "................", "................",
            "....L...........", "................", "................", "################", "################")
        private val finish = listOf("................", "................", "................", "................",
            ".....L......L...", "................", "................", "################", "################")
        private val arena = listOf("#..............................#", "#..............................#",
            "#..............................#", "...............................#", ".......====.........====.......#",
            "...............................#", "..L..........................L.#",
            "################################", "################################")

        /**
         * Floating blocks with less than three tiles of room under them become one-way platforms, so nothing
         * ever has a gap it cannot walk through.
         */
        private fun openGaps(tiles: IntArray, width: Int) {
            for (x in 0 until width) {
                var room = 0
                var floor = false
                for (y in ROWS - 1 downTo 0) {
                    val i = y * width + x
                    if (tiles[i] == SOLID) {
                        if (floor && room in 1..2) { tiles[i] = PLAT; room++ }
                        else { floor = true; room = 0 }
                    } else room++
                }
            }
        }

        fun generate(rng: Random, depth: Int, mod: Mod, count: Int = 4, boss: Boolean = false, mids: Int = 0): Level {
            val pool = chunks.shuffled(rng).toMutableList()
            val parts = mutableListOf(start)
            for (i in 0 until count) parts.add(pool[i % pool.size])
            val crossAt = mutableListOf<Int>()
            for (i in 0 until mids) {
                val at = 1 + (count * (i + 1)) / (mids + 1) + i
                parts.add(at.coerceAtMost(parts.size), start)
                crossAt.add(at.coerceAtMost(parts.size - 1))
            }
            parts.add(if (boss) arena else finish)
            val crossroads = mutableListOf<Float>()

            var width = 0
            for (part in parts) width += part[0].length
            val tiles = IntArray(width * ROWS)
            val spawns = mutableListOf<Spawn>()
            val chests = mutableListOf<Spawn>()
            val crates = mutableListOf<Spawn>()
            val lamps = mutableListOf<Spawn>()
            var ox = 0
            var arenaStart = width * TILE.toFloat()
            for ((index, part) in parts.withIndex()) {
                if (boss && index == parts.lastIndex) arenaStart = ox * TILE.toFloat()
                val flip = index > 0 && index < parts.lastIndex && rng.nextBoolean()
                val w = part[0].length
                if (index in crossAt) crossroads.add(ox * TILE + 128f)
                for (r in 0 until part.size) for (c in 0 until w) {
                    val ch = part[r][if (flip) w - 1 - c else c]
                    val tx = ox + c
                    val ty = r + 5
                    val x = tx * TILE.toFloat()
                    val y = (ty + 1) * TILE.toFloat()
                    var t = AIR
                    when (ch) {
                        '#' -> t = SOLID
                        '=' -> t = PLAT
                        '^' -> t = SPIKE
                        'J' -> t = PAD
                        'e' -> spawns.add(Spawn(x, y, false))
                        'f' -> spawns.add(Spawn(x, y - 24, true))
                        'c' -> if (rng.nextFloat() < (if (mod == Mod.HAPPY) .9f else .45f)) chests.add(Spawn(x, y, false))
                        'b' -> crates.add(Spawn(x, y, false))
                        'L' -> lamps.add(Spawn(x + 8, y - 8, false))
                    }
                    tiles[ty * width + tx] = t
                }
                for (c in 0 until w) for (ty in 14 until ROWS) tiles[ty * width + ox + c] = tiles[13 * width + ox + c]
                ox += w
            }
            openGaps(tiles, width)
            return Level(width, tiles, spawns, chests, crates, lamps, arenaStart, boss, crossroads)
        }
    }
}
