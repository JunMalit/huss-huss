package com.huss.valley

import kotlin.math.*

/**
 * An off-screen character drawing. Rounded shapes are lit from the upper front as they are drawn, in four
 * flat tones with cool shadows and warm highlights, which gives the chunky "3D made into pixels" look.
 */
class Sprite(val n: Int) {
    val px = IntArray(n * n) { -1 }
    private val glows = BooleanArray(n * n)
    private var used = 0
    fun clear() { px.fill(-1); glows.fill(false) }

    fun set(x: Int, y: Int, c: Int, emissive: Boolean = false) {
        if (x >= 0 && y >= 0 && x < n && y < n) { px[y * n + x] = c; glows[y * n + x] = emissive }
    }

    private fun tones(c: Int) = intArrayOf(
        mix(shade(c, 1.28f), 0xFFE8C0, .16f), c, mix(shade(c, .74f), 0x34185A, .16f), mix(shade(c, .52f), 0x1C0C40, .28f))

    private fun tone(t: IntArray, l: Float) = if (l > .52f) t[0] else if (l > -.02f) t[1] else if (l > -.5f) t[2] else t[3]

    fun disc(cx: Float, cy: Float, r: Float, c: Int) = cap(cx, cy, cx, cy, r, r, c)

    /** A tapered capsule. Each pixel is shaded by the direction it faces. */
    fun cap(x0: Float, y0: Float, x1: Float, y1: Float, r0: Float, r1: Float, c: Int) {
        val t = tones(c)
        val dx = x1 - x0; val dy = y1 - y0
        val len = dx * dx + dy * dy
        val big = max(r0, r1)
        for (y in (min(y0, y1) - big).toInt() - 1..(max(y0, y1) + big).toInt() + 1) {
            for (x in (min(x0, x1) - big).toInt() - 1..(max(x0, x1) + big).toInt() + 1) {
                val px = x + .5f; val py = y + .5f
                val u = if (len < .01f) 0f else (((px - x0) * dx + (py - y0) * dy) / len).coerceIn(0f, 1f)
                val ox = px - (x0 + dx * u); val oy = py - (y0 + dy * u)
                val r = r0 + (r1 - r0) * u
                val d = ox * ox + oy * oy
                if (d <= r * r) set(x, y, tone(t, if (r < 1.2f) .2f else (ox * .5f - oy * .85f) / r))
            }
        }
    }

    /** A flat filled polygon, given as x,y pairs; used for blades, plates and cloth. */
    fun poly(c: Int, vararg v: Float) {
        val m = v.size / 2
        var lo = v[1]; var hi = v[1]
        for (i in 0 until m) { lo = min(lo, v[i * 2 + 1]); hi = max(hi, v[i * 2 + 1]) }
        val xs = FloatArray(m)
        for (y in lo.toInt()..hi.toInt()) {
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
                for (x in (xs[i] + .5f).toInt() until (xs[i + 1] + .5f).toInt()) set(x, y, c)
                i += 2
            }
        }
    }

    /** A glowing ellipse: never shaded or tinted by the scene. */
    fun lit(cx: Float, cy: Float, rx: Float, ry: Float, c: Int) {
        for (y in (cy - ry).toInt() - 1..(cy + ry).toInt() + 1) for (x in (cx - rx).toInt() - 1..(cx + rx).toInt() + 1) {
            val dx = (x + .5f - cx) / max(.6f, rx); val dy = (y + .5f - cy) / max(.6f, ry)
            if (dx * dx + dy * dy <= 1f) set(x, y, c, true)
        }
    }

    private fun empty(x: Int, y: Int) = x < 0 || y < 0 || x >= n || y >= n || px[y * n + x] < 0

    /**
     * Draws with the feet (n/2, n - 16) at logical (fx, fy). Adds a dark outline and a coloured rim light
     * from behind. [solid] paints a flat silhouette, used for afterimages.
     */
    fun blit(g: Gfx, fx: Float, fy: Float, flip: Boolean, tint: Int = -1, tintAmount: Float = 0f, alpha: Float = 1f,
             rim: Int = 0x80A0FF, solid: Boolean = false) {
        val ax = n / 2; val ay = n - 16
        val ox = (fx * SS).toInt(); val oy = (fy * SS).toInt()
        for (y in 0 until n) for (x in 0 until n) {
            var c = px[y * n + x]
            if (c >= 0) {
                if (!glows[y * n + x]) {
                    if (empty(x - 1, y) || empty(x - 2, y)) c = mix(c, rim, .62f)
                    else if (empty(x, y - 1)) c = mix(c, 0xFFF0D0, .3f)
                    if (tint >= 0) c = mix(c, tint, tintAmount)
                }
                if (solid) c = tint
            } else if (!solid && (!empty(x - 1, y) || !empty(x + 1, y) || !empty(x, y - 1) || !empty(x, y + 1))) {
                c = 0x0B0714
            } else continue
            val sx = if (flip) ox + (ax - x) - 1 else ox + (x - ax)
            val sy = oy + (y - ay)
            if (alpha >= 1f) g.dot(sx, sy, c) else g.mixDot(sx, sy, c, alpha)
        }
    }
}
