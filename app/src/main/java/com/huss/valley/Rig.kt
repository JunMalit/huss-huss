package com.huss.valley

import kotlin.math.*

/**
 * The hero is a small skeleton with a hand-placed hood, drawn into an off-screen sprite, then outlined and rim-lit.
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

enum class WeaponArt {
    NONE, SWORD, DAGGER, PAN, SPEAR, ROPE, PLATE, BAT, CLEAVER, SPARK, BALL, SLING, DISC, HORN, PHONE, BOTTLE, SHIELD,
    CUTTER, HOCKEY, SELFIE, KEYTAR, SHOVEL, TUNA, GLOW, BOARD, BROLLY, EXTING, CONE, LIGHTS, PAINT, BALLOON, DART,
    CANDLE, VINYL, OIL, LID, STOP, MIRROR, FLOAT
}

object Rig {
    private val hood = arrayOf(
        "......dddd......",
        "....ddddcccd....",
        "...ddccccccccd..",
        "..cccccccccccccc",
        "..ccccccbbbbbccd",
        ".bccccbbvvvvvbcd",
        "abccccbvvvvvvvbd",
        "abcccbvvvvvvvvvd",
        "abcccbvvvmvvvmvd",
        ".bcccbvvvmvvvmvd",
        ".bbccbvvvnvvvnvd",
        "..bccbbvvvvvvvb.",
        "..abccbbvvvvvb..",
        "...abbbbbbbbb...")

    /**
     * Draws the hero facing right, feet on the sprite's anchor. [scarf] is the ribbon's spine as x,y offsets
     * from the collar (negative x trails behind); without one a gently waving ribbon is made up from [time].
     */
    fun hero(s: Sprite, outfit: Outfit, p: Pose, weapon: WeaponArt, shieldArt: WeaponArt = WeaponArt.NONE,
             scarf: FloatArray? = null, time: Float = 0f, rolling: Float = -1f) {
        s.clear()
        val fx = s.n / 2f
        val fy = s.n - 16f
        val body = outfit.body
        val pants = 0x46388C
        val spine = scarf ?: FloatArray(22) { i ->
            val j = i / 2 + 1
            if (i % 2 == 0) -j * 3f else -sin(j * .6f - time * 7f) * j * .35f - j * .25f
        }
        if (rolling >= 0f) { ball(s, outfit, fx, fy - 9f, rolling, spine); return }

        val hx = fx
        val hy = fy - 13f + p.bob
        val lr = p.lean * D2R
        val nx = hx + sin(lr) * 10f
        val ny = hy - cos(lr) * 10f

        fun leg(a: Float, knee: Float, col: Int, shoe: Int, sole: Int, back: Float) {
            val x = hx + back
            val kx = x + sin(a * D2R) * 6.2f; val ky = hy + cos(a * D2R) * 6.2f
            val ax = kx + sin((a - knee) * D2R) * 5.8f; val ay = ky + cos((a - knee) * D2R) * 5.8f
            s.part {
                s.cap(x, hy, kx, ky, 3.1f, 2.6f, col)
                s.cap(kx, ky, ax, ay, 2.6f, 2.1f, col)
            }
            s.part {
                s.box(ax - 2f, ay - 1f, 5f, 3f, shoe)
                s.box(ax + 3f, ay, 2f, 2f, shoe)
                s.box(ax - 2f, ay + 2f, 7f, 1f, sole)
                s.box(ax, ay - 1f, 2f, 1f, sole)
            }
        }
        var handX = fx
        var handY = fy
        fun arm(a: Float, elbow: Float, col: Int, skin: Int, front: Boolean) {
            val sx = nx + if (front) -.5f else 1.5f; val sy = ny + 3f
            val ex = sx + sin(a * D2R) * 5.5f; val ey = sy + cos(a * D2R) * 5.5f
            val wx = ex + sin((a + elbow) * D2R) * 5.5f; val wy = ey + cos((a + elbow) * D2R) * 5.5f
            s.part {
                s.cap(sx, sy, ex, ey, 2.7f, 2.2f, col)
                s.cap(ex, ey, wx, wy, 2.3f, 2.5f, col)
            }
            s.part { s.disc(wx + sin((a + elbow) * D2R) * 1.6f, wy + cos((a + elbow) * D2R) * 1.6f, 2f, skin) }
            if (front) { handX = wx + sin((a + elbow) * D2R) * 1.6f; handY = wy + cos((a + elbow) * D2R) * 1.6f }
        }

        ribbon(s, outfit.scarf, nx - 2f, ny + 1f, spine)
        leg(p.legB, p.kneeB, shade(pants, .62f), 0x9890C0, 0x8A2848, -1.5f)
        arm(p.armB, p.elbowB, shade(body, .6f), 0xA86050, false)
        // The shield rides on the back until it is needed.
        if (shieldArt != WeaponArt.NONE) s.part { Art.weapon(s, shieldArt, nx - 6f, ny + 5f, 90f, .9f) }
        leg(p.legF, p.kneeF, pants, 0xF4EEFC, 0xE8485C, 1.5f)

        s.part {
            s.cap(hx, hy - 1f, nx, ny + 3f, 4.6f, 5.4f, body)
            s.cap(hx - 3.5f, hy + .5f, hx + 3.5f, hy + .5f, 1.4f, 1.4f, shade(body, .62f))
            // Pouch pocket.
            val mx = (hx + nx) / 2; val my = (hy + ny) / 2 + 3f
            s.line(mx - 1f, my, mx + 4f, my, shade(body, .58f))
            s.line(mx + 4f, my, mx + 5f, my + 3f, shade(body, .58f))
        }
        s.part { s.art(hood, nx - 7f, ny - 12f, mapOf(
            'a' to mix(shade(body, .48f), 0x1C0C40, .3f), 'b' to shade(body, .7f), 'c' to body,
            'd' to mix(shade(body, 1.4f), 0xC0FFE0, .2f), 'v' to 0x1C0C34,
            'm' to outfit.eyes, 'n' to mix(outfit.eyes, 0xFFFFFF, .55f)), "mn") }
        // Scarf wrapped under the chin, and drawstrings.
        s.part {
            s.cap(nx - 3f, ny + 1.5f, nx + 4.5f, ny + 2f, 2f, 1.6f, outfit.scarf)
            s.line(nx - 3f, ny + .5f, nx + 4f, ny + 1f, mix(outfit.scarf, 0xFFC070, .55f))
        }
        s.line(nx + 2f, ny + 4f, nx + 2f, ny + 7f, 0xF4EEFC)

        arm(p.armF, p.elbowF, body, 0xE0986C, true)
        s.part { Art.weapon(s, weapon, handX, handY, p.weapon, 1.1f) }
    }

    /** The signature shape: a ribbon of flame. */
    private fun ribbon(s: Sprite, color: Int, x: Float, y: Float, spine: FloatArray) {
        val n = spine.size / 2
        s.part {
            for (layer in 0..2) {
                var px = x; var py = y
                for (i in 0 until n) {
                    val qx = x + spine[i * 2]; val qy = y + spine[i * 2 + 1]
                    val u = i / n.toFloat()
                    for (t in 0..2) {
                        val a = px + (qx - px) * t / 3f; val b = py + (qy - py) * t / 3f
                        val r = 3.3f * (1f - u * .8f) + if (i % 3 == 1) .5f else 0f
                        when (layer) {
                            0 -> s.oval(a, b + 1f, r, r, shade(color, .68f))
                            1 -> s.oval(a, b - .3f, r * .8f, r * .75f, color)
                            else -> if (u < .75f) s.set(a.toInt(), (b - r * .5f).toInt(), mix(color, 0xFFC070, .65f))
                        }
                    }
                    px = qx; py = qy
                }
            }
            val tx = x + spine[n * 2 - 2]; val ty = y + spine[n * 2 - 1]
            s.box(tx - 4f, ty - 3f, 2f, 2f, color); s.box(tx - 3f, ty + 2f, 1f, 1f, color)
        }
    }

    /** Tucked into a spinning ball mid-roll. */
    private fun ball(s: Sprite, outfit: Outfit, cx: Float, cy: Float, spin: Float, spine: FloatArray) {
        ribbon(s, outfit.scarf, cx - 3f, cy - 2f, FloatArray(14) { spine[it] })
        s.part {
            s.ball(cx, cy, 9f, 9f, outfit.body)
            val a = spin
            val ex = cx + cos(a) * 4.5f; val ey = cy + sin(a) * 4.5f
            s.oval(ex, ey, 3.6f, 3.6f, 0x1C0C34)
            s.lit(ex - 1f, ey, .6f, 1.2f, outfit.eyes); s.lit(ex + 1.5f, ey, .6f, 1.2f, outfit.eyes)
            for (i in 0..6) { val b = a + 2.2f + i * .28f; s.set((cx + cos(b) * 7f).toInt(), (cy + sin(b) * 7f).toInt(), outfit.scarf) }
            for (i in 0..5) { val b = a + 4.3f + i * .22f; s.set((cx + cos(b) * 5f).toInt(), (cy + sin(b) * 5f).toInt(), 0x46388C) }
        }
    }
}
