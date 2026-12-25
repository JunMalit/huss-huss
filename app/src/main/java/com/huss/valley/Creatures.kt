package com.huss.valley

import kotlin.math.*

/**
 * Every foe and boss as its own chunky, big-eyed pixel creature, drawn facing right with its feet on the
 * sprite's anchor. Poses come straight from the enemy's state, so a wind-up is always readable.
 */
object Creatures {
    /** What a creature is doing this frame. [wind] runs 0 to 1 through a wind-up. */
    class Act(val time: Float, val walk: Float, val moving: Boolean, val wind: Float, val striking: Boolean,
              val stunned: Boolean, val ground: Boolean) {
        val winding get() = wind > 0f
    }

    private fun step(a: Act, phase: Float = 0f) = if (a.moving) sin(a.walk * .45f + phase) * 2.5f else 0f
    private fun breathe(a: Act) = if (a.moving) abs(sin(a.walk * .45f)) else (sin(a.time * 3f) + 1) / 2

    private fun eye(s: Sprite, x: Float, y: Float, r: Float, iris: Int, a: Act, angry: Boolean = true) {
        if (a.stunned) {
            s.oval(x, y, r, r, 0xFFF6E8)
            s.line(x - r * .6f, y - r * .6f, x + r * .6f, y + r * .6f, INK)
            s.line(x - r * .6f, y + r * .6f, x + r * .6f, y - r * .6f, INK)
            return
        }
        s.oval(x, y, r, r, 0xFFF6E8)
        s.oval(x + r * .3f, y + r * .1f, r * .62f, r * .68f, iris)
        s.oval(x + r * .45f, y + r * .15f, r * .28f, r * .36f, INK)
        s.box(x, y - r * .5f, max(1f, r * .28f), max(1f, r * .28f), 0xFFFFFF)
        if (angry) s.line(x - r * 1.1f, y - r * 1.25f, x + r, y - r * .55f, INK, if (r > 3.5f) 2 else 1)
    }

    private fun feet(s: Sprite, a: Act, x: Float, y: Float, gap: Float, c: Int) {
        for (side in intArrayOf(-1, 1)) {
            val lift = max(0f, step(a, if (side > 0) 0f else 3.14f))
            val px = x + side * gap + step(a, if (side > 0) 0f else 3.14f)
            s.part {
                s.box(px - 2f, y - 4f - lift, 3f, 3f, shade(c, .75f))
                s.box(px - 2f, y - 2f - lift, 6f, 2f, c)
            }
        }
    }

    private fun teeth(s: Sprite, x: Float, y: Float, w: Int, h: Int) {
        s.box(x, y, w.toFloat(), h.toFloat(), INK)
        for (i in 1 until w - 1 step 3) { s.box(x + i, y, 2f, 1f, 0xFFF6E8); s.box(x + i + 1, y + h - 1, 1f, 1f, 0xFFF6E8) }
    }

    fun draw(s: Sprite, kind: Kind, a: Act) {
        s.clear()
        val fx = s.n / 2f
        val fy = s.n - 16f
        when (kind) {
            Kind.DOOMSCROLLER -> scroller(s, a, fx, fy)
            Kind.BURGER -> burger(s, a, fx, fy)
            Kind.NOTIF -> notif(s, a, fx, fy)
            Kind.HATER -> hater(s, a, fx, fy)
            Kind.GYMBRO -> gymbro(s, a, fx, fy)
            Kind.BOUNCER -> bouncer(s, a, fx, fy)
            Kind.HYPE -> hype(s, a, fx, fy)
            Kind.SPEAKER -> speaker(s, a, fx, fy)
            Kind.GHOSTER -> ghoster(s, a, fx, fy)
            Kind.BOSS -> {}
        }
    }

    /** A hunched indigo blob glued to its phone. */
    private fun scroller(s: Sprite, a: Act, fx: Float, fy: Float) {
        val b = breathe(a)
        val lunge = if (a.striking) 3f else -a.wind * 2f
        val x = fx + lunge; val y = fy - 12f + b
        feet(s, a, x, fy, 4f, 0x2C2470)
        s.part {
            s.poly(0x4048C8, x - 8f, y - 6f, x - 6f, y - 16f, x - 2f, y - 10f, x + 2f, y - 15f, x + 5f, y - 8f)
            s.ball(x, y, 10f, 10.5f - b * .5f, 0x4850D0)
        }
        eye(s, x + 1f, y - 2f, 5f, 0xFF3D80, a)
        teeth(s, x - 2f, y + 5f, 9, 3)
        val px = x + 9f + if (a.striking) 3f else 0f
        val py = y + 1f - a.wind * 8f
        s.part { s.box(px, py - 5f, 6f, 10f, 0x2A2440); s.box(px + 1f, py - 4f, 4f, 7f, 0xB8FCFF, true); s.box(px + 1f, py - 3f, 3f, 1f, 0x3888C0, true); s.box(px + 1f, py - 1f, 2f, 1f, 0x3888C0, true) }
        s.part { s.disc(px, py + 3f, 2.4f, 0x6C80F0) }
    }

    /** A hopping burger with far too many teeth. */
    private fun burger(s: Sprite, a: Act, fx: Float, fy: Float) {
        val squash = if (a.winding) a.wind else if (!a.ground) -.8f else sin(a.time * 6f) * .2f
        val w = 11f + squash * 2.5f
        val lift = 2f
        val y = fy - lift
        feet(s, a, fx, fy, 5f, 0x6A3020)
        s.part { s.cap(fx - w + 3f, y - 3f, fx + w - 3f, y - 3f, 2.8f, 2.8f, 0xD89048) }
        s.part { s.cap(fx - w + 3f, y - 7f, fx + w - 3f, y - 7f, 2.4f, 2.4f, 0x7A3830) }
        s.part {
            for (i in -4..4) s.oval(fx + i * w / 4.4f, y - 9.5f + (i and 1), 2.4f, 1.8f, 0x58C060)
            s.poly(0xFFC830, fx - w + 2f, y - 10f, fx + w - 2f, y - 10f, fx + 5f, y - 5f, fx + 3f, y - 8f)
        }
        val top = y - 16f + squash * 2.5f
        s.part {
            s.ball(fx, top, w, 8.5f - squash * 1.5f, 0xF0A850)
            for (i in -3..3) if (i % 2 != 0) s.box(fx + i * 2.6f - 1f, top - 7f + abs(i) * .7f + squash, 2f, 1f, 0xFFF0C0)
        }
        eye(s, fx - 1f, top - .5f, 3.6f, 0xC01040, a)
        eye(s, fx + 6.5f, top - .5f, 3f, 0xC01040, a)
        teeth(s, fx - 3f, top + 4f, 12, if (a.winding || a.striking) 4 else 3)
    }

    /** A winged notification bubble. */
    private fun notif(s: Sprite, a: Act, fx: Float, fy: Float) {
        val flap = sin(a.time * if (a.winding) 30f else 14f) * 6f
        val y = fy - 8f
        for (side in intArrayOf(-1, 1)) s.part {
            s.poly(0x8C1C68, fx + side * 6f, y - 2f, fx + side * 15f, y - 9f - flap, fx + side * 19f, y - 5f - flap * .8f,
                fx + side * 15f, y - 3f - flap * .4f, fx + side * 17f, y + 1f - flap * .3f, fx + side * 12f, y + 1f,
                fx + side * 13f, y + 5f, fx + side * 6f, y + 3f)
            s.line(fx + side * 7f, y - 2f, fx + side * 16f, y - 8f - flap, 0xF04878)
        }
        s.part {
            s.ball(fx, y, 9f, 8f, 0xF03858)
            s.poly(0xF03858, fx - 7f, y + 3f, fx - 10f, y + 11f, fx - 1f, y + 7f)
        }
        eye(s, fx + 1f, y - .5f, 4.6f, 0xFFB020, a)
        s.part { s.lit(fx + 7f, y - 7f, 3f, 3f, 0xFFF4F0); s.box(fx + 7f, y - 9f, 1f, 3f, 0xF03858, true); s.box(fx + 7f, y - 5f, 1f, 1f, 0xF03858, true) }
    }

    /** A skinny crimson imp who throws things. */
    private fun hater(s: Sprite, a: Act, fx: Float, fy: Float) {
        val b = breathe(a)
        val y = fy - 13f + b
        for (side in intArrayOf(-1, 1)) {
            val t = step(a, if (side > 0) 0f else 3.14f)
            s.part { s.cap(fx + side * 2f, y + 4f, fx + side * 4f + t, fy - 2f, 1.8f, 1.3f, 0x3A2458); s.box(fx + side * 4f + t - 2f, fy - 2f, 6f, 2f, 0xC83860) }
        }
        s.part { s.cap(fx, y + 5f, fx + 1f, y - 2f, 4f, 5f, 0xA02850); s.line(fx + 3f, y - 3f, fx + 2f, y + 5f, 0x301028) }
        s.part {
            for (i in -2..2) s.poly(0x58E060, fx + i * 2.6f - 1f, y - 11f, fx + i * 3.6f - 3f, y - 21f + abs(i), fx + i * 2.6f + 2f, y - 12f)
            s.ball(fx + 1f, y - 8f, 7f, 6.5f, 0xE08868)
        }
        eye(s, fx + .5f, y - 9f, 2.6f, 0xD01030, a)
        eye(s, fx + 6f, y - 9f, 2.2f, 0xD01030, a)
        s.line(fx + 1f, y - 4f, fx + 7f, y - 5f, INK); s.box(fx + 5f, y - 4f, 1f, 1f, 0xFFF6E8)
        val raise = a.wind * 10f
        val hx = fx + 8f - a.wind * 9f + if (a.striking) 6f else 0f
        val hy = y + 1f - raise
        s.part { s.cap(fx + 2f, y - 1f, hx, hy, 1.8f, 1.5f, 0xA02850) }
        if (!a.striking) s.part { s.cap(hx, hy + 1f, hx + 1f, hy - 3f, 2f, 2f, 0x48B070); s.box(hx, hy - 7f, 2f, 3f, 0x48B070); s.box(hx, hy - 8f, 2f, 1f, 0xF0F0F0); s.box(hx - 1f, hy - 2f, 1f, 3f, 0xC0FFD8) }
        s.part { s.disc(hx, hy + 1f, 2f, 0xE08868) }
    }

    /** All chest, no legs, one plate. */
    private fun gymbro(s: Sprite, a: Act, fx: Float, fy: Float) {
        val b = breathe(a)
        val lean = if (a.striking) 5f else -a.wind * 3f
        val y = fy - 18f + b
        for (side in intArrayOf(-1, 1)) {
            val t = step(a, if (side > 0) 0f else 3.14f) * 1.4f
            s.part { s.cap(fx + side * 4f, y + 8f, fx + side * 5f + t, fy - 3f, 2.6f, 2f, 0x343058); s.box(fx + side * 5f + t - 2f, fy - 3f, 7f, 3f, 0xF0F0F8); s.box(fx + side * 5f + t - 2f, fy - 1f, 7f, 1f, 0xC83860) }
        }
        val skin = 0xE8946A
        s.part { s.disc(fx - 9f + lean, y - 4f, 5f, shade(skin, .75f)); s.cap(fx - 10f + lean, y - 3f, fx - 11f + lean, y + 7f, 3.4f, 2.6f, shade(skin, .75f)) }
        s.part {
            s.cap(fx + lean * .3f, y + 7f, fx + lean, y - 4f, 5.5f, 10f, skin)
            s.poly(0xD83850, fx - 6f + lean, y - 9f, fx - 2f + lean, y - 9f, fx + 1f + lean, y - 3f, fx + 4f + lean, y - 9f, fx + 8f + lean, y - 8f, fx + 5f, y + 9f, fx - 4f, y + 9f)
        }
        val hx = fx + 2f + lean * 1.3f; val hy = y - 13f
        s.part {
            s.ball(hx, hy, 5.5f, 5f, skin)
            s.box(hx - 6f, hy - 4f, 12f, 2f, 0xF4F4FF); s.box(hx - 8f, hy - 3f, 2f, 3f, 0xF4F4FF)
            s.box(hx - 1f, hy + 2f, 7f, 3f, 0x5A3020)
        }
        eye(s, hx + .5f, hy - .5f, 1.8f, 0x401010, a)
        eye(s, hx + 4.5f, hy - .5f, 1.6f, 0x401010, a)
        val px = fx + 13f + lean - a.wind * 12f
        val py = y + 4f - a.wind * 24f
        s.part { s.cap(fx + 7f + lean, y - 5f, px - 2f, py - 2f, 4f, 3f, skin) }
        s.part { s.ball(px, py, 7f, 7f, 0x585878); s.oval(px, py, 3.6f, 3.6f, 0x8888A8); s.oval(px, py, 1.6f, 1.6f, INK) }
        s.part { s.disc(px - 3f, py + 1f, 2.6f, skin) }
    }

    /** A wall in a suit. */
    private fun bouncer(s: Sprite, a: Act, fx: Float, fy: Float) {
        val b = breathe(a) * .6f
        val y = fy - 17f + b
        feet(s, a, fx, fy, 5f, 0x181428)
        val suit = 0x38344C
        s.part {
            s.cap(fx - 1f, fy - 9f, fx - 1f, y - 6f, 8f, 10f, suit)
            s.poly(0xF4F4FF, fx - 1f, y - 11f, fx + 7f, y - 11f, fx + 4f, y)
            s.poly(0xD02848, fx + 2.5f, y - 10f, fx + 5f, y - 10f, fx + 5f, y - 1f, fx + 3.5f, y + 1f)
        }
        val hy = y - 17f
        s.part { s.ball(fx + 1f, hy, 6.5f, 6.5f, 0xB07860) }
        if (a.stunned) { eye(s, fx + 1f, hy, 2f, INK, a); eye(s, fx + 6f, hy, 2f, INK, a) }
        else { s.box(fx - 1f, hy - 2f, 10f, 3f, INK); s.box(fx, hy - 1f, 2f, 1f, 0x80C0FF, true); s.box(fx + 5f, hy - 1f, 2f, 1f, 0x80C0FF, true) }
        s.line(fx + 2f, hy + 4f, fx + 7f, hy + 4f, INK)
        s.line(fx - 4f, hy + 1f, fx - 5f, hy + 9f, 0xE0E0F0)
        // Riot door on his arm: heavy hits only.
        val sx = fx + 9f - a.wind * 6f + if (a.striking) 6f else 0f
        s.part { s.box(sx, y - 12f, 6f, 24f, 0x8890B8); s.box(sx + 1f, y - 11f, 2f, 22f, 0xC8D0F0); s.box(sx + 2f, y - 4f, 3f, 5f, 0xF0C040); s.box(sx + 1f, y + 7f, 4f, 1f, 0x505878) }
        s.part { s.disc(sx - 1f, y - 1f, 3f, 0xB07860) }
    }

    /** A shaken-up energy can that runs at you. Red flashing: get out of the way. */
    private fun hype(s: Sprite, a: Act, fx: Float, fy: Float) {
        val swell = a.wind * 3f
        val bounce = if (a.moving) abs(sin(a.walk * .5f)) * 3f else 0f
        val top = fy - 24f - bounce - swell
        feet(s, a, fx, fy, 4f, 0xF0F0F8)
        s.part {
            s.cap(fx, fy - 9f - bounce, fx + 1f, top + 7f, 7f + swell, 7f + swell, 0xF89028)
            s.box(fx - 5f - swell, top + 1f, 12f + swell * 2, 3f, 0xC8D0E8)
            s.box(fx - 3f, top - 1f, 8f, 2f, 0x8890A8)
            s.poly(0xFFF060, fx - 2f, fy - 16f - bounce, fx + 3f, fy - 16f - bounce, fx, fy - 12f - bounce, fx + 3f, fy - 12f - bounce, fx - 3f, fy - 5f - bounce, fx - 1f, fy - 10f - bounce, fx - 4f, fy - 10f - bounce)
        }
        eye(s, fx + 1f, top + 9f, 3f, 0x2040C0, a)
        eye(s, fx + 7f, top + 9f, 2.4f, 0x2040C0, a)
        teeth(s, fx, top + 14f, 9, 3 + (a.wind * 2).toInt())
        if (a.winding || a.moving) for (i in 0..3) {
            val t = (a.time * 3f + i * .25f) % 1f
            s.box(fx - 3f + i * 2f - t * 8f, top - 2f - t * 9f, 2f, 2f, 0xFFF0A0, true)
        }
    }

    /** A stack of speakers with a grudge. */
    private fun speaker(s: Sprite, a: Act, fx: Float, fy: Float) {
        val pulse = if (a.winding) sin(a.time * 40f) * 1.5f else 0f
        for (side in intArrayOf(-1, 1)) s.part { s.box(fx + side * 7f - 3f, fy - 3f, 6f, 3f, 0x221838) }
        s.part {
            s.box(fx - 12f, fy - 34f - pulse, 24f, 31f + pulse, 0x40345C)
            s.box(fx - 12f, fy - 34f - pulse, 24f, 2f, 0x8870B0)
            s.box(fx + 8f, fy - 32f - pulse, 4f, 29f + pulse, 0x2C2244)
        }
        for ((cy, r) in listOf(fy - 25f - pulse to 6f, fy - 11f to 7f)) s.part {
            s.oval(fx - 2f, cy, r + pulse, r + pulse, 0xA098C8)
            s.oval(fx - 2f, cy, r - 1.5f, r - 1.5f, 0x221838)
        }
        eye(s, fx - 1f, fy - 25f - pulse, 4f + pulse * .5f, 0xFF3D80, a)
        s.oval(fx - 2f, fy - 11f, 3f + pulse, 3f + pulse, 0x6A5C90)
        teeth(s, fx - 7f, fy - 13f, 11, 4)
        for (i in 0..3) s.box(fx - 9f + i * 3f, fy - 33f - pulse, 2f, 1f, if (i < 2 + pulse) 0x50FF90 else 0x305040, true)
    }

    /** Leaves you on read, then appears behind you. */
    private fun ghoster(s: Sprite, a: Act, fx: Float, fy: Float) {
        val y = fy - 18f + sin(a.time * 4f) * 1.5f
        s.part {
            for (i in -2..2) {
                val wob = sin(a.time * 6f + i * 1.7f) * 2f
                s.cap(fx + i * 3.6f, y + 3f, fx + i * 4f + wob - 3f, y + 15f - abs(i), 3.2f, .4f, 0xA8B0E8)
            }
            s.ball(fx, y - 1f, 9f, 10f, 0xC8D0FF)
            s.poly(0xC8D0FF, fx - 7f, y - 6f, fx - 13f, y - 13f, fx - 2f, y - 10f)
        }
        s.oval(fx + 2f, y - 2f, 6.5f, 6f, 0x2A2458)
        eye(s, fx + 1f, y - 3f, 2.6f, 0xFF3D80, a, false)
        eye(s, fx + 6.5f, y - 3f, 2.2f, 0xFF3D80, a, false)
        s.line(fx + 1f, y + 2f, fx + 5f, y + 2f, 0xC8D0FF)
        val hx = fx + 9f - a.wind * 12f + if (a.striking) 7f else 0f
        val hy = y + 3f - a.wind * 6f
        s.part { Art.weapon(s, WeaponArt.DAGGER, hx, hy, if (a.striking) 90f else 130f + a.wind * 80f, 1.2f) }
        s.part { s.disc(hx, hy, 2.4f, 0xC8D0FF) }
    }

    // ---- bosses ----

    fun boss(s: Sprite, index: Int, a: Act) {
        s.clear()
        val fx = s.n / 2f
        val fy = s.n - 16f
        when (index) {
            0 -> mailman(s, a, fx, fy)
            1 -> unwrapped(s, a, fx, fy)
            2 -> ballHog(s, a, fx, fy)
            3 -> repCounter(s, a, fx, fy)
            else -> dj(s, a, fx, fy)
        }
    }

    private fun legs(s: Sprite, a: Act, fx: Float, fy: Float, gap: Float, hip: Float, pants: Int, boot: Int) {
        for (side in intArrayOf(-1, 1)) {
            val t = step(a, if (side > 0) 0f else 3.14f) * 2f
            val lift = max(0f, t)
            s.part {
                s.cap(fx + side * gap * .7f, hip, fx + side * gap + t, fy - 6f - lift, 6f, 4.6f, pants)
                s.cap(fx + side * gap + t - 2f, fy - 4f - lift, fx + side * gap + t + 7f, fy - 4f - lift, 4f, 3.6f, boot)
                s.box(fx + side * gap + t - 6f, fy - 1f - lift, 17f, 1f, shade(boot, .5f))
            }
        }
    }

    /** Where a boss's weapon hand is: held high in a wind-up, slammed low in the strike. */
    private fun hand(a: Act, x: Float, y: Float): Pair<Float, Float> =
        if (a.striking) x + 8f to y + 16f else x - a.wind * 14f to y - a.wind * 18f

    private fun mailman(s: Sprite, a: Act, fx: Float, fy: Float) {
        val b = breathe(a) * 1.5f
        val y = fy - 36f + b
        val blue = 0x3C50C0
        legs(s, a, fx, fy, 11f, y + 8f, 0x262858, 0x241C38)
        val (hx, hy) = hand(a, fx + 24f, y - 6f)
        val ang = if (a.striking) .9f else -.35f - a.wind * .5f
        val tx = hx + sin(ang) * 30f; val ty = hy - cos(ang) * 30f
        s.part { s.cap(hx - sin(ang) * 6f, hy + cos(ang) * 6f, tx, ty, 2.6f, 2.6f, 0xA07858) }
        s.part {
            s.box(tx - 13f, ty - 10f, 26f, 19f, 0xE0C090)
            s.box(tx - 13f, ty - 10f, 26f, 4f, 0xF8E8C0); s.box(tx + 8f, ty - 6f, 5f, 15f, 0xA88868)
            s.box(tx - 13f, ty - 1f, 26f, 2f, 0xE83858); s.box(tx - 2f, ty - 10f, 2f, 19f, 0xE83858)
        }
        s.part { s.cap(fx - 14f, y - 14f, fx - 22f, y + 4f, 7f, 5f, shade(blue, .7f)); s.disc(fx - 23f, y + 7f, 5f, 0xC88868) }
        s.part {
            s.cap(fx - 1f, y + 6f, fx, y - 12f, 16f, 19f, blue)
            s.box(fx - 15f, y + 7f, 31f, 4f, INK); s.box(fx + 2f, y + 6f, 7f, 6f, 0xF0C040)
            for (i in 0..2) s.box(fx + 6f, y - 17f + i * 7f, 3f, 3f, 0xF0C040)
        }
        s.part { s.line(fx - 13f, y - 20f, fx + 13f, y + 6f, 0xA07858, 3) }
        s.part {
            for (i in 0..2) { val ex = fx + 9f + i * 6f; val ey = y - 2f + (i and 1) * 2f
                s.box(ex, ey - 4f, 8f, 6f, 0xF8E8C0); s.line(ex, ey - 4f, ex + 4f, ey - 1f, 0xB89870); s.line(ex + 7f, ey - 4f, ex + 4f, ey - 1f, 0xB89870); s.box(ex + 3f, ey - 2f, 2f, 2f, 0xE83858) }
            s.ball(fx + 18f, y + 9f, 12f, 10f, 0xD8B888)
        }
        val head = y - 33f
        s.part { s.ball(fx + 2f, head, 14f, 13f, 0xE8A078); s.disc(fx - 10f, head + 1f, 4f, 0xC88060) }
        eye(s, fx + 2f, head - 2f, 3.4f, 0xFFD030, a)
        eye(s, fx + 11f, head - 2f, 3f, 0xFFD030, a)
        s.part { s.ball(fx + 9f, head + 4f, 4f, 3.6f, 0xF08878) }
        s.part { s.cap(fx + 8f, head + 8f, fx - 8f, head + 11f, 4f, 1.2f, 0x584878); s.cap(fx + 10f, head + 8f, fx + 23f, head + 10f, 4f, 1.2f, 0x584878) }
        s.part {
            s.cap(fx - 9f, head - 11f, fx + 9f, head - 12f, 8f, 8f, blue)
            s.box(fx - 16f, head - 9f, 33f, 4f, 0x242C78)
            s.cap(fx + 12f, head - 6f, fx + 24f, head - 5f, 2.4f, 1.6f, 0x241C38)
            s.oval(fx + 4f, head - 13f, 4f, 4f, 0xF0C040); s.box(fx + 3f, head - 14f, 2f, 2f, 0xFFF0A0)
        }
        s.part { s.cap(fx + 12f, y - 14f, hx, hy, 7f, 4.6f, blue) }
        s.part { s.disc(hx, hy, 5f, 0xE8A078) }
    }

    private fun unwrapped(s: Sprite, a: Act, fx: Float, fy: Float) {
        val b = breathe(a) * 2f
        val squash = if (a.winding) a.wind * 3f else 0f
        val y = fy - 26f + b + squash
        legs(s, a, fx, fy, 14f, y + 10f, 0x7A4028, 0x582818)
        val (hx, hy) = hand(a, fx + 34f, y - 4f)
        s.part { s.cap(fx + 18f, y - 4f, hx, hy, 5f, 4f, 0xD89048) }
        s.part { Art.weapon(s, WeaponArt.PAN, hx, hy, if (a.striking) 80f else 165f + a.wind * 60f, 2.1f) }
        s.part { s.cap(fx - 20f, y + 2f, fx + 20f, y + 2f, 8f, 8f, 0xD89048) }
        s.part { s.cap(fx - 20f, y - 9f, fx + 20f, y - 9f, 7f, 7f, 0x783830) }
        s.part {
            for (i in -6..6) s.oval(fx + i * 4.6f, y - 16f + (i and 1) * 2f, 4.5f, 3.4f, 0x58C060)
            s.poly(0xFFC830, fx - 27f, y - 17f, fx + 27f, y - 17f, fx + 14f, y - 4f, fx + 8f, y - 13f, fx - 16f, y - 12f, fx - 20f, y - 6f)
        }
        val top = y - 32f
        s.part {
            s.ball(fx, top, 29f, 17f, 0xF0A850)
            for (i in -5..5) if (i % 2 != 0) s.box(fx + i * 4.6f - 2f, top - 14f + abs(i) * 1.4f, 4f, 2f, 0xFFF0C0)
        }
        eye(s, fx - 4f, top, 7f, 0xD02030, a)
        eye(s, fx + 13f, top, 6f, 0xD02030, a)
        teeth(s, fx - 9f, top + 9f, 27, if (a.winding || a.striking) 9 else 6)
        s.part {
            s.poly(0xFFD040, fx - 11f, top - 14f, fx - 13f, top - 28f, fx - 6f, top - 20f, fx, top - 31f, fx + 6f, top - 20f, fx + 13f, top - 28f, fx + 11f, top - 14f)
            for (i in -1..1) s.lit(fx + i * 7f, top - 18f, 1.6f, 1.6f, 0xFF3D80)
        }
        s.part { s.poly(0xF4ECD8, fx - 29f, y + 3f, fx - 12f, y + 11f, fx - 16f, y + 16f, fx - 30f, y + 12f); s.poly(0xD83850, fx - 24f, y + 6f, fx - 19f, y + 8f, fx - 21f, y + 14f, fx - 26f, y + 13f) }
    }

    private fun ballHog(s: Sprite, a: Act, fx: Float, fy: Float) {
        val b = breathe(a) * 3f
        val y = fy - 34f + b
        legs(s, a, fx, fy, 13f, y + 14f, 0xF4F4FF, 0xD03050)
        s.part { s.disc(fx - 27f, y + 8f, 10f, 0xC86820); s.line(fx - 36f, y + 8f, fx - 18f, y + 8f, 0x602808); s.line(fx - 27f, y - 1f, fx - 27f, y + 17f, 0x602808) }
        s.part {
            s.ball(fx, y - 6f, 25f, 25f, 0xF08830)
            for (i in -22..22) { s.set((fx + i).toInt(), (y + 6f - i * i / 60f).toInt(), 0x7A3010); s.set((fx - 14f + i * i / 70f).toInt(), (y - 6f + i).toInt(), 0x7A3010) }
        }
        eye(s, fx + 2f, y - 13f, 5.5f, 0x20B0C0, a)
        eye(s, fx + 16f, y - 13f, 4.6f, 0x20B0C0, a)
        s.part { s.ball(fx + 13f, y - 1f, 10f, 7f, 0xF09890); s.oval(fx + 10f, y - 1f, 2f, 3f, 0x60182C); s.oval(fx + 17f, y - 1f, 2f, 3f, 0x60182C) }
        s.part { s.poly(0xFFF6E8, fx + 3f, y + 6f, fx + 8f, y + 4f, fx + 2f, y - 4f); s.poly(0xFFF6E8, fx + 21f, y + 5f, fx + 25f, y + 2f, fx + 27f, y - 6f) }
        s.part {
            s.cap(fx - 14f, y - 30f, fx + 9f, y - 31f, 7f, 7f, 0x28285C)
            s.cap(fx + 12f, y - 27f, fx + 30f, y - 25f, 2.6f, 1.6f, 0x3C3C88)
            s.poly(0x28285C, fx - 19f, y - 22f, fx - 23f, y - 36f, fx - 9f, y - 31f)
            s.box(fx - 5f, y - 36f, 7f, 5f, 0xF0C040)
        }
        val (hx, hy) = hand(a, fx + 30f, y + 2f)
        s.part { s.cap(fx + 16f, y + 3f, hx, hy, 6f, 4.5f, 0xC86820) }
        s.part { s.disc(hx + 3f, hy, 8.5f, 0xF09840); s.line(hx - 4f, hy, hx + 10f, hy, 0x602808); s.line(hx + 3f, hy - 7f, hx + 3f, hy + 7f, 0x602808) }
        s.part { s.disc(hx - 3f, hy + 3f, 4f, 0xF09890) }
    }

    private fun repCounter(s: Sprite, a: Act, fx: Float, fy: Float) {
        val b = breathe(a) * 2f
        val y = fy - 34f + b
        val skin = 0xD89070
        legs(s, a, fx, fy, 9f, y + 12f, 0x2C2838, 0xF0F0F8)
        s.part { s.disc(fx - 22f, y - 18f, 12f, shade(skin, .75f)); s.cap(fx - 25f, y - 14f, fx - 28f, y + 12f, 8f, 6f, shade(skin, .75f)) }
        s.part {
            s.cap(fx, y + 12f, fx + 1f, y - 14f, 11f, 24f, skin)
            s.poly(0xC83050, fx - 14f, y - 30f, fx - 5f, y - 31f, fx + 3f, y - 18f, fx + 11f, y - 31f, fx + 19f, y - 28f, fx + 11f, y + 16f, fx - 9f, y + 16f)
        }
        // The rep counter on his chest.
        val reps = ((a.time * 2f).toInt()) % 10
        s.part { s.box(fx - 8f, y - 10f, 19f, 13f, INK); s.box(fx - 7f, y - 9f, 17f, 11f, 0x182818) }
        digit(s, fx - 4f, y - 7f, 9, 0x60FF80); digit(s, fx + 3f, y - 7f, reps, 0x60FF80)
        val head = y - 39f
        s.part { s.ball(fx + 4f, head, 8f, 8f, skin); s.box(fx - 4f, head - 5f, 17f, 3f, 0xF4F4FF); s.cap(fx + 3f, head + 6f, fx + 10f, head + 6f, 3f, 2.4f, 0x503028) }
        eye(s, fx + 4f, head, 2.6f, 0x401010, a)
        eye(s, fx + 10.5f, head, 2.2f, 0x401010, a)
        val (hx, hy) = hand(a, fx + 33f, y + 6f)
        s.part { s.cap(fx + 18f, y - 20f, fx + 30f, y - 8f, 10f, 7f, skin); s.cap(fx + 30f, y - 8f, hx, hy, 7f, 5f, skin) }
        s.part { s.ball(hx + 2f, hy, 14f, 14f, 0x505070); s.oval(hx + 2f, hy, 8f, 8f, 0x8080A0); s.oval(hx + 2f, hy, 3f, 3f, INK) }
        s.part { s.disc(hx - 5f, hy + 3f, 5f, skin) }
    }

    private fun digit(s: Sprite, x: Float, y: Float, d: Int, c: Int) {
        val rows = arrayOf("111101101101111", "010110010010111", "111001111100111", "111001011001111", "101101111001001",
            "111100111001111", "111100111101111", "111001010010010", "111101111101111", "111101111001111")[d]
        for (i in 0 until 15) if (rows[i] == '1') s.box(x + (i % 3) * 2, y + (i / 3) * 1.6f, 2f, 2f, c, true)
    }

    private fun dj(s: Sprite, a: Act, fx: Float, fy: Float) {
        val b = abs(sin(a.time * 6.5f)) * 3f
        val y = fy - 40f + b
        val coat = 0x7838C8
        legs(s, a, fx, fy, 9f, y + 12f, 0x241C48, 0x40F0D0)
        s.part { s.cap(fx - 12f, y - 10f, fx - 26f, y - 26f - b, 6f, 4f, shade(coat, .75f)); s.disc(fx - 28f, y - 29f - b, 5f, 0xE0B090) }
        s.part {
            s.cap(fx, y + 10f, fx, y - 10f, 11f, 17f, coat)
            s.line(fx + 4f, y - 18f, fx + 4f, y + 16f, 0x40F0D0, 2)
            s.oval(fx - 5f, y - 4f, 5f, 5f, INK); s.oval(fx - 5f, y - 4f, 2f, 2f, 0xFF40E0)
        }
        val head = y - 32f
        s.part { s.ball(fx + 2f, head, 14f, 13f, 0xE0B090) }
        s.part { s.cap(fx - 8f, head - 10f, fx + 10f, head - 11f, 6f, 6f, 0x241C48); for (i in -2..2) s.poly(0x241C48, fx + i * 6f - 4f, head - 12f, fx + i * 8f - 6f, head - 24f, fx + i * 6f + 4f, head - 13f) }
        // A visor that shows the beat.
        s.part { s.box(fx - 6f, head - 5f, 23f, 9f, INK) }
        for (i in 0..6) {
            val h = if (a.stunned) 1f else 1f + abs(sin(a.time * 9f + i * 1.3f)) * 5f
            s.box(fx - 4f + i * 3f, head + 3f - h, 2f, h, if (a.winding) 0xFF3858 else if (i % 2 == 0) 0x40F0D0 else 0xFF40E0, true)
        }
        teeth(s, fx + 1f, head + 7f, 11, 3)
        s.part { s.line(fx - 10f, head - 13f, fx + 8f, head - 17f, 0x40F0D0, 3); s.ball(fx - 11f, head + 1f, 7f, 9f, 0x40D8C0); s.lit(fx - 11f, head + 1f, 2.6f, 3f, 0xFF40E0) }
        // The decks.
        s.part { s.box(fx + 4f, y + 6f, 34f, 12f, 0x342C58); s.box(fx + 4f, y + 6f, 34f, 2f, 0x8878C0); for (i in 0..5) s.box(fx + 8f + i * 5f, y + 12f, 3f, 2f, if ((i + (a.time * 8).toInt()) % 3 == 0) 0x50FF90 else 0x604890, true) }
        val spin = a.time * 7f
        for (dx in floatArrayOf(13f, 29f)) s.part { s.oval(fx + dx, y + 4f, 7f, 3f, INK); s.oval(fx + dx, y + 4f, 2.5f, 1.2f, 0xC070FF); s.set((fx + dx + cos(spin) * 5f).toInt(), (y + 4f + sin(spin) * 2f).toInt(), 0xFFFFFF) }
        val (hx, hy) = hand(a, fx + 24f, y - 1f)
        s.part { s.cap(fx + 12f, y - 12f, hx, hy, 6f, 4f, coat); s.disc(hx, hy + 1f, 4.5f, 0xE0B090) }
    }
}
