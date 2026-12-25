package com.huss.valley

import kotlin.math.*

/** The colours and scenery of one district. */
class District(
    val sky: IntArray, val far: Int, val farRim: Int, val mid: Int, val midRim: Int, val haze: Int,
    val windows: IntArray, val warm: Int, val stone: IntArray, val mortar: Int,
    val lip: Int, val lipLight: Int, val lipDark: Int
)

object Districts {
    private val all = arrayOf(
        // Huss Valley at golden hour.
        District(intArrayOf(0x2A1C5E, 0x65307C, 0xB8417A, 0xF26A5E, 0xFFAC5C, 0xFFD98A), 0xA8466F, 0xD8647A, 0x552A63, 0x96406F, 0xFF826E,
            intArrayOf(0xFFC46A, 0xFF8A6A, 0x7AE0D8), 0xFFAA78, intArrayOf(0x6A3466, 0x5C2C62, 0x743A68), 0x241340, 0x3CAE6C, 0xD8F070, 0x1F6A62),
        // Burger Alley, grease-orange dusk.
        District(intArrayOf(0x240E2C, 0x5A1838, 0x982C3C, 0xD85038, 0xF88838, 0xFFC058), 0x8A2C40, 0xC04848, 0x441832, 0x842C3C, 0xFF7040,
            intArrayOf(0xFFD060, 0xFF6050, 0xFFF0B0), 0xFF9858, intArrayOf(0x5C3048, 0x6A3444, 0x502A48), 0x241028, 0xE09830, 0xFFE878, 0x8A4820),
        // Night Court, under a big moon.
        District(intArrayOf(0x060A20, 0x0E1840, 0x162C5C, 0x1E4878, 0x2C6C90, 0x50A0A8), 0x1C3664, 0x3C6090, 0x101C44, 0x2C4C80, 0x4090C0,
            intArrayOf(0xFFE0A0, 0x80E0FF, 0xC0A0FF), 0x80B8FF, intArrayOf(0x3C3460, 0x342C58, 0x463A66), 0x141030, 0xE87830, 0xFFC878, 0x883820),
        // Iron Gym, red light and concrete.
        District(intArrayOf(0x0C0A14, 0x1A1020, 0x2C1628, 0x481C30, 0x682438, 0x883040), 0x34202E, 0x60303C, 0x1C141E, 0x48242E, 0xC04050,
            intArrayOf(0xFF4858, 0xFFB060, 0xE0E0F0), 0xFF7868, intArrayOf(0x3C3844, 0x44404C, 0x34303C), 0x15121C, 0xC83850, 0xFF8878, 0x701C38),
        // The Party.
        District(intArrayOf(0x10041C, 0x26083C, 0x440C60, 0x701880, 0xA82490, 0xE040A0), 0x4C1468, 0x8828A0, 0x28083C, 0x6C1888, 0xFF40D0,
            intArrayOf(0xFF60E0, 0x40F0FF, 0xFFF060), 0xFF70D0, intArrayOf(0x341C54, 0x2C184C, 0x40205C), 0x140828, 0x28C8B8, 0xB0FFF0, 0x146878))

    fun of(index: Int) = all[Math.floorMod(index, all.size)]
}

/** A wrapping strip of scenery painted once, then slid past at its own speed. */
private class Strip(val w: Int, val h: Int) {
    val px = IntArray(w * h) { -1 }
    fun set(x: Int, y: Int, c: Int) { if (y >= 0 && y < h) px[y * w + Math.floorMod(x, w)] = c }
    fun rect(x: Int, y: Int, rw: Int, rh: Int, c: Int) { for (j in y until y + rh) for (i in x until x + rw) set(i, j, c) }
    fun disc(cx: Int, cy: Int, r: Int, c: Int) { for (y in -r..r) for (x in -r..r) if (x * x + y * y <= r * r + r) set(cx + x, cy + y, c) }
    fun line(x0: Int, y0: Int, x1: Int, y1: Int, c: Int) {
        val n = max(abs(x1 - x0), abs(y1 - y0))
        for (i in 0..n) set(x0 + (x1 - x0) * i / max(1, n), y0 + (y1 - y0) * i / max(1, n), c)
    }

    fun draw(g: Gfx, shift: Int, y: Int) {
        var x = -Math.floorMod(shift, w)
        while (x < g.pw) { g.image(px, w, x, y); x += w }
    }
}

/** The painted world behind the playfield. Still layers are cached; lights and weather move. */
class Backdrop {
    private var built = -1
    private var sky = IntArray(0)
    private var skyW = 0
    private var far = Strip(1, 1)
    private var mid = Strip(1, 1)
    private var near = Strip(1, 1)
    private val lights = ArrayList<IntArray>()

    private fun build(index: Int, width: Int) {
        val d = Districts.of(index)
        skyW = width
        sky = IntArray(width * VH) { i ->
            val x = i % width; val y = i / width
            val t = (y / 168f).coerceIn(0f, .999f) * (d.sky.size - 1)
            val band = t.toInt()
            val f = ((t - band) - .5f) * 2.2f + .5f
            d.sky[if (f > bayer(x, y)) band + 1 else band]
        }
        if (built == index) return
        built = index
        lights.clear()
        far = Strip(640, VH); mid = Strip(720, VH); near = Strip(800, VH)
        skyline(far, 160, 20, 52, d.far, d.farRim, null, index * 31 + 4)
        when (index) {
            0 -> { hill(far, d); skyline(mid, 176, 10, 40, d.mid, d.midRim, d.windows, 11); houses(near, d) }
            1 -> { skyline(mid, 180, 26, 62, d.mid, d.midRim, d.windows, 23); alley(near, d) }
            2 -> { skyline(mid, 170, 18, 70, d.mid, d.midRim, d.windows, 37); court(near, d) }
            3 -> gym(mid, near, d)
            else -> { skyline(mid, 176, 20, 56, d.mid, d.midRim, d.windows, 41); club(near, d) }
        }
    }

    private fun skyline(s: Strip, base: Int, low: Int, high: Int, c: Int, rim: Int, windows: IntArray?, seed: Int) {
        var x = 0
        var k = 0
        while (x < s.w) {
            val h = hash(seed * 100 + k++)
            val w = 18 + h % 22
            val top = base - (low + h / 7 % (high - low))
            s.rect(x, top, w, s.h - top, c)
            s.rect(x, top, w, 1, rim); s.rect(x + w - 1, top, 1, base - top, rim)
            when (h / 911 % 4) {
                0 -> for (j in 0 until w / 3) s.rect(x + j * 3 / 2, top - j, w - j * 3, 1, c)
                1 -> { s.rect(x + 5, top - 11, 10, 7, c); s.rect(x + 7, top - 14, 6, 3, c); s.rect(x + 6, top - 4, 1, 4, c); s.rect(x + 13, top - 4, 1, 4, c) }
                2 -> { s.rect(x + w / 3, top - 14, 1, 14, c); s.rect(x + w / 3 - 2, top - 11, 5, 1, c) }
            }
            if (windows != null) {
                var wy = top + 5
                while (wy < base - 4) {
                    var wx = x + 4
                    while (wx < x + w - 5) {
                        val q = hash(seed + wx * 7 + wy * 131)
                        if (q % 100 < 22) s.rect(wx, wy, 3, 4, windows[q / 100 % windows.size])
                        else s.rect(wx, wy, 3, 4, mix(c, INK, .25f))
                        wx += 7
                    }
                    wy += 9
                }
            }
            x += w + h / 53 % 6 - 1
        }
    }

    /** The party: a lit house on a hill, always up ahead. */
    private fun hill(s: Strip, d: District) {
        val c = 0x73305F
        for (x in 300..500) {
            val t = (x - 300) / 200f
            val top = (176 - sin(t * 3.14159f) * 74).toInt()
            s.rect(x, top, 1, s.h - top, c)
            s.rect(x, top, 1, 1, 0xFF8F66)
        }
        s.rect(380, 82, 42, 26, 0x2E1648); s.rect(410, 62, 5, 16, 0x2E1648)
        for (j in 0 until 18) { s.rect(401 - j * 22 / 18, 64 + j, 1 + j * 44 / 18, 1, 0x2E1648); s.set(401 - j * 22 / 18, 64 + j, 0xFF9A6A) }
        for ((wx, wy, col) in listOf(Triple(385, 88, 0xFFF0A0), Triple(396, 88, 0xFF6AD0), Triple(411, 88, 0x60F0E0), Triple(398, 99, 0xFFF0A0))) s.rect(wx, wy, 5, 6, col)
        lights.add(intArrayOf(0, 401, 92, 34, 0xFF80B0))
    }

    private fun bricks(s: Strip, x0: Int, top: Int, w: Int, base: Int, seed: Int) {
        s.rect(x0, top, w, s.h - top, base)
        var y = top
        var row = 0
        while (y < 190) {
            var x = x0 - (row % 2) * 5
            while (x < x0 + w) {
                val h = hash(seed + x * 13 + y * 7) % 100
                if (h < 34) {
                    val c = if (h < 13) mix(base, 0xFFB48C, .12f) else mix(base, INK, .25f)
                    val a = max(x0, x); val b = min(x0 + w, x + 9)
                    s.rect(a, y, b - a, 3, c)
                }
                x += 11
            }
            y += 5; row++
        }
    }

    private fun window(s: Strip, x: Int, y: Int, lit: Boolean, frame: Int) {
        s.rect(x - 2, y - 2, 18, 23, INK)
        s.rect(x, y, 14, 19, if (lit) 0xFFC45A else 0x2C2A62)
        if (lit) {
            s.rect(x, y, 14, 6, 0xFFE89A)
            for (j in 0 until 14) s.rect(x, y + j, max(0, 5 - j / 3), 1, 0xD8486A)
            lights.add(intArrayOf(2, x + 7, y + 9, 16, 0xFFB050))
        } else s.line(x + 2, y + 9, x + 8, y + 3, 0x5A5AA0)
        s.rect(x + 7, y, 1, 19, INK); s.rect(x, y + 9, 14, 1, INK)
        s.rect(x - 3, y + 22, 20, 2, frame)
    }

    private fun house(s: Strip, x: Int, w: Int, top: Int, wall: Int, d: District, seed: Int) {
        bricks(s, x, top, w, wall, seed)
        s.rect(x - 3, top - 5, w + 6, 5, 0x2A1644)
        s.rect(x - 3, top - 5, w + 6, 1, d.warm)
        s.rect(x + w - 2, top, 1, s.h - top, mix(wall, d.warm, .3f)); s.rect(x + w - 1, top, 1, s.h - top, mix(wall, d.warm, .6f))
    }

    private fun awning(s: Strip, x: Int, y: Int, a: Int, b: Int) {
        for (i in 0 until 8) {
            val c = if (i % 2 == 0) a else b
            for (j in 0 until 9) s.rect(x + i * 8 + j / 4, y + j, 8, 1, c)
            s.disc(x + i * 8 + 6, y + 9, 3, c)
        }
        s.rect(x + 4, y + 13, 58, 60, 0x1C0E34); s.rect(x + 10, y + 17, 46, 60, 0x3A1C4E)
    }

    private fun houses(s: Strip, d: District) {
        house(s, 14, 92, 80, 0x48234F, d, 3)
        window(s, 30, 96, true, 0x9A4670); window(s, 70, 96, false, 0x9A4670)
        awning(s, 24, 146, 0xE8485C, 0xF8DCB0)
        house(s, 190, 58, 118, 0x3C2056, d, 5)
        window(s, 211, 134, true, 0x9A4670)
        house(s, 372, 84, 92, 0x502850, d, 9)
        window(s, 388, 108, false, 0x9A4670); window(s, 428, 108, true, 0x9A4670); window(s, 408, 146, true, 0x9A4670)
        house(s, 600, 66, 108, 0x42204E, d, 12)
        window(s, 624, 124, true, 0x9A4670)
        for (x in intArrayOf(150, 320, 540, 730)) pole(s, x, 70)
        wire(s, 150, 76, 320, 88, 18, d, true); wire(s, 320, 76, 540, 92, 22, d, false)
        wire(s, 540, 76, 730, 86, 16, d, true); wire(s, 730, 76, 950, 70, 18, d, false)
    }

    private fun pole(s: Strip, x: Int, top: Int) {
        s.rect(x, top, 5, s.h - top, 0x26123E); s.rect(x + 4, top, 1, s.h - top, 0xC8506E)
        s.rect(x - 10, top + 8, 25, 2, 0x26123E)
    }

    private fun wire(s: Strip, x0: Int, y0: Int, x1: Int, y1: Int, drop: Int, d: District, bulbs: Boolean) {
        for (i in x0..x1) {
            val t = (i - x0) / (x1 - x0).toFloat()
            val y = (y0 + (y1 - y0) * t + drop * 4 * t * (1 - t)).toInt()
            s.set(i, y, 0x26123E)
            if (bulbs && (i - x0) % 24 == 12) {
                val c = intArrayOf(0xFFD060, 0xFF5CA8, 0x54F0D8)[(i - x0) / 24 % 3]
                s.rect(i - 1, y + 1, 3, 3, c); s.set(i, y + 2, 0xFFFFF0)
                lights.add(intArrayOf(2, i, y + 2, 11, c))
            }
        }
    }

    private fun sign(s: Strip, x: Int, y: Int, w: Int, c: Int) {
        s.rect(x - 1, y - 1, w + 2, 16, INK); s.rect(x, y, w, 14, c); s.rect(x + 2, y + 2, w - 4, 10, mix(c, INK, .75f))
        lights.add(intArrayOf(2, x + w / 2, y + 7, w, c))
    }

    private fun alley(s: Strip, d: District) {
        val walls = intArrayOf(0x521E36, 0x44182E, 0x5E2838)
        var x = 0
        for ((i, w) in intArrayOf(110, 70, 130, 90, 120, 80, 100, 100).withIndex()) {
            val top = 70 + hash(i + 5) % 44
            house(s, x + 4, w - 8, top, walls[i % 3], d, i * 7)
            window(s, x + 18, top + 14, i % 3 != 1, 0x8A3448)
            if (w > 90) window(s, x + w - 36, top + 14, i % 2 == 0, 0x8A3448)
            if (i % 2 == 0) awning(s, x + 14, 146, 0xF89028, 0xFFF0C0)
            else {
                sign(s, x + 14, top + 48, 44, if (i % 4 == 1) 0xFF4870 else 0x40E0FF)
                // A neon burger.
                for (j in 0..5) s.rect(x + 29 + abs(2 - j) / 2, top + 51 + j, 14 - abs(2 - j), 1, if (j == 3) 0x60E060 else 0xFFD060)
            }
            x += w
        }
    }

    private fun court(s: Strip, d: District) {
        // Chain-link fence.
        for (x in 0 until s.w) for (y in 118 until 190) if ((x + y) % 9 == 0 || Math.floorMod(x - y, 9) == 0) s.set(x, y, 0x34487C)
        s.rect(0, 116, s.w, 2, 0x5874B0)
        var x = 40
        while (x < s.w) { s.rect(x, 112, 3, 80, 0x0C1434); s.rect(x + 2, 112, 1, 80, 0x5874B0); x += 80 }
        for (p in intArrayOf(120, 520)) {
            s.rect(p, 40, 4, 160, 0x0C1434); s.rect(p + 3, 40, 1, 160, 0x4C68A8)
            s.rect(p - 10, 34, 24, 10, 0x0C1434)
            for (i in 0..2) s.rect(p - 8 + i * 8, 36, 5, 6, 0xF0F8FF)
            lights.add(intArrayOf(1, p + 2, 40, 62, 0x80B0FF))
        }
        for (p in intArrayOf(300, 700)) {
            s.rect(p, 86, 3, 110, 0x0C1434); s.rect(p - 14, 74, 30, 22, 0xD8E0F8); s.rect(p - 12, 76, 26, 18, 0x24345C)
            s.rect(p - 6, 82, 14, 1, 0xFF7830); s.rect(p - 6, 82, 1, 10, 0xFF7830); s.rect(p + 7, 82, 1, 10, 0xFF7830)
            for (i in 0..4) s.line(p - 5 + i * 3, 97, p - 2 + i, 108, 0xC0C8E0)
            s.rect(p - 6, 96, 14, 2, 0xFF7830)
        }
    }

    private fun gym(mid: Strip, near: Strip, d: District) {
        bricks(mid, 0, 0, mid.w, 0x2A1A2A, 71)
        var x = 30
        while (x < mid.w) {
            mid.rect(x - 3, 37, 46, 70, INK)
            for (j in 0 until 64) mid.rect(x, 40 + j, 40, 1, d.sky[2 + j / 20])
            for (i in 1..3) mid.rect(x + i * 10, 40, 1, 64, INK)
            mid.rect(x, 70, 40, 2, INK)
            lights.add(intArrayOf(1, x + 20, 72, 44, 0x902838))
            x += 120
        }
        // Ceiling beam, bags and racks.
        near.rect(0, 26, near.w, 8, 0x140C18); near.rect(0, 33, near.w, 1, 0x60303C)
        var i = 0
        x = 50
        while (x < near.w - 30) {
            if (i % 2 == 0) {
                val top = 84 + hash(i) % 20
                for (y in 34 until top) if (y % 3 != 0) { near.set(x + 7, y, 0x80788C) }
                near.rect(x, top, 16, 52, 0x8A2440); near.rect(x + 1, top - 2, 14, 2, 0x8A2440); near.rect(x + 1, top + 52, 14, 2, 0x8A2440)
                near.rect(x + 11, top, 3, 52, 0xC04050); near.rect(x + 1, top, 3, 52, 0x501430)
                near.rect(x, top + 14, 16, 3, INK)
            } else {
                near.rect(x, 130, 4, 70, 0x140C18); near.rect(x + 46, 130, 4, 70, 0x140C18)
                for (row in 0..1) { near.rect(x, 146 + row * 24, 50, 3, 0x140C18)
                    for (k in 0..3) { near.disc(x + 9 + k * 11, 141 + row * 24, 5, 0x484458); near.disc(x + 9 + k * 11, 141 + row * 24, 2, 0x8884A0) } }
            }
            x += 100; i++
        }
    }

    private fun club(s: Strip, d: District) {
        s.rect(0, 30, s.w, 4, 0x14062A)
        var x = 30
        while (x < s.w) {
            // Speaker towers with a wire of bulbs between.
            s.rect(x, 116, 34, 90, 0x1C0830); s.rect(x, 116, 34, 1, 0xFF60E0); s.rect(x + 33, 116, 1, 90, 0x8828A0)
            for (cy in intArrayOf(132, 160)) { s.disc(x + 17, cy, 11, 0x5C2878); s.disc(x + 17, cy, 8, 0x1C0830); s.disc(x + 17, cy, 3, 0x8848A8) }
            wire(s, x + 34, 118, x + 200, 118, -40, d, true)
            x += 200
        }
    }

    fun draw(g: Gfx, index: Int, t: Float, cx: Int, cy: Int) {
        if (built != index || skyW != g.pw) build(index, g.pw)
        val d = Districts.of(index)
        for (i in 0 until min(sky.size, g.px.size)) g.px[i] = sky[i] or OPAQUE
        heavens(g, index, d, t)
        val dy = -cy / 4
        clouds(g, index, d, t, cx)
        far.draw(g, (cx * .15f).toInt(), dy + 6)
        // Haze pushes the distance back.
        for (k in 0 until 5) g.rectA(0, 118 + k * 14, g.w, 14, d.haze, .05f * (k + 1))
        mid.draw(g, (cx * .3f).toInt(), dy + 8)
        for (k in 0 until 3) g.rectA(0, 150 + k * 18, g.w, 18, d.haze, .05f * (k + 1))
        val shift = (cx * .55f).toInt()
        near.draw(g, shift, -cy / 2 + 14)
        for (l in lights) {
            val w = if (l[0] == 0) far.w else near.w
            val s = if (l[0] == 0) (cx * .15f).toInt() else shift
            val oy = if (l[0] == 0) dy + 6 else -cy / 2 + 14
            var x = l[1] - Math.floorMod(s, w)
            if (x < -l[3]) x += w
            val power = if (l[0] == 1) .28f else .34f + .06f * sin(t * 3f + l[1])
            while (x < g.w + l[3]) { g.glow(x.toFloat(), (l[2] + oy).toFloat(), l[3].toFloat(), l[4], power); x += w }
        }
        if (index == 4) beams(g, t)
        motes(g, index, d, t, cx)
    }

    private fun heavens(g: Gfx, index: Int, d: District, t: Float) {
        if (index == 0 || index == 1) {
            val x = g.w * .66f; val y = 104f
            g.glow(x, y, 90f, 0xFFB060, .3f)
            for ((r, c) in listOf(34f to 0xFFC968, 28f to 0xFFE08A, 21f to 0xFFF2B8)) g.disc(x, y, r, c)
            var sy = 108
            var thick = 1
            while (sy < 134) { g.rect((x - 36).toInt(), sy, 72, thick, mix(d.sky[3], d.sky[4], (sy - 108) / 40f)); sy += 5 + thick; thick++ }
            for (i in 0 until 40) { val h = hash(i); if (h % 5 != (t * 2).toInt() % 5) g.set(h % g.w, h / 977 % 46, if (h % 3 == 0) 0xFFF0D0 else 0x8A6AC0) }
        } else if (index == 2 || index == 4) {
            for (i in 0 until 60) { val h = hash(i); if (h % 7 != (t * 2).toInt() % 7) g.set(h % g.w, h / 977 % 90, if (h % 4 == 0) 0xFFFFFF else 0x8898D0) }
            val x = g.w * .76f
            if (index == 2) {
                g.glow(x, 46f, 56f, 0x70A0E0, .4f)
                g.disc(x, 46f, 19f, 0xE8F0FF); g.disc(x - 7, 40f, 4f, 0xC0CCF0); g.disc(x + 6, 52f, 5f, 0xC0CCF0); g.disc(x + 8, 39f, 2f, 0xC0CCF0)
            } else {
                // Disco ball.
                g.rect(x.toInt(), 0, 1, 30, 0x8890B0)
                g.disc(x, 42f, 13f, 0x9098C0)
                for (j in -3..3) for (i in -3..3) if (i * i + j * j < 12) {
                    val on = (i + j + (t * 6).toInt()) % 3 == 0
                    g.rect((x + i * 4 - 1).toInt(), 42 + j * 4 - 1, 3, 3, if (on) 0xFFFFFF else if ((i - j) % 2 == 0) 0x70A0E0 else 0xC080D0)
                }
                g.glow(x, 42f, 44f, 0xC080FF, .45f)
            }
        }
    }

    private fun clouds(g: Gfx, index: Int, d: District, t: Float, cx: Int) {
        if (index == 3) return
        for (i in 0 until 4) {
            val h = hash(i + 41 + index * 9)
            val x = Math.floorMod((h % 900 - cx * .05f - t * (1.5f + i % 3)).toInt(), g.w + 180) - 90
            val y = 30 + h / 911 % 58
            val dark = mix(d.sky[1], d.sky[2], y / 90f)
            val lit = mix(d.sky[3], 0xFFFFFF, .12f)
            for (k in 0 until 7) {
                val q = hash(h + k)
                val bx = x + k * 11 - 30 + q % 7; val r = 5 + q / 7 % 7
                g.rect(bx - r * 2 + 2, y - r / 3 + 3, r * 4 - 4, r * 2 / 3, lit)
                g.rect(bx - r * 2, y - r / 2 + 1, r * 4, r, dark)
                g.rect(bx - r, y - r, r * 2, r, dark)
            }
        }
    }

    private fun beams(g: Gfx, t: Float) {
        for (k in 0..3) {
            val x = g.w * (k + .5f) / 4
            val sway = sin(t * 1.3f + k * 2) * 70
            val c = if (k % 2 == 0) 0xFF40E0 else 0x40F0FF
            for (y in 0 until 180 step 4) {
                val w = 2 + y / 9
                g.rectA((x + sway * y / 180f - w / 2).toInt(), y, w, 4, c, .12f * (1 - y / 220f))
            }
        }
        // The crowd.
        for (x in -8 until g.w + 16 step 17) {
            val h = hash(x + 3)
            val bob = (abs(sin(t * 6.5f + h)) * 5).toInt()
            val y = 176 + h % 14 - bob
            g.disc(x.toFloat(), y.toFloat(), 7f, 0x1C0830); g.rect(x - 9, y + 5, 19, 40, 0x1C0830)
            if (h % 3 == 0) { g.rect(x + 7, y - 12, 3, 18, 0x1C0830); g.rect(x + 7, y - 14, 3, 3, if (h % 2 == 0) 0x40F0FF else 0xFF60E0) }
        }
    }

    private fun motes(g: Gfx, index: Int, d: District, t: Float, cx: Int) {
        val c = if (index == 0) 0xFFE0A0 else if (index == 2) 0xA0E0FF else d.windows[0]
        for (i in 0 until 26) {
            val h = hash(i + 99)
            val x = Math.floorMod((h % 700 + t * (5 + h % 9) - cx * .7f).toInt(), g.w)
            val y = Math.floorMod((h / 701 % 200 + sin(t + i) * 6 + if (index == 1) -t * 14 else t * 4).toInt(), 190)
            g.set(x, y, c)
            if (i % 5 == 0) g.glow(x.toFloat(), y.toFloat(), 4f, c, .5f)
        }
    }
}
