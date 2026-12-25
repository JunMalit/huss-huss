package com.huss.valley

import kotlin.math.*

/** Parry, guard, huss rush, status reactions, weapon traits and dropped gear. */

const val PARRY_WINDOW = .2f
const val HUSS_OFFER = .9f
const val RUSH_TIME = 2f
/** Damage of one rush hit and of the finisher, as a share of the weapon's damage. */
const val RUSH_HIT = .35f
const val RUSH_END = 1.2f
const val BOOM_SPEED = 330f
const val BOOM_DRAG = 380f
const val BOOM_TURN = BOOM_SPEED / BOOM_DRAG
const val BOOM_AIM_TURN = .65f
const val PARRY_SLOW = .75f
const val INTRO_TIME = 5f
/** Shortest time between two rush hits, so a single frame cannot swallow a whole flurry of taps. */
const val RUSH_GAP = .06f
/** Hits needed for the finisher to fire when the clock runs out. */
const val RUSH_FINISH = 4
private val SHOUTS = arrayOf(Snd.SHOUT1, Snd.SHOUT2, Snd.SHOUT3)

// ---- perfect dodge and huss rush ----

/** The foe or shot that is about to hit, if a dodge started now would be "perfect". */
fun Game.threat(): Pair<Boolean, Enemy?> {
    val window = if (has("ROLL MODEL")) .34f else .24f
    for (e in enemies) {
        if (e.dead || e.freeze > 0f) continue
        val dx = abs(p.cx - e.cx)
        val dy = abs(p.cy - e.cy)
        val range = if (e.kind == Kind.BOSS) 90f else max(34f, min(e.kind.range + 12f, 80f))
        if (dx > range || dy > 50f) continue
        val coming = e.state == State.WIND && e.t <= window && e.kind != Kind.SPEAKER && e.kind != Kind.HATER
        val landing = e.state == State.ACT && !e.struck && e.kind != Kind.SPEAKER && e.kind != Kind.HATER
        if (coming || landing) return true to e
    }
    for (s in shots) if (!s.friendly && s.delay <= 0f) {
        val nx = s.x + s.vx * window * .5f
        val ny = s.y + s.vy * window * .5f
        if (abs(nx - p.cx) < 22f && abs(ny - p.cy) < 22f) {
            return true to enemies.filter { !it.dead }.minByOrNull { abs(it.cx - p.cx) }
        }
    }
    return false to null
}

fun Game.perfectDodge(source: Enemy?) {
    if (perfectDone) return
    perfectDone = true
    save.perfects++
    rollCrit = 1.5f
    counter = 4f
    skillCd -= 1.5f
    stamina = 100f
    say("PERFECT!", p.cx, p.y - 14, 0x40F0D0)
    sound(Snd.HUSS)
    val target = source?.takeIf { !it.dead }
        ?: enemies.filter { !it.dead && abs(it.cx - p.cx) < 130 && abs(it.cy - p.cy) < 60 }.minByOrNull { abs(it.cx - p.cx) }
    if (target != null) {
        hussTarget = target
        hussT = HUSS_OFFER
    } else slow = max(slow, .5f)
}

fun Game.startHuss() {
    val target = hussTarget ?: return
    hussT = 0f
    rushMax = if (has("HUSS KING")) 14 else 10
    rushTime = if (has("HUSS KING")) RUSH_TIME + .5f else RUSH_TIME
    rushLeft = rushTime
    rushHits = 0
    rushRolled.clear()
    rushCool = 0f
    // The press that starts the rush is also its first hit.
    rushQueued = 1
    swing = null; rollT = 0f; slamming = false; drinkT = 0f; guarding = false; aiming = false
    sound(Snd.HUSS)
    announce("HUSS RUSH")
    dashTo(target)
}

/** True if the hero's whole body is clear of walls at this spot. */
fun Game.fits(x: Float, y: Float): Boolean {
    for (ty in ((y + .5f) / TILE).toInt()..((y + p.h - .5f) / TILE).toInt())
        for (tx in ((x + .5f) / TILE).toInt()..((x + p.w - .5f) / TILE).toInt())
            if (level.tile(tx, ty) == SOLID) return false
    return true
}

private fun Game.dashTo(e: Enemy) {
    ghost(0x40F0D0)
    val near = if (p.cx <= e.cx) -1 else 1
    val y = e.y + e.h - p.h
    // Beside the foe on this side, then the other. With no room, stay put and hit from here.
    for (side in intArrayOf(near, -near)) {
        val x = (e.cx + side * (e.w / 2 + 11f) - p.w / 2).coerceIn(0f, level.pixelWidth - p.w)
        if (fits(x, y)) { p.x = x; p.y = y; break }
    }
    face = if (e.cx >= p.cx) 1 else -1
    p.vx = 0f; p.vy = 0f
}

/**
 * How often an on-hit effect triggers. A rush lands so many hits that each effect gets just one roll per
 * half of the rush, at its normal chance.
 */
fun Game.proc(key: String, chance: Float = 1f): Boolean {
    if (rushStrike && !rushRolled.add(key + if (rushHits <= rushMax / 2) 1 else 2)) return false
    return chance >= 1f || rng.nextFloat() < chance
}

/**
 * Time stands still for foes, but nothing happens on its own: every hit is one press of HIT.
 * Filling the counter, or having landed a few when time runs out, throws the finisher.
 */
fun Game.updateHuss(dt: Float) {
    var target = hussTarget
    if (target == null || target.dead) {
        target = enemies.filter { !it.dead && abs(it.cx - p.cx) < 90 && abs(it.cy - p.cy) < 50 }.minByOrNull { abs(it.cx - p.cx) }
        if (target == null) { endHuss(); return }
        hussTarget = target
        dashTo(target)
    }
    p.vx = 0f; p.vy = 0f
    rushLeft -= dt
    rushCool -= dt
    val timeUp = rushLeft <= 0f
    if (timeUp && rushHits < RUSH_FINISH) { endHuss(); return }
    if (!timeUp && (rushQueued == 0 || rushCool > 0f)) return
    if (rushQueued > 0) rushQueued--
    rushCool = RUSH_GAP
    rushHits++
    val last = timeUp || rushHits >= rushMax
    val moves = Moves.of(melee.weapon.style)
    combo = if (last) 2 else (combo + 1) % 2
    swing = moves[combo]
    swingT = swing!!.wind * melee.speed
    if (rushHits % 3 == 1) ghost(if (rushHits % 2 == 0) 0x40F0D0 else 0xFF60E0)
    val s = swing!!
    slashes.add(Slash(p.cx + rng.nextInt(-4, 5), p.y + 11 + rng.nextInt(-5, 6), face, s.from, s.to, melee.reach * .9f + 8f, melee.color, 9f))
    shout(last)
    val dmg = melee.weapon.dmg * power() * melee.quality * statBoost(melee.weapon.vibe) * if (last) RUSH_END else RUSH_HIT
    rushStrike = true
    hurtEnemy(target, dmg, last || rng.nextFloat() < .15f, face, last, melee)
    rushStrike = false
    freezeT = if (last) .12f else .012f
    if (last) {
        if (!target.dead && target.kind != Kind.BOSS) { target.vx = face * 240f; target.vy = -170f }
        burst(target.cx, target.cy, 0xFFFFFF, 30, 200f, true)
        shake = max(shake, 7f)
        endHuss()
    }
}

/** Every rush hit gets its own "huss!". */
private fun Game.shout(last: Boolean) {
    sound(SHOUTS[rushHits % SHOUTS.size])
    val colour = intArrayOf(0x80F8FF, 0xFF70B0, 0xFFF0A0)[rushHits % 3]
    say(if (last) "HUSSS!!" else "HUSS!", p.cx - face * (8 + rng.nextInt(18)), p.y - 8 - rng.nextInt(22), colour, if (last) 3 else 1 + rushHits % 2)
}

fun Game.endHuss() {
    rushLeft = 0f
    rushQueued = 0
    hussTarget = null
    swing = null
    invuln = max(invuln, .5f)
}

// ---- parry and guard ----

fun Game.startParry() {
    if (guardBroken > 0f || rollT > 0f || drinkT > 0f || slamming || parryCd > 0f) return
    parryT = PARRY_WINDOW
    parryCd = .34f
    swing = null
    // Turn to face whatever is about to hit.
    val shot = shots.filter { !it.friendly && it.delay <= 0f && abs(it.x - p.cx) < 60 && abs(it.y - p.cy) < 40 }.minByOrNull { abs(it.x - p.cx) }
    val foe = enemies.filter { !it.dead && abs(it.cx - p.cx) < 80 && abs(it.cy - p.cy) < 50 && (it.state == State.WIND || it.state == State.ACT) }
        .minByOrNull { abs(it.cx - p.cx) }
    val x = shot?.x ?: foe?.cx
    if (x != null) face = if (x >= p.cx) 1 else -1
}

/** Called when an attack that can be blocked reaches the hero. True means no hit landed. */
fun Game.defend(amount: Float, fromDir: Int, source: Enemy?, shot: Shot?): Boolean {
    val inFront = fromDir == 0 || fromDir == -face
    if (parryT > 0f) { parry(source, shot); return true }
    if (!guarding || !inFront) return false
    var cost = amount * 2.2f
    if (shield.has(Trait.STURDY)) cost *= .5f
    if (has("IRON GRIP")) cost *= .5f
    cost /= 1f + stats[Vibe.CHILL.ordinal] * .15f
    stamina -= cost
    sound(Snd.BLOCK)
    burst(p.cx + face * 9, p.cy - 2, 0xC0D0FF, 8, 90f, true)
    p.vx = -face * 90f
    invuln = max(invuln, .35f)
    hp -= amount * .15f * (1f + depth * .08f)
    if (hp < 1f) hp = 1f
    if (stamina <= 0f) {
        stamina = 0f
        guarding = false
        guardBroken = 1.2f
        say("GUARD BROKEN", p.cx, p.y - 12, 0xFF5060)
    }
    return true
}

fun Game.parry(source: Enemy?, shot: Shot?) {
    save.parries++
    parryT = PARRY_WINDOW * .6f      // Stays up briefly so a volley can all be batted back.
    parryCd = 0f
    counter = 3f
    stamina = 100f
    invuln = max(invuln, .35f)
    freezeT = max(freezeT, .18f)
    parrySlow = PARRY_SLOW
    shake = max(shake, 7f)
    sound(Snd.PARRY)
    val x = p.cx + face * 10
    burst(x, p.cy - 3, 0xFFF0A0, 26, 170f, true)
    rings.add(Ring(x, p.cy - 3, 0xFFF0A0, 30f))
    rings.add(Ring(x, p.cy - 3, 0xFFFFFF, 80f))
    if (has("PARRY PARTY") || shield.has(Trait.REWIND)) skillCd = 0f
    if (shield.has(Trait.BANDAID)) heal(8f)
    val power = shield.weapon.dmg * power() * shield.quality * statBoost(shield.weapon.vibe) * (1f + depth * .12f)

    if (shot != null) {
        // Send it straight back at the nearest foe in front, or just back the way it came.
        val e = enemies.filter { !it.dead && (it.cx - p.cx) * face > 0 && abs(it.cx - p.cx) < 260 }.minByOrNull { abs(it.cx - p.cx) }
        val speed = max(230f, hypot(shot.vx, shot.vy) * 1.6f)
        if (e != null) {
            val d = max(1f, hypot(e.cx - shot.x, e.cy - shot.y))
            shot.vx = (e.cx - shot.x) / d * speed; shot.vy = (e.cy - shot.y) / d * speed
        } else { shot.vx = face * speed; shot.vy = 0f }
        val mirror = if (shield.weapon.art == WeaponArt.MIRROR) 2.2f else 1f
        shot.friendly = true
        shot.type = ShotType.ORB
        shot.dmg = (shot.dmg * 2f + power) * mirror * if (shield.has(Trait.CLAPBACK)) 3f else 1f
        shot.life = 2f
        shot.gear = null
        shot.hit.clear()
    }

    // Everything close is rocked back for a moment and gets the shield's effects.
    val caught = near(p.cx, p.cy, 80f, 50f).toMutableList()
    val attacker = if (shot == null) source?.takeIf { !it.dead } else null
    if (attacker != null && attacker !in caught) caught.add(attacker)
    for (e in caught) {
        if (shield.has(Trait.FEEDBACK)) {
            zaps.add(Zap(p.cx, p.cy, e.cx, e.cy, 0xF0F060))
            applyStatus(e, Status.SHOCK)
            hurtEnemy(e, power * .8f, false, face)
        }
        if (shield.has(Trait.ROAST)) applyStatus(e, Status.BURN)
        if (shield.has(Trait.COLD)) applyStatus(e, Status.FREEZE)
        shield.weapon.inflicts?.let { applyStatus(e, it) }
        if (!e.dead && e.kind != Kind.BOSS && e !== attacker && e.state != State.STUN) {
            e.state = State.STUN; e.t = .9f; e.vx = (if (e.cx >= p.cx) 1 else -1) * 70f
        }
    }

    val e = attacker ?: return
    if (e.dead) return
    hurtEnemy(e, power * if (shield.has(Trait.CLAPBACK)) 3f else 1f, false, face, true)
    if (e.dead) return
    if (e.kind == Kind.BOSS) {
        e.poise++
        if (e.poise >= 3) {
            e.poise = 0; e.state = State.STUN; e.t = 2.4f; e.vx = 0f
            say("STAGGERED", e.cx, e.y - 14, 0x80E0FF, 2)
        } else { e.state = State.REC; e.t = .55f; e.vx = -e.face * 40f }
    } else {
        e.state = State.STUN
        e.t = 1.6f
        e.vx = face * 110f
        e.vy = -90f
    }
}

// ---- statuses ----

fun Game.near(x: Float, y: Float, rx: Float, ry: Float) = enemies.filter { !it.dead && abs(it.cx - x) < rx && abs(it.cy - y) < ry }

fun statusCount(e: Enemy) = listOf(e.burn, e.bleed, e.freeze, e.soak, e.grease, e.shock).count { it > 0f }

fun Game.applyStatus(e: Enemy, s: Status) {
    if (e.dead) return
    val long = if (has("LONG FUSE")) 1.6f else 1f
    when (s) {
        Status.BURN -> {
            if (e.soak > 0f) { e.soak = 0f; return }
            if (e.grease > 0f && e.burn <= 0f) {
                say("FLAMBE!", e.cx, e.y - 12, 0xFFA030)
                burst(e.cx, e.cy, 0xFF8030, 24, 130f, true)
                for (o in near(e.cx, e.cy, 50f, 36f)) if (o !== e) o.burn = 3f * long
            }
            e.burn = 3f * long
        }
        Status.BLEED -> {
            e.bleed = 3f * long
            e.bleedStacks++
            if (e.bleedStacks >= 5) {
                e.bleedStacks = 0
                say("BURST!", e.cx, e.y - 12, 0xFF3060)
                burst(e.cx, e.cy, 0xC01030, 30, 160f, false)
                hurtEnemy(e, e.maxHp * (if (e.kind == Kind.BOSS) .06f else .22f) + 8f, false, face)
            }
        }
        Status.FREEZE -> {
            val soaked = e.soak > 0f
            e.freeze = (if (e.kind == Kind.BOSS) .6f else if (soaked) 2.8f else 1.6f) * long
            e.burn = 0f; e.soak = 0f
        }
        Status.SOAK -> { e.soak = 5f * long; e.burn = 0f }
        Status.GREASE -> e.grease = 5f * long
        Status.SHOCK -> {
            if (e.soak > 0f && e.shock <= 0f) {
                e.shock = 1.5f
                say("SHORT CIRCUIT!", e.cx, e.y - 12, 0xF0F060)
                hurtEnemy(e, 18f * power() * (1f + depth * .15f), false, face)
                if (!e.dead && e.kind != Kind.BOSS) { e.state = State.STUN; e.t = .9f }
                for (o in near(e.cx, e.cy, 70f, 40f)) if (o !== e && o.soak > 0f) {
                    zaps.add(Zap(e.cx, e.cy, o.cx, o.cy, 0xF0F060))
                    applyStatus(o, Status.SHOCK)
                }
            } else e.shock = max(e.shock, .5f)
        }
    }
}

/** Damage over time and timers. Returns false if the foe died of it. */
fun Game.tickStatus(e: Enemy, dt: Float): Boolean {
    e.soak -= dt; e.grease -= dt; e.shock -= dt
    if (e.burn <= 0f && e.bleed <= 0f) { if (e.bleed <= 0f) e.bleedStacks = 0; return true }
    e.tick -= dt
    if (e.tick <= 0f) {
        e.tick = .4f
        var n = 0
        if (e.burn > 0f) n += 4 * (if (e.grease > 0f) 2 else 1) + depth / 2
        if (e.bleed > 0f) n += 2 + e.bleedStacks + depth / 3
        e.hp -= n
        say("$n", e.cx + 6, e.y, if (e.burn > 0f) 0xFF8030 else 0xD03050)
        if (e.hp <= 0) { e.hp = 1; hurtEnemy(e, 5f, false, 1); return false }
    }
    e.burn -= dt
    e.bleed -= dt
    return true
}

// ---- builds ----

fun Game.statBoost(v: Vibe) = 1f + stats[v.ordinal] * .15f

/** Extra damage from a weapon's traits and synergy perks against this foe. */
fun Game.synergy(e: Enemy, g: Gear?): Float {
    var m = 1f
    if (g != null) {
        if (g.has(Trait.PYRO) && e.burn > 0f) m += .45f
        if (g.has(Trait.BUTCHER) && e.bleed > 0f) m += .45f
        if (g.has(Trait.SHATTER) && e.freeze > 0f) m += .6f
        if (g.has(Trait.CONDUCTOR) && e.soak > 0f) m += .45f
        if (g.has(Trait.LASTCALL) && hp < maxHp * .34f) m += .5f
        if (g.has(Trait.COUNTER) && counter > 0f) m += .6f
        if (g.has(Trait.RECEIPTS)) m += min(10, e.receipts) * .08f
    }
    if (has("KINDLING") && e.burn > 0f) m += .35f
    if (has("BAD MIX")) m += statusCount(e) * .15f
    return m
}

/** Everything a weapon hit does besides damage. */
fun Game.onHit(e: Enemy, g: Gear, amount: Float, dir: Int, heavy: Boolean) {
    e.receipts++
    hits++
    if (g.has(Trait.THIRSTY)) heal(1f)
    if (g.has(Trait.HYPEMAN)) skillCd -= .35f
    if (heavy && e.freeze > 0f) {
        e.freeze = 0f
        say("SHATTER!", e.cx, e.y - 12, 0xC0F0FF)
        burst(e.cx, e.cy, 0xC0F0FF, 22, 170f, true)
        val extra = (amount * .6f).toInt()
        e.hp -= extra
        if (g.has(Trait.SHATTER)) for (o in near(e.cx, e.cy, 55f, 36f)) if (o !== e) hurtEnemy(o, amount * .5f, false, dir)
    }
    g.weapon.inflicts?.let { if (proc("WEAPON", if (it == Status.FREEZE) .25f else 1f)) applyStatus(e, it) }
    if (g.has(Trait.SPICY) && proc("SPICY")) applyStatus(e, Status.BURN)
    if (g.has(Trait.JAGGED) && proc("JAGGED")) applyStatus(e, Status.BLEED)
    if (g.has(Trait.ICY) && proc("ICY", .25f)) applyStatus(e, Status.FREEZE)
    if (g.has(Trait.GREASY) && proc("GREASY")) applyStatus(e, Status.GREASE)
    if (g.has(Trait.SOGGY) && proc("SOGGY")) applyStatus(e, Status.SOAK)
    val arcs = (g.has(Trait.STATIC) || (g.has(Trait.CONDUCTOR) && e.soak > 0f)) && proc("ARC")
    if (g.has(Trait.CONDUCTOR) && e.soak > 0f && proc("CONDUCT")) applyStatus(e, Status.SHOCK)
    if (arcs) {
        val other = near(e.cx, e.cy, 70f, 40f).firstOrNull { it !== e }
        if (other != null) {
            zaps.add(Zap(e.cx, e.cy, other.cx, other.cy, 0xF0F060))
            applyStatus(other, Status.SHOCK)
            hurtEnemy(other, amount * .4f, false, dir)
        }
    }
    if (g.has(Trait.ECHO) && hits % 4 == 0 && !e.dead) {
        say("ECHO", e.cx, e.y - 10, 0x80FFFF)
        hurtEnemy(e, amount, false, dir)
    }
}

/** Trait effects that fire when the killing blow came from this weapon. */
fun Game.onKill(e: Enemy, g: Gear) {
    if (g.has(Trait.ENCORE)) {
        burst(e.cx, e.cy, 0xFF8040, 30, 170f, true)
        rings.add(Ring(e.cx, e.cy, 0xFF8040, 46f))
        for (o in near(e.cx, e.cy, 46f, 36f)) if (o !== e) hurtEnemy(o, 22f * power() * (1f + depth * .15f), false, if (o.cx > e.cx) 1 else -1)
    }
    if (g.has(Trait.GOSSIP)) for (o in near(e.cx, e.cy, 75f, 45f)) if (o !== e) {
        if (e.burn > 0f) applyStatus(o, Status.BURN)
        if (e.bleed > 0f) applyStatus(o, Status.BLEED)
        if (e.grease > 0f) applyStatus(o, Status.GREASE)
        if (e.soak > 0f) applyStatus(o, Status.SOAK)
        if (e.freeze > 0f) applyStatus(o, Status.FREEZE)
        zaps.add(Zap(e.cx, e.cy, o.cx, o.cy, 0xD080FF))
    }
}

fun Game.heal(amount: Float) { hp = min(maxHp, hp + amount) }

// ---- gear on the floor ----

fun Game.drop(item: Loot, toss: Float = 0f) {
    item.vx = toss
    item.vy = -140f
    loot.add(item)
}

/** Equips a floor item. The thing it replaces is thrown back on the ground, traits and all. */
fun Game.take(item: Loot) {
    loot.remove(item)
    val toss = -face * 55f
    val x = p.cx
    val y = p.y + p.h - 2
    when (item.type) {
        Drop.SKILL -> {
            drop(Loot(x, y, Drop.SKILL, skill = Content.skills.indexOf(skill)), toss)
            skill = Content.skills[item.skill]
            skillCd = 0f
            say(skill.name, p.cx, p.y - 10, skill.color)
        }
        Drop.GEAR -> {
            val g = item.gear ?: return
            val old: Gear
            when {
                g.weapon.style == Style.SHIELD -> { old = shield; shield = g }
                g.weapon.style.ranged -> { old = ranged; ranged = g }
                else -> { old = melee; melee = g; swing = null; combo = 0 }
            }
            if (old.id != 0) drop(Loot(x, y, Drop.GEAR, gear = old), toss)
            say(g.name, p.cx, p.y - 10, g.color)
            announce(g.weapon.crit.text)
        }
        Drop.SHARD -> { input.clear(); screen = Screen.VIBE }
        Drop.FOOD -> {}
    }
    sound(Snd.PICK)
}

fun Game.pickVibe(i: Int) {
    val v = Vibe.values().getOrNull(i) ?: return
    stats[v.ordinal]++
    val gain = if (v == Vibe.CHILL) 16f else 8f
    maxHp += gain
    heal(gain)
    screen = Screen.PLAY
    announce("${v.title} UP")
}

fun Game.randomGear(level: Int, luck: Float = 0f): Gear {
    val id = Content.weapons.indices.filter { it > 0 && save.has(Content.weapons[it].name, Content.weapons[it].cost) }.random(rng)
    return Gear.roll(rng, id, level, luck)
}
