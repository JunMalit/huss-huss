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
    val parry = Pose(48f, 30f, -38f, 14f, 70f, 30f, 105f, -10f, 12f, 1f, 160f)
    val guard = Pose(40f, 45f, -35f, 30f, 60f, 70f, 80f, 20f, 16f, 2f, 180f)
    val throwIt = Pose(45f, 30f, -35f, 10f, 100f, 0f, -30f, 40f, 20f, 1f, 100f)
}

enum class Hat { HOOD, CAP, BALD, SPIKES, HEADPHONES, CROWN, MAILCAP, MESSY, BAND }
/** The extra details that make each character read at a glance. */
enum class Kit { HERO, SCROLLER, HATER, GYM, BOUNCER, HYPE, GHOST, PLAIN }

class Look(
    val body: Int, val pants: Int, val skin: Int, val hat: Hat, val hatColor: Int,
    val eyes: Int, val bulk: Float = 1f, val kit: Kit = Kit.PLAIN, val trim: Int = 0xF0BE46
)

enum class WeaponArt {
    NONE, SWORD, DAGGER, PAN, SPEAR, ROPE, PLATE, BAT, CLEAVER, SPARK, BALL, SLING, DISC, HORN, PHONE, BOTTLE, SHIELD,
    CUTTER, HOCKEY, SELFIE, KEYTAR, SHOVEL, TUNA, GLOW, BOARD, BROLLY, EXTING, CONE, LIGHTS, PAINT, BALLOON, DART,
    CANDLE, VINYL, OIL, LID, STOP, MIRROR, FLOAT
}

object Rig {
    /** [size] is in logical pixels; sprites are built at device resolution. */
    fun humanoid(s: Sprite, look: Look, p: Pose, weapon: WeaponArt, size: Float = 1f, shieldArt: WeaponArt = WeaponArt.NONE) {
        s.clear()
        val k = size * SS
        val b = look.bulk
        val kit = look.kit
        val fx = s.n / 2f
        val fy = s.n - 16f
        val hx = fx
        val hy = fy - 12 * k + p.bob * k
        val lr = p.lean * D2R
        val nx = hx + sin(lr) * 9 * k
        val ny = hy - cos(lr) * 9 * k

        fun leg(a: Float, knee: Float, col: Int, shoe: Int) {
            val kx = hx + sin(a * D2R) * 6 * k; val ky = hy + cos(a * D2R) * 6 * k
            val ax = kx + sin((a - knee) * D2R) * 6 * k; val ay = ky + cos((a - knee) * D2R) * 6 * k
            s.cap(hx, hy, kx, ky, 2.3f * k * b, 1.7f * k * b, col)
            s.cap(kx, ky, ax, ay, 1.7f * k * b, 1.25f * k, col)
            if (kit == Kit.HERO) s.disc(kx + .5f * k, ky, 1.1f * k, shade(col, 1.45f))
            if (kit == Kit.GHOST) return
            // Boot or sneaker: cuff, body, toe, sole.
            s.cap(ax - .2f * k, ay - 1.6f * k, ax, ay - .4f * k, 1.4f * k, 1.5f * k, shade(shoe, .55f))
            s.cap(ax, ay, ax + 2.4f * k, ay + .1f * k, 1.6f * k, 1.25f * k, shoe)
            s.cap(ax - .8f * k, ay + 1.3f * k, ax + 3f * k, ay + 1.3f * k, .45f * k, .45f * k, 0x201828)
            s.cap(ax + .2f * k, ay - .2f * k, ax + 1.8f * k, ay + .3f * k, .25f * k, .25f * k, look.trim)
        }
        var handX = 0f
        var handY = 0f
        fun arm(a: Float, elbow: Float, col: Int, skin: Int, front: Boolean) {
            val sx = nx; val sy = ny + 2 * k
            val ex = sx + sin(a * D2R) * 5 * k; val ey = sy + cos(a * D2R) * 5 * k
            val wx = ex + sin((a + elbow) * D2R) * 5 * k; val wy = ey + cos((a + elbow) * D2R) * 5 * k
            val bare = kit == Kit.GYM
            s.cap(sx, sy, ex, ey, 1.9f * k * b, 1.45f * k * b, if (bare) skin else col)
            s.cap(ex, ey, wx, wy, 1.45f * k * b, 1.05f * k * b, if (bare) skin else col)
            if (kit == Kit.HERO) s.cap(ex + (wx - ex) * .45f, ey + (wy - ey) * .45f, wx, wy, 1.45f * k, 1.35f * k, 0x6A4A38)
            if (kit == Kit.BOUNCER) s.disc(wx + (ex - wx) * .15f, wy + (ey - wy) * .15f, 1.4f * k, 0xF0F0F8)
            s.disc(wx, wy, 1.5f * k * b, skin)
            if (front && (kit == Kit.HERO || kit == Kit.GYM)) s.disc(sx, sy + .3f * k, 2.2f * k * b, if (kit == Kit.HERO) 0x8890A8 else skin)
            if (front && kit == Kit.HERO) { s.disc(sx - .4f * k, sy - .2f * k, .8f * k, look.trim) }
            if (front) { handX = wx; handY = wy }
        }

        leg(p.legB, p.kneeB, shade(look.pants, .62f), 0x8888A0)
        arm(p.armB, p.elbowB, shade(look.body, .58f), shade(look.skin, .62f), false)

        // The shield rides on the back until it is needed.
        if (shieldArt != WeaponArt.NONE) Art.weapon(s, shieldArt, nx - 4.5f * k, ny + 3 * k, 90f, k * .85f)

        // Cape tail or coat flap behind the torso.
        if (kit == Kit.HERO) s.poly(shade(look.body, .55f), nx - 2 * k, ny + k, hx - 3 * k, hy, hx - 6 * k, hy + 5 * k, hx - 2 * k, hy + 3 * k, hx, hy + k)
        if (kit == Kit.GHOST) for (i in -1..1) {
            val wob = sin(p.bob * 3 + i * 2 + p.armF * .1f) * 1.5f * k
            s.cap(hx + i * 2.4f * k, hy, hx + i * 3f * k + wob - 2 * k, hy + 10 * k, 2.2f * k, .3f * k, shade(look.body, .9f - abs(i) * .15f))
        }
        leg(p.legF, p.kneeF, look.pants, if (kit == Kit.HERO) 0xE8E8F4 else 0x484058)

        // Torso: hips narrower than the chest.
        s.cap(hx, hy, nx, ny + k, 2.9f * k * b, 4.1f * k * b, look.body)
        when (kit) {
            Kit.HERO -> {
                s.cap(nx + 1.5f * k, ny + 1.5f * k, hx + 1.8f * k, hy - 1.5f * k, .45f * k, .45f * k, shade(look.body, .55f))
                s.cap(nx - 3 * k, ny + 2 * k, hx + 2.5f * k, hy - 1.5f * k, .8f * k, .8f * k, 0x5A3A2C)
                s.disc(nx - .2f * k, (ny + hy) / 2 + .5f * k, .8f * k, look.trim)
            }
            Kit.SCROLLER -> s.cap(nx + .5f * k, ny + 2 * k, hx + k, hy - 2 * k, .4f * k, .4f * k, 0xE8E8F0)
            Kit.HATER -> { s.cap(nx + 2 * k, ny + k, hx + 1.5f * k, hy - k, 1.1f * k, .5f * k, 0x181018)
                for (i in 0..2) s.disc(nx - 2.5f * k + i * .4f * k, ny + 2 * k + i * 2 * k, .5f * k, 0xD8D8E8) }
            Kit.GYM -> { s.cap(nx - 2.8f * k, ny, nx - 1.8f * k, ny + 3 * k, 1.3f * k, k, look.skin)
                s.cap(nx + 2.8f * k, ny, nx + 2 * k, ny + 3 * k, 1.3f * k, k, look.skin)
                s.cap(nx - 2 * k, ny + 4.5f * k, nx + 2 * k, ny + 4.5f * k, .5f * k, .5f * k, 0xFFF0F0) }
            Kit.BOUNCER -> { s.poly(0xF0F0F8, nx - 1f * k, ny, nx + 3.5f * k, ny, nx + 1.5f * k, ny + 5 * k)
                s.cap(nx + 1.4f * k, ny + .6f * k, nx + 1.6f * k, ny + 5.5f * k, .7f * k, .35f * k, 0x901830) }
            Kit.HYPE -> { s.cap(nx + k, ny + k, hx + k, hy - k, .5f * k, .5f * k, 0xFFF0A0)
                s.cap(nx - 2 * k, ny + 3 * k, nx + 3.5f * k, ny + 3 * k, .6f * k, .6f * k, 0x403060) }
            else -> {}
        }
        // Belt, buckle and pouch.
        if (kit != Kit.GHOST) {
            s.cap(hx - 2.2f * k, hy - .3f * k, hx + 2.2f * k, hy - .3f * k, .85f * k, .85f * k, 0x3A2830)
            s.disc(hx + 1.6f * k, hy - .3f * k, .9f * k, look.trim)
            if (kit == Kit.HERO) s.cap(hx - 2.6f * k, hy + .6f * k, hx - 2.2f * k, hy + 2 * k, 1.2f * k, 1.1f * k, 0x7A5030)
        }

        head(s, look, nx + k * .8f, ny - 3 * k, k)

        arm(p.armF, p.elbowF, look.body, look.skin, true)
        Art.weapon(s, weapon, handX, handY, p.weapon, k)
    }

    private fun head(s: Sprite, look: Look, cx: Float, cy: Float, k: Float) {
        val hat = look.hatColor
        val kit = look.kit
        fun eye(x: Float, y: Float, c: Int = look.eyes) { s.lit(x, y, .55f * k, .7f * k, c) }
        if (look.hat == Hat.HOOD) {
            s.disc(cx - .3f * k, cy, 5f * k, hat)
            s.cap(cx - 2 * k, cy - 2 * k, cx - 6.5f * k, cy + 1.5f * k, 2.6f * k, .5f * k, hat)
            s.disc(cx + 1.7f * k, cy + .9f * k, 3.4f * k, 0x170F26)
            // Hood rim.
            s.cap(cx + .3f * k, cy - 3.6f * k, cx + 4.3f * k, cy - .9f * k, .7f * k, .7f * k, mix(hat, 0xFFFFFF, .18f))
            eye(cx + 2.1f * k, cy + .5f * k); eye(cx + 4f * k, cy + .5f * k)
            if (kit == Kit.HERO) {
                // Scarf wrapped over the mouth.
                s.cap(cx - 1.8f * k, cy + 4.1f * k, cx + 3.6f * k, cy + 3.2f * k, 1.5f * k, 1.3f * k, look.trim)
                s.cap(cx - 1.2f * k, cy + 4.6f * k, cx + 3f * k, cy + 3.9f * k, .35f * k, .35f * k, shade(look.trim, .6f))
            }
            if (kit == Kit.SCROLLER) { s.disc(cx + 3 * k, cy + 2.4f * k, 1.2f * k, 0x607860); eye(cx + 2.1f * k, cy + .5f * k, 0xC0F4FF) }
            return
        }
        s.disc(cx, cy, 4.4f * k, look.skin)
        s.disc(cx - 1.2f * k, cy + .5f * k, 1.1f * k, shade(look.skin, .85f))            // ear
        s.cap(cx + 3.6f * k, cy + .4f * k, cx + 4.6f * k, cy + 1.4f * k, .6f * k, .5f * k, look.skin)  // nose
        s.cap(cx + 1.6f * k, cy + 2.7f * k, cx + 3.4f * k, cy + 2.5f * k, .3f * k, .3f * k, 0x401820) // mouth
        eye(cx + 1.8f * k, cy - .2f * k); eye(cx + 3.6f * k, cy - .2f * k)
        s.cap(cx + .9f * k, cy - 1.7f * k, cx + 4f * k, cy - (if (kit == Kit.HATER) .7f else 1.4f) * k, .35f * k, .35f * k, 0x201018)
        when (look.hat) {
            Hat.CAP -> { s.cap(cx - 3 * k, cy - 3 * k, cx + 2 * k, cy - 3.2f * k, 2.1f * k, 2.1f * k, hat)
                s.cap(cx + 2 * k, cy - 2.3f * k, cx + 7 * k, cy - 2 * k, .9f * k, .6f * k, shade(hat, .8f))
                s.disc(cx, cy - 3.8f * k, .9f * k, 0xD04048) }
            Hat.MAILCAP -> { s.cap(cx - 3 * k, cy - 3 * k, cx + 3 * k, cy - 3 * k, 2.4f * k, 2.4f * k, hat)
                s.cap(cx - 3 * k, cy - 2 * k, cx + 3 * k, cy - 2 * k, .5f * k, .5f * k, 0xF0D050)
                s.cap(cx + 3 * k, cy - 1.6f * k, cx + 7 * k, cy - .6f * k, k, .7f * k, 0x101018) }
            Hat.SPIKES -> { s.cap(cx - 3 * k, cy - 2.5f * k, cx + 2 * k, cy - 3 * k, 1.8f * k, 1.8f * k, hat)
                for (i in -2..2) s.cap(cx + i * 1.8f * k, cy - 2.5f * k, cx + i * 2.6f * k - 2 * k, cy - (8.5f - abs(i) * .5f) * k, 1.5f * k, .25f * k, hat) }
            Hat.MESSY -> for (i in -3..2) s.cap(cx + i * 1.3f * k, cy - 3 * k, cx + i * 1.8f * k - k, cy - (5f + (i and 1)) * k, 1.4f * k, .4f * k, hat)
            Hat.BAND -> { s.cap(cx - 3 * k, cy - 3.2f * k, cx + 2.5f * k, cy - 3.6f * k, 1.4f * k, 1.4f * k, 0x503020)
                s.cap(cx - 4 * k, cy - 2 * k, cx + 4 * k, cy - 2.6f * k, .8f * k, .8f * k, hat)
                s.cap(cx - 4 * k, cy - 2 * k, cx - 7 * k, cy, .6f * k, .2f * k, hat) }
            Hat.HEADPHONES -> { s.cap(cx - 2 * k, cy - 4.6f * k, cx + 1.5f * k, cy - 5 * k, 1.3f * k, 1.3f * k, hat)
                s.disc(cx - 1.4f * k, cy + .2f * k, 2.7f * k, hat); s.lit(cx - 1.4f * k, cy + .2f * k, k, k, look.eyes) }
            Hat.CROWN -> { s.cap(cx - 3 * k, cy - 4 * k, cx + 3 * k, cy - 4 * k, 1.3f * k, 1.3f * k, hat)
                for (i in -1..1) { s.cap(cx + i * 3 * k, cy - 4 * k, cx + i * 3.6f * k, cy - 8.5f * k, 1.1f * k, .25f * k, hat)
                    s.lit(cx + i * 3 * k, cy - 4 * k, .6f * k, .6f * k, 0xFF4060) } }
            else -> { s.cap(cx - 2 * k, cy - 3 * k, cx + k, cy - 3.8f * k, .9f * k, .7f * k, mix(look.skin, 0xFFFFFF, .35f)) }
        }
        if (kit == Kit.BOUNCER) { s.cap(cx + .6f * k, cy - .3f * k, cx + 4.4f * k, cy - .3f * k, .9f * k, .9f * k, 0x101018)
            s.lit(cx + 3.4f * k, cy - .6f * k, .4f * k, .4f * k, 0xC0E0FF); s.cap(cx - 1.2f * k, cy + k, cx - k, cy + 4 * k, .3f * k, .3f * k, 0xE0E0F0) }
        if (kit == Kit.GYM) s.cap(cx - k, cy + 3 * k, cx + 3 * k, cy + 3.4f * k, 1.3f * k, 1.1f * k, 0x503020)
    }

    /** Burger-shaped hopper. [squash] is -1 (stretched) to 1 (squashed). */
    fun blob(s: Sprite, squash: Float, size: Float = 1f) {
        s.clear()
        val k = size * SS
        val fx = s.n / 2f; val fy = s.n - 16f
        val w = (8f + squash * 2) * k; val h = (15f - squash * 3) * k
        for (i in -1..1) s.cap(fx + i * 4 * k, fy - 2 * k, fx + i * 5 * k + k, fy, 1.3f * k, k, 0x502818)
        s.cap(fx - w + 3 * k, fy - 3.5f * k, fx + w - 3 * k, fy - 3.5f * k, 2.8f * k, 2.8f * k, 0xC88840)
        for (i in 0..6) s.disc(fx - w + 2 * k + i * (2 * w - 4 * k) / 6, fy - 6 * k + (i % 2) * k, 1.7f * k, 0x60B850)
        s.cap(fx - w + 3 * k, fy - 7.6f * k, fx + w - 3 * k, fy - 7.6f * k, 1.9f * k, 1.9f * k, 0x7A4030)
        s.poly(0xF8C830, fx - w + 3 * k, fy - 8.5f * k, fx + w - 3 * k, fy - 8.5f * k, fx + 2 * k, fy - 4.5f * k)
        s.cap(fx - w + 5 * k, fy - h + 3 * k, fx + w - 5 * k, fy - h + 3 * k, 5.2f * k, 5.2f * k, 0xE0A050)
        for (i in -2..2) s.cap(fx + i * 3 * k - 1.5f * k, fy - h - .3f * k + abs(i) * .4f * k, fx + i * 3 * k - .7f * k, fy - h - .6f * k + abs(i) * .4f * k, .45f * k, .45f * k, 0xFFF0C0)
        // Angry eyes and a toothy gap.
        for (ex in floatArrayOf(1.5f, 6f)) { s.disc(fx + ex * k, fy - h + 3.4f * k, 2f * k, 0xFFFFFF)
            s.lit(fx + (ex + .7f) * k, fy - h + 3.6f * k, .8f * k, .8f * k, 0xC01030)
            s.cap(fx + (ex - 2) * k, fy - h + .6f * k, fx + (ex + 1.5f) * k, fy - h + 2f * k, .5f * k, .5f * k, 0x401808) }
        s.cap(fx + k, fy - 10 * k + squash * k, fx + 7 * k, fy - 10.3f * k + squash * k, 1.3f * k, k, 0x300810)
        for (i in 0..2) s.poly(0xFFFFFF, fx + (1.5f + i * 2) * k, fy - 11.2f * k + squash * k, fx + (3f + i * 2) * k, fy - 11.2f * k + squash * k, fx + (2.2f + i * 2) * k, fy - 9.6f * k + squash * k)
    }

    /** Notification bat: a red badge with flapping wings. */
    fun flyer(s: Sprite, flap: Float, size: Float = 1f) {
        s.clear()
        val k = size * SS
        val fx = s.n / 2f; val cy = s.n - 32f
        val wy = sin(flap) * 6 * k
        for (side in intArrayOf(-1, 1)) {
            s.poly(0x50307C, fx + side * 3 * k, cy - k, fx + side * 13 * k, cy - wy - 2 * k, fx + side * 11 * k, cy - wy * .5f + 4 * k,
                fx + side * 9 * k, cy - wy * .4f + 2 * k, fx + side * 7 * k, cy - wy * .2f + 5 * k, fx + side * 4 * k, cy + 3 * k)
            s.cap(fx + side * 4 * k, cy - k, fx + side * 13 * k, cy - wy - 2 * k, 1.6f * k, .5f * k, 0x8A5AC8)
            s.cap(fx + side * 8 * k, cy - wy * .5f - k, fx + side * 11 * k, cy - wy * .5f + 4 * k, .5f * k, .2f * k, 0x8A5AC8)
            s.cap(fx + side * 2 * k, cy - 4 * k, fx + side * 5 * k, cy - 8 * k, 1.2f * k, .2f * k, 0xE83858)
        }
        s.disc(fx, cy, 6f * k, 0xE83858)
        s.lit(fx - 2.6f * k, cy - 1.5f * k, 1.2f * k, .7f * k, 0xFFF080)
        s.lit(fx + 2.6f * k, cy - 1.5f * k, 1.2f * k, .7f * k, 0xFFF080)
        s.lit(fx, cy + 1f * k, .8f * k, 2.2f * k, 0xFFFFFF)
        s.lit(fx, cy + 4.3f * k, .8f * k, .8f * k, 0xFFFFFF)
    }

    /** Walking speaker stack that blasts rings of notes. */
    fun speaker(s: Sprite, pulse: Float, size: Float = 1f) {
        s.clear()
        val k = size * SS
        val fx = s.n / 2f; val fy = s.n - 16f
        val w = 16 * k; val h = 23 * k
        for (side in intArrayOf(-1, 1)) s.cap(fx + side * 5 * k, fy - 2 * k, fx + side * 6 * k, fy, 1.6f * k, 1.4f * k, 0x201828)
        s.poly(0x38304C, fx - w / 2, fy - h, fx + w / 2, fy - h, fx + w / 2, fy - 2 * k, fx - w / 2, fy - 2 * k)
        s.cap(fx - w / 2, fy - h, fx + w / 2, fy - h, .7f * k, .7f * k, 0x706090)
        for (yy in floatArrayOf(.68f, .28f)) {
            val r = (if (yy > .5f) 3.6f else 5.4f) + pulse
            s.disc(fx, fy - h * yy, r * k, 0x9088B0)
            s.disc(fx, fy - h * yy, (r - 1.2f) * k, 0x251C34)
            s.disc(fx, fy - h * yy, (r - 3f) * k, 0x6A5C90)
        }
        for (i in 0..3) s.lit(fx - 5 * k + i * 2 * k, fy - h + 2 * k, .6f * k, .6f * k, if (i < 2 + pulse) 0x50FF90 else 0x305040)
        for (side in intArrayOf(-1, 1)) { s.lit(fx + side * 6.5f * k, fy - h * .9f, k, .6f * k, 0xFF4080) }
    }
}
