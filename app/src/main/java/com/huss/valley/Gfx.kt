package com.huss.valley

import kotlin.math.*

const val VH = 216
const val OPAQUE = -0x1000000
const val D2R = 0.017453292f

fun shade(c: Int, f: Float): Int {
    val r = (((c shr 16) and 255) * f).toInt().coerceIn(0, 255)
    val g = (((c shr 8) and 255) * f).toInt().coerceIn(0, 255)
    val b = ((c and 255) * f).toInt().coerceIn(0, 255)
    return (r shl 16) or (g shl 8) or b
}

fun mix(a: Int, b: Int, t: Float): Int {
    val u = t.coerceIn(0f, 1f)
    val r = (((a shr 16) and 255) * (1 - u) + ((b shr 16) and 255) * u).toInt()
    val g = (((a shr 8) and 255) * (1 - u) + ((b shr 8) and 255) * u).toInt()
    val bl = ((a and 255) * (1 - u) + (b and 255) * u).toInt()
    return (r shl 16) or (g shl 8) or bl
}

/** Stable pseudo-random number for scenery, so backgrounds do not flicker. */
fun hash(n: Int): Int {
    var h = n * 374761393 + 668265263
    h = (h xor (h ushr 13)) * 1274126177
    return (h xor (h ushr 16)) and 0x7fffffff
}

/** Device pixels per logical pixel. One, so every art pixel is a chunky square on screen. */
const val SS = 1

const val INK = 0x170A2C

private val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

/** Ordered-dither threshold for a pixel, 0..1. */
fun bayer(x: Int, y: Int) = (BAYER[(y and 3) * 4 + (x and 3)] + .5f) / 16f

/** Software pixel canvas. Colours are plain RGB ints. Pure Kotlin, no Android. */
class Gfx(var w: Int) {
    val h = VH
    val pw get() = w * SS
    val ph = VH * SS
    var px = IntArray(w * SS * VH * SS)

    fun resize(width: Int) {
        if (width != w) { w = width; px = IntArray(pw * ph) }
    }

    // ---- device pixels (fine detail) ----
    fun dot(x: Int, y: Int, c: Int) {
        if (x >= 0 && y >= 0 && x < pw && y < ph) px[y * pw + x] = c or OPAQUE
    }

    fun mixDot(x: Int, y: Int, c: Int, a: Float) {
        if (x < 0 || y < 0 || x >= pw || y >= ph) return
        val i = y * pw + x
        px[i] = mix(px[i], c, a) or OPAQUE
    }

    fun fill(x: Int, y: Int, rw: Int, rh: Int, c: Int) {
        val x0 = max(0, x); val x1 = min(pw, x + rw); val y1 = min(ph, y + rh)
        if (x1 <= x0) return
        val col = c or OPAQUE
        for (j in max(0, y) until y1) px.fill(col, j * pw + x0, j * pw + x1)
    }

    /** Copies a device-resolution tile; negative source pixels are see-through. */
    fun image(src: IntArray, sw: Int, x: Int, y: Int) {
        val sh = src.size / sw
        for (j in max(0, -y) until min(sh, ph - y)) for (i in max(0, -x) until min(sw, pw - x)) {
            val c = src[j * sw + i]
            if (c >= 0) px[(y + j) * pw + x + i] = c or OPAQUE
        }
    }

    // ---- logical pixels ----
    fun set(x: Int, y: Int, c: Int) = fill(x * SS, y * SS, SS, SS, c)

    fun blend(x: Int, y: Int, c: Int, a: Float) {
        for (j in 0 until SS) for (i in 0 until SS) mixDot(x * SS + i, y * SS + j, c, a)
    }

    fun rect(x: Int, y: Int, rw: Int, rh: Int, c: Int) = fill(x * SS, y * SS, rw * SS, rh * SS, c)

    fun rectA(x: Int, y: Int, rw: Int, rh: Int, c: Int, a: Float) {
        for (j in max(0, y * SS) until min(ph, (y + rh) * SS)) {
            for (i in max(0, x * SS) until min(pw, (x + rw) * SS)) px[j * pw + i] = mix(px[j * pw + i], c, a) or OPAQUE
        }
    }

    fun disc(cx: Float, cy: Float, r: Float, c: Int, a: Float = 1f) {
        val x0 = cx * SS; val y0 = cy * SS; val rr = r * SS
        if (x0 + rr < 0 || x0 - rr > pw) return
        for (y in (y0 - rr).toInt() - 1..(y0 + rr).toInt() + 1) for (x in (x0 - rr).toInt() - 1..(x0 + rr).toInt() + 1) {
            val dx = x + .5f - x0; val dy = y + .5f - y0
            if (dx * dx + dy * dy <= rr * rr) { if (a >= 1f) dot(x, y, c) else mixDot(x, y, c, a) }
        }
    }

    fun ring(cx: Float, cy: Float, r: Float, c: Int, a: Float = 1f, thick: Float = 1f) {
        val n = (r * SS * 6.3f).toInt() + 8
        for (i in 0 until n) {
            val g = i * 6.2831853f / n
            var d = 0f
            while (d < thick * SS) {
                mixDot((cx * SS + cos(g) * (r * SS - d)).toInt(), (cy * SS + sin(g) * (r * SS - d)).toInt(), c, a)
                d += 1f
            }
        }
    }

    /** Additive light, in a few dithered bands so it stays pixel art. */
    fun glow(cx: Float, cy: Float, r: Float, c: Int, power: Float = .5f) {
        if (r <= 0f || cx + r < 0 || cx - r > w) return
        val x0 = cx * SS; val y0 = cy * SS; val rr = r * SS
        val cr = (c shr 16) and 255; val cg = (c shr 8) and 255; val cb = c and 255
        for (y in max(0, (y0 - rr).toInt())..min(ph - 1, (y0 + rr).toInt())) {
            for (x in max(0, (x0 - rr).toInt())..min(pw - 1, (x0 + rr).toInt())) {
                val dx = x - x0; val dy = y - y0
                val d = (dx * dx + dy * dy) / (rr * rr)
                if (d >= 1f) continue
                val level = (1 - d) * (1 - d) * 5f
                val band = level.toInt() + if (level - level.toInt() > bayer(x, y)) 1 else 0
                if (band == 0) continue
                val k = band / 5f * power
                val i = y * pw + x
                val p = px[i]
                val nr = min(255, ((p shr 16) and 255) + (cr * k).toInt())
                val ng = min(255, ((p shr 8) and 255) + (cg * k).toInt())
                val nb = min(255, (p and 255) + (cb * k).toInt())
                px[i] = OPAQUE or (nr shl 16) or (ng shl 8) or nb
            }
        }
    }

    /** A filled polygon in logical pixels, given as x,y pairs. */
    fun poly(c: Int, vararg v: Float) = poly(c, 1f, v)

    fun poly(c: Int, a: Float, v: FloatArray) {
        val m = v.size / 2
        var lo = v[1]; var hi = v[1]
        for (i in 0 until m) { lo = min(lo, v[i * 2 + 1]); hi = max(hi, v[i * 2 + 1]) }
        val xs = FloatArray(m)
        for (y in max(0, lo.toInt())..min(ph - 1, hi.toInt())) {
            val py = y + .5f
            var count = 0
            for (i in 0 until m) {
                val j = (i + 1) % m
                val ay = v[i * 2 + 1]; val by = v[j * 2 + 1]
                if ((ay <= py) != (by <= py)) xs[count++] = v[i * 2] + (py - ay) / (by - ay) * (v[j * 2] - v[i * 2])
            }
            xs.sort(0, count)
            var i = 0
            while (i + 1 < count) {
                val from = (xs[i] + .5f).toInt(); val to = (xs[i + 1] + .5f).toInt()
                if (a >= 1f) fill(from, y, to - from, 1, c)
                else for (x in max(0, from) until min(pw, to)) px[y * pw + x] = mix(px[y * pw + x], c, a) or OPAQUE
                i += 2
            }
        }
    }

    /** A framed box: ink edge, coloured rim, lit top and shaded foot. */
    fun frame(x: Int, y: Int, rw: Int, rh: Int, fill: Int, edge: Int) {
        rect(x + 1, y, rw - 2, rh, INK); rect(x, y + 1, rw, rh - 2, INK)
        rect(x + 1, y + 1, rw - 2, rh - 2, edge)
        rect(x + 2, y + 2, rw - 4, rh - 4, fill)
        rect(x + 2, y + 2, rw - 4, 1, shade(fill, 1.45f))
        rect(x + 2, y + rh - 4, rw - 4, 2, shade(fill, .72f))
        for (cx in intArrayOf(x + 1, x + rw - 3)) for (cy in intArrayOf(y + 1, y + rh - 3)) rect(cx, cy, 2, 2, mix(edge, 0xFFF4D8, .55f))
    }

    /** Headline lettering: a 5x7 face with a lit top half, an ink outline and a drop shadow. */
    fun title(s: String, cx: Int, y: Int, c: Int, scale: Int = 2) {
        var x = cx - titleWidth(s, scale) / 2
        val cells = ArrayList<IntArray>()
        for (ch in s.uppercase()) {
            val g = BIG[ch]
            if (g != null) for (i in 0 until 35) if (g[i] == '1') cells.add(intArrayOf(x + (i % 5) * scale, y + (i / 5) * scale, i / 5))
            x += 6 * scale
        }
        for (p in cells) rect(p[0] - 1, p[1] - 1, scale + 2, scale + 4, INK)
        for (p in cells) rect(p[0], p[1], scale, scale, if (p[2] < 3) mix(c, 0xFFFFFF, .35f) else if (p[2] < 5) c else shade(c, .74f))
    }

    fun titleWidth(s: String, scale: Int = 2) = s.length * 6 * scale - scale

    /** A line one logical pixel wide by default. */
    fun line(x0: Float, y0: Float, x1: Float, y1: Float, c: Int, a: Float = 1f, width: Int = SS) {
        val n = max(abs(x1 - x0), abs(y1 - y0)).toInt() * SS + 1
        for (i in 0..n) {
            val t = i / n.toFloat()
            val x = ((x0 + (x1 - x0) * t) * SS).toInt(); val y = ((y0 + (y1 - y0) * t) * SS).toInt()
            for (j in 0 until width) for (k in 0 until width) if (a >= 1f) dot(x + k, y + j, c) else mixDot(x + k, y + j, c, a)
        }
    }

    /** Crescent smear used for weapon swings. Angles: 0 = down, positive = forward. */
    fun arc(cx: Float, cy: Float, r: Float, from: Float, to: Float, dir: Int, c: Int, a: Float, thick: Float) {
        val rr = r * SS; val th = thick * SS
        val steps = (abs(to - from) * rr / 40f).toInt() + 6
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val ang = (from + (to - from) * t) * D2R
            val width = th * sin(t * 3.14159f * .8f)
            var d = 0f
            while (d <= width) {
                val x = cx * SS + sin(ang) * (rr - d) * dir
                val y = cy * SS + cos(ang) * (rr - d)
                val alpha = a * (.25f + .75f * t) * (1f - d / (th + 1f) * .7f)
                mixDot(x.toInt(), y.toInt(), if (d < 3f) 0xFFFFFF else if (d < th * .45f) mix(c, 0xFFFFFF, .25f) else shade(c, .8f), alpha)
                d += .8f
            }
        }
    }

    fun text(s: String, x: Int, y: Int, c: Int, scale: Int = 1, shadow: Boolean = true) {
        var cx = x
        for (ch in s.uppercase()) {
            val g = FONT[ch]
            if (g != null) for (i in 0 until 15) if (g[i] == '1') {
                val gx = cx + (i % 3) * scale; val gy = y + (i / 3) * scale
                if (shadow) rect(gx + 1, gy + 1, scale, scale, 0x08060E)
                rect(gx, gy, scale, scale, c)
            }
            cx += 4 * scale
        }
    }

    fun width(s: String, scale: Int = 1) = s.length * 4 * scale - scale
    fun center(s: String, cx: Int, y: Int, c: Int, scale: Int = 1) = text(s, cx - width(s, scale) / 2, y, c, scale)

    companion object {
        private val BIG: Map<Char, String> = mapOf(
            'A' to "01110100011000111111100011000110001", 'B' to "11110100011000111110100011000111110", 'C' to "01110100011000010000100001000101110", 'D' to "11110100011000110001100011000111110", 'E' to "11111100001000011110100001000011111", 'F' to "11111100001000011110100001000010000", 'G' to "01110100011000010111100011000101111", 'H' to "10001100011000111111100011000110001", 'I' to "11111001000010000100001000010011111", 'J' to "00111000100001000010000101001001100", 'K' to "10001100101010011000101001001010001", 'L' to "10000100001000010000100001000011111", 'M' to "10001110111010110101100011000110001", 'N' to "10001110011010110011100011000110001", 'O' to "01110100011000110001100011000101110", 'P' to "11110100011000111110100001000010000", 'Q' to "01110100011000110001101011001001101", 'R' to "11110100011000111110101001001010001", 'S' to "01111100001000001110000010000111110", 'T' to "11111001000010000100001000010000100", 'U' to "10001100011000110001100011000101110", 'V' to "10001100011000110001100010101000100", 'W' to "10001100011000110101101011010101010", 'X' to "10001100010101000100010101000110001", 'Y' to "10001100010101000100001000010000100", 'Z' to "11111000010001000100010001000011111", '0' to "01110100011001110101110011000101110", '1' to "00100011000010000100001000010001110", '2' to "01110100010000100010001000100011111", '3' to "11110000010000101110000010000111110", '4' to "00010001100101010010111110001000010", '5' to "11111100001111000001000011000101110", '6' to "00110010001000011110100011000101110", '7' to "11111000010001000100010000100001000", '8' to "01110100011000101110100011000101110", '9' to "01110100011000101111000010001001100", '!' to "00100001000010000100001000000000100", '?' to "01110100010000100010001000000000100", '-' to "00000000000000001110000000000000000", '.' to "00000000000000000000000000000000100", ':' to "00000001000000000000000000010000000", '/' to "00001000010001000100010001000010000", '+' to "00000001000010011111001000010000000", '\'' to "00100001000000000000000000000000000")
        private val FONT: Map<Char, String> = mapOf(
            'A' to "010101111101101", 'B' to "110101110101110", 'C' to "011100100100011", 'D' to "110101101101110",
            'E' to "111100110100111", 'F' to "111100110100100", 'G' to "011100101101011", 'H' to "101101111101101",
            'I' to "111010010010111", 'J' to "001001001101010", 'K' to "101101110101101", 'L' to "100100100100111",
            'M' to "101111111101101", 'N' to "110101101101101", 'O' to "010101101101010", 'P' to "110101110100100",
            'Q' to "010101101111011", 'R' to "110101110101101", 'S' to "011100010001110", 'T' to "111010010010010",
            'U' to "101101101101111", 'V' to "101101101101010", 'W' to "101101111111101", 'X' to "101101010101101",
            'Y' to "101101010010010", 'Z' to "111001010100111", '0' to "111101101101111", '1' to "010110010010111",
            '2' to "110001010100111", '3' to "110001010001110", '4' to "101101111001001", '5' to "111100110001110",
            '6' to "011100111101111", '7' to "111001010010010", '8' to "111101111101111", '9' to "111101111001110",
            '.' to "000000000000010", ',' to "000000000010100", '!' to "010010010000010", '?' to "110001010000010",
            ':' to "000010000010000", '-' to "000000111000000", '+' to "000010111010000", '/' to "001001010100100",
            '%' to "101001010100101", '(' to "010100100100010", ')' to "010001001001010", '\'' to "010010000000000",
            '<' to "001010100010001", '>' to "100010001010100", '*' to "000101010101000", '=' to "000111000111000")
    }
}
