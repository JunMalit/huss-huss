package com.huss.valley

import kotlin.math.*

/**
 * Characters are small skeletons drawn into an off-screen sprite, then outlined and rim-lit.
 * A pose is just joint angles (0 = down, positive = forward), so animation = interpolation.
 */
class Pose(
    val legF: Float, val kneeF: Float, val legB: Float, val kneeB: Float,
    val armF: Float, val elbowF: Float, val armB: Float, val elbowB: Float,
    val lean: Float, val bob: Float, val weapon: Float
) {
    fun to(o: Pose, t: Float): Pose {
        val u = t.coerceIn(0f, 1f)
        fun l(a: Float, b: Float) = a + (b - a) * u
        return Pose(l(legF, o.legF), l(kneeF, o.kneeF), l(legB, o.legB), l(kneeB, o.kneeB),
            l(armF, o.armF), l(elbowF, o.elbowF), l(armB, o.armB), l(elbowB, o.elbowB),
            l(lean, o.lean), l(bob, o.bob), l(weapon, o.weapon))
    }
}

object Poses {
    val idle = Pose(14f, 10f, -16f, 8f, 25f, 45f, -20f, 30f, 8f, 0f, 65f)
    val idle2 = Pose(16f, 16f, -18f, 14f, 28f, 48f, -22f, 34f, 10f, 1f, 70f)
    val run = arrayOf(
        Pose(48f, 20f, -38f, 70f, -40f, 70f, 50f, 80f, 18f, 0f, 40f),
        Pose(20f, 30f, -15f, 105f, -15f, 70f, 20f, 70f, 18f, -2f, 45f),
        Pose(-5f, 100f, 12f, 8f, 15f, 70f, -10f, 70f, 18f, -1f, 50f),
        Pose(-38f, 70f, 48f, 20f, 50f, 80f, -40f, 70f, 18f, 0f, 55f),
        Pose(-15f, 105f, 20f, 30f, 20f, 70f, -15f, 70f, 18f, -2f, 50f),
        Pose(12f, 8f, -5f, 100f, -10f, 70f, 15f, 70f, 18f, -1f, 45f))
    val jump = Pose(55f, 100f, -10f, 60f, 130f, 30f, -60f, 30f, 8f, 0f, 150f)
    val fall = Pose(35f, 55f, -15f, 30f, 105f, 25f, -110f, 20f, 4f, 0f, 120f)
    val roll = Pose(100f, 130f, 80f, 130f, 60f, 100f, 40f, 100f, 85f, 6f, 40f)
    val slam = Pose(60f, 120f, 20f, 100f, 20f, 10f, 30f, 20f, 20f, 0f, 0f)
    val drink = Pose(14f, 10f, -16f, 8f, 100f, 110f, -20f, 30f, -6f, 0f, 200f)
    val hurt = Pose(30f, 30f, -30f, 20f, -50f, 30f, -90f, 20f, -22f, 0f, -20f)
    // Three combo steps, each a wind-up and a follow-through.
    val wind = arrayOf(
        Pose(35f, 20f, -30f, 15f, 215f, -20f, 60f, 40f, -8f, 0f, 250f),
        Pose(30f, 25f, -30f, 20f, -30f, 40f, 50f, 40f, 6f, 1f, -40f),
        Pose(50f, 60f, -20f, 40f, 190f, 0f, 170f, 10f, -16f, -2f, 215f))
    val hit = arrayOf(
        Pose(50f, 40f, -40f, 5f, 40f, 10f, -50f, 30f, 28f, 2f, 40f),
        Pose(48f, 35f, -40f, 8f, 140f, 10f, -40f, 40f, 16f, 0f, 165f),
        Pose(60f, 60f, -45f, 10f, 35f, 0f, 20f, 10f, 38f, 3f, 25f))
    val stab = Pose(55f, 45f, -45f, 0f, 90f, 0f, -60f, 30f, 30f, 2f, 90f)
    val throwIt = Pose(45f, 30f, -35f, 10f, 100f, 0f, -30f, 40f, 20f, 1f, 100f)
}

enum class Hat { HOOD, CAP, BALD, SPIKES, HEADPHONES, CROWN, MAILCAP }

class Look(
    val body: Int, val pants: Int, val skin: Int, val hat: Hat, val hatColor: Int,
    val eyes: Int, val bulk: Float = 1f
)

enum class WeaponArt { NONE, SWORD, DAGGER, PAN, SPEAR, ROPE, PLATE, BAT, CLEAVER, SPARK, BALL, SLING, DISC, HORN, PHONE, BOTTLE, SHIELD }

class Sprite(val n: Int) {
    val px = IntArray(n * n) { -1 }
    fun clear() = px.fill(-1)
    fun set(x: Int, y: Int, c: Int) { if (x >= 0 && y >= 0 && x < n && y < n) px[y * n + x] = c }
    fun disc(cx: Float, cy: Float, r: Float, c: Int) {
        for (y in (cy - r).toInt() - 1..(cy + r).toInt() + 1) for (x in (cx - r).toInt() - 1..(cx + r).toInt() + 1) {
            val dx = x + .5f - cx; val dy = y + .5f - cy
            if (dx * dx + dy * dy <= r * r) set(x, y, c)
        }
    }
    fun cap(x0: Float, y0: Float, x1: Float, y1: Float, r0: Float, r1: Float, c: Int) {
        val steps = (max(abs(x1 - x0), abs(y1 - y0)) * 2).toInt() + 1
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            disc(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, r0 + (r1 - r0) * t, c)
        }
    }
    fun box(x: Int, y: Int, w: Int, h: Int, c: Int) { for (j in y until y + h) for (i in x until x + w) set(i, j, c) }

    private fun empty(x: Int, y: Int) = x < 0 || y < 0 || x >= n || y >= n || px[y * n + x] < 0

    /** Draws with the feet (n/2, n - 8) at (fx, fy). Adds the outline and a rim light on the fly. */
    fun blit(g: Gfx, fx: Int, fy: Int, flip: Boolean, tint: Int = -1, tintAmount: Float = 0f, alpha: Float = 1f) {
        val ax = n / 2; val ay = n - 8
        for (y in 0 until n) for (x in 0 until n) {
            var c = px[y * n + x]
            if (c >= 0) {
                if (empty(x, y - 1) || empty(x + 1, y)) c = shade(c, 1.35f)
                else if (empty(x - 1, y) || empty(x, y + 1)) c = shade(c, .68f)
                if (tint >= 0) c = mix(c, tint, tintAmount)
            } else if (!empty(x - 1, y) || !empty(x + 1, y) || !empty(x, y - 1) || !empty(x, y + 1)) {
                c = 0x0E0A18
            } else continue
            val sx = if (flip) fx + (ax - x) - 1 else fx + (x - ax)
            val sy = fy + (y - ay)
            if (alpha >= 1f) g.set(sx, sy, c) else g.blend(sx, sy, c, alpha)
        }
    }
}

object Rig {
    fun humanoid(s: Sprite, look: Look, p: Pose, weapon: WeaponArt, size: Float = 1f) {
        s.clear()
        val k = size
        val b = look.bulk
        val fx = s.n / 2f
        val fy = s.n - 8f
        val hx = fx
        val hy = fy - 12 * k + p.bob * k
        val lr = p.lean * D2R
        val nx = hx + sin(lr) * 9 * k
        val ny = hy - cos(lr) * 9 * k

        fun leg(a: Float, knee: Float, col: Int, shoe: Int) {
            val kx = hx + sin(a * D2R) * 6 * k; val ky = hy + cos(a * D2R) * 6 * k
            val ax = kx + sin((a - knee) * D2R) * 6 * k; val ay = ky + cos((a - knee) * D2R) * 6 * k
            s.cap(hx, hy, kx, ky, 2.3f * k * b, 1.8f * k * b, col)
            s.cap(kx, ky, ax, ay, 1.8f * k * b, 1.4f * k, col)
            s.cap(ax, ay, ax + 2.5f * k, ay, 1.6f * k, 1.4f * k, shoe)
        }
        var handX = 0f
        var handY = 0f
        fun arm(a: Float, elbow: Float, col: Int, skin: Int) {
            val sx = nx; val sy = ny + 2 * k
            val ex = sx + sin(a * D2R) * 5 * k; val ey = sy + cos(a * D2R) * 5 * k
            val wx = ex + sin((a + elbow) * D2R) * 5 * k; val wy = ey + cos((a + elbow) * D2R) * 5 * k
            s.cap(sx, sy, ex, ey, 1.9f * k * b, 1.5f * k * b, col)
            s.cap(ex, ey, wx, wy, 1.5f * k * b, 1.2f * k * b, col)
            s.disc(wx, wy, 1.6f * k * b, skin)
            handX = wx; handY = wy
        }

        leg(p.legB, p.kneeB, shade(look.pants, .65f), 0x9090A0)
        arm(p.armB, p.elbowB, shade(look.body, .6f), shade(look.skin, .65f))
        leg(p.legF, p.kneeF, look.pants, 0xE4E4F0)
        s.cap(hx, hy, nx, ny + k, 3.2f * k * b, 3.9f * k * b, look.body)
        s.cap(hx - 2 * k, hy, hx + 2 * k, hy, 1.2f * k, 1.2f * k, 0xF0BE46)

        val cx = nx + k
        val cy = ny - 3 * k
        val hat = look.hatColor
        if (look.hat == Hat.HOOD) {
            s.disc(cx, cy, 5f * k, hat)
            s.cap(cx - 2 * k, cy - k, cx - 6 * k, cy + 2 * k, 2.5f * k, .6f * k, hat)
            s.disc(cx + 1.8f * k, cy + .8f * k, 3.4f * k, 0x1E142C)
        } else {
            s.disc(cx, cy, 4.5f * k, look.skin)
            when (look.hat) {
                Hat.CAP -> { s.cap(cx - 3 * k, cy - 3 * k, cx + 2 * k, cy - 3 * k, 2f * k, 2f * k, hat)
                    s.cap(cx + 2 * k, cy - 2 * k, cx + 7 * k, cy - 2 * k, k, .7f * k, hat) }
                Hat.MAILCAP -> { s.cap(cx - 3 * k, cy - 3 * k, cx + 3 * k, cy - 3 * k, 2.4f * k, 2.4f * k, hat)
                    s.cap(cx + 3 * k, cy - 2 * k, cx + 7 * k, cy - k, k, .8f * k, 0x101018) }
                Hat.SPIKES -> for (i in -2..2) s.cap(cx + i * 1.8f * k, cy - 2 * k, cx + i * 2.6f * k - 2 * k, cy - 8 * k, 1.6f * k, .4f * k, hat)
                Hat.HEADPHONES -> { s.cap(cx - k, cy - 5 * k, cx + k, cy - 5 * k, 1.5f * k, 1.5f * k, hat); s.disc(cx - k, cy, 2.6f * k, hat) }
                Hat.CROWN -> { s.cap(cx - 3 * k, cy - 4 * k, cx + 3 * k, cy - 4 * k, 1.3f * k, 1.3f * k, hat)
                    for (i in -1..1) s.cap(cx + i * 3 * k, cy - 4 * k, cx + i * 3.5f * k, cy - 8 * k, k, .3f * k, hat) }
                else -> s.cap(cx - 2 * k, cy - 3 * k, cx + k, cy - 4 * k, 1.4f * k, k, hat)
            }
        }
        s.set((cx + 2 * k).toInt(), cy.toInt(), look.eyes)
        s.set((cx + 4 * k).toInt(), cy.toInt(), look.eyes)
        if (k > 1.3f) {
            s.set((cx + 2 * k).toInt() + 1, cy.toInt(), look.eyes)
            s.set((cx + 4 * k).toInt() + 1, cy.toInt(), look.eyes)
        }

        arm(p.armF, p.elbowF, look.body, look.skin)
        drawWeapon(s, weapon, handX, handY, p.weapon, k)
    }

    private fun drawWeapon(s: Sprite, w: WeaponArt, x: Float, y: Float, angle: Float, k: Float) {
        val dx = sin(angle * D2R) * k
        val dy = cos(angle * D2R) * k
        fun seg(a: Float, b: Float, r0: Float, r1: Float, c: Int) =
            s.cap(x + dx * a, y + dy * a, x + dx * b, y + dy * b, r0 * k, r1 * k, c)
        when (w) {
            WeaponArt.NONE -> {}
            WeaponArt.SWORD -> { seg(-3f, 1f, .9f, .9f, 0x785038); seg(2f, 17f, 1.4f, .4f, 0xD2E0F0); seg(1f, 2f, 2f, 2f, 0xE8B848) }
            WeaponArt.DAGGER -> { seg(-2f, 1f, .9f, .9f, 0x785038); seg(1f, 9f, 1.2f, .3f, 0xC8F0FF) }
            WeaponArt.PAN -> { seg(0f, 8f, 1f, 1f, 0x303040); seg(12f, 12.5f, 5f, 5f, 0x50505E) }
            WeaponArt.SPEAR -> { seg(-7f, 18f, .8f, .8f, 0x9A6A40); seg(19f, 22f, 2.6f, 1.2f, 0xC0B8E0) }
            WeaponArt.ROPE -> seg(-2f, 3f, 1.2f, 1.2f, 0xE04870)
            WeaponArt.PLATE -> { seg(7f, 7.5f, 6.5f, 6.5f, 0x34343E); seg(7f, 7.5f, 2f, 2f, 0x8080A0) }
            WeaponArt.BAT -> { seg(-2f, 4f, .9f, .9f, 0x303030); seg(4f, 17f, 1.2f, 2.3f, 0x50F0C0) }
            WeaponArt.CLEAVER -> { seg(-3f, 2f, 1f, 1f, 0x503020); seg(5f, 11f, 3.6f, 3.6f, 0xB8C0CC) }
            WeaponArt.SPARK -> { seg(-2f, 12f, .7f, .7f, 0xC0A070); seg(13f, 16f, 2f, .8f, 0xFFD040) }
            WeaponArt.BALL -> seg(3f, 3.2f, 3.8f, 3.8f, 0xE8782C)
            WeaponArt.SLING -> { seg(0f, 5f, .9f, .9f, 0x8A5A30); seg(5f, 9f, 2.4f, .6f, 0x8A5A30) }
            WeaponArt.DISC -> seg(3f, 6f, 2.6f, 2.6f, 0xF05090)
            WeaponArt.HORN -> { seg(-2f, 3f, 1.6f, 1.6f, 0xD03040); seg(3f, 10f, 1f, 4f, 0xF0F0F0) }
            WeaponArt.PHONE -> { seg(1f, 5f, 2f, 2f, 0x202030); seg(2f, 4f, 1f, 1f, 0x80E0FF) }
            WeaponArt.BOTTLE -> { seg(1f, 5f, 2f, 2f, 0x50A060); seg(6f, 8f, .8f, .8f, 0x50A060) }
            WeaponArt.SHIELD -> { s.cap(x + 3 * k, y - 8 * k, x + 3 * k, y + 8 * k, 2.6f * k, 2.6f * k, 0x8890B0)
                s.disc(x + 3 * k, y, 1.6f * k, 0xF0C040) }
        }
    }

    /** Burger-shaped hopper. [squash] is -1 (stretched) to 1 (squashed). */
    fun blob(s: Sprite, squash: Float, k: Float = 1f) {
        s.clear()
        val fx = s.n / 2f; val fy = s.n - 8f
        val w = (8f + squash * 2) * k; val h = (14f - squash * 3) * k
        s.cap(fx - w + 3 * k, fy - 3 * k, fx + w - 3 * k, fy - 3 * k, 3f * k, 3f * k, 0xC88840)
        s.cap(fx - w + 2 * k, fy - 6 * k, fx + w - 2 * k, fy - 6 * k, 1.6f * k, 1.6f * k, 0x60B850)
        s.cap(fx - w + 3 * k, fy - 8 * k, fx + w - 3 * k, fy - 8 * k, 2f * k, 2f * k, 0x7A4030)
        s.cap(fx - w + 5 * k, fy - h + 3 * k, fx + w - 5 * k, fy - h + 3 * k, 5f * k, 5f * k, 0xE0A050)
        s.disc(fx + 2 * k, fy - h + 3 * k, 1.8f * k, 0xFFFFFF); s.disc(fx + 6 * k, fy - h + 3 * k, 1.8f * k, 0xFFFFFF)
        s.disc(fx + 2.6f * k, fy - h + 3 * k, .8f * k, 0x200810); s.disc(fx + 6.6f * k, fy - h + 3 * k, .8f * k, 0x200810)
        for (i in -2..2) s.set((fx + i * 3 * k).toInt(), (fy - h).toInt(), 0xFFF0C0)
    }

    /** Notification bat: a red badge with flapping wings. */
    fun flyer(s: Sprite, flap: Float, k: Float = 1f) {
        s.clear()
        val fx = s.n / 2f; val cy = s.n - 16f
        val wy = sin(flap) * 6 * k
        for (side in intArrayOf(-1, 1)) {
            s.cap(fx + side * 4 * k, cy, fx + side * 12 * k, cy - wy, 3f * k, 1.2f * k, 0x6A40A0)
            s.cap(fx + side * 7 * k, cy + 2 * k, fx + side * 11 * k, cy - wy + 3 * k, 1.6f * k, .5f * k, 0x50307C)
        }
        s.disc(fx, cy, 6f * k, 0xE83858)
        s.box((fx - k).toInt(), (cy - 4 * k).toInt(), (2 * k).toInt(), (5 * k).toInt(), 0xFFFFFF)
        s.box((fx - k).toInt(), (cy + 2 * k).toInt(), (2 * k).toInt(), (2 * k).toInt(), 0xFFFFFF)
    }

    /** Walking speaker stack that blasts rings of notes. */
    fun speaker(s: Sprite, pulse: Float, k: Float = 1f) {
        s.clear()
        val fx = s.n / 2; val fy = s.n - 8
        val w = (16 * k).toInt(); val h = (22 * k).toInt()
        s.box(fx - w / 2, fy - h, w, h, 0x38304C)
        s.disc(fx.toFloat(), fy - h * .72f, (3f + pulse) * k, 0x9088B0)
        s.disc(fx.toFloat(), fy - h * .72f, 1.5f * k, 0x181020)
        s.disc(fx.toFloat(), fy - h * .3f, (5f + pulse) * k, 0x9088B0)
        s.disc(fx.toFloat(), fy - h * .3f, 2.5f * k, 0x181020)
        s.set(fx - w / 2 + 2, fy - h + 2, 0x50FF90)
    }
}
