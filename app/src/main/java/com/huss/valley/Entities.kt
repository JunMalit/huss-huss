package com.huss.valley

enum class Screen { TITLE, PLAY, PAUSE, PERK, ROUTE, OVER }
enum class Btn { LEFT, RIGHT, DOWN, JUMP, MELEE, RANGED, ROLL, SKILL, HEAL, USE }
enum class Snd { SWING, HIT, CRIT, HURT, JUMP, ROLL, KILL, PICK, BOOM, UI, HEAL, BOSS }

/** Held state plus "was tapped since the last game step", so quick taps are never lost. */
class Input {
    val held = BooleanArray(Btn.values().size)
    private val tapped = BooleanArray(Btn.values().size)
    fun set(b: Btn, down: Boolean) {
        if (down && !held[b.ordinal]) tapped[b.ordinal] = true
        held[b.ordinal] = down
    }
    fun down(b: Btn) = held[b.ordinal]
    fun take(b: Btn): Boolean {
        val t = tapped[b.ordinal]
        tapped[b.ordinal] = false
        return t
    }
    fun clear() { held.fill(false); tapped.fill(false) }
}

open class Actor(var x: Float, var y: Float, var w: Float, var h: Float) {
    var vx = 0f
    var vy = 0f
    var ground = false
    var wall = false
    val cx get() = x + w / 2
    val cy get() = y + h / 2
    fun overlaps(ox: Float, oy: Float, ow: Float, oh: Float) = x < ox + ow && x + w > ox && y < oy + oh && y + h > oy
}

enum class Kind(val hp: Int, val dmg: Int, val speed: Float, val range: Float, val wind: Float, val act: Float, val rec: Float,
                val heavy: Boolean, val aura: Int) {
    DOOMSCROLLER(36, 12, 38f, 22f, .45f, .14f, .6f, false, 3),
    BURGER(28, 10, 60f, 70f, .35f, .6f, .5f, false, 3),
    NOTIF(20, 10, 45f, 90f, .45f, .55f, .8f, false, 3),
    HATER(28, 10, 30f, 130f, .65f, .1f, 1.1f, false, 4),
    GYMBRO(75, 18, 30f, 110f, .7f, .7f, .9f, true, 6),
    BOUNCER(80, 16, 28f, 26f, .6f, .16f, .7f, true, 6),
    HYPE(24, 24, 75f, 26f, .7f, .1f, .1f, false, 4),
    SPEAKER(60, 9, 0f, 150f, .8f, .2f, 1.8f, true, 5),
    GHOSTER(34, 14, 35f, 110f, .55f, .15f, .9f, false, 5),
    BOSS(400, 18, 40f, 200f, .8f, .9f, .7f, true, 60)
}

enum class State { IDLE, CHASE, WIND, ACT, REC, STUN }

class Enemy(val kind: Kind, x: Float, y: Float, w: Float, h: Float) : Actor(x, y, w, h) {
    var hp = 1
    var maxHp = 1
    var state = State.IDLE
    var t = 0f
    var face = -1
    var flash = 0f
    var burn = 0f
    var bleed = 0f
    var freeze = 0f
    var tick = 0f
    var breach = 0
    var elite = false
    var struck = false
    var walk = 0f
    var boss: BossDef? = null
    var pattern = Pattern.LEAP
    var volleys = 0
    val dead get() = hp <= 0
}

enum class ShotType { ORB, LOB, SHOCK, BOUNCE, BOOMERANG, RAIN, BOMB, BALL, PELLET }

class Shot(var x: Float, var y: Float, var vx: Float, var vy: Float, val type: ShotType, var friendly: Boolean,
           var dmg: Float, val color: Int) {
    var life = 3f
    var delay = 0f
    var bounces = 0
    var t = 0f
    var crit: Crit? = null
    var affix = 0
    var startX = x
    val hit = mutableListOf<Enemy>()
}

class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int,
               val size: Int, val gravity: Float, val glow: Boolean = false)
class Floater(var x: Float, var y: Float, val text: String, val color: Int, var life: Float, val scale: Int = 1)
class Slash(val x: Float, val y: Float, val dir: Int, val from: Float, val to: Float, val r: Float,
            val color: Int, val thick: Float) { var t = 0f }
class Zap(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val color: Int) { var t = .18f }
class Orb(var x: Float, var y: Float, var vx: Float, var vy: Float, val value: Int) { var t = 0f }
class Trap(val x: Float, val y: Float) { var life = 10f }
class Loot(val x: Float, val y: Float, val weapon: Int, val skill: Int, val affix: Int, val level: Int)

object Affix {
    val names = listOf("", "SPICY", "CHUNKY", "SNAPPY", "THIRSTY", "SHOCKING", "ICY")
    val colors = listOf(0xFFFFFF, 0xFF7030, 0xD0A070, 0x90FF90, 0xFF5070, 0xF0F060, 0x90E0FF)
}
