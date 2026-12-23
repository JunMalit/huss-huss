package com.huss.valley

import kotlin.math.*

/** Tile art, painted once per district at device resolution. */
class Tiles(private val b: Biome, private val index: Int) {
    private val n = TILE * SS
    val top = Array(4) { paint(it, true) }
    val body = Array(4) { paint(it, false) }
    /** Deeper rows are darker, so the ground falls away into shadow. */
    val deep = Array(4) { v -> IntArray(n * n) { i -> mix(body[v][i], 0x07040F, .45f) } }
    val plank = plank()

    private fun paint(v: Int, open: Boolean): IntArray {
        val t = IntArray(n * n)
        fun set(x: Int, y: Int, c: Int) { if (x >= 0 && y >= 0 && x < n && y < n) t[y * n + x] = c }
        val mortar = shade(b.ground, .5f)
        // Brick courses: each district lays them a little differently.
        val course = if (index == 3) 16 else if (index == 2) 8 else 11
        val length = if (index == 2) 32 else if (index == 3) 30 else 17
        for (y in 0 until n) for (x in 0 until n) {
            val row = y / course
            val off = (row * 9 + v * 7) % length
            val col = (x + off) / length
            val h = hash(v * 1000 + row * 37 + col)
            var c = shade(b.ground, .82f + (h % 34) / 100f)
            val lx = (x + off) % length; val ly = y % course
            if (lx == 0 || ly == 0) c = mortar
            else if (ly == 1 || lx == 1) c = shade(c, 1.28f)
            else if (ly == course - 1 || lx == length - 1) c = shade(c, .74f)
            else if (hash(x * 131 + y * 17 + v) % 23 == 0) c = shade(c, if (h % 2 == 0) 1.18f else .8f)
            set(x, y, c)
        }
        // A crack or a damaged patch.
        var x = 4 + hash(v + 5) % 20; var y = 8 + hash(v + 9) % 12
        for (i in 0 until 9) { set(x, y, mortar); set(x + 1, y, shade(b.ground, 1.2f)); x += hash(v * 31 + i) % 3 - 1; y += 1 }
        if (index == 3) for (p in intArrayOf(3, 27)) for (q in intArrayOf(3, 19)) { set(p, q, shade(b.ground, 1.7f)); set(p + 1, q + 1, mortar) }
        if (index == 4) for (i in 0 until n) { set(i, 15, mix(b.ground, b.edge, .35f)); set(15, i, mix(b.ground, b.edge, .35f)) }
        if (open) {
            for (i in 0 until n) {
                val drip = 3 + hash(v * 50 + i / 3) % 6 + if (hash(v + i / 2) % 7 == 0) 4 else 0
                for (j in 0 until drip) set(i, j, shade(b.edge, if (j < 2) 1.35f else if (j < 4) 1f else .72f))
                set(i, drip, shade(b.ground, .5f)); set(i, drip + 1, shade(b.ground, .65f))
                if (hash(v * 7 + i) % 5 == 0) set(i, 3, shade(b.edge, 1.5f))
            }
        }
        return t
    }

    private fun plank(): IntArray {
        val t = IntArray(n * n) { -1 }
        val wood = mix(b.detail, b.edge, .45f)
        for (y in 0 until 11) for (x in 0 until n) {
            var c = shade(wood, if (y < 2) 1.5f else if (y < 7) 1f else .62f)
            if (x == 0 || x == n - 1) c = shade(wood, .4f)
            if (y in 3..6 && hash(x / 5 + y * 77) % 6 == 0) c = shade(wood, .78f)
            if (y == 4 && (x == 4 || x == n - 5)) c = 0xD0D0E0
            t[y * n + x] = c
        }
        // Bracket underneath.
        for (i in 0 until 9) { val y = 11 + i; t[y * n + 4] = shade(wood, .45f); t[y * n + 5] = shade(wood, .7f); if (4 + i < n) t[y * n + 13 - i] = shade(wood, .4f) }
        return t
    }
}
