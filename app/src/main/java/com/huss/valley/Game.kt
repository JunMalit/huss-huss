package com.huss.valley

import kotlin.math.*
import kotlin.random.Random

/** One step of a melee combo. Times are seconds; angles are for the smear (0 = down, positive = forward). */
class Swing(val wind: Float, val act: Float, val rec: Float, val mul: Float, val lunge: Float,
            val from: Float, val to: Float, val tall: Float)

object Moves {
    private val blade = listOf(Swing(.08f, .06f, .15f, 1f, 70f, 215f, 40f, 8f),
        Swing(.07f, .06f, .16f, 1.15f, 70f, -10f, 165f, 8f), Swing(.17f, .08f, .24f, 1.9f, 130f, 225f, 5f, 18f))
    private val dagger = listOf(Swing(.04f, .05f, .09f, 1f, 80f, 180f, 50f, 4f),
        Swing(.04f, .05f, .09f, 1f, 80f, 10f, 140f, 4f), Swing(.10f, .07f, .17f, 1.8f, 150f, 210f, 20f, 8f))
    private val heavy = listOf(Swing(.23f, .08f, .25f, 1f, 80f, 225f, 25f, 12f),
        Swing(.20f, .08f, .28f, 1.2f, 80f, -20f, 180f, 12f), Swing(.36f, .10f, .34f, 2.1f, 110f, 240f, -5f, 20f))
    private val spear = listOf(Swing(.11f, .07f, .17f, 1f, 60f, 100f, 80f, 0f),
        Swing(.09f, .07f, .17f, 1.1f, 60f, 100f, 80f, 0f), Swing(.20f, .09f, .25f, 1.8f, 190f, 110f, 70f, 2f))
    fun of(s: Style) = when (s) {
        Style.DAGGER -> dagger
        Style.HEAVY, Style.HORN -> heavy
        Style.SPEAR -> spear
        else -> blade
    }
}

class Game(val save: Save, var rng: Random = Random.Default) {
    var screen = Screen.TITLE
    val input = Input()
    val sounds = mutableListOf<Snd>()

    var depth = 0
    var mod = Mod.NONE
    var level = Level.generate(rng, 0, Mod.NONE)
    var time = 0f
    var stageTime = 0f
    var wallX = -300f
    var camX = 0f
    var camY = 40f
    var shake = 0f
    var freezeT = 0f
    var slow = 0f
    var banner = ""
    var bannerT = 0f

    val p = Actor(32f, 168f, 10f, 24f)
    var face = 1
    var hp = 100f
    var maxHp = 100f
    var recover = 0f
    private var recoverDelay = 0f
    var flasks = 2
    var maxFlasks = 2
    var drinkT = 0f
    var invuln = 0f
    var hurtT = 0f
    var rollT = 0f
    private var rollCd = 0f
    private var perfectDone = false
    var slamming = false
    private var coyote = 0f
    private var jumpBuf = 0f
    private var airJumps = 1
    private var dropT = 0f
    private var safeX = 32f
    private var safeY = 168f

    var melee = Content.weapons[1]
    var ranged = Content.weapons[2]
    var meleeAffix = 0
    var rangedAffix = 0
    var meleeLevel = 0
    var rangedLevel = 0
    var skill = Content.skills[0]
    var skillCd = 0f
    var rangedCd = 0f

    var swing: Swing? = null
    var swingT = 0f
    var combo = 0
    private var comboGrace = 0f
    private var queued = false
    private var struck = false
    var shootT = 0f
    var rollCrit = 0f
    var hype = 0f
    var adrenaline = 0f
    var turretT = 0f
    var turretX = 0f
    var turretY = 0f
    private var turretTick = 0f
    var runT = 0f

    val enemies = mutableListOf<Enemy>()
    val pending = mutableListOf<Enemy>()
    val shots = mutableListOf<Shot>()
    val newShots = mutableListOf<Shot>()
    val parts = mutableListOf<Particle>()
    val floaters = mutableListOf<Floater>()
    val slashes = mutableListOf<Slash>()
    val zaps = mutableListOf<Zap>()
    val orbs = mutableListOf<Orb>()
    val traps = mutableListOf<Trap>()
    val loot = mutableListOf<Loot>()

    val perks = mutableListOf<String>()
    var perkChoices = listOf<Perk>()
    var routeChoices = listOf<Mod>()
    var earned = 0
    var kos = 0
    var won = false
    private var revived = false
    var questNotes = listOf<String>()
    var bossSeen = false

    val biome get() = Content.biomes[(depth / 2) % Content.biomes.size]
    val boss: Enemy? get() = enemies.firstOrNull { it.kind == Kind.BOSS && !it.dead }
    val exitOpen get() = !level.boss || boss == null
    val gravity get() = if (mod == Mod.MOON) 560f else 900f

    fun has(name: String) = name in perks
    fun count(name: String) = perks.count { it == name }
    fun sound(s: Snd) { if (sounds.size < 12) sounds.add(s) }
    fun say(text: String, x: Float, y: Float, color: Int = 0xFFFFFF, scale: Int = 1) {
        if (floaters.size < 60) floaters.add(Floater(x, y, text, color, .9f, scale))
    }
    fun announce(text: String) { banner = text; bannerT = 2.6f }
    fun nearbyLoot(): Loot? = loot.firstOrNull { abs(it.x - p.cx) < 16 && abs(it.y - (p.y + p.h)) < 30 }
    fun nearbyChest(): Spawn? = level.chests.firstOrNull { abs(it.x + 8 - p.cx) < 18 && abs(it.y - (p.y + p.h)) < 30 }

    fun startRun() {
        depth = 0; mod = Mod.NONE; earned = 0; kos = 0; won = false; revived = false; perks.clear()
        maxHp = 100f + save.levels[0] * 10f
        hp = maxHp
        maxFlasks = 2 + save.levels[1]
        flasks = maxFlasks
        melee = Content.weapons[save.weapon]
        if (melee.style == Style.BALL || melee.style == Style.SHOT || melee.style == Style.BOOMERANG) melee = Content.weapons[1]
        ranged = Content.weapons[save.ranged]
        if (ranged.style != Style.BALL && ranged.style != Style.SHOT && ranged.style != Style.BOOMERANG) ranged = Content.weapons[2]
        skill = Content.skills[save.skill]
        meleeAffix = 0; rangedAffix = 0; meleeLevel = 0; rangedLevel = 0
        save.runs++
        if (save.levels[4] > 0) {
            val perk = Content.perks.filter { save.has(it.name, it.cost) }.random(rng)
            addPerk(perk)
        }
        loadLevel()
        if (save.runs <= 2) announce("HIT, ROLL THROUGH FOES, DOWN+JUMP TO SLAM")
    }

    fun loadLevel() {
        level = Level.generate(rng, depth, mod)
        p.x = 32f; p.y = 168f; p.vx = 0f; p.vy = 0f
        face = 1; safeX = p.x; safeY = p.y
        enemies.clear(); pending.clear(); shots.clear(); newShots.clear(); parts.clear(); floaters.clear()
        slashes.clear(); zaps.clear(); orbs.clear(); traps.clear(); loot.clear()
        wallX = -300f; camX = 0f; camY = 40f; stageTime = 0f; bossSeen = false
        swing = null; rollT = 0f; slamming = false; drinkT = 0f; turretT = 0f; skillCd = 0f; invuln = 1f
        recover = 0f; hype = 0f; freezeT = 0f; slow = 0f
        input.clear()
        populate()
        screen = Screen.PLAY
        announce("${biome.name} ${depth % 2 + 1}/2 - ${mod.title}")
    }

    private fun populate() {
        val eliteChance = .06f + depth * .008f + save.heat * .03f + if (mod == Mod.ELITE) .2f else 0f
        for (s in level.spawns) {
            if (s.x < 260f) continue
            val skip = if (mod == Mod.HAPPY) 0f else max(0f, .3f - depth * .03f - save.heat * .05f)
            if (rng.nextFloat() < skip) continue
            val pool = Foes.pool(depth / 2)
            var kind = pool.random(rng)
            if (s.flying) kind = Kind.NOTIF
            enemies.add(Foes.make(this, kind, s.x, s.y, rng.nextFloat() < eliteChance))
        }
        if (level.boss) enemies.add(Foes.makeBoss(this, level.pixelWidth - 120f, FLOOR * TILE.toFloat()))
    }

    fun step(rawDt: Float) {
        if (screen != Screen.PLAY) return
        time += rawDt
        shake = max(0f, shake - rawDt * 14f)
        bannerT -= rawDt
        if (freezeT > 0f) { freezeT -= rawDt; return }
        var dt = rawDt
        if (slow > 0f) { slow -= rawDt; dt *= .4f }
        stageTime += dt
        updatePlayer(dt)
        if (screen != Screen.PLAY) return
        for (i in 0 until enemies.size) if (!enemies[i].dead) Foes.update(this, enemies[i], dt)
        updateShots(dt)
        updateWorld(dt)
        enemies.addAll(pending); pending.clear()
        shots.addAll(newShots); newShots.clear()
        enemies.removeAll { it.dead }
        updateCamera(dt)
        if (screen == Screen.PLAY && exitOpen && p.x >= level.exitX) cleared()
    }

    private fun updatePlayer(dt: Float) {
        invuln -= dt; hurtT -= dt; rollCd -= dt; comboGrace -= dt; rollCrit -= dt; hype -= dt; adrenaline -= dt
        dropT -= dt; rangedCd -= dt; shootT -= dt
        skillCd -= dt * if (has("BIG LUNGS")) 1.43f else 1f
        recoverDelay -= dt
        if (recoverDelay <= 0f) recover = max(0f, recover - dt * 16f)

        var dir = 0
        if (input.down(Btn.LEFT)) dir--
        if (input.down(Btn.RIGHT)) dir++

        if (input.take(Btn.JUMP)) jumpBuf = .13f else jumpBuf -= dt
        if (input.take(Btn.ROLL) && rollCd <= 0f && rollT <= 0f) {
            if (dir != 0) face = dir
            rollT = .32f; rollCd = .55f; perfectDone = false; swing = null; drinkT = 0f; slamming = false
            sound(Snd.ROLL)
            dust(p.cx, p.y + p.h, 5)
        }
        if (input.take(Btn.HEAL) && flasks > 0 && drinkT <= 0f && hp < maxHp && rollT <= 0f) { drinkT = .65f; swing = null }
        if (drinkT > 0f) {
            drinkT -= dt
            if (drinkT <= 0f) {
                flasks--
                val amount = maxHp * .45f
                hp = min(maxHp, hp + amount)
                say("+${amount.toInt()}", p.cx, p.y - 6, 0x60FF80)
                sound(Snd.HEAL)
                burst(p.cx, p.cy, 0x60FF80, 14, 60f, true)
            }
        }
        if (input.take(Btn.SKILL) && skillCd <= 0f && drinkT <= 0f) useSkill()
        if (input.take(Btn.USE)) interact()
        val wantRanged = input.take(Btn.RANGED) || input.down(Btn.RANGED)
        val tappedMelee = input.take(Btn.MELEE)

        val busy = rollT > 0f || drinkT > 0f
        if (tappedMelee && !busy) {
            if (!p.ground && input.down(Btn.DOWN)) startSlam()
            else if (swing == null) startSwing() else queued = true
        }
        if (swing == null && input.down(Btn.MELEE) && !busy && !slamming) startSwing()
        if (wantRanged && rangedCd <= 0f && !busy && swing == null) shoot()

        val speed = (if (has("FRESH KICKS")) 140f else 118f) * (if (hype > 0f) 1.15f else 1f)
        val s = swing
        if (rollT > 0f) {
            rollT -= dt
            p.vx = face * 245f
            if (has("SPIKY ROLL")) for (e in enemies) if (!e.dead && e.overlaps(p.x, p.y, p.w, p.h) && e.flash <= 0f) {
                hurtEnemy(e, 14f * power(), false, face)
            }
            if ((rollT * 30).toInt() % 2 == 0) parts.add(Particle(p.cx, p.cy, 0f, 0f, .18f, outfit().scarf, 4, 0f))
        } else if (s != null) {
            swingT += dt
            val rate = attackRate()
            val wind = s.wind * rate
            val act = s.act * rate
            p.vx = dir * speed * .2f
            if (swingT >= wind && swingT < wind + act && p.ground) p.vx = face * s.lunge
            if (swingT >= wind && !struck) { struck = true; strike(s) }
            val cancel = wind + act + s.rec * rate * .45f
            if (queued && swingT >= cancel) startSwing()
            else if (swingT >= wind + act + s.rec * rate) { swing = null; comboGrace = .55f }
        } else {
            if (dir != 0) face = dir
            val slowed = if (drinkT > 0f) .35f else 1f
            val target = dir * speed * slowed
            val accel = if (p.ground) 1500f else 900f
            p.vx = if (p.vx < target) min(target, p.vx + accel * dt) else max(target, p.vx - accel * dt)
        }
        if (dir != 0 && p.ground && rollT <= 0f) runT += dt else if (dir == 0) runT = 0f

        if (p.ground) { coyote = .1f; airJumps = if (has("TRIPLE JUMP")) 2 else 1 } else coyote -= dt
        if (jumpBuf > 0f && drinkT <= 0f) {
            if (input.down(Btn.DOWN) && p.ground && level.tile((p.cx / TILE).toInt(), ((p.y + p.h + 2) / TILE).toInt()) == PLAT) {
                dropT = .22f; jumpBuf = 0f
            } else if (input.down(Btn.DOWN) && !p.ground) {
                startSlam(); jumpBuf = 0f
            } else if (coyote > 0f) {
                p.vy = -300f; coyote = 0f; jumpBuf = 0f; rollT = 0f; sound(Snd.JUMP); dust(p.cx, p.y + p.h, 4)
            } else if (airJumps > 0) {
                p.vy = -270f; airJumps--; jumpBuf = 0f; sound(Snd.JUMP); slamming = false
                burst(p.cx, p.y + p.h, outfit().scarf, 8, 50f, true)
            }
        }
        var g = gravity
        if (p.vy < -90f && !input.down(Btn.JUMP)) g *= 2f
        p.vy = min(if (slamming) 430f else 330f, p.vy + g * dt)
        if (slamming) { p.vy = 430f; p.vx = 0f }

        val wasGround = p.ground
        val fallSpeed = p.vy
        Physics.move(this, p, dt, dropT > 0f)
        if (level.boss && bossSeen && boss != null) p.x = max(p.x, level.arenaStart + 18f)
        if (p.ground && !wasGround && fallSpeed > 200f) dust(p.cx, p.y + p.h, 6)
        if (p.ground && slamming) land()

        val tx = (p.cx / TILE).toInt()
        val footRow = ((p.y + p.h - 2) / TILE).toInt()
        val at = level.tile(tx, footRow)
        if (at == SPIKE) hurtPlayer(10f, 0, true, true)
        if (at == PAD && p.vy >= 0f) { p.vy = -440f; airJumps = 1; slamming = false; sound(Snd.JUMP); burst(p.cx, p.y + p.h, 0x40F0D0, 12, 70f, true) }
        if (p.ground && at == AIR && level.tile(tx, footRow + 1) == SOLID &&
            level.tile(tx - 1, footRow + 1) == SOLID && level.tile(tx + 1, footRow + 1) == SOLID) { safeX = p.x; safeY = p.y }
        if (p.y > ROWS * TILE + 30) {
            p.x = safeX; p.y = safeY - 2; p.vx = 0f; p.vy = 0f; slamming = false; rollT = 0f
            hurtPlayer(14f, 0, true, true)
        }
    }

    fun outfit() = Content.outfits[save.outfit]

    private fun attackRate(): Float {
        var r = melee.speed
        if (meleeAffix == 3) r *= .8f
        if (hype > 0f) r *= .55f
        if (adrenaline > 0f) r *= .8f
        return r
    }

    private fun startSwing() {
        val moves = Moves.of(melee.style)
        combo = if (swing != null || comboGrace > 0f) (combo + 1) % moves.size else 0
        swing = moves[combo]
        swingT = 0f; struck = false; queued = false
        var dir = 0
        if (input.down(Btn.LEFT)) dir--
        if (input.down(Btn.RIGHT)) dir++
        if (dir != 0) face = dir
    }

    private fun startSlam() {
        if (slamming) return
        slamming = true; swing = null; rollT = 0f
        sound(Snd.SWING)
    }

    private fun land() {
        slamming = false
        shake = max(shake, 4f)
        sound(Snd.BOOM)
        dust(p.cx, p.y + p.h, 14)
        for (e in enemies) if (!e.dead && abs(e.cx - p.cx) < 40 && abs(e.cy - p.cy) < 30) {
            hurtEnemy(e, 22f * power() * (1 + depth * .1f), false, if (e.cx > p.cx) 1 else -1, true)
        }
        if (has("METEOR KNEES")) for (d in intArrayOf(-1, 1)) {
            newShots.add(Shot(p.cx, p.y + p.h - 8, d * 170f, 0f, ShotType.SHOCK, true, 20f * power() * (1 + depth * .15f), 0xFFD060).also { it.life = .6f })
        }
    }

    /** Damage multiplier shared by every player attack. */
    fun power(): Float {
        var m = 1f + count("CREATINE") * .15f + save.levels[2] * .06f
        if (has("COMEBACK ARC") && hp < maxHp * .5f) m += .4f
        if (has("MAIN CHARACTER") && hp >= maxHp - .5f) m += .3f
        if (mod == Mod.GLASS) m *= 1.5f
        return m
    }

    fun isCrit(c: Crit, e: Enemy, dir: Int, targets: Int, step: Int): Boolean = when (c) {
        Crit.THIRD -> step == 2
        Crit.BACK -> e.face == dir
        Crit.AFTER_ROLL -> rollCrit > 0f
        Crit.STUNNED -> e.state == State.STUN || e.freeze > 0f
        Crit.TIP -> abs(e.cx - p.cx) > melee.reach * .65f
        Crit.MULTI -> targets >= 2
        Crit.LOW -> e.hp < e.maxHp / 2
        Crit.AIRBORNE -> !e.ground
        Crit.BLEEDING -> e.bleed > 0f
        Crit.BURNING -> e.burn > 0f
        Crit.CLOSE -> abs(e.cx - p.cx) < 30f
        Crit.BOUNCED, Crit.FAR, Crit.RETURNING -> false
    }

    private fun strike(s: Swing) {
        val w = melee
        sound(Snd.SWING)
        val reach = w.reach * (if (combo == 2) 1.2f else 1f)
        val x0 = if (face > 0) p.x else p.x + p.w - reach - p.w
        val y0 = p.y - 4 - s.tall
        val boxH = p.h + 6 + s.tall
        val targets = enemies.filter { !it.dead && it.overlaps(x0, y0, reach + p.w, boxH) }
        when (w.style) {
            Style.SPEAR -> zaps.add(Zap(p.cx, p.y + 13, p.cx + face * reach, p.y + 13, w.color))
            Style.HORN -> for (i in 0..18) parts.add(Particle(p.cx + face * 10, p.y + 9, face * (110f + rng.nextFloat() * 160f), rng.nextFloat() * 110f - 55f, .3f, w.color, 2, 0f, true))
            else -> slashes.add(Slash(p.cx, p.y + 11, face, s.from, s.to, reach * .9f + 4f, w.color,
            if (w.style == Style.HEAVY) 11f else if (w.style == Style.WHIP) 3f else 7f))
        }
        var dmg = w.dmg * s.mul * power() * (1f + meleeLevel * .14f) * (if (meleeAffix == 2) 1.25f else 1f)
        var heavyHit = w.style == Style.HEAVY || combo == 2
        for (e in targets) {
            var crit = isCrit(w.crit, e, face, targets.size, combo)
            if (slow > 0f) crit = true
            if (w.crit == Crit.STUNNED && combo == 2) heavyHit = true
            hurtEnemy(e, dmg, crit, face, heavyHit, meleeAffix)
        }
        for (c in level.crates.toList()) if (c.x < x0 + reach + p.w && c.x + 16 > x0 && c.y > y0 && c.y - 16 < y0 + boxH) smash(c)
        if (has("REFLECT") || w.style == Style.HEAVY) for (sh in shots) {
            if (!sh.friendly && sh.type != ShotType.SHOCK && sh.delay <= 0f && sh.x > x0 - 4 && sh.x < x0 + reach + p.w + 4 && sh.y > y0 - 4 && sh.y < y0 + boxH + 4) {
                sh.friendly = true; sh.vx = -sh.vx * 1.4f; sh.vy = -abs(sh.vy) * .3f; sh.dmg = max(sh.dmg, 20f) * 1.5f; sh.life = 2f
                say("DEFLECT", sh.x, sh.y - 6, 0x80FFFF)
            }
        }
    }

    private fun smash(c: Spawn) {
        level.crates.remove(c)
        burst(c.x + 8, c.y - 8, 0xB07840, 12, 90f, false)
        sound(Snd.HIT)
        dropAura(c.x + 8, c.y - 8, 2 + rng.nextInt(3))
    }

    private fun shoot() {
        val w = ranged
        val rate = w.speed * (if (rangedAffix == 3) .8f else 1f) * (if (hype > 0f) .55f else 1f)
        val dmg = w.dmg * power() * (1f + rangedLevel * .14f) * (if (rangedAffix == 2) 1.25f else 1f)
        val x = p.cx + face * 8
        val y = p.y + 8
        val shot = when (w.style) {
            Style.BALL -> Shot(x, y, face * 210f, -110f, ShotType.BALL, true, dmg, w.color).also { it.bounces = 3; it.life = 1.8f }
            Style.BOOMERANG -> Shot(x, y + 3, face * 290f, 0f, ShotType.BOOMERANG, true, dmg, w.color).also { it.life = 1.6f }
            else -> Shot(x, y + 3, face * 390f, 0f, ShotType.PELLET, true, dmg, w.color).also { it.life = .9f }
        }
        shot.crit = w.crit
        shot.affix = rangedAffix
        newShots.add(shot)
        rangedCd = (if (w.style == Style.BOOMERANG) .9f else if (w.style == Style.BALL) .65f else .42f) * rate
        shootT = .18f
        sound(Snd.SWING)
    }

    private fun useSkill() {
        skillCd = skill.cool
        val scale = power() * (1f + depth * .16f)
        sound(Snd.BOOM)
        when (skill.name) {
            "SODA BOMB" -> newShots.add(Shot(p.cx, p.y + 4, face * 170f, -190f, ShotType.BOMB, true, 48f * scale, skill.color))
            "ICE BAG" -> {
                for (e in enemies) if (!e.dead && abs(e.cx - p.cx) < 100 && abs(e.cy - p.cy) < 70) {
                    hurtEnemy(e, 14f * scale, false, face)
                    e.freeze = if (e.kind == Kind.BOSS) 1f else 2.6f
                }
                burst(p.cx, p.cy, skill.color, 40, 160f, true)
            }
            "BOOMBOX" -> { turretT = 7f; turretX = p.cx; turretY = p.y + p.h }
            "HUSS SHOUT" -> {
                for (e in enemies) if (!e.dead && abs(e.cx - p.cx) < 90 && abs(e.cy - p.cy) < 70) {
                    hurtEnemy(e, 28f * scale, false, if (e.cx > p.cx) 1 else -1, true)
                    if (e.kind != Kind.BOSS) { e.vx = (if (e.cx > p.cx) 1 else -1) * 260f; e.vy = -150f }
                }
                shots.removeAll { !it.friendly }
                for (i in 0 until 60) {
                    val a = i * 6.2832f / 60f
                    parts.add(Particle(p.cx, p.cy, cos(a) * 260f, sin(a) * 260f, .3f, skill.color, 2, 0f, true))
                }
                shake = max(shake, 5f)
            }
            "GROUP CHAT" -> {
                var x = p.cx
                var y = p.cy
                val targets = enemies.filter { !it.dead && abs(it.cx - p.cx) < 180 }.sortedBy { abs(it.cx - p.cx) }.take(5)
                for (e in targets) {
                    zaps.add(Zap(x, y, e.cx, e.cy, skill.color))
                    x = e.cx; y = e.cy
                    hurtEnemy(e, 34f * scale, false, face, true)
                }
                if (targets.isEmpty()) skillCd = 1f
            }
            "WET FLOOR" -> traps.add(Trap(p.cx, p.y + p.h))
            "HYPE MODE" -> { hype = 4.5f; announce("HYPE MODE") }
        }
    }

    private fun interact() {
        val item = nearbyLoot()
        if (item != null) {
            loot.remove(item)
            if (item.skill >= 0) {
                skill = Content.skills[item.skill]; skillCd = 0f
                say(skill.name, p.cx, p.y - 10, skill.color)
            } else {
                val w = Content.weapons[item.weapon]
                if (w.style == Style.BALL || w.style == Style.SHOT || w.style == Style.BOOMERANG) {
                    ranged = w; rangedAffix = item.affix; rangedLevel = item.level
                } else {
                    melee = w; meleeAffix = item.affix; meleeLevel = item.level; swing = null
                }
                say("${Affix.names[item.affix]} ${w.name}".trim(), p.cx, p.y - 10, Affix.colors[item.affix])
                announce(w.crit.text)
            }
            sound(Snd.PICK)
            return
        }
        val chest = nearbyChest() ?: return
        level.chests.remove(chest)
        sound(Snd.PICK)
        burst(chest.x + 8, chest.y - 8, 0xFFD040, 20, 100f, true)
        dropAura(chest.x + 8, chest.y - 10, 6 + depth)
        if (rng.nextFloat() < .25f) {
            val s = Content.skills.indices.filter { save.has(Content.skills[it].name, Content.skills[it].cost) }.random(rng)
            loot.add(Loot(chest.x + 8, chest.y, -1, s, 0, 0))
        } else {
            val w = Content.weapons.indices.filter { it > 0 && save.has(Content.weapons[it].name, Content.weapons[it].cost) }.random(rng)
            val affix = if (rng.nextFloat() < .7f) 1 + rng.nextInt(Affix.names.size - 1) else 0
            loot.add(Loot(chest.x + 8, chest.y, w, -1, affix, depth / 2 + 1))
        }
    }

    fun hurtEnemy(e: Enemy, amount: Float, critical: Boolean, dir: Int, heavyHit: Boolean = false, affix: Int = 0) {
        if (e.dead) return
        var dmg = amount
        if (critical) dmg *= if (has("CRIT DIARY")) 2.8f else 2f
        val blocked = e.kind == Kind.BOUNCER && e.face == -dir && e.state != State.STUN && e.freeze <= 0f && !heavyHit
        if (blocked) {
            dmg *= .12f
            say("BLOCK", e.cx, e.y - 6, 0x9090C0)
            burst(e.cx - dir * 8, e.cy, 0xFFFFFF, 6, 80f, true)
        }
        val n = max(1, dmg.toInt())
        e.hp -= n
        e.flash = .12f
        say(if (critical) "$n!" else "$n", e.cx + rng.nextInt(-6, 7), e.y - 4, if (critical) 0xFFE040 else 0xFFFFFF, if (critical) 2 else 1)
        sound(if (critical) Snd.CRIT else Snd.HIT)
        freezeT = max(freezeT, if (critical) .075f else if (heavyHit) .055f else .032f)
        shake = max(shake, if (critical) 3.5f else if (heavyHit) 2.5f else 1f)
        for (i in 0 until (if (critical) 12 else 6)) {
            parts.add(Particle(e.cx, e.cy, dir * (30f + rng.nextFloat() * 130f), rng.nextFloat() * 160f - 110f, .35f,
                if (critical) 0xFFE040 else 0xFF4060, if (i % 3 == 0) 2 else 1, 300f, true))
        }
        if (recover > 0f) {
            val heal = min(recover, n * .22f)
            recover -= heal
            hp = min(maxHp, hp + heal)
        }
        if (affix == 4) hp = min(maxHp, hp + 1f)
        if (affix == 1 || (has("HOT SAUCE") && rng.nextFloat() < .25f)) e.burn = 2.5f
        if (has("PAPER CUTS") && rng.nextFloat() < .25f) e.bleed = 2.5f
        if ((affix == 6 && rng.nextFloat() < .3f) || (has("BRAIN FREEZE") && rng.nextFloat() < .12f)) {
            e.freeze = if (e.kind == Kind.BOSS) .5f else 1.6f
        }
        if (affix == 5) {
            val other = enemies.firstOrNull { it !== e && !it.dead && abs(it.cx - e.cx) < 70 && abs(it.cy - e.cy) < 40 }
            if (other != null) {
                zaps.add(Zap(e.cx, e.cy, other.cx, other.cy, 0xF0F060))
                hurtEnemy(other, amount * .4f, false, dir)
            }
        }
        if (e.hp <= 0) { kill(e); return }
        if (blocked) return
        if (e.kind == Kind.BOSS) return
        if (e.kind.heavy) {
            e.breach += n
            if (e.breach > e.maxHp * .4f) { e.breach = 0; e.state = State.STUN; e.t = 1.1f; say("STUNNED", e.cx, e.y - 14, 0x80E0FF) }
        } else {
            e.state = State.STUN
            e.t = if (heavyHit) .45f else .2f
            e.vx = dir * if (heavyHit) 150f else 70f
            if (heavyHit) e.vy = -120f
        }
    }

    private fun kill(e: Enemy) {
        kos++; save.kos++
        sound(Snd.KILL)
        shake = max(shake, 3f)
        val colors = intArrayOf(0xFF4060, 0x40F0D0, 0xFFD040)
        for (i in 0 until 22) {
            parts.add(Particle(e.cx, e.cy, rng.nextFloat() * 240f - 120f, rng.nextFloat() * -200f + 40f, .7f,
                colors[i % 3], 1 + i % 2, 420f))
        }
        dropAura(e.cx, e.cy, (e.kind.aura * (if (e.elite) 4 else 1) * (1f + save.heat * .25f)).toInt())
        if (has("LEECH BAND")) hp = min(maxHp, hp + 3f)
        if (has("ADRENALINE")) adrenaline = 3f
        if (has("DOMINO")) {
            burst(e.cx, e.cy, 0xFF8040, 20, 140f, true)
            for (o in enemies) if (o !== e && !o.dead && abs(o.cx - e.cx) < 45 && abs(o.cy - e.cy) < 35) hurtEnemy(o, 16f * power(), false, if (o.cx > e.cx) 1 else -1)
        }
        if (e.kind == Kind.BOSS) {
            save.bosses++
            slow = .9f; shake = 9f
            announce("${e.boss?.name ?: "BOSS"} IS DONE")
            blueprint()
            flasks = maxFlasks
            for (o in enemies) if (o !== e && !o.dead) o.hp = 0
            shots.removeAll { !it.friendly }
        } else if (e.elite && rng.nextFloat() < (if (mod == Mod.ELITE) .5f else .3f)) blueprint()
    }

    /** Permanently unlocks one random locked item. */
    private fun blueprint() {
        val locked = mutableListOf<String>()
        for (w in Content.weapons) if (!save.has(w.name, w.cost)) locked.add(w.name)
        for (s in Content.skills) if (!save.has(s.name, s.cost)) locked.add(s.name)
        for (k in Content.perks) if (!save.has(k.name, k.cost)) locked.add(k.name)
        if (locked.isEmpty()) { earned += 100; return }
        val name = locked.random(rng)
        save.owned.add(name)
        announce("BLUEPRINT FOUND: $name")
        sound(Snd.PICK)
    }

    fun dropAura(x: Float, y: Float, total: Int) {
        var left = total
        val piece = max(1, total / 8)
        while (left > 0) {
            val v = min(piece, left)
            left -= v
            orbs.add(Orb(x, y, rng.nextFloat() * 120f - 60f, rng.nextFloat() * -120f - 40f, v))
        }
    }

    /** Returns true if the hit landed. Rolling early into an attack counts as a perfect dodge. */
    fun hurtPlayer(amount: Float, fromDir: Int, ignoreRoll: Boolean = false, hazard: Boolean = false): Boolean {
        if (screen != Screen.PLAY) return false
        if (rollT > 0f && !ignoreRoll) {
            if (rollT > .14f && !perfectDone) {
                perfectDone = true; slow = .5f; rollCrit = 1.5f; save.perfects++
                say("PERFECT!", p.cx, p.y - 14, 0x40F0D0)
                sound(Snd.CRIT)
                skillCd -= 1.5f
            }
            return false
        }
        if (invuln > 0f) return false
        var dmg = amount
        if (!hazard) dmg *= (1f + depth * .08f + save.heat * .18f)
        if (mod == Mod.GLASS) dmg *= 1.5f
        if (has("THICK HOODIE")) dmg *= .8f
        hp -= dmg
        recover = if (hazard) 0f else dmg * .8f
        recoverDelay = 1.2f
        invuln = if (has("HEADBAND")) 1.4f else .8f
        hurtT = .22f
        drinkT = 0f
        if (fromDir != 0) { p.vx = fromDir * 140f; p.vy = -110f; swing = null }
        slamming = false
        shake = max(shake, 6f)
        freezeT = max(freezeT, .09f)
        sound(Snd.HURT)
        say("-${dmg.toInt()}", p.cx, p.y - 6, 0xFF5060)
        burst(p.cx, p.cy, 0xFF3050, 14, 110f, false)
        if (hp <= 0f) {
            if (has("SECOND WIND") && !revived) {
                revived = true; hp = maxHp * .5f; invuln = 2.5f
                announce("SECOND WIND")
            } else end(false)
        }
        return true
    }

    private fun updateShots(dt: Float) {
        for (i in 0 until shots.size) {
            if (i >= shots.size) break
            val s = shots[i]
            if (s.delay > 0f) { s.delay -= dt; continue }
            s.life -= dt; s.t += dt
            when (s.type) {
                ShotType.LOB, ShotType.BOMB, ShotType.BALL, ShotType.BOUNCE -> s.vy += 520f * dt
                ShotType.RAIN -> s.vy += 300f * dt
                ShotType.BOOMERANG -> {
                    s.vx -= (if (s.vx > 0 || s.t < .3f) sign(s.x - s.startX + .01f) else sign(s.x - p.cx)) * 700f * dt
                    s.vx = s.vx.coerceIn(-330f, 330f)
                    s.y += (p.y + 11 - s.y) * min(1f, dt * 3f)
                    if (s.t > .45f && abs(s.x - p.cx) < 9) s.life = 0f
                }
                else -> {}
            }
            val returning = s.type == ShotType.BOOMERANG && s.t > .42f
            if (returning && s.t < .42f + dt * 1.5f) s.hit.clear()
            s.x += s.vx * dt
            val solidX = level.tile((s.x / TILE).toInt(), (s.y / TILE).toInt()) == SOLID
            if (solidX) {
                when (s.type) {
                    ShotType.BALL, ShotType.BOUNCE -> { s.x -= s.vx * dt; s.vx = -s.vx; s.bounces--; s.hit.clear() }
                    ShotType.BOOMERANG -> {}
                    ShotType.BOMB -> explode(s)
                    else -> s.life = 0f
                }
            }
            s.y += s.vy * dt
            val under = level.tile((s.x / TILE).toInt(), (s.y / TILE).toInt())
            if ((under == SOLID || (under == PLAT && s.vy > 0f)) && s.type != ShotType.SHOCK && s.type != ShotType.BOOMERANG) {
                when (s.type) {
                    ShotType.BALL, ShotType.BOUNCE -> {
                        s.y -= s.vy * dt
                        s.vy = if (s.type == ShotType.BOUNCE) -260f else -abs(s.vy) * .85f
                        s.bounces--
                        s.hit.clear()
                    }
                    ShotType.BOMB -> explode(s)
                    else -> { s.life = 0f; burst(s.x, s.y - 2, s.color, 4, 50f, true) }
                }
            }
            if (s.type == ShotType.BALL && s.bounces < 0) s.life = 0f
            if (s.type == ShotType.BOUNCE && s.bounces < 0) s.life = 0f
            if (s.life <= 0f) continue
            if (s.friendly) {
                for (e in enemies) {
                    if (e.dead || e in s.hit || !e.overlaps(s.x - 4, s.y - 4, 8f, 8f)) continue
                    if (s.type == ShotType.BOMB) { explode(s); break }
                    val critical = when (s.crit) {
                        Crit.BOUNCED -> s.bounces < 3
                        Crit.FAR -> abs(s.x - s.startX) > 110f
                        Crit.RETURNING -> returning
                        else -> false
                    } || slow > 0f
                    s.hit.add(e)
                    hurtEnemy(e, s.dmg, critical, if (s.vx >= 0) 1 else -1, false, s.affix)
                    if (s.type == ShotType.PELLET || s.type == ShotType.ORB || s.type == ShotType.LOB || s.type == ShotType.RAIN) { s.life = 0f; break }
                }
                for (c in level.crates.toList()) if (s.x > c.x && s.x < c.x + 16 && s.y > c.y - 16 && s.y < c.y) smash(c)
            } else {
                val r = if (s.type == ShotType.SHOCK) 6f else 3f
                if (p.overlaps(s.x - r, s.y - r, r * 2, r * 2) && hurtPlayer(s.dmg, if (s.vx >= 0) 1 else -1)) {
                    if (s.type != ShotType.SHOCK && s.type != ShotType.BOUNCE) s.life = 0f
                }
            }
        }
        shots.removeAll { it.life <= 0f }
    }

    private fun explode(s: Shot) {
        if (s.life <= 0f) return
        s.life = 0f
        sound(Snd.BOOM)
        shake = max(shake, 5f)
        burst(s.x, s.y, 0xFF8040, 36, 170f, true)
        burst(s.x, s.y, 0xFFF0A0, 14, 90f, true)
        for (e in enemies) if (!e.dead && abs(e.cx - s.x) < 46 && abs(e.cy - s.y) < 40) {
            hurtEnemy(e, s.dmg, false, if (e.cx > s.x) 1 else -1, true)
        }
    }

    private fun updateWorld(dt: Float) {
        for (q in parts) { q.life -= dt; q.vy += q.gravity * dt; q.x += q.vx * dt; q.y += q.vy * dt }
        parts.removeAll { it.life <= 0f }
        while (parts.size > 500) parts.removeAt(0)
        for (f in floaters) { f.life -= dt; f.y -= dt * 28f }
        floaters.removeAll { it.life <= 0f }
        for (s in slashes) s.t += dt
        slashes.removeAll { it.t > .14f }
        for (z in zaps) z.t -= dt
        zaps.removeAll { it.t <= 0f }

        val reach = if (has("MAGNET")) 130f else 45f
        for (o in orbs) {
            o.t += dt
            val dx = p.cx - o.x
            val dy = p.cy - o.y
            val d = max(1f, hypot(dx, dy))
            if (o.t > .35f && (d < reach || o.t > 2.5f)) {
                o.vx = dx / d * 260f; o.vy = dy / d * 260f
            } else {
                o.vy += 400f * dt
                o.vx *= .98f
                if (level.tile((o.x / TILE).toInt(), ((o.y + 3) / TILE).toInt()) == SOLID && o.vy > 0) o.vy = -o.vy * .4f
            }
            o.x += o.vx * dt; o.y += o.vy * dt
        }
        val got = orbs.filter { it.t > .35f && abs(it.x - p.cx) < 9 && abs(it.y - p.cy) < 14 }
        if (got.isNotEmpty()) {
            var bonus = 1f + save.levels[3] * .1f
            if (has("AURA FARM")) bonus += .5f
            if (mod == Mod.RUSH || mod == Mod.BLACKOUT) bonus += .5f
            earned += max(1, (got.sumOf { it.value } * bonus).toInt())
            orbs.removeAll(got.toSet())
            if (got.size > 1 || rng.nextFloat() < .4f) sound(Snd.UI)
        }

        for (t in traps) {
            t.life -= dt
            val e = enemies.firstOrNull { !it.dead && abs(it.cx - t.x) < 14 && abs(it.y + it.h - t.y) < 10 }
            if (e != null) {
                t.life = 0f
                hurtEnemy(e, 18f * power() * (1 + depth * .16f), false, 1)
                if (!e.dead) { e.bleed = 4f; e.state = State.STUN; e.t = if (e.kind == Kind.BOSS) .5f else 1.6f }
            }
        }
        traps.removeAll { it.life <= 0f }

        if (turretT > 0f) {
            turretT -= dt
            turretTick -= dt
            if (turretTick <= 0f) {
                turretTick = .5f
                val e = enemies.filter { !it.dead && abs(it.cx - turretX) < 120 && abs(it.cy - turretY) < 80 }.minByOrNull { abs(it.cx - turretX) }
                if (e != null) {
                    zaps.add(Zap(turretX, turretY - 14, e.cx, e.cy, 0xC070FF))
                    hurtEnemy(e, 11f * power() * (1 + depth * .16f), false, if (e.cx > turretX) 1 else -1)
                }
            }
        }

        // The FOMO wall: a slow timer that hunts you. It never enters boss arenas or the last screen.
        val grace = if (mod == Mod.RUSH) 5f else 14f
        if (stageTime > grace) {
            var speed = 17f + depth * 1.2f + save.heat * 3.5f
            if (mod == Mod.RUSH) speed *= 1.8f
            wallX = max(wallX + speed * dt, p.x - 520f)
        }
        val limit = if (level.boss) level.arenaStart - 80f else level.exitX - 200f
        wallX = min(wallX, limit)
        if (p.x < wallX) {
            if (hurtPlayer(14f, 0, true, true)) p.x = min(wallX + 40f, level.exitX)
        }
    }

    private fun updateCamera(dt: Float) {
        val w = viewWidth
        val tx = (p.cx + face * 34f - w / 2f).coerceIn(0f, max(0f, level.pixelWidth - w))
        camX += (tx - camX) * min(1f, dt * 8f)
        val ty = (p.y - 118f).coerceIn(0f, (ROWS * TILE - VH).toFloat())
        camY += (ty - camY) * min(1f, dt * 6f)
    }

    var viewWidth = 432

    fun dust(x: Float, y: Float, n: Int) {
        for (i in 0 until n) parts.add(Particle(x + rng.nextInt(-5, 6), y - 1, rng.nextFloat() * 60f - 30f, -rng.nextFloat() * 30f, .3f, 0xA098B0, 1, 60f))
    }

    fun burst(x: Float, y: Float, color: Int, n: Int, speed: Float, glow: Boolean) {
        for (i in 0 until n) {
            val a = rng.nextFloat() * 6.2832f
            val v = speed * (.3f + rng.nextFloat() * .7f)
            parts.add(Particle(x, y, cos(a) * v, sin(a) * v, .25f + rng.nextFloat() * .35f, color, 1 + i % 2, 120f, glow))
        }
    }

    private fun cleared() {
        if (stageTime < 55f + depth * 4f) earned += 20 + depth * 3
        sound(Snd.PICK)
        if (depth == Content.STAGES - 1) {
            earned += 250 + save.heat * 150
            end(true)
            return
        }
        hp = min(maxHp, hp + maxHp * .2f)
        flasks = min(maxFlasks, flasks + 1)
        perkChoices = Content.perks.filter { save.has(it.name, it.cost) && (it.stacks || it.name !in perks) }.shuffled(rng).take(3)
        input.clear()
        screen = Screen.PERK
    }

    fun addPerk(k: Perk) {
        perks.add(k.name)
        when (k.name) {
            "PROTEIN" -> { maxHp += 25f; hp = min(maxHp, hp + 25f) }
            "WATER JUG" -> { maxFlasks++; flasks = maxFlasks; hp = maxHp }
            "SPARE FLASK" -> { maxFlasks += 2; flasks = maxFlasks }
        }
    }

    fun pickPerk(i: Int) {
        val k = perkChoices.getOrNull(i) ?: return
        addPerk(k)
        val others = Mod.values().filter { it != Mod.NONE }.shuffled(rng).take(2)
        routeChoices = listOf(Mod.NONE) + others
        screen = Screen.ROUTE
    }

    fun pickRoute(i: Int) {
        mod = routeChoices.getOrNull(i) ?: return
        depth++
        loadLevel()
    }

    fun end(win: Boolean) {
        won = win
        screen = Screen.OVER
        input.clear()
        save.aura += earned
        save.best = max(save.best, depth + 1)
        if (win) {
            save.wins++
            if (save.heat == save.maxHeat && save.maxHeat < Content.MAX_HEAT) save.maxHeat++
        }
        checkQuests()
    }

    fun checkQuests() {
        val notes = mutableListOf<String>()
        for (q in Quests.all) if (q.name !in save.claimed && q.progress(save) >= q.goal) {
            save.claimed.add(q.name)
            save.aura += q.reward
            notes.add("${q.name} +${q.reward} AURA")
        }
        questNotes = notes
    }
}
