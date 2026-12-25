package com.huss.valley

enum class Screen { TITLE, PLAY, PAUSE, PERK, ROUTE, OVER, VIBE }
enum class Btn { LEFT, RIGHT, DOWN, JUMP, MELEE, RANGED, ROLL, SKILL, HEAL, USE, PARRY, UP }
enum class Snd { SWING, HIT, CRIT, HURT, JUMP, ROLL, KILL, PICK, BOOM, UI, HEAL, BOSS, PARRY, BLOCK, HUSS, SHOUT1, SHOUT2, SHOUT3 }

/** Held state plus "was tapped since the last game step", so quick taps are never lost. */
class Input {
    val held = BooleanArray(Btn.values().size)
    private val tapped = BooleanArray(Btn.values().size)
    fun set(b: Btn, down: Boolean) {
        if (down && !held[b.ordinal]) tapped[b.ordinal] = true
        held[b.ordinal] = down
    }
    /** Where the movement stick points, as a unit vector; both zero when it is resting. */
    var aimX = 0f
    var aimY = 0f
    fun down(b: Btn) = held[b.ordinal]
    fun take(b: Btn): Boolean {
        val t = tapped[b.ordinal]
        tapped[b.ordinal] = false
        return t
    }
    fun clear() { held.fill(false); tapped.fill(false); aimX = 0f; aimY = 0f }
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
    var soak = 0f
    var grease = 0f
    var shock = 0f
    var bleedStacks = 0
    /** Hits from a RECEIPTS weapon, for its stacking bonus. */
    var receipts = 0
    /** Parries taken; a boss drops to its knees at three. */
    var poise = 0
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

class Shot(var x: Float, var y: Float, var vx: Float, var vy: Float, var type: ShotType, var friendly: Boolean,
           var dmg: Float, val color: Int) {
    var life = 3f
    var delay = 0f
    var bounces = 0
    var t = 0f
    var crit: Crit? = null
    var gear: Gear? = null
    var startX = x
    /** Thrown along the stick rather than straight ahead. */
    var aimed = false
    val hit = mutableListOf<Enemy>()
}

class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int,
               val size: Int, val gravity: Float, val glow: Boolean = false, val bounce: Boolean = false)
class Floater(var x: Float, var y: Float, val text: String, val color: Int, var life: Float, val scale: Int = 1)
class Slash(val x: Float, val y: Float, val dir: Int, val from: Float, val to: Float, val r: Float,
            val color: Int, val thick: Float) { var t = 0f }
class Zap(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val color: Int) { var t = .18f }
class Orb(var x: Float, var y: Float, var vx: Float, var vy: Float, val value: Int) { var t = 0f }
class Ring(val x: Float, val y: Float, val color: Int, val r: Float) { var t = 0f }
class Trap(val x: Float, val y: Float) { var life = 10f }

enum class Trait(val title: String, val desc: String, val color: Int, val slot: Int = ANY) {
    SPICY("SPICY", "HITS IGNITE", 0xFF7030),
    JAGGED("JAGGED", "HITS BLEED. 5 STACKS BURST", 0xD03050),
    ICY("ICY", "HITS MAY FREEZE", 0x90E0FF),
    STATIC("STATIC", "HITS ARC TO A SECOND FOE", 0xF0F060),
    GREASY("GREASY", "HITS GREASE. GREASE FEEDS FIRE", 0xE8C040),
    SOGGY("SOGGY", "HITS SOAK. SOAK FEEDS ZAPS AND ICE", 0x50A0FF),
    CHUNKY("CHUNKY", "+25% DAMAGE", 0xD0A070),
    SNAPPY("SNAPPY", "ATTACKS 20% FASTER", 0x90FF90),
    THIRSTY("THIRSTY", "HITS HEAL 1 HP", 0xFF5070),
    PYRO("PYRO", "+45% VS BURNING", 0xFF9050),
    BUTCHER("BUTCHER", "+45% VS BLEEDING", 0xFF4060),
    SHATTER("SHATTER", "+60% VS FROZEN. ICE SHARDS", 0xC0F0FF),
    CONDUCTOR("CONDUCTOR", "+45% AND ZAPS VS SOAKED", 0xFFFF90),
    ENCORE("ENCORE", "ITS KOS EXPLODE", 0xFF8040),
    GOSSIP("GOSSIP", "ITS KOS SPREAD STATUSES", 0xD080FF),
    LASTCALL("LAST CALL", "+50% UNDER A THIRD HP", 0xFFB060),
    RECEIPTS("RECEIPTS", "+8% PER HIT ON THE SAME FOE", 0xE0E0E0),
    HYPEMAN("HYPEMAN", "HITS RECHARGE YOUR SKILL", 0x40F0D0),
    COUNTER("PETTY", "+60% AFTER A PARRY OR DODGE", 0xFF60A0),
    ECHO("ECHO", "EVERY 4TH HIT LANDS TWICE", 0x80FFFF),
    REACHY("LANKY", "+25% REACH", 0xC0FFC0, MELEE),
    DOUBLE("DOUBLE", "FIRES A SECOND SHOT", 0xFFD0F0, RANGED),
    PIERCE("POINTY", "SHOTS GO THROUGH FOES", 0xD0D0FF, RANGED),
    CLAPBACK("CLAPBACK", "PARRIED FOES TAKE 3X", 0xFF5060, SHIELD),
    FEEDBACK("FEEDBACK", "PARRY ZAPS EVERYONE NEAR", 0xF0F060, SHIELD),
    COLD("COLD SHOULDER", "PARRY FREEZES", 0x90E0FF, SHIELD),
    ROAST("ROASTING", "PARRY IGNITES EVERYONE NEAR", 0xFF7030, SHIELD),
    BANDAID("BANDAID", "PARRY HEALS 8 HP", 0x60FF80, SHIELD),
    REWIND("REWIND", "PARRY RECHARGES YOUR SKILL", 0x40F0D0, SHIELD),
    STURDY("STURDY", "GUARDING COSTS HALF", 0xC0C0D0, SHIELD);

    companion object { fun poolFor(style: Style): List<Trait> {
        val slot = if (style == Style.SHIELD) SHIELD else if (style.ranged) RANGED else MELEE
        return values().filter { if (slot == SHIELD) it.slot == SHIELD else it.slot == ANY || it.slot == slot }
    } }
}

const val ANY = 0
const val MELEE = 1
const val RANGED = 2
const val SHIELD = 3

/** One particular copy of a weapon or shield: what it is, its level and its rolled traits. */
class Gear(val id: Int, val level: Int = 0, val traits: List<Trait> = emptyList()) {
    val weapon get() = Content.weapons[id]
    fun has(t: Trait) = t in traits
    val rarity get() = traits.size
    val color get() = RARITY[rarity.coerceIn(0, 3)]
    val name get() = if (traits.isEmpty()) weapon.name else "${traits[0].title} ${weapon.name}"
    /** Damage multiplier from level and rarity. */
    val quality get() = (1f + level * .14f) * (1f + rarity * .08f) * (if (has(Trait.CHUNKY)) 1.25f else 1f)
    val speed get() = weapon.speed * (if (has(Trait.SNAPPY)) .8f else 1f)
    val reach get() = weapon.reach * (if (has(Trait.REACHY)) 1.25f else 1f)

    companion object {
        val RARITY = intArrayOf(0xE8E8F0, 0x60C8FF, 0xC878FF, 0xFFC830)

        fun roll(rng: kotlin.random.Random, id: Int, level: Int, luck: Float = 0f): Gear {
            val r = rng.nextFloat() - luck
            val n = if (r < .08f) 3 else if (r < .30f) 2 else if (r < .78f) 1 else 0
            return Gear(id, level, Trait.poolFor(Content.weapons[id].style).shuffled(rng).take(n))
        }
    }
}

enum class Drop { GEAR, SKILL, SHARD, FOOD }

class Loot(var x: Float, var y: Float, val type: Drop, val gear: Gear? = null, val skill: Int = -1) {
    var vx = 0f
    var vy = 0f
}

/** A fading copy of the hero, left behind by dodges and huss rushes. */
class Ghost(val x: Float, val y: Float, val face: Int, val pose: Pose, val color: Int) { var t = .28f }
