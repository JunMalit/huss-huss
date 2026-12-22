package com.huss.valley
import kotlin.random.Random

const val TILE = 16
const val ROWS = 11

class Level(val ground: IntArray, val plat: IntArray, val spike: BooleanArray) {
    val width get() = ground.size
    val arena get() = width - 22
    fun col(x: Float) = (x / TILE).toInt().coerceIn(0, width - 1)

    companion object {
        /** Gaps are at most 3 tiles and height steps at most 1, so every level is beatable. */
        fun generate(rng: Random, depth: Int): Level {
            val w = 150 + depth.coerceAtMost(8) * 12
            val g = IntArray(w) { 9 }; val p = IntArray(w) { -1 }; val s = BooleanArray(w)
            var x = 12; var h = 9
            while (x < w - 26) {
                val len = rng.nextInt(5, 10)
                val kind = rng.nextInt(6)
                h = (h + rng.nextInt(-1, 2)).coerceIn(7, 9)
                for (i in x until x + len) g[i] = h
                if (kind == 1) for (i in x + 2 until x + len - 1) p[i] = h - 3
                if (kind == 2 && depth > 0) s[x + len / 2] = true
                x += len
                if (kind >= 4) { val gap = rng.nextInt(2, 4); for (i in x until x + gap) g[i] = ROWS; x += gap }
                for (i in x until x + 2) g[i] = h
                x += 2
            }
            for (i in x until w) g[i] = h
            return Level(g, p, s)
        }
    }
}
