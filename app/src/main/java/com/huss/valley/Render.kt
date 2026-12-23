package com.huss.valley

import kotlin.math.*

/** Draws the world. Holds only visual state (sprite buffers and the scarf). */
class Render {
    private val small = Sprite(64)
    private val mid = Sprite(96)
    private val big = Sprite(128)
    private val scarfX = FloatArray(8)
    private val scarfY = FloatArray(8)

    fun world(g: Gfx, game: Game) {
        val sx = if (game.shake > 0f) (sin(game.time * 91f) * game.shake).toInt() else 0
        val sy = if (game.shake > 0f) (cos(game.time * 77f) * game.shake * .6f).toInt() else 0
        val cx = game.camX.toInt() + sx
        val cy = game.camY.toInt() + sy
        background(g, game, cx, cy)
        tiles(g, game, cx, cy)
        props(g, game, cx, cy)
        for (e in game.enemies) if (e.cx - cx > -80 && e.cx - cx < g.w + 80) enemy(g, game, e, cx, cy)
        player(g, game, cx, cy)
        effects(g, game, cx, cy)
        if (game.mod == Mod.BLACKOUT) darkness(g, game, cx, cy)
        wall(g, game, cx)
        vignette(g)
        for (f in game.floaters) g.center(f.text, (f.x - cx).toInt(), (f.y - cy).toInt(), f.color, f.scale)
    }

    fun background(g: Gfx, game: Game, cx: Int, cy: Int) {
        val index = (game.depth / 2) % Content.biomes.size
        val b = Content.biomes[index]
        val t = game.time
        for (y in 0 until VH) g.rect(0, y, g.w, 1, mix(b.skyTop, b.skyLow, y / 170f))
        for (i in 0 until 40) {
            val h = hash(i)
            if ((h + (t * 2).toInt()) % 7 != 0) g.blend(h % g.w, (h / 977) % 90, 0xFFFFFF, .5f)
        }
        val mx = g.w - 80
        g.glow(mx.toFloat(), 44f, 46f, b.light, .35f)
        g.disc(mx.toFloat(), 44f, 14f, mix(b.light, 0xFFFFFF, .6f))
        g.disc(mx - 5f, 40f, 12f, mix(b.skyTop, b.skyLow, .25f))

        // Far skyline.
        var shift = (cx * .2f).toInt()
        for (i in shift / 40 - 1..(shift + g.w) / 40 + 1) {
            val h = hash(i + index * 1000)
            val x = i * 40 - shift
            val top = 72 + h % 56 - cy / 4
            g.rect(x, top, 34, VH - top, b.far)
            if (index == 0) for (k in 0 until 10) g.rect(x + k, top - k, 34 - k * 2, 1, b.far)
            else g.rect(x + 8 + h % 12, top - 8, 3, 8, b.far)
            for (k in 0 until 4) if (hash(h + k) % 3 == 0) g.rect(x + 5 + (k % 2) * 16, top + 8 + (k / 2) * 14, 4, 5, mix(b.far, b.light, .55f))
        }
        // Mid layer, different in each district.
        shift = (cx * .45f).toInt()
        for (i in shift / 56 - 1..(shift + g.w) / 56 + 1) {
            val h = hash(i * 7 + index)
            val x = i * 56 - shift
            val base = 196 - cy / 2
            when (index) {
                0 -> {
                    g.rect(x + 20, base - 30, 5, 40, b.near)
                    g.disc(x + 22f, base - 40f - h % 14, 15f + h % 6, b.near)
                    g.disc(x + 34f, base - 30f, 11f, b.near)
                }
                1 -> {
                    g.rect(x, base - 62 - h % 20, 46, 90, b.near)
                    val neon = if (h % 2 == 0) 0xFF5080 else 0x40E0FF
                    if (h % 3 != 0 && (h + (t * 3).toInt()) % 11 != 0) {
                        g.rect(x + 8, base - 48, 30, 9, neon)
                        g.glow(x + 23f, base - 44f, 26f, neon, .25f)
                    }
                }
                2 -> {
                    for (k in 0 until 56 step 7) g.line(x + k.toFloat(), base - 50f, x + k + 14f, base.toFloat(), b.near)
                    g.rect(x, base - 52, 56, 3, b.near)
                    if (h % 3 == 0) {
                        g.rect(x + 26, base - 96, 3, 96, b.near)
                        g.glow(x + 27f, base - 96f, 30f, b.light, .4f)
                    }
                }
                3 -> {
                    g.rect(x + 4, 0, 12, VH, b.near)
                    for (k in 0 until 40 + h % 40 step 6) g.rect(x + 36 + (k / 6) % 2, k, 3, 4, b.near)
                    g.disc(x + 37f, 48f + h % 40, 8f, b.near)
                }
                else -> {
                    val bounce = (sin(t * 6 + i) * 3).toInt()
                    for (k in 0..3) g.disc(x + k * 14f, base - 14f - hash(h + k) % 12 + bounce * (k % 2), 8f, b.near)
                    g.rect(x, base - 12, 56, 40, b.near)
                }
            }
        }
        if (index == 4) for (k in 0..3) {
            val x = g.w * (k + .5f) / 4
            val sway = sin(t * 1.3f + k * 2) * 60
            val col = if (k % 2 == 0) 0xFF40E0 else 0x40F0FF
            var y = 0
            while (y < 170) { g.glow(x + sway * y / 170f, y.toFloat(), 5f + y * .08f, col, .09f); y += 10 }
        }
        // Drifting motes.
        for (i in 0 until 24) {
            val h = hash(i + 99)
            val x = Math.floorMod((h % 700 + t * (6 + h % 9) - cx * .7f).toInt(), g.w)
            val y = Math.floorMod((h / 701 % 200 + sin(t + i) * 6 + if (index == 1) t * 14 else -t * 5).toInt(), 190)
            g.blend(x, y, b.light, .6f)
        }
    }

    private fun tiles(g: Gfx, game: Game, cx: Int, cy: Int) {
        val l = game.level
        val b = game.biome
        for (tx in cx / TILE - 1..(cx + g.w) / TILE + 1) for (ty in 0 until ROWS) {
            if (tx < 0 || tx >= l.width) continue
            val x = tx * TILE - cx
            val y = ty * TILE - cy
            val h = hash(tx * 31 + ty * 977)
            when (l.tile(tx, ty)) {
                SOLID -> {
                    val open = l.tile(tx, ty - 1) != SOLID
                    g.rect(x, y, TILE, TILE, if (open) b.ground else shade(b.ground, .8f))
                    g.rect(x + h % 8, y + 5 + h % 7, 6, 3, b.detail)
                    g.rect(x, y + 15, TILE, 1, shade(b.ground, .6f))
                    g.rect(x + (ty % 2) * 8, y, 1, TILE, shade(b.ground, .72f))
                    if (l.tile(tx - 1, ty) != SOLID) g.rect(x, y, 2, TILE, shade(b.ground, 1.35f))
                    if (l.tile(tx + 1, ty) != SOLID) g.rect(x + 14, y, 2, TILE, shade(b.ground, .55f))
                    if (open) {
                        g.rect(x, y, TILE, 3, b.edge)
                        g.rect(x, y, TILE, 1, shade(b.edge, 1.4f))
                        for (k in 0 until 4) {
                            val j = hash(h + k)
                            g.rect(x + k * 4 + j % 3, y + 3, 2, 1 + j % 3, shade(b.edge, .75f))
                            if (j % 5 == 0) g.rect(x + k * 4 + 1, y - 2, 1, 2, b.edge)
                        }
                    }
                }
                PLAT -> {
                    g.rect(x, y, TILE, 5, shade(b.edge, .7f))
                    g.rect(x, y, TILE, 1, shade(b.edge, 1.3f))
                    g.rect(x + 2, y + 5, 2, 3, b.detail)
                    g.rect(x + 7, y + 1, 1, 3, shade(b.edge, .45f))
                }
                SPIKE -> for (k in 0 until 4) for (j in 0 until 9) {
                    g.rect(x + k * 4 + j / 5, y + 7 + j, max(1, j / 3 + 1), 1, if (j < 2) 0xFFFFFF else 0xA8A0C0)
                }
                PAD -> {
                    g.rect(x + 1, y + 11, 14, 5, 0x282038)
                    g.rect(x + 2, y + 8, 12, 3, 0x40F0D0)
                    g.glow(x + 8f, y + 9f, 14f, 0x40F0D0, .4f + sin(game.time * 5) * .15f)
                }
            }
        }
    }

    private fun props(g: Gfx, game: Game, cx: Int, cy: Int) {
        val l = game.level
        for (lamp in l.lamps) {
            val x = (lamp.x - cx).toInt()
            val y = (lamp.y - cy).toInt()
            if (x < -60 || x > g.w + 60) continue
            g.rect(x - 1, y - 30, 2, 38, 0x181424)
            g.rect(x - 4, y - 34, 8, 6, game.biome.light)
            g.glow(x.toFloat(), y - 31f, 48f, game.biome.light, .4f)
        }
        for (c in l.crates) {
            val x = (c.x - cx).toInt()
            val y = (c.y - cy).toInt() - 16
            g.rect(x, y, 16, 16, 0x3C2414)
            g.rect(x + 1, y + 1, 14, 14, 0x9A6434)
            g.line(x + 2f, y + 2f, x + 13f, y + 13f, 0x5C3A1C)
            g.line(x + 13f, y + 2f, x + 2f, y + 13f, 0x5C3A1C)
        }
        for (c in l.chests) {
            val x = (c.x - cx).toInt()
            val y = (c.y - cy).toInt()
            g.glow(x + 8f, y - 8f, 24f, 0xFFD040, .35f)
            g.rect(x, y - 11, 16, 11, 0x301810)
            g.rect(x + 1, y - 10, 14, 4, 0xD09030)
            g.rect(x + 1, y - 5, 14, 4, 0x8A4C24)
            g.rect(x + 6, y - 8, 4, 4, 0xFFF0A0)
        }
        for (item in game.loot) {
            val x = (item.x - cx).toInt()
            val y = (item.y - cy).toInt() - 12 + (sin(game.time * 3) * 2).toInt()
            val color = if (item.skill >= 0) Content.skills[item.skill].color else Affix.colors[item.affix]
            g.glow(x.toFloat(), y.toFloat(), 20f, color, .5f)
            g.disc(x.toFloat(), y.toFloat(), 5f, shade(color, .5f))
            g.disc(x.toFloat(), y.toFloat(), 3f, color)
            if (game.nearbyLoot() === item) {
                val name = if (item.skill >= 0) Content.skills[item.skill].name
                    else "${Affix.names[item.affix]} ${Content.weapons[item.weapon].name} LV${item.level}".trim()
                g.center(name, x, y - 24, color)
                val note = if (item.skill >= 0) Content.skills[item.skill].desc else Content.weapons[item.weapon].crit.text
                g.center(note, x, y - 16, 0xC0B8D8)
            }
        }
        if (!l.boss || game.exitOpen) {
            val x = (l.exitX - cx).toInt()
            val y = FLOOR * TILE - cy
            g.rect(x - 2, y - 40, 24, 40, 0x100818)
            g.rect(x, y - 38, 20, 38, 0x5030A0)
            for (k in 0..5) g.rect(x + 2, y - 36 + ((k * 7 + (game.time * 16).toInt()) % 34), 16, 1, 0x80F0FF)
            g.glow(x + 10f, y - 20f, 42f, 0x60C0FF, .4f)
            g.center("EXIT", x + 10, y - 48, 0x80F0FF)
        }
        for (t in game.traps) {
            val x = (t.x - cx).toInt()
            val y = (t.y - cy).toInt()
            g.rect(x - 8, y - 2, 16, 2, 0x60C0FF)
            g.rect(x - 3, y - 9, 6, 7, 0xF0C030)
        }
        if (game.turretT > 0f) {
            val x = (game.turretX - cx).toInt()
            val y = (game.turretY - cy).toInt()
            g.rect(x - 8, y - 12, 16, 12, 0x382050)
            g.disc(x - 3f, y - 6f, 3f, 0xC070FF)
            g.disc(x + 4f, y - 6f, 3f, 0xC070FF)
            g.glow(x.toFloat(), y - 8f, 20f, 0xC070FF, .3f)
        }
    }

    private fun ease(t: Float): Float {
        val u = t.coerceIn(0f, 1f)
        return u * u * (3 - 2 * u)
    }

    private fun runPose(phase: Float): Pose {
        val f = ((phase % 6f) + 6f) % 6f
        val i = f.toInt() % 6
        return Poses.run[i].to(Poses.run[(i + 1) % 6], f - i)
    }

    private fun heroPose(game: Game): Pose {
        val s = game.swing
        if (game.hurtT > 0f) return Poses.hurt
        if (game.rollT > 0f) return Poses.roll.to(Poses.slam, (sin(game.rollT * 40f) + 1) / 2)
        if (game.slamming) return Poses.slam
        if (game.drinkT > 0f) return Poses.idle.to(Poses.drink, (.65f - game.drinkT) * 6f)
        if (s != null) {
            var rate = game.melee.speed
            if (game.meleeAffix == 3) rate *= .8f
            if (game.hype > 0f) rate *= .55f
            if (game.adrenaline > 0f) rate *= .8f
            val wind = s.wind * rate
            val act = s.act * rate
            val t = game.swingT
            val step = game.combo % 3
            val style = game.melee.style
            val target = if ((style == Style.SPEAR && step != 2) || (style == Style.DAGGER && step == 0)) Poses.stab else Poses.hit[step]
            return if (t < wind) Poses.idle.to(Poses.wind[step], ease(t / wind))
            else if (t < wind + act) Poses.wind[step].to(target, (t - wind) / act * 1.8f)
            else target.to(Poses.idle, ease(((t - wind - act) / (s.rec * rate) - .4f) * 1.7f))
        }
        if (game.shootT > 0f) return Poses.throwIt
        if (!game.p.ground) return Poses.jump.to(Poses.fall, (game.p.vy + 120f) / 260f)
        if (abs(game.p.vx) > 25f) return runPose(game.runT * 11f)
        return Poses.idle.to(Poses.idle2, (sin(game.time * 3f) + 1) / 2)
    }

    private fun player(g: Gfx, game: Game, cx: Int, cy: Int) {
        val p = game.p
        val outfit = game.outfit()
        val anchorX = p.cx - game.face * 1f
        val anchorY = p.y + if (game.rollT > 0f) 16f else 4f
        if (abs(scarfX[0] - anchorX) > 60f) { scarfX.fill(anchorX); scarfY.fill(anchorY) }
        scarfX[0] = anchorX
        scarfY[0] = anchorY
        for (i in 1 until scarfX.size) {
            scarfX[i] += -game.face * .9f + sin(game.time * 9f + i) * .35f
            scarfY[i] += .55f
            val dx = scarfX[i] - scarfX[i - 1]
            val dy = scarfY[i] - scarfY[i - 1]
            val d = hypot(dx, dy)
            if (d > 3f) {
                scarfX[i] = scarfX[i - 1] + dx / d * 3f
                scarfY[i] = scarfY[i - 1] + dy / d * 3f
            }
        }
        for (i in 1 until scarfX.size) {
            g.disc(scarfX[i] - cx, scarfY[i] - cy, 2.6f - i * .24f, shade(outfit.scarf, 1.1f - i * .06f))
        }
        val shooting = game.shootT > 0f && game.swing == null
        val art = if (game.drinkT > 0f) WeaponArt.BOTTLE else if (shooting) game.ranged.art else game.melee.art
        val look = Look(outfit.body, 0x342F56, 0xE8B48C, Hat.HOOD, outfit.body, outfit.eyes)
        Rig.humanoid(small, look, heroPose(game), art)
        val fx = p.cx.toInt() - cx
        val fy = (p.y + p.h).toInt() - cy
        val blink = game.invuln > 0f && game.rollT <= 0f && (game.time * 18).toInt() % 2 == 0
        val tint = if (game.hurtT > 0f) 0xFF4060 else if (game.rollT > 0f || game.slow > 0f) 0x40F0D0
            else if (game.hype > 0f) 0xFF50A0 else -1
        small.blit(g, fx, fy, game.face < 0, tint, .55f, if (blink) .45f else 1f)
        g.glow(fx.toFloat(), fy - 18f, 26f, outfit.eyes, .09f)
    }

    private fun looks(kind: Kind): Pair<Look, WeaponArt> = when (kind) {
        Kind.DOOMSCROLLER -> Look(0x68688C, 0x302C44, 0x9AB894, Hat.HOOD, 0x585478, 0x80E0FF) to WeaponArt.PHONE
        Kind.HATER -> Look(0x94304C, 0x282838, 0xD0A080, Hat.SPIKES, 0x50D050, 0xFF3030) to WeaponArt.BOTTLE
        Kind.GYMBRO -> Look(0xD04048, 0x303048, 0xD8986C, Hat.CAP, 0xF0F0F0, 0x200810, 1.6f) to WeaponArt.PLATE
        Kind.BOUNCER -> Look(0x2C2C38, 0x20202A, 0xA87058, Hat.BALD, 0x181010, 0xFFFFFF, 1.45f) to WeaponArt.SHIELD
        Kind.HYPE -> Look(0xF08030, 0x403060, 0xE8B890, Hat.SPIKES, 0xFFE040, 0x200810) to WeaponArt.NONE
        else -> Look(0xA8B0E0, 0x7078B0, 0xC8D0F0, Hat.HOOD, 0x9098D0, 0xFF4080) to WeaponArt.DAGGER
    }

    private fun enemyPose(game: Game, e: Enemy): Pose = when (e.state) {
        State.WIND -> Poses.idle.to(Poses.wind[if (e.kind == Kind.GYMBRO) 1 else 0], ease(1f - e.t / max(.1f, e.kind.wind) + .2f))
        State.ACT -> if (e.kind == Kind.GYMBRO) runPose(game.time * 16f) else Poses.hit[0]
        State.STUN -> Poses.hurt
        State.REC -> Poses.hit[0].to(Poses.idle, 1f - e.t / max(.1f, e.kind.rec))
        else -> if (abs(e.vx) > 5f) runPose(e.walk / 7f) else Poses.idle.to(Poses.idle2, (sin(game.time * 2.5f + e.x) + 1) / 2)
    }

    private fun enemy(g: Gfx, game: Game, e: Enemy, cx: Int, cy: Int) {
        val fx = e.cx.toInt() - cx
        val fy = (e.y + e.h).toInt() - cy
        val winding = e.state == State.WIND
        val tint = if (e.flash > 0f) 0xFFFFFF else if (e.freeze > 0f) 0x80D0FF
            else if (winding && (game.time * 14).toInt() % 2 == 0) 0xFF5050 else if (e.burn > 0f) 0xFF8030 else -1
        val amount = if (e.flash > 0f) .95f else .55f
        val flip = e.face < 0
        if (e.elite) g.glow(fx.toFloat(), fy - e.h / 2, e.h, 0xFFB020, .28f)
        val boss = e.boss
        if (boss != null) {
            val k = 1.8f
            val pose = when (e.state) {
                State.WIND -> Poses.wind[2]
                State.ACT -> if (e.pattern == Pattern.CHARGE) runPose(game.time * 14f)
                    else if (!e.ground) Poses.slam else if (e.pattern == Pattern.RING) Poses.jump else Poses.hit[2]
                else -> if (abs(e.vx) > 5f) runPose(e.walk / 12f) else Poses.idle.to(Poses.idle2, (sin(game.time * 2f) + 1) / 2)
            }
            Rig.humanoid(big, boss.look, pose, boss.weapon, k)
            if (e.hp < e.maxHp / 2) g.glow(fx.toFloat(), fy - 26f, 50f, 0xFF2040, .3f)
            big.blit(g, fx, fy, flip, tint, amount)
        } else when (e.kind) {
            Kind.BURGER -> {
                val squash = if (winding) 1f else if (!e.ground) -1f else sin(game.time * 6 + e.x) * .25f
                Rig.blob(small, squash, if (e.elite) 1.3f else 1f)
                small.blit(g, fx, fy, flip, tint, amount)
            }
            Kind.NOTIF -> {
                Rig.flyer(small, game.time * (if (winding) 30f else 14f) + e.x, if (e.elite) 1.3f else 1f)
                small.blit(g, fx, fy + 2, false, tint, amount)
                g.glow(fx.toFloat(), fy - 8f, 16f, 0xFF3858, .25f)
            }
            Kind.SPEAKER -> {
                Rig.speaker(small, if (winding) sin(game.time * 40) * 1.5f else 0f, if (e.elite) 1.3f else 1f)
                small.blit(g, fx, fy, false, tint, amount)
            }
            else -> {
                val (look, art) = looks(e.kind)
                var k = if (e.kind == Kind.GYMBRO || e.kind == Kind.BOUNCER) 1.15f else 1f
                if (e.elite) k *= 1.3f
                val sprite = if (k > 1.2f) mid else small
                Rig.humanoid(sprite, look, enemyPose(game, e), art, k)
                sprite.blit(g, fx, fy, flip, tint, amount, if (e.kind == Kind.GHOSTER && !winding) .72f else 1f)
            }
        }
        if (winding) {
            val y = (e.y - cy).toInt() - 18
            g.text("!", fx - 3, y, 0xFF4040, 2)
        }
        if (boss == null && e.hp < e.maxHp) {
            val w = max(14, e.w.toInt() + 4)
            val y = (e.y - cy).toInt() - 6
            g.rect(fx - w / 2 - 1, y - 1, w + 2, 4, 0x100810)
            g.rect(fx - w / 2, y, max(0, w * e.hp / e.maxHp), 2, if (e.elite) 0xFFB020 else 0xE83858)
        }
    }

    private fun effects(g: Gfx, game: Game, cx: Int, cy: Int) {
        for (s in game.slashes) {
            val progress = min(1f, s.t / .05f)
            val alpha = if (s.t < .06f) .95f else max(0f, .95f * (1f - (s.t - .06f) / .08f))
            g.arc(s.x - cx, s.y - cy, s.r, s.from, s.from + (s.to - s.from) * progress, s.dir, s.color, alpha, s.thick)
        }
        for (z in game.zaps) {
            var px = z.x0 - cx
            var py = z.y0 - cy
            for (i in 1..6) {
                val t = i / 6f
                val jitter = if (i == 6) 0f else (hash(i + (game.time * 40).toInt()) % 11 - 5f)
                val nx = z.x0 + (z.x1 - z.x0) * t - cx
                val ny = z.y0 + (z.y1 - z.y0) * t - cy + jitter
                g.line(px, py, nx, ny, z.color)
                g.line(px, py + 1, nx, ny + 1, 0xFFFFFF, .6f)
                px = nx
                py = ny
            }
        }
        for (s in game.shots) {
            val x = s.x - cx
            val y = s.y - cy
            if (s.delay > 0f) {
                if ((game.time * 10).toInt() % 2 == 0) {
                    g.line(x, y, x, FLOOR * TILE - cy - 1f, s.color, .45f)
                    g.rect(x.toInt() - 5, FLOOR * TILE - cy - 2, 11, 2, 0xFF4040)
                }
                continue
            }
            when (s.type) {
                ShotType.SHOCK -> {
                    for (i in 0..3) g.disc(x - sign(s.vx) * i * 4, y + 5 - i, 6f - i, s.color, .9f - i * .2f)
                    g.glow(x, y, 16f, s.color, .4f)
                }
                ShotType.BOOMERANG -> {
                    val a = game.time * 24
                    g.line(x - cos(a) * 6, y - sin(a) * 3, x + cos(a) * 6, y + sin(a) * 3, s.color)
                    g.disc(x, y, 3f, s.color)
                    g.glow(x, y, 12f, s.color, .4f)
                }
                else -> {
                    val r = if (s.type == ShotType.PELLET) 2f else if (s.type == ShotType.ORB) 3f else 4f
                    g.glow(x, y, r * 3.5f, s.color, .5f)
                    g.disc(x, y, r + 1f, if (s.friendly) 0x102030 else 0x600018)
                    g.disc(x, y, r, s.color)
                    g.disc(x - 1, y - 1, r * .4f, 0xFFFFFF)
                }
            }
        }
        for (o in game.orbs) {
            g.glow(o.x - cx, o.y - cy, 6f, 0x40F0D0, .6f)
            g.rect((o.x - cx).toInt() - 1, (o.y - cy).toInt() - 1, 2, 2, 0xE0FFF8)
        }
        for (q in game.parts) {
            val x = (q.x - cx).toInt()
            val y = (q.y - cy).toInt()
            g.rect(x, y, q.size, q.size, q.color)
            if (q.glow && q.size > 1) g.glow(x + 1f, y + 1f, 5f, q.color, .25f)
        }
    }

    private fun darkness(g: Gfx, game: Game, cx: Int, cy: Int) {
        val lx = mutableListOf(game.p.cx - cx)
        val ly = mutableListOf(game.p.cy - cy)
        val lr = mutableListOf(92f)
        for (l in game.level.lamps) if (l.x - cx > -60 && l.x - cx < g.w + 60) { lx.add(l.x - cx); ly.add(l.y - cy - 30); lr.add(70f) }
        for (s in game.shots) if (lx.size < 20) { lx.add(s.x - cx); ly.add(s.y - cy); lr.add(30f) }
        var y = 0
        while (y < VH) {
            var x = 0
            while (x < g.w) {
                var light = .12f
                for (i in lx.indices) {
                    val dx = x - lx[i]
                    val dy = y - ly[i]
                    val r = lr[i]
                    val d = dx * dx + dy * dy
                    if (d < r * r) light = max(light, min(1f, (1f - d / (r * r)) * 1.6f))
                }
                if (light < 1f) g.rectA(x, y, 2, 2, 0x04020A, 1f - light)
                x += 2
            }
            y += 2
        }
    }

    private fun wall(g: Gfx, game: Game, cx: Int) {
        val edge = (game.wallX - cx).toInt()
        if (edge <= -20) {
            if (game.p.x - game.wallX < 200f && (game.time * 4).toInt() % 2 == 0) g.text("< FOMO", 6, 100, 0xFF4070, 2)
            return
        }
        for (y in 0 until VH) {
            val wave = (sin(y * .11f + game.time * 5) * 6 + sin(y * .31f - game.time * 8) * 3).toInt()
            val x = min(g.w, edge + wave)
            if (x > 0) {
                g.rectA(0, y, x, 1, 0x14041E, .93f)
                g.rectA(x, y, 6, 1, 0xC02080, .6f)
            }
        }
        for (i in 0 until 7) {
            val h = hash(i + 5)
            val x = edge - 14 - h % 60
            val y = 20 + i * 28 + (sin(game.time * 2 + i) * 5).toInt()
            if ((h + (game.time * 3).toInt()) % 9 != 0) {
                g.rect(x, y, 3, 2, 0xFF3070)
                g.rect(x + 7, y, 3, 2, 0xFF3070)
            }
        }
        g.center("FOMO", edge - 30, 100, 0xFF60A0, 2)
    }

    private var vig = FloatArray(0)

    private fun vignette(g: Gfx) {
        if (vig.size != g.w * VH) vig = FloatArray(g.w * VH) { i ->
            val dx = (i % g.w) / g.w.toFloat() - .5f
            val dy = (i / g.w) / VH.toFloat() - .5f
            1f - max(0f, dx * dx + dy * dy - .14f) * 1.3f
        }
        for (i in g.px.indices) if (vig[i] < .999f) g.px[i] = shade(g.px[i], vig[i]) or OPAQUE
    }

    /** Big animated hero for the title screen. */
    fun portrait(g: Gfx, outfit: Outfit, time: Float, x: Int, y: Int) {
        val look = Look(outfit.body, 0x342F56, 0xE8B48C, Hat.HOOD, outfit.body, outfit.eyes)
        for (i in 1..9) g.disc(x - i * 5f, y - 40f + sin(time * 5 + i * .7f) * 3 + i, 5f - i * .4f, shade(outfit.scarf, 1.1f - i * .05f))
        Rig.humanoid(big, look, Poses.idle.to(Poses.idle2, (sin(time * 2.5f) + 1) / 2), WeaponArt.SWORD, 2.2f)
        g.glow(x.toFloat(), y - 30f, 60f, outfit.eyes, .18f)
        big.blit(g, x, y, false)
    }
}
