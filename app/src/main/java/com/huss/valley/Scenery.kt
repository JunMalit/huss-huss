package com.huss.valley

import kotlin.math.*

/** Tile art, painted once per district, one pixel per art pixel. */
class Tiles(private val index: Int) {
    private val n = TILE * SS
    private val look = Districts.of(index)
    val top = Array(4) { paint(it, true, 0) }
    val body = Array(4) { paint(it, false, 0) }
    /** Deeper rows are darker, so the ground falls away into shadow. */
    val deep = Array(4) { paint(it, false, 1) }
    val plank = plank()

    private fun paint(v: Int, open: Boolean, depth: Int): IntArray {
        val t = IntArray(n * n)
        fun set(x: Int, y: Int, c: Int) { if (x >= 0 && y >= 0 && x < n && y < n) t[y * n + x] = c }
        val dark = if (depth == 0) 0f else .55f
        val mortar = mix(look.mortar, INK, dark)
        val course = if (index == 3) 8 else 5
        val length = if (index == 2) 16 else 11
        for (y in 0 until n) for (x in 0 until n) {
            val row = (y + 1) / course
            val off = (row % 2) * (length / 2) + v * 16
            val col = (x + off) / length
            val h = hash(v * 1000 + row * 37 + col)
            var c = look.stone[h % look.stone.size]
            val lx = (x + off) % length; val ly = (y + 1) % course
            if (lx == 0 || ly == 0) c = look.mortar
            else if (ly == 1) c = mix(c, look.warm, .28f)
            else if (lx == length - 1) c = mix(c, look.warm, .14f)
            else if (ly == course - 1) c = mix(c, INK, .35f)
            else if (hash(x * 131 + y * 17 + v) % 29 == 0) c = mix(c, INK, .3f)
            set(x, y, if (dark > 0f) mix(c, mortar, dark) else c)
        }
        if (open) {
            // A mossy lip with sunlit tufts and the odd drip.
            for (i in 0 until n) {
                val h = hash(v * 50 + i)
                set(i, 0, look.lipLight); set(i, 1, look.lip); set(i, 2, look.lip); set(i, 3, look.lipDark); set(i, 4, look.lipDark)
                if (h % 3 == 0) for (j in 5 until 6 + h / 3 % 4) set(i, j, look.lipDark)
                if (h % 7 == 0) set(i, 2, look.lipLight)
                if (h % 5 == 0) set(i, 5 + h / 3 % 4, look.lip)
            }
        }
        return t
    }

    private fun plank(): IntArray {
        val t = IntArray(n * n) { -1 }
        fun set(x: Int, y: Int, c: Int) { t[y * n + x] = c }
        for (x in 0 until n) {
            set(x, 0, look.lipLight); set(x, 1, look.lip); set(x, 2, look.lipDark)
            for (y in 3..6) set(x, y, if (y == 6) INK else mix(look.stone[0], look.warm, if (y == 3) .25f else 0f))
            if (x % 8 == 7) for (y in 3..5) set(x, y, look.mortar)
        }
        for (i in 0..4) { set(2, 7 + i, look.mortar); set(3, 7 + i, look.stone[0]); set(4 + i, 11 - i, look.mortar) }
        return t
    }
}
