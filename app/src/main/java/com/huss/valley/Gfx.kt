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

/** Software pixel canvas. Colours are plain RGB ints. Pure Kotlin, no Android. */
class Gfx(var w: Int) {
    val h = VH
    var px = IntArray(w * VH)

    fun resize(width: Int) {
        if (width != w) { w = width; px = IntArray(w * VH) }
    }

    fun set(x: Int, y: Int, c: Int) {
        if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = c or OPAQUE
    }

    fun blend(x: Int, y: Int, c: Int, a: Float) {
        if (x < 0 || y < 0 || x >= w || y >= h) return
        val i = y * w + x
        px[i] = mix(px[i], c, a) or OPAQUE
    }

    fun rect(x: Int, y: Int, rw: Int, rh: Int, c: Int) {
        val x0 = max(0, x); val x1 = min(w, x + rw); val y1 = min(h, y + rh)
        if (x1 <= x0) return
        val col = c or OPAQUE
        for (j in max(0, y) until y1) px.fill(col, j * w + x0, j * w + x1)
    }

    fun rectA(x: Int, y: Int, rw: Int, rh: Int, c: Int, a: Float) {
        for (j in max(0, y) until min(h, y + rh)) for (i in max(0, x) until min(w, x + rw)) blend(i, j, c, a)
    }

    fun disc(cx: Float, cy: Float, r: Float, c: Int, a: Float = 1f) {
        for (y in (cy - r).toInt() - 1..(cy + r).toInt() + 1) for (x in (cx - r).toInt() - 1..(cx + r).toInt() + 1) {
            val dx = x + .5f - cx; val dy = y + .5f - cy
            if (dx * dx + dy * dy <= r * r) { if (a >= 1f) set(x, y, c) else blend(x, y, c, a) }
        }
    }

    /** Additive light. */
    fun glow(cx: Float, cy: Float, r: Float, c: Int, power: Float = .5f) {
        if (r <= 0f || cx + r < 0 || cx - r > w) return
        val cr = (c shr 16) and 255; val cg = (c shr 8) and 255; val cb = c and 255
        for (y in max(0, (cy - r).toInt())..min(h - 1, (cy + r).toInt())) {
            for (x in max(0, (cx - r).toInt())..min(w - 1, (cx + r).toInt())) {
                val dx = x - cx; val dy = y - cy
                val d = (dx * dx + dy * dy) / (r * r)
                if (d >= 1f) continue
                val k = (1 - d) * (1 - d) * power
                val i = y * w + x
                val p = px[i]
                val nr = min(255, ((p shr 16) and 255) + (cr * k).toInt())
                val ng = min(255, ((p shr 8) and 255) + (cg * k).toInt())
                val nb = min(255, (p and 255) + (cb * k).toInt())
                px[i] = OPAQUE or (nr shl 16) or (ng shl 8) or nb
            }
        }
    }

    fun line(x0: Float, y0: Float, x1: Float, y1: Float, c: Int, a: Float = 1f) {
        val n = max(abs(x1 - x0), abs(y1 - y0)).toInt() + 1
        for (i in 0..n) {
            val t = i / n.toFloat()
            val x = (x0 + (x1 - x0) * t).toInt(); val y = (y0 + (y1 - y0) * t).toInt()
            if (a >= 1f) set(x, y, c) else blend(x, y, c, a)
        }
    }

    /** Crescent smear used for weapon swings. Angles: 0 = down, positive = forward. */
    fun arc(cx: Float, cy: Float, r: Float, from: Float, to: Float, dir: Int, c: Int, a: Float, thick: Float) {
        val steps = (abs(to - from) * r / 40f).toInt() + 6
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val ang = (from + (to - from) * t) * D2R
            val width = thick * sin(t * 3.14159f * .75f)
            var d = 0f
            while (d <= width) {
                val x = cx + sin(ang) * (r - d) * dir
                val y = cy + cos(ang) * (r - d)
                val alpha = a * (.35f + .65f * t) * (1f - d / (thick + 1f) * .6f)
                blend(x.toInt(), y.toInt(), if (d < 1.5f) 0xFFFFFF else c, alpha)
                d += .7f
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
