package com.huss.valley

import kotlin.math.*

/** Weapons and pickups. A weapon is drawn along its own axis: u runs out from the hand, v across. */
object Art {
    private const val WOOD = 0x8A5A34
    private const val STEEL = 0xC8D4E8
    private const val IRON = 0x54546A
    private const val GRIP = 0x3A2838

    private class Pen(val s: Sprite, val x: Float, val y: Float, angle: Float, val k: Float) {
        val dx = sin(angle * D2R)
        val dy = cos(angle * D2R)
        fun px(u: Float, v: Float) = x + (dx * u - dy * v) * k
        fun py(u: Float, v: Float) = y + (dy * u + dx * v) * k
        fun seg(u0: Float, u1: Float, r0: Float, r1: Float, c: Int, v0: Float = 0f, v1: Float = v0) =
            s.cap(px(u0, v0), py(u0, v0), px(u1, v1), py(u1, v1), r0 * k, r1 * k, c)
        fun dot(u: Float, v: Float, r: Float, c: Int) = s.disc(px(u, v), py(u, v), r * k, c)
        fun glow(u: Float, v: Float, r: Float, c: Int) = s.lit(px(u, v), py(u, v), r * k, r * k, c)
        /** Polygon from u,v pairs. */
        fun shape(c: Int, vararg uv: Float) {
            val out = FloatArray(uv.size)
            for (i in 0 until uv.size / 2) { out[i * 2] = px(uv[i * 2], uv[i * 2 + 1]); out[i * 2 + 1] = py(uv[i * 2], uv[i * 2 + 1]) }
            s.poly(c, *out)
        }
        fun grip(from: Float, to: Float, c: Int = GRIP) {
            seg(from, to, 1.05f, 1.05f, c)
            var u = from + 1f
            while (u < to - .5f) { seg(u, u + .5f, .35f, .35f, shade(c, 1.8f), -.8f, .8f); u += 1.6f }
        }
        fun knob(u: Float, c: Int) = dot(u, 0f, 1.4f, c)
    }

    /** [x], [y] and [k] are in sprite (device) pixels. */
    fun weapon(s: Sprite, w: WeaponArt, x: Float, y: Float, angle: Float, k: Float) {
        val p = Pen(s, x, y, angle, k)
        with(p) {
            when (w) {
                WeaponArt.NONE -> {}
                WeaponArt.SWORD -> {
                    grip(-3.5f, 1.5f); knob(-4f, 0xE8B848)
                    shape(STEEL, 2.5f, -1.3f, 17f, -.9f, 20f, .1f, 16f, 1.3f, 2.5f, 1.3f)
                    seg(3f, 17f, .3f, .3f, 0xFFFFFF, -.8f); seg(4f, 15f, .3f, .3f, 0x6080B0, .3f)
                    seg(2f, 2f, .9f, .9f, 0xE8B848, -3f, 3f); glow(2f, 0f, .8f, 0x60E0FF)
                }
                WeaponArt.DAGGER -> {
                    grip(-2.5f, 1f)
                    shape(0xD8F0F8, 1.5f, -1.4f, 6f, -1.4f, 10f, 0f, 6f, 1f, 1.5f, 1.2f)
                    for (v in intArrayOf(-1, 1)) seg(8f, 11f, .55f, .25f, 0xD8F0F8, v * 1.1f, v * 1.3f)
                    seg(1.4f, 1.4f, .8f, .8f, 0x50C8A8, -2f, 2f)
                }
                WeaponArt.PAN -> {
                    grip(-2f, 4f); seg(4f, 8f, .9f, .9f, IRON)
                    dot(13f, 0f, 5.8f, 0x3C3C4E); dot(13f, 0f, 4.4f, 0x23232F)
                    seg(11f, 14f, .5f, .5f, 0x8888A8, -3f, -1f); glow(15f, 1.5f, 1.3f, 0xFFB050)
                }
                WeaponArt.SPEAR -> {
                    seg(-8f, 17f, .75f, .75f, WOOD); grip(-2f, 3f, 0x5040A0)
                    seg(16f, 18f, 1.4f, 1.4f, IRON)
                    for (v in -3..3) seg(18f, 23f - abs(v) * .4f, .65f, .45f, if (v % 2 == 0) 0xC8C0E8 else 0x8C80C0, v * .5f, v * 1.15f)
                }
                WeaponArt.ROPE -> {
                    for (v in intArrayOf(-1, 1)) { grip(-2f, 3f, 0xE04870); seg(3f, 8f, .45f, .45f, 0xF0E8F0, 0f, v * 3f); seg(8f, 13f, .45f, .45f, 0xF0E8F0, v * 3f, 0f) }
                    dot(13f, 0f, 1.4f, 0xE04870)
                }
                WeaponArt.PLATE -> {
                    dot(7f, 0f, 7f, 0x3A3A48); dot(7f, 0f, 5.2f, 0x4A4A5C); dot(7f, 0f, 2.4f, 0x9898B8); dot(7f, 0f, 1.1f, 0x16121E)
                    for (i in 0..3) dot(7f + cos(i * 1.57f) * 4f, sin(i * 1.57f) * 4f, .8f, 0x20202C)
                }
                WeaponArt.BAT -> {
                    grip(-2.5f, 4f, 0x282830); knob(-3f, 0x282830)
                    seg(4f, 17f, 1.1f, 2.3f, 0x38D8A8); seg(6f, 16f, .35f, .55f, 0xD0FFF0, -.6f, -1.2f)
                    for (u in intArrayOf(9, 14)) seg(u.toFloat(), u + .6f, .5f, .5f, 0xFF50A0, -1.8f, 1.8f)
                    glow(17f, 0f, 1.2f, 0x80FFD0)
                }
                WeaponArt.CLEAVER -> {
                    grip(-3.5f, 3f, 0x503020)
                    shape(0xB8C0D0, 3f, -1.2f, 14f, -1.6f, 14.5f, 5.5f, 5f, 5.5f, 3f, 1.5f)
                    seg(6f, 13f, .45f, .45f, 0xFFFFFF, 5f); dot(12f, .6f, 1.2f, 0x241828)
                    dot(9f, 4f, 1f, 0xA02038); dot(11f, 4.6f, .7f, 0xA02038)
                }
                WeaponArt.SPARK -> {
                    seg(-2f, 12f, .55f, .55f, 0xA0A0B0); grip(-2.5f, 2f, 0xB04040)
                    seg(5f, 12f, 1f, 1f, 0x806848)
                    glow(14f, 0f, 1.8f, 0xFFF0A0)
                    for (i in 0..7) { val a = i * .785f + angle * .3f; seg(14f + cos(a) * 2f, 14f + cos(a) * 4.5f, .35f, .2f, 0xFFC030, sin(a) * 2f, sin(a) * 4.5f) }
                }
                WeaponArt.BALL -> {
                    dot(4f, 0f, 4.2f, 0xE8782C); seg(.2f, 7.8f, .35f, .35f, 0x602810)
                    seg(4f, 4f, .35f, .35f, 0x602810, -3.8f, 3.8f); seg(1.5f, 6.5f, .3f, .3f, 0x602810, -2.6f); seg(1.5f, 6.5f, .3f, .3f, 0x602810, 2.6f)
                }
                WeaponArt.SLING -> {
                    seg(-2f, 5f, .95f, .95f, WOOD); grip(-2f, 2f)
                    for (v in intArrayOf(-1, 1)) { seg(5f, 10f, .9f, .6f, WOOD, 0f, v * 3f); seg(10f, 5.5f, .35f, .35f, 0xE04040, v * 3f, 0f) }
                    dot(5.5f, 0f, 1.2f, 0xC0C0D0)
                }
                WeaponArt.DISC -> { dot(5f, 0f, 4.6f, 0xF05090); dot(5f, 0f, 3f, 0xFF80B8); dot(5f, 0f, 1.2f, 0xFFFFFF) }
                WeaponArt.HORN -> {
                    seg(-2f, 3f, 1.8f, 1.8f, 0xD03040); seg(0f, 1f, 1.9f, 1.9f, 0xF0F0F0)
                    seg(3f, 6f, .9f, 1.2f, IRON)
                    shape(0xF0F0F8, 6f, -1f, 11f, -4.5f, 11f, 4.5f, 6f, 1f); seg(11f, 11f, .7f, .7f, 0xD03040, -4.5f, 4.5f)
                }
                WeaponArt.PHONE -> { shape(0x202030, -1f, -2.2f, 7f, -2.2f, 7f, 2.2f, -1f, 2.2f); glow(3f, 0f, 1.6f, 0x80E0FF) }
                WeaponArt.BOTTLE -> { seg(0f, 5f, 2f, 2f, 0x50A060); seg(6f, 8.5f, .8f, .8f, 0x50A060); dot(9f, 0f, .9f, 0xF0F0F0); seg(1f, 4f, .4f, .4f, 0xC0FFD0, -1f) }
                WeaponArt.SHIELD -> {
                    s.cap(x + 3 * k, y - 8 * k, x + 3 * k, y + 8 * k, 2.6f * k, 2.6f * k, 0x8890B0)
                    s.disc(x + 3 * k, y, 1.6f * k, 0xF0C040)
                }
                WeaponArt.CUTTER -> {
                    grip(-3f, 3f, 0xB03030); seg(3f, 8f, .7f, .7f, IRON)
                    dot(10f, 0f, 4.2f, STEEL); dot(10f, 0f, 3f, 0xE8F0FF); dot(10f, 0f, 1.1f, IRON); glow(12.5f, 2f, .7f, 0xFF8060)
                }
                WeaponArt.HOCKEY -> {
                    seg(-4f, 15f, .8f, .8f, 0xD8B070); grip(-4f, 1f, 0x202028)
                    shape(0x282838, 14f, -1f, 18f, -.5f, 19f, 6f, 16f, 6f); seg(15.5f, 17.5f, .45f, .45f, 0xF0F0F0, 2.5f, 3f)
                    seg(10f, 11f, 1f, 1f, 0x3060C0)
                }
                WeaponArt.SELFIE -> {
                    grip(-3f, 2f); seg(2f, 12f, .65f, .65f, STEEL); seg(12f, 20f, .45f, .45f, 0x8890A8)
                    shape(0x202030, 19f, -2.5f, 24f, -2.5f, 24f, 4f, 19f, 4f); glow(21.5f, .8f, 1.5f, 0x90E8FF)
                }
                WeaponArt.KEYTAR -> {
                    grip(-3f, 4f, 0x302040)
                    shape(0xD030A0, 4f, -2f, 19f, -3f, 17f, 4.5f, 8f, 3.5f, 5f, 1.5f)
                    shape(0xF8F8FF, 7f, -1.2f, 17f, -1.8f, 16f, 2.2f, 8f, 1.6f)
                    for (i in 0..4) seg(8.5f + i * 1.8f, 8.5f + i * 1.8f, .35f, .35f, 0x181020, -1.4f, .5f)
                    glow(17f, 3f, .9f, 0x60FFFF); glow(5.5f, 0f, .7f, 0xFFF060)
                }
                WeaponArt.SHOVEL -> {
                    seg(-5f, 12f, .8f, .8f, WOOD); seg(-6f, -6f, .7f, .7f, 0xC03838, -2f, 2f)
                    shape(0x3878C8, 11f, -3.5f, 19f, -5.5f, 21f, 0f, 19f, 5.5f, 11f, 3.5f)
                    seg(19f, 21f, .7f, .7f, 0xD8F0FF, -5f, 0f); seg(21f, 19f, .7f, .7f, 0xD8F0FF, 0f, 5f); seg(11f, 17f, .5f, .5f, 0x90C8F0)
                }
                WeaponArt.TUNA -> {
                    shape(0x5890C0, -3f, 0f, -5.5f, -3.5f, -4f, 0f, -5.5f, 3.5f)
                    seg(-2f, 6f, 1.2f, 3f, 0x6AA8D8); seg(6f, 15f, 3f, 1f, 0x6AA8D8); seg(0f, 13f, .7f, .5f, 0xE0F4FF, 1.4f)
                    shape(0x3C6890, 4f, -2.6f, 8f, -5.5f, 9f, -2.6f)
                    dot(12f, -.6f, 1.1f, 0xFFFFFF); dot(12.3f, -.6f, .6f, 0x101020)
                    glow(3f, -1f, .6f, 0xFFFFFF); glow(8f, 1.5f, .5f, 0xC0F8FF)
                }
                WeaponArt.GLOW -> {
                    for (v in intArrayOf(-1, 1)) { seg(0f, 2f, .9f, .9f, GRIP, v * .6f, v * 1f); seg(2f, 12f, .7f, .7f, 0x50E070, v * 1f, v * 3f)
                        for (i in 0..3) glow(3.5f + i * 2.5f, v * (1.3f + i * .5f), .6f, if (v < 0) 0x80FF80 else 0xFF70E0) }
                }
                WeaponArt.BOARD -> {
                    shape(0x282030, -2f, -1.2f, 18f, -1.2f, 20f, .6f, 18f, 1.6f, -2f, 1.6f, -4f, .6f)
                    shape(0xF09030, -1f, .2f, 17f, .2f, 17f, 1.6f, -1f, 1.6f)
                    for (u in floatArrayOf(2f, 14f)) { seg(u, u, .5f, .5f, STEEL, 1.6f, 3.4f); dot(u, 3.8f, 1.5f, 0xF0F0E0); dot(u, 3.8f, .6f, 0xD03050) }
                }
                WeaponArt.BROLLY -> {
                    seg(-3f, 18f, .5f, .5f, STEEL); seg(-3f, -5f, .8f, .8f, WOOD, 0f, 2.5f)
                    shape(0xD03860, 3f, -.6f, 7f, -3.6f, 18f, -.8f, 18f, .8f, 7f, 3.6f, 3f, .6f)
                    seg(4f, 17f, .35f, .35f, 0xFF90A8); seg(7f, 17f, .3f, .3f, 0x80183A, 2.6f, .8f); dot(20f, 0f, .9f, 0xF0E0A0)
                }
                WeaponArt.EXTING -> {
                    seg(-2f, 8f, 2.6f, 2.6f, 0xD02838); seg(2f, 5f, 2.7f, 2.7f, 0xF0F0F0); seg(9f, 11f, 1f, 1f, IRON)
                    seg(10f, 15f, .5f, .5f, 0x202028, 0f, 2.5f); shape(0x202028, 14f, 1f, 18f, .5f, 18f, 5f, 14f, 4f)
                    glow(10f, -1f, .6f, 0x60FF60)
                }
                WeaponArt.CONE -> {
                    shape(0xF06820, 1f, -4f, 17f, -1f, 17f, 1f, 1f, 4f)
                    shape(0xF8F8F8, 6f, -3.1f, 9f, -2.5f, 9f, 2.5f, 6f, 3.1f); shape(0xF8F8F8, 12f, -2f, 14f, -1.6f, 14f, 1.6f, 12f, 2f)
                    shape(0x282028, -1f, -5.5f, 1.5f, -5.5f, 1.5f, 5.5f, -1f, 5.5f); grip(-3.5f, -.5f)
                }
                WeaponArt.LIGHTS -> {
                    grip(-2f, 3f, 0x205030)
                    val cols = intArrayOf(0xFF5060, 0xFFE050, 0x60FF80, 0x60C0FF, 0xE070FF)
                    var lu = 3f; var lv = 0f
                    for (i in 0..4) { val nu = 5f + i * 2.8f; val nv = if (i % 2 == 0) 2.5f else -2.5f
                        seg(lu, nu, .35f, .35f, 0x306040, lv, nv); glow(nu, nv, 1.1f, cols[i]); lu = nu; lv = nv }
                }
                WeaponArt.PAINT -> {
                    grip(-1f, 2f, 0x282838); shape(0x404058, 0f, -2.5f, 11f, -2.5f, 11f, .5f, 3f, .5f, 0f, 3f)
                    seg(11f, 16f, .9f, .9f, IRON); dot(5f, -4.4f, 2.4f, 0x60E080); glow(4f, -5f, .8f, 0xE0FFE0); seg(2f, 8f, .45f, .45f, 0xFF60A0, -1f)
                }
                WeaponArt.BALLOON -> {
                    dot(5f, 0f, 4f, 0x4090F0); seg(.5f, 2f, .4f, 1.2f, 0x2860B0); seg(-1.5f, .5f, .25f, .25f, 0xF0F0F0, 1.5f, 0f)
                    glow(6.5f, -1.8f, .9f, 0xE0F4FF)
                }
                WeaponArt.DART -> {
                    for (v in intArrayOf(-1, 0, 1)) { seg(0f, 10f, .55f, .55f, IRON, v * .6f, v * 2.8f); seg(10f, 13f, .35f, .2f, STEEL, v * 2.8f, v * 3.6f)
                        shape(if (v == 0) 0xF0C040 else 0xE04050, -2.5f, v * .5f - 1.6f, 1.5f, v * .9f, -2.5f, v * .5f + 1.6f) }
                }
                WeaponArt.CANDLE -> {
                    seg(-3f, 14f, 1.6f, 1.6f, 0xC83040)
                    for (i in 0..3) seg(i * 3.5f, i * 3.5f + 1f, .5f, .5f, 0xF8E080, -1.6f, 1.6f)
                    glow(16f, 0f, 1.6f, 0xFFD050); glow(18.5f, 1f, .9f, 0xFF7030); glow(17.5f, -2f, .6f, 0xFFF0C0)
                }
                WeaponArt.VINYL -> { dot(5f, 0f, 5f, 0x18141E); dot(5f, 0f, 3.6f, 0x302838); dot(5f, 0f, 2.6f, 0x18141E); dot(5f, 0f, 1.8f, 0xC070FF); dot(5f, 0f, .5f, 0xFFFFFF); glow(7f, -3f, .5f, 0xFFFFFF) }
                WeaponArt.OIL -> {
                    seg(0f, 7f, 2.8f, 2.8f, 0xD8B030); seg(8f, 10f, 1f, 1f, 0xD8B030); seg(10.5f, 11f, 1.2f, 1.2f, 0xC03030)
                    seg(2f, 5f, 1.6f, 1.6f, 0xF8F0D0); glow(4f, -1.5f, .6f, 0xFFF8C0)
                }
                WeaponArt.LID -> {
                    dot(0f, 0f, 6.4f, 0x6C7C94); dot(0f, 0f, 5.2f, 0xA8B8CC); dot(0f, 0f, 3.4f, 0x8C9CB0)
                    seg(0f, 0f, 1f, 1f, 0x54647C, -2.2f, 2.2f); for (i in 0..5) dot(cos(i * 1.047f) * 4.4f, sin(i * 1.047f) * 4.4f, .6f, 0xE0ECF8)
                }
                WeaponArt.STOP -> {
                    shape(0xF0F0F0, -3f, -7f, 3f, -7f, 7f, -3f, 7f, 3f, 3f, 7f, -3f, 7f, -7f, 3f, -7f, -3f)
                    shape(0xD02838, -2.5f, -5.8f, 2.5f, -5.8f, 5.8f, -2.5f, 5.8f, 2.5f, 2.5f, 5.8f, -2.5f, 5.8f, -5.8f, 2.5f, -5.8f, -2.5f)
                    seg(0f, 0f, .8f, .8f, 0xF8F8F8, -4f, 4f)
                }
                WeaponArt.MIRROR -> {
                    dot(0f, 0f, 6.4f, 0x8890B0); dot(0f, 0f, 5.2f, 0xD0E0F8)
                    for (i in -2..2) for (j in -2..2) if (i * i + j * j < 6 && (i + j) % 2 == 0) dot(i * 2f, j * 2f, .8f, 0x80A0D8)
                    glow(-2f, -2f, 1.2f, 0xFFFFFF); glow(2f, 2.5f, .6f, 0xFF80E0)
                }
                WeaponArt.FLOAT -> {
                    dot(0f, 0f, 6.6f, 0xFF70A0); dot(0f, 0f, 2.8f, 0x50C8E8)
                    for (i in 0..3) { val a = i * 1.57f + .78f; seg(cos(a) * 3.4f, cos(a) * 6f, 1f, 1f, 0xF8F8F8, sin(a) * 3.4f, sin(a) * 6f) }
                }
            }
        }
    }

    private val icons = HashMap<WeaponArt, Sprite>()

    /** A weapon on its own, tilted, for the floor, the HUD and the shop. */
    fun icon(w: WeaponArt): Sprite = icons.getOrPut(w) {
        val s = Sprite(64)
        val round = w == WeaponArt.LID || w == WeaponArt.STOP || w == WeaponArt.MIRROR || w == WeaponArt.FLOAT || w == WeaponArt.SHIELD
        val len = when (w) { WeaponArt.PLATE, WeaponArt.PAN -> 8f; WeaponArt.BALL, WeaponArt.DISC, WeaponArt.VINYL, WeaponArt.BALLOON -> 5f
            WeaponArt.SELFIE, WeaponArt.SPEAR -> 8f; WeaponArt.NONE -> 0f; else -> 6.5f }
        val k = if (w == WeaponArt.SPEAR || w == WeaponArt.SELFIE || w == WeaponArt.SWORD) .82f else 1f
        // Centre the drawing on (32, 32).
        val a = if (round) 90f else 135f
        val d = if (round) 0f else len * k
        weapon(s, w, 32f - sin(a * D2R) * d, 32f - cos(a * D2R) * d, a, k)
        s
    }

    /** Draws an icon centred on logical (x, y), with its outline. */
    fun drawIcon(g: Gfx, w: WeaponArt, x: Float, y: Float) = icon(w).blit(g, x, y + 16f, false, rim = 0xFFFFFF)
}
