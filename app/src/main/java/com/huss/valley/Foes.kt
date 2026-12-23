package com.huss.valley

import kotlin.math.*

object Physics {
    private fun solid(g: Game, x: Float, y: Float) = g.level.tile(floor(x / TILE).toInt(), floor(y / TILE).toInt()) == SOLID

    /** Axis-separated tile collision. Speeds stay well under one tile per step. */
    fun move(g: Game, a: Actor, dt: Float, dropThrough: Boolean) {
        a.wall = false
        var nx = a.x + a.vx * dt
        if (a.vx != 0f) {
            val edge = if (a.vx > 0) nx + a.w else nx
            var y = a.y + 1f
            while (true) {
                if (solid(g, edge, y)) {
                    nx = if (a.vx > 0) floor(edge / TILE) * TILE - a.w - .01f else (floor(edge / TILE) + 1) * TILE + .01f
                    a.wall = true
                    a.vx = 0f
                    break
                }
                if (y >= a.y + a.h - 1f) break
                y = min(a.y + a.h - 1f, y + TILE - 1f)
            }
        }
        a.x = nx.coerceIn(0f, g.level.pixelWidth - a.w)

        val oldBottom = a.y + a.h
        var ny = a.y + a.vy * dt
        a.ground = false
        val columns = mutableListOf(a.x + .5f)
        var x = a.x + TILE - 1f
        while (x < a.x + a.w - .5f) { columns.add(x); x += TILE - 1f }
        columns.add(a.x + a.w - .5f)
        if (a.vy >= 0f) {
            val bottom = ny + a.h
            val row = floor(bottom / TILE).toInt()
            val top = row * TILE.toFloat()
            for (cx in columns) {
                val t = g.level.tile(floor(cx / TILE).toInt(), row)
                if (t == SOLID && oldBottom <= top + 4f || t == PLAT && !dropThrough && oldBottom <= top + .5f) {
                    ny = top - a.h
                    a.vy = 0f
                    a.ground = true
                    break
                }
            }
        } else {
            for (cx in columns) if (solid(g, cx, ny)) {
                ny = (floor(ny / TILE) + 1) * TILE
                a.vy = 0f
                break
            }
        }
        a.y = ny
    }
}

object Foes {
    fun pool(biome: Int): List<Kind> = when (biome) {
        0 -> listOf(Kind.DOOMSCROLLER, Kind.DOOMSCROLLER, Kind.BURGER, Kind.NOTIF)
        1 -> listOf(Kind.BURGER, Kind.HATER, Kind.HYPE, Kind.DOOMSCROLLER, Kind.BOUNCER)
        2 -> listOf(Kind.NOTIF, Kind.HATER, Kind.GHOSTER, Kind.DOOMSCROLLER, Kind.GYMBRO)
        3 -> listOf(Kind.GYMBRO, Kind.BOUNCER, Kind.HYPE, Kind.SPEAKER, Kind.HATER)
        else -> listOf(Kind.GHOSTER, Kind.SPEAKER, Kind.HYPE, Kind.NOTIF, Kind.GYMBRO, Kind.BOUNCER)
    }

    private fun scale(g: Game) = (1f + g.depth * .2f) * (1f + g.save.heat * .3f)

    fun make(g: Game, kind: Kind, x: Float, floorY: Float, elite: Boolean): Enemy {
        val big = kind == Kind.GYMBRO || kind == Kind.BOUNCER
        var w = if (big) 16f else 12f
        var h = if (big) 30f else if (kind == Kind.BURGER) 15f else if (kind == Kind.NOTIF) 12f else 24f
        if (elite) { w *= 1.3f; h *= 1.3f }
        val e = Enemy(kind, x, floorY - h, w, h)
        e.maxHp = (kind.hp * scale(g) * (if (elite) 2.6f else 1f)).toInt()
        e.hp = e.maxHp
        e.elite = elite
        e.t = g.rng.nextFloat()
        return e
    }

    fun makeBoss(g: Game, x: Float, floorY: Float): Enemy {
        val def = Content.bosses[(g.depth / 2) % Content.bosses.size]
        val e = Enemy(Kind.BOSS, x, floorY - 46f, 24f, 46f)
        e.maxHp = (def.hp * (1f + g.save.heat * .3f)).toInt()
        e.hp = e.maxHp
        e.boss = def
        e.t = 1.5f
        return e
    }

    private fun toPlayer(g: Game, e: Enemy) = if (g.p.cx < e.cx) -1 else 1

    /** True if there is something to stand on just ahead. */
    private fun footing(g: Game, e: Enemy, dir: Int): Boolean {
        val x = if (dir > 0) e.x + e.w + 3 else e.x - 3
        val t = g.level.tile((x / TILE).toInt(), ((e.y + e.h + 3) / TILE).toInt())
        return t == SOLID || t == PLAT
    }

    fun update(g: Game, e: Enemy, dt: Float) {
        e.flash -= dt
        val dx = g.p.cx - e.cx
        val dy = g.p.cy - e.cy
        if (abs(dx) > g.viewWidth * .8f && e.state == State.IDLE) return
        if (e.burn > 0f || e.bleed > 0f) {
            e.tick -= dt
            if (e.tick <= 0f) {
                e.tick = .4f
                val n = (if (e.burn > 0f) 4 else 0) + (if (e.bleed > 0f) 3 else 0) + g.depth / 2
                e.hp -= n
                g.say("$n", e.cx + 6, e.y, if (e.burn > 0f) 0xFF8030 else 0xD03050)
                if (e.hp <= 0) { e.hp = 1; g.hurtEnemy(e, 5f, false, 1); return }
            }
            e.burn -= dt
            e.bleed -= dt
        }
        if (e.freeze > 0f) {
            e.freeze -= dt
            fall(g, e, dt)
            e.vx = 0f
            return
        }
        if (e.kind == Kind.BOSS) { boss(g, e, dt); return }
        e.t -= dt
        val dir = toPlayer(g, e)
        val sees = abs(dx) < 190f && abs(dy) < 80f

        when (e.state) {
            State.STUN -> {
                if (e.ground) e.vx *= .85f
                if (e.t <= 0f) { e.state = State.CHASE; e.t = .15f }
            }
            State.IDLE -> {
                e.vx = 0f
                if (sees) { e.state = State.CHASE; e.t = .3f }
            }
            State.CHASE -> {
                e.face = dir
                var move = dir * e.kind.speed * (if (e.elite) 1.25f else 1f)
                if (e.kind == Kind.HATER && abs(dx) < 80f) move = -move
                else if (e.kind != Kind.HYPE && e.kind != Kind.BOUNCER && e.kind != Kind.DOOMSCROLLER && abs(dx) < e.kind.range * .6f) move = 0f
                if (e.kind == Kind.DOOMSCROLLER && abs(dx) < 14f) move = 0f
                e.vx = if (e.kind == Kind.SPEAKER) 0f else move
                if (e.kind == Kind.NOTIF) {
                    e.vx = dir * e.kind.speed
                    e.vy = ((g.p.y - 30f - e.y) * 1.2f).coerceIn(-50f, 50f) + sin(g.time * 4 + e.x * .1f) * 18f
                }
                val reachY = if (e.kind.range > 60f) 70f else 28f
                val close = abs(dx) < e.kind.range && abs(dy) < reachY
                if (e.t <= 0f && close) { e.state = State.WIND; e.t = e.kind.wind * (if (e.elite) .8f else 1f); e.struck = false }
                if (!sees && abs(dx) > 260f) e.state = State.IDLE
            }
            State.WIND -> {
                e.vx = 0f
                if (e.kind == Kind.NOTIF) e.vy = -12f
                if (e.kind == Kind.GHOSTER && e.t < .2f && !e.struck) {
                    // Blink behind the player.
                    g.burst(e.cx, e.cy, 0xB0B0FF, 12, 50f, true)
                    val tx = g.p.cx - g.face * 20f - e.w / 2
                    if (g.level.tile(((tx + e.w / 2) / TILE).toInt(), ((g.p.y + 8) / TILE).toInt()) != SOLID) {
                        e.x = tx; e.y = g.p.y + g.p.h - e.h
                    }
                    e.face = toPlayer(g, e)
                    e.struck = true
                }
                if (e.t <= 0f) {
                    e.state = State.ACT; e.t = e.kind.act; e.struck = false
                    release(g, e)
                }
            }
            State.ACT -> {
                act(g, e)
                if (e.t <= 0f) {
                    if (e.kind == Kind.HYPE) return
                    e.state = State.REC; e.t = e.kind.rec * (if (e.elite) .75f else 1f); e.vx = 0f
                }
            }
            State.REC -> {
                if (e.kind == Kind.NOTIF) e.vy = -40f
                if (e.ground) e.vx *= .8f
                if (e.t <= 0f) { e.state = State.CHASE; e.t = .25f }
            }
        }

        if (e.kind == Kind.NOTIF) {
            if (e.state == State.STUN) { e.vx *= .9f; e.vy *= .9f }
            e.x = (e.x + e.vx * dt).coerceIn(0f, g.level.pixelWidth - e.w)
            e.y = (e.y + e.vy * dt).coerceIn(20f, FLOOR * TILE - e.h - 2f)
            e.ground = false
        } else {
            val free = e.state == State.STUN || e.kind == Kind.BURGER
            if (!free && e.ground && e.vx != 0f && !footing(g, e, if (e.vx > 0) 1 else -1)) e.vx = 0f
            fall(g, e, dt)
        }
        e.walk += abs(e.vx) * dt
        if (e.y > ROWS * TILE + 20) e.hp = 0
    }

    private fun fall(g: Game, e: Enemy, dt: Float) {
        if (e.kind == Kind.NOTIF) return
        e.vy = min(340f, e.vy + g.gravity * dt)
        Physics.move(g, e, dt, false)
    }

    /** Fires the one-off effect at the start of an attack. */
    private fun release(g: Game, e: Enemy) {
        val dir = e.face
        when (e.kind) {
            Kind.BURGER -> { e.vy = -250f; e.vx = dir * 110f; e.ground = false }
            Kind.NOTIF -> {
                val dx = g.p.cx - e.cx
                val dy = g.p.cy - e.cy
                val d = max(1f, hypot(dx, dy))
                e.vx = dx / d * 190f; e.vy = dy / d * 190f
            }
            Kind.HATER -> {
                val flight = .75f
                val vx = ((g.p.cx - e.cx) / flight).coerceIn(-220f, 220f)
                val vy = (g.p.cy - (e.y + 6) - 260f * flight * flight) / flight
                g.newShots.add(Shot(e.cx, e.y + 6, vx, vy, ShotType.LOB, false, e.kind.dmg.toFloat(), 0x70E080))
            }
            Kind.SPEAKER -> {
                g.sound(Snd.BOOM)
                for (i in 0 until 8) {
                    val a = i * .7854f + if (e.elite) .39f else 0f
                    g.newShots.add(Shot(e.cx, e.cy, cos(a) * 85f, sin(a) * 85f, ShotType.ORB, false, e.kind.dmg.toFloat(), 0xC070FF))
                }
            }
            Kind.HYPE -> {
                g.sound(Snd.BOOM)
                g.shake = max(g.shake, 5f)
                g.burst(e.cx, e.cy, 0xFF8040, 40, 160f, true)
                if (abs(g.p.cx - e.cx) < 40 && abs(g.p.cy - e.cy) < 36) g.hurtPlayer(e.kind.dmg.toFloat(), toPlayer(g, e))
                e.hp = 0
            }
            else -> {}
        }
    }

    private fun act(g: Game, e: Enemy) {
        val dir = e.face
        val dmg = e.kind.dmg * (if (e.elite) 1.3f else 1f)
        when (e.kind) {
            Kind.DOOMSCROLLER, Kind.GHOSTER, Kind.BOUNCER -> {
                e.vx = dir * 70f
                val reach = e.w + 14f
                val x = if (dir > 0) e.x else e.x + e.w - reach
                if (!e.struck && g.p.overlaps(x, e.y, reach, e.h)) e.struck = g.hurtPlayer(dmg, dir)
            }
            Kind.GYMBRO -> {
                e.vx = dir * 210f
                if (!e.struck && e.overlaps(g.p.x, g.p.y, g.p.w, g.p.h)) e.struck = g.hurtPlayer(dmg, dir)
                if (g.rng.nextFloat() < .4f) g.dust(e.cx, e.y + e.h, 1)
                if (e.wall) { e.state = State.STUN; e.t = 1f }
            }
            Kind.BURGER, Kind.NOTIF -> {
                if (!e.struck && e.overlaps(g.p.x, g.p.y, g.p.w, g.p.h)) e.struck = g.hurtPlayer(dmg, dir)
            }
            else -> {}
        }
    }

    private fun boss(g: Game, e: Enemy, dt: Float) {
        val def = e.boss ?: return
        val dx = g.p.cx - e.cx
        if (!g.bossSeen) {
            if (g.p.cx > g.level.arenaStart + 48f) {
                g.bossSeen = true
                g.announce(def.name)
                g.sound(Snd.BOSS)
                g.shake = 5f
                e.t = 1.4f
                e.state = State.IDLE
            }
            fall(g, e, dt)
            return
        }
        e.t -= dt
        val rage = e.hp < e.maxHp / 2
        val dir = toPlayer(g, e)
        val dmg = e.kind.dmg.toFloat()
        when (e.state) {
            State.IDLE, State.CHASE, State.STUN -> {
                e.face = dir
                e.vx = if (abs(dx) > 60f) dir * e.kind.speed else 0f
                if (e.t <= 0f) {
                    var next = def.patterns.random(g.rng)
                    if (next == e.pattern) next = def.patterns.random(g.rng)
                    e.pattern = next
                    e.state = State.WIND
                    e.t = e.kind.wind * (if (rage) .7f else 1f)
                }
            }
            State.WIND -> {
                e.vx = 0f
                if (e.t <= 0f) {
                    e.state = State.ACT
                    e.struck = false
                    e.volleys = if (rage) 4 else 3
                    e.t = 0f
                    startPattern(g, e, def)
                }
            }
            State.ACT -> pattern(g, e, def, dt)
            State.REC -> {
                e.vx *= .8f
                if (e.t <= 0f) { e.state = State.CHASE; e.t = if (rage) .35f else .8f }
            }
        }
        fall(g, e, dt)
        e.x = e.x.coerceIn(g.level.arenaStart + 20f, g.level.pixelWidth - e.w - 20f)
        e.walk += abs(e.vx) * dt
        if (e.overlaps(g.p.x, g.p.y, g.p.w, g.p.h)) {
            val heavy = e.state == State.ACT && (e.pattern == Pattern.CHARGE || e.pattern == Pattern.LEAP)
            if (heavy) g.hurtPlayer(dmg, dir)
        }
    }

    private fun recoverBoss(e: Enemy, time: Float) { e.state = State.REC; e.t = time }

    private fun shockwaves(g: Game, e: Enemy, def: BossDef) {
        for (d in intArrayOf(-1, 1)) {
            g.newShots.add(Shot(e.cx + d * 10, e.y + e.h - 8, d * 150f, 0f, ShotType.SHOCK, false, 14f, def.shot).also { it.life = 1.4f })
        }
        g.shake = max(g.shake, 6f)
        g.sound(Snd.BOOM)
        g.dust(e.cx, e.y + e.h, 16)
    }

    private fun startPattern(g: Game, e: Enemy, def: BossDef) {
        when (e.pattern) {
            Pattern.LEAP -> { e.vy = -380f; e.vx = ((g.p.cx - e.cx) / .8f).coerceIn(-260f, 260f); e.ground = false; e.t = 2f }
            Pattern.CHARGE -> { e.face = toPlayer(g, e); e.t = 1f }
            Pattern.SUMMON -> {
                val alive = g.enemies.count { !it.dead }
                if (alive < 4) for (side in intArrayOf(-1, 1)) {
                    val x = (g.p.cx + side * 80f).coerceIn(g.level.arenaStart + 30f, g.level.pixelWidth - 40f)
                    val kind = pool(g.depth / 2).random(g.rng)
                    val m = make(g, kind, x, FLOOR * TILE.toFloat(), false)
                    m.state = State.CHASE
                    m.t = .8f
                    g.pending.add(m)
                    g.burst(x, FLOOR * TILE - 12f, def.shot, 16, 80f, true)
                }
                recoverBoss(e, .8f)
            }
            else -> {}
        }
    }

    private fun pattern(g: Game, e: Enemy, def: BossDef, dt: Float) {
        val rage = e.hp < e.maxHp / 2
        when (e.pattern) {
            Pattern.LEAP -> {
                if (e.ground && e.t < 1.8f) { e.vx = 0f; shockwaves(g, e, def); recoverBoss(e, .7f) }
                else if (e.t <= 0f) recoverBoss(e, .5f)
            }
            Pattern.CHARGE -> {
                e.vx = e.face * (if (rage) 270f else 220f)
                if (g.rng.nextFloat() < .5f) g.dust(e.cx, e.y + e.h, 1)
                if (e.t <= 0f || e.wall) { g.shake = max(g.shake, 4f); recoverBoss(e, if (e.wall) 1f else .6f) }
            }
            Pattern.VOLLEY -> {
                if (e.t <= 0f) {
                    for (i in -2..2) {
                        val flight = .9f
                        val vx = (g.p.cx - e.cx + i * 34f) / flight
                        val vy = (g.p.cy - (e.y + 10) - 260f * flight * flight) / flight
                        g.newShots.add(Shot(e.cx, e.y + 10, vx, vy, ShotType.LOB, false, 12f, def.shot))
                    }
                    e.volleys -= 2
                    e.t = .5f
                    if (e.volleys <= 0) recoverBoss(e, .8f)
                }
            }
            Pattern.RING -> {
                if (e.t <= 0f) {
                    for (i in 0 until 12) {
                        val a = i * .5236f + e.volleys * .26f
                        g.newShots.add(Shot(e.cx, e.y + 16, cos(a) * 100f, sin(a) * 100f, ShotType.ORB, false, 11f, def.shot).also { it.life = 3f })
                    }
                    g.sound(Snd.BOOM)
                    e.volleys--
                    e.t = .55f
                    if (e.volleys <= 0) recoverBoss(e, 1f)
                }
            }
            Pattern.RAIN -> {
                for (i in 0 until (if (rage) 10 else 7)) {
                    val x = if (i == 0) g.p.cx else g.p.cx + g.rng.nextInt(-160, 161)
                    val s = Shot(x.coerceIn(g.level.arenaStart + 20f, g.level.pixelWidth - 20f), 46f, 0f, 60f, ShotType.RAIN, false, 13f, def.shot)
                    s.delay = .8f + i * .12f
                    g.newShots.add(s)
                }
                recoverBoss(e, 1.4f)
            }
            Pattern.BOUNCE -> {
                if (e.t <= 0f) {
                    val s = Shot(e.cx, e.y + 8, toPlayer(g, e) * (90f + e.volleys * 30f), -120f, ShotType.BOUNCE, false, 12f, def.shot)
                    s.bounces = 5
                    s.life = 5f
                    g.newShots.add(s)
                    e.volleys--
                    e.t = .4f
                    if (e.volleys <= 0) recoverBoss(e, .9f)
                }
            }
            Pattern.WAVE -> {
                if (e.t <= 0f) {
                    shockwaves(g, e, def)
                    e.volleys--
                    e.t = .65f
                    if (e.volleys <= 0) recoverBoss(e, .9f)
                }
            }
            Pattern.SUMMON -> recoverBoss(e, .5f)
        }
    }
}
