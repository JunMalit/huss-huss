package com.huss.valley

import kotlin.math.*

/** Draws the world. Holds only visual state (sprite buffers, tile art and the scarf). */
class Render {
    private val small = Sprite(96)
    private val mid = Sprite(128)
    private val big = Sprite(176)
    private val scarfX = FloatArray(12)
    private val scarfY = FloatArray(12)
    private val spine = FloatArray(22)
    private val backdrop = Backdrop()
    private var tileArt: Tiles? = null
    private var tileBiome = -1

    fun world(g: Gfx, game: Game) {
        val sx = if (game.shake > 0f) sin(game.time * 91f) * game.shake else 0f
        val sy = if (game.shake > 0f) cos(game.time * 77f) * game.shake * .6f else 0f
        val fcx = ((game.camX + sx) * SS).toInt() / SS.toFloat()
        val fcy = ((game.camY + sy) * SS).toInt() / SS.toFloat()
        val cx = fcx.toInt()
        val cy = fcy.toInt()
        backdrop.draw(g, game.biomeIndex, game.time, cx, cy)
        tiles(g, game, fcx, fcy)
        props(g, game, cx, cy)
        ghosts(g, game, fcx, fcy)
        for (e in game.enemies) if (e.cx - cx > -90 && e.cx - cx < g.w + 90) enemy(g, game, e, fcx, fcy)
        player(g, game, fcx, fcy)
        effects(g, game, cx, cy)
        foreground(g, game, cx, cy)
        if (game.mod == Mod.BLACKOUT) darkness(g, game, cx, cy)
        wall(g, game, cx)
        bulletTime(g, game)
        aimGuide(g, game, fcx, fcy)
        vignette(g)
        for (f in game.floaters) {
            val x = (f.x - cx).toInt(); val y = (f.y - cy).toInt()
            if (f.scale >= 2) g.title(f.text, x, y - 2, f.color, f.scale - 1) else g.center(f.text, x, y, f.color, f.scale)
        }
    }

    /** Where a mid-air throw will go: a dotted flight path and a reticle. */
    private fun aimGuide(g: Gfx, game: Game, cx: Float, cy: Float) {
        if (!game.aiming) return
        val style = game.ranged.weapon.style
        val color = game.ranged.weapon.color
        var (vx, vy) = game.shotVelocity(style, game.aimFree)
        var x = game.p.cx + game.face * 8
        var y = game.p.y + 8 + if (style == Style.BALL || style == Style.LOB) 0f else 3f
        val gravity = if (style == Style.BALL || style == Style.LOB) 520f else 0f
        var lx = x; var ly = y
        val dt = .03f
        for (i in 1..16) {
            vy += gravity * dt
            x += vx * dt; y += vy * dt
            if (game.level.tile((x / TILE).toInt(), (y / TILE).toInt()) == SOLID) break
            lx = x; ly = y
            val march = (i + (game.time * 24).toInt()) % 3 == 0
            val px = (x - cx).toInt(); val py = (y - cy).toInt()
            g.rect(px - 2, py - 2, 4, 4, INK)
            g.rect(px - 1, py - 1, 2, 2, if (march) 0xFFFFFF else color)
        }
        val rx = lx - cx; val ry = ly - cy
        g.ring(rx, ry, 8f, INK, 1f, 3f)
        g.ring(rx, ry, 7f, 0xFFFFFF)
        for (d in intArrayOf(-1, 1)) { g.rect((rx + d * 9 - 2).toInt(), ry.toInt(), 5, 1, color); g.rect(rx.toInt(), (ry + d * 9 - 2).toInt(), 1, 5, color) }
        g.glow(rx, ry, 18f, color, .5f)
    }

    /** Cool wash and speed lines while time is bent. */
    private fun bulletTime(g: Gfx, game: Game) {
        val rush = game.rushing
        if (!rush && game.hussT <= 0f && !game.aiming) return
        g.rectA(0, 0, g.w, VH, 0x102860, if (game.aiming) .34f else .2f)
        for (i in 0 until if (rush) 26 else 12) {
            val h = hash(i * 13 + (game.time * 30).toInt())
            val y = (h % VH).toFloat()
            val len = 20f + h % 50
            val left = i % 2 == 0
            val x = if (left) (h / 997 % 60).toFloat() else g.w - (h / 997 % 60) - len
            g.line(x, y, x + len, y, 0xC0F8FF, .45f, 1)
        }
    }

    /** Dark shapes sliding past in front of everything, for depth. */
    private fun foreground(g: Gfx, game: Game, cx: Int, cy: Int) {
        val index = game.biomeIndex
        val dark = 0x190A2E
        val edge = mix(Districts.of(index).midRim, dark, .55f)
        val shift = (cx * 1.3f).toInt()
        for (i in shift / 210 - 1..(shift + g.w) / 210 + 1) {
            val h = hash(i * 53 + index * 7)
            val x = i * 210 - shift + h % 90
            if (h % 2 == 0) {
                // A clump of leaves (or a lighting rig) hanging into the top of the view.
                for (k in 0 until 26) {
                    val q = hash(h + k)
                    val lx = x + q % 46 - 23; val ly = q / 47 % 16 - 6 - cy / 8
                    g.rect(lx, ly, 9, 4, dark); g.rect(lx + 2, ly - 1, 5, 6, dark)
                    if (k % 5 == 0) g.rect(lx + 2, ly + 5, 5, 1, edge)
                }
                for (k in 0..2) {
                    val len = 14 + hash(h + k * 9) % 22
                    val vx = x - 14 + k * 13
                    val sway = sin(game.time * 1.3f + h + k) * 2
                    g.line(vx.toFloat(), 4f, vx + sway, len.toFloat() - cy / 8, dark, 1f, 2)
                }
            } else {
                for (k in -5..5) {
                    val tip = VH - 16f + abs(k) * 2 + hash(h + k) % 5
                    g.line(x + k * 2f, VH.toFloat(), x + k * 4.5f + sin(game.time * 2 + k + h) * 1.5f, tip, dark, 1f, 2)
                }
            }
        }
    }

    private fun tiles(g: Gfx, game: Game, cx: Float, cy: Float) {
        val l = game.level
        val b = game.biome
        val index = game.biomeIndex
        if (tileBiome != index) { tileBiome = index; tileArt = Tiles(index) }
        val art = tileArt!!
        val n = TILE * SS
        val ox = (cx * SS).toInt()
        val oy = (cy * SS).toInt()
        for (tx in ox / n - 1..(ox + g.pw) / n + 1) for (ty in 0 until ROWS) {
            if (tx < 0 || tx >= l.width) continue
            val x = tx * n - ox
            val y = ty * n - oy
            val h = hash(tx * 31 + ty * 977)
            val lx = x / SS.toFloat()
            val ly = y / SS.toFloat()
            when (l.tile(tx, ty)) {
                SOLID -> {
                    val open = l.tile(tx, ty - 1) != SOLID
                    val deep = !open && l.tile(tx, ty - 2) == SOLID
                    g.image((if (open) art.top else if (deep) art.deep else art.body)[h % 4], n, x, y)
                    val look = Districts.of(index)
                    if (l.tile(tx - 1, ty) != SOLID) g.fill(x, y, 1, n, mix(look.stone[0], look.warm, .55f))
                    if (l.tile(tx + 1, ty) != SOLID) g.fill(x + n - 2, y, 2, n, look.mortar)
                    if (open && ty >= 1 && l.tile(tx, ty - 1) == AIR) decor(g, game, index, h, lx, ly)
                }
                PLAT -> {
                    g.image(art.plank, n, x, y)
                    // Things dangling below ledges.
                    if (h % 5 == 0) {
                        val len = 8 + h % 18
                        val tip = lx + 9 + sin(game.time * 1.6f + h) * len * .12f
                        g.line(lx + 9, ly + 6, tip, ly + 6 + len, shade(b.edge, .55f), 1f, 1)
                        if (h % 2 == 0) { g.disc(tip, ly + 8 + len, 2f, b.light); g.glow(tip, ly + 8 + len, 11f, b.light, .35f) }
                        else g.disc(tip, ly + 6 + len, 2f, shade(b.edge, .8f))
                    }
                }
                SPIKE -> for (k in 0 until 3) for (j in 0 until 9) {
                    val w = 1 + j * 4 / 9
                    val sx = x + 1 + k * 5 + (4 - w) / 2
                    g.fill(sx, y + 7 + j, w, 1, if (j < 2) 0xFFFFFF else 0xC0B8E0)
                    if (w > 2) g.fill(sx + w - w / 2, y + 7 + j, w / 2, 1, 0x605080)
                }
                PAD -> {
                    g.rect(lx.toInt() + 1, ly.toInt() + 11, 14, 5, 0x282038)
                    g.rect(lx.toInt() + 2, ly.toInt() + 8, 12, 3, 0x40F0D0)
                    g.rect(lx.toInt() + 2, ly.toInt() + 8, 12, 1, 0xE0FFF8)
                    g.glow(lx + 8, ly + 9, 14f, 0x40F0D0, .4f + sin(game.time * 5) * .15f)
                }
            }
        }
    }

    /** Little things lying on the street. */
    private fun decor(g: Gfx, game: Game, index: Int, h: Int, x: Float, y: Float) {
        val b = game.biome
        if (h % 3 == 0) for (k in 0 until 5) {
            val bx = x + 2 + hash(h + k) % 12
            val tall = 2f + hash(h + k * 5) % 4
            g.line(bx, y, bx + sin(game.time * 2f + bx * .2f + h) * 1.4f, y - tall, if (k % 2 == 0) Districts.of(index).lip else Districts.of(index).lipLight, 1f, 1)
        }
        when (h % 29) {
            1 -> { g.disc(x + 6, y - 2, 2.2f, shade(b.detail, 1.2f)); g.disc(x + 10, y - 1, 1.5f, shade(b.detail, .9f)) }
            2 -> { g.rect(x.toInt() + 6, y.toInt() - 5, 3, 5, 0x50A060); g.rect(x.toInt() + 7, y.toInt() - 7, 1, 2, 0x50A060); g.rect(x.toInt() + 6, y.toInt() - 5, 1, 4, 0xB0F0C0) }
            3 -> if (index == 1 || index == 4) { g.rect(x.toInt() + 4, y.toInt() - 3, 8, 3, 0xD04040); g.rect(x.toInt() + 4, y.toInt() - 4, 8, 1, 0xF0E0D0) }
            4 -> { g.rect(x.toInt() + 7, y.toInt() - 14, 2, 14, 0x282038); g.rect(x.toInt() + 3, y.toInt() - 19, 10, 7, shade(b.detail, 1.3f)); g.rect(x.toInt() + 5, y.toInt() - 17, 6, 1, b.light); g.rect(x.toInt() + 5, y.toInt() - 15, 4, 1, b.light) }
        }
    }

    private fun props(g: Gfx, game: Game, cx: Int, cy: Int) {
        val l = game.level
        for (lamp in l.lamps) {
            val x = lamp.x - cx
            val y = lamp.y - cy
            if (x < -60 || x > g.w + 60) continue
            // Torch post with a living flame.
            g.rect(x.toInt() - 1, y.toInt() - 28, 2, 36, 0x1C1628)
            g.rect(x.toInt() - 1, y.toInt() - 28, 1, 36, 0x4A3C60)
            g.rect(x.toInt() - 4, y.toInt() - 30, 8, 3, 0x3A2C48)
            for (k in 0 until 7) {
                val life = ((game.time * 1.7f + k / 7f + lamp.x * .01f) % 1f)
                val fx = x + sin(game.time * 6 + k * 2) * 2.5f * (1 - life)
                g.disc(fx, y - 32 - life * 13, 3.4f * (1 - life) + .5f, mix(0xFFF0B0, game.biome.edge, life))
            }
            g.disc(x, y - 33, 2f, 0xFFFFFF)
            g.glow(x, y - 34, 54f + sin(game.time * 11 + lamp.x) * 3, game.biome.light, .45f)
        }
        for (c in l.crates) {
            val x = (c.x - cx).toInt()
            val y = (c.y - cy).toInt() - 16
            if (x < -20 || x > g.w) continue
            g.rect(x, y, 16, 16, 0x24140C)
            g.rect(x + 1, y + 1, 14, 14, 0x9A6434)
            for (k in 0..2) { g.rect(x + 1, y + 1 + k * 5, 14, 1, 0xC88C50); g.rect(x + 1, y + 4 + k * 5, 14, 1, 0x6A4020) }
            g.line(x + 3f, y + 3f, x + 12f, y + 12f, 0x5C3A1C, 1f, 3)
            g.rect(x + 1, y + 1, 3, 14, 0x74482A); g.rect(x + 12, y + 1, 3, 14, 0x74482A)
            for (p in 0..3) g.set(x + 2 + (p % 2) * 11, y + 2 + (p / 2) * 11, 0xE0D0C0)
        }
        for (c in l.chests) {
            val x = (c.x - cx).toInt()
            val y = (c.y - cy).toInt()
            if (x < -30 || x > g.w + 10) continue
            g.glow(x + 8f, y - 8f, 30f, 0xFFD040, .4f)
            g.rect(x - 1, y - 14, 18, 14, 0x200C08)
            g.rect(x, y - 13, 16, 6, 0xA8602C); g.rect(x, y - 13, 16, 1, 0xE09858)
            g.rect(x, y - 6, 16, 6, 0x7A4220)
            for (k in intArrayOf(1, 13)) { g.rect(x + k, y - 13, 2, 13, 0xE8B848); g.rect(x + k, y - 13, 1, 13, 0xFFF0A0) }
            g.rect(x, y - 7, 16, 1, 0xFFE878)
            g.rect(x + 6, y - 8, 4, 5, 0xFFF0A0); g.rect(x + 7, y - 6, 2, 2, 0x402008)
            for (k in 0..2) { val life = (game.time * .8f + k * .33f) % 1f
                g.disc(x + 3f + k * 5, y - 14 - life * 14, .7f, 0xFFF0A0, 1f - life) }
        }
        for (item in game.loot) loot(g, game, item, cx, cy)
        doors(g, game, cx, cy)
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

    private fun loot(g: Gfx, game: Game, item: Loot, cx: Int, cy: Int) {
        val x = item.x - cx
        if (x < -30 || x > g.w + 30) return
        val bob = sin(game.time * 3 + item.x) * 1.6f
        val y = item.y - cy - 11 + bob
        val gear = item.gear
        when (item.type) {
            Drop.FOOD -> {
                g.glow(x, y + 5, 10f, 0xFFC060, .3f)
                for (k in 0 until 8) g.rect((x - 4 + k / 2f).toInt(), (y + 2 + k).toInt(), 8 - k, 1, 0xF8C848)
                g.rect(x.toInt() - 5, y.toInt() + 1, 10, 2, 0xC07830)
                g.disc(x - 1, y + 5, 1.3f, 0xD03830); g.disc(x + 1, y + 8, 1f, 0xD03830)
            }
            Drop.SHARD -> {
                val c = Vibe.values()[((game.time * 1.5f).toInt()) % 3].color
                g.glow(x, y, 26f, c, .55f)
                for (k in -7..7) { val w = ((7 - abs(k)) * .75f).toInt()
                    g.rect((x - w).toInt(), (y + k).toInt(), w, 1, mix(c, 0xFFFFFF, .45f))
                    g.rect(x.toInt(), (y + k).toInt(), w + 1, 1, shade(c, .75f)) }
                for (k in 0..2) { val a = game.time * 2.5f + k * 2.1f; g.disc(x + cos(a) * 11, y + sin(a) * 5, 1.2f, Vibe.values()[k].color) }
            }
            else -> {
                val color = if (item.type == Drop.SKILL) Content.skills[item.skill].color else gear!!.color
                // A pillar of light marks the rarity.
                val tall = 14 + (gear?.rarity ?: 1) * 9
                for (k in 0 until tall step 3) g.rectA((x - 2).toInt(), (y + 8 - k).toInt(), 4, 3, color, .4f * (1f - k / tall.toFloat()))
                g.glow(x, y, 22f, color, .42f)
                if (gear != null) Art.drawIcon(g, gear.weapon.art, x, y)
                else { g.disc(x, y, 6f, 0x181028); g.disc(x, y, 5f, shade(color, .6f)); g.disc(x, y, 3f, color); g.disc(x - 1.5f, y - 1.5f, 1.2f, 0xFFFFFF) }
            }
        }
    }

    private fun ghosts(g: Gfx, game: Game, cx: Float, cy: Float) {
        val outfit = game.outfit()
        for (gh in game.ghosts) {
            Rig.hero(small, outfit, gh.pose, game.melee.weapon.art)
            small.blit(g, gh.x - cx, gh.y - cy, gh.face < 0, gh.color, 1f, (gh.t / .28f).coerceIn(0f, 1f) * .55f, solid = true)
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
        if (game.parryT > 0f) return Poses.parry
        if (game.guarding) return Poses.guard
        if (s != null) {
            val rate = game.swingRate()
            val wind = s.wind * rate
            val act = s.act * rate
            val t = game.swingT
            val step = game.combo % 3
            val style = game.melee.weapon.style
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

    private fun player(g: Gfx, game: Game, cx: Float, cy: Float) {
        val p = game.p
        val outfit = game.outfit()
        // The scarf is a chain of points that trails after the collar.
        val anchorX = p.cx - game.face * 1f
        val anchorY = p.y + 1f
        if (abs(scarfX[0] - anchorX) > 60f) { scarfX.fill(anchorX); scarfY.fill(anchorY) }
        scarfX[0] = anchorX
        scarfY[0] = anchorY
        for (i in 1 until scarfX.size) {
            scarfX[i] += -game.face * .9f + sin(game.time * 9f + i) * .35f
            scarfY[i] += .25f + cos(game.time * 11f - i * .9f) * .55f
            val dx = scarfX[i] - scarfX[i - 1]
            val dy = scarfY[i] - scarfY[i - 1]
            val d = hypot(dx, dy)
            if (d > 3.2f) {
                scarfX[i] = scarfX[i - 1] + dx / d * 3.2f
                scarfY[i] = scarfY[i - 1] + dy / d * 3.2f
            }
        }
        for (i in 0 until 11) {
            spine[i * 2] = (scarfX[i + 1] - scarfX[0]) * game.face
            spine[i * 2 + 1] = scarfY[i + 1] - scarfY[0]
        }
        val shooting = (game.shootT > 0f || game.aiming) && game.swing == null
        val art = if (game.drinkT > 0f) WeaponArt.BOTTLE else if (shooting) game.ranged.weapon.art
            else if (game.parryT > 0f || game.guarding) game.shield.weapon.art else game.melee.weapon.art
        var pose = heroPose(game)
        if (game.aiming) pose = Poses.jump.to(Poses.throwIt, 1f).let {
            val arm = atan2(game.aimX * game.face, game.aimY) / D2R
            Pose(30f, 70f, -20f, 50f, arm, 0f, -40f, 40f, 4f, 0f, arm)
        }
        game.heroPose = pose
        val idleShield = if (art == game.melee.weapon.art && game.rollT <= 0f) game.shield.weapon.art else WeaponArt.NONE
        val rolling = if (game.rollT > 0f) (.32f - game.rollT) * 22f else -1f
        Rig.hero(small, outfit, pose, art, idleShield, spine, game.time, rolling)
        val fx = p.cx - cx
        val fy = p.y + p.h - cy
        val blink = game.invuln > 0f && game.rollT <= 0f && !game.rushing && (game.time * 18).toInt() % 2 == 0
        val tint = if (game.hurtT > 0f) 0xFF4060 else if (game.rollT > 0f && game.perfectDone) 0x40F0D0
            else if (game.hype > 0f) 0xFF50A0 else -1
        if (p.ground) shadow(g, fx, fy, 11)
        small.blit(g, fx, fy, game.face < 0, tint, .55f, if (blink) .45f else 1f)
        g.glow(fx + game.face * 4, fy - 30f, 10f, outfit.eyes, .4f)
        if (game.parryT > 0f) g.ring(fx + game.face * 10, fy - 17f, 12f + game.parryT * 20, 0xFFF0A0, .85f, 2f)
        if (game.guarding) {
            for (a in -5..5) g.disc(fx + game.face * (13f + cos(a * .25f) * 4), fy - 17f + a * 3f, 1.5f, 0x90C0FF, .8f)
        }
        // Guard and focus meter, only while it matters.
        if (game.stamina < 99f) {
            val x = (fx - 10).toInt(); val y = (fy - 46).toInt()
            g.rect(x - 1, y - 1, 22, 5, INK)
            g.rect(x, y, (20 * game.stamina / 100f).toInt(), 3, if (game.guardBroken > 0f) 0xFF5060 else if (game.aiming) 0x80E0FF else 0x60F090)
            g.rect(x, y, (20 * game.stamina / 100f).toInt(), 1, 0xE0FFF0)
        }
        if (game.counter > 0f && !game.rushing) g.glow(fx, fy - 16f, 22f, 0xFF60A0, .3f)
    }

    private fun shadow(g: Gfx, x: Float, y: Float, half: Int) {
        for (i in -half..half) {
            val a = .5f * (1f - abs(i) / (half + 1f))
            g.blend((x + i).toInt(), y.toInt(), INK, a)
            g.blend((x + i).toInt(), y.toInt() + 1, INK, a)
        }
    }

    private fun enemy(g: Gfx, game: Game, e: Enemy, cx: Float, cy: Float) {
        val fx = e.cx - cx
        val fy = e.y + e.h - cy
        val winding = e.state == State.WIND
        val flash = winding && (game.time * 14).toInt() % 2 == 0
        val tint = if (e.flash > 0f) 0xFFFFFF else if (e.freeze > 0f) 0x80D0FF
            else if (winding) 0xFF3050 else if (e.burn > 0f) 0xFF8030
            else if (e.grease > 0f) 0x806020 else if (e.soak > 0f) 0x3070E0 else -1
        val amount = if (e.flash > 0f) .95f else if (winding) (if (flash) .55f else .25f) else .5f
        val flip = e.face < 0
        val rim = if (e.elite) 0xFFD030 else 0xFFC878
        if (e.elite) g.glow(fx, fy - e.h / 2, e.h + 6, 0xFFB020, .4f)
        val boss = e.boss
        val duration = if (boss != null) .8f else max(.1f, e.kind.wind)
        val act = Creatures.Act(game.time + (e.x % 7f) * .01f, e.walk, abs(e.vx) > 5f,
            if (winding) (1f - e.t / duration).coerceIn(.05f, 1f) else 0f, e.state == State.ACT, e.state == State.STUN, e.ground)
        if (boss != null) {
            if (e.ground) shadow(g, fx, fy, 30)
            Creatures.boss(big, Content.bosses.indexOfFirst { it.name == boss.name }, act)
            if (e.hp < e.maxHp / 2) g.glow(fx, fy - 40f, 62f, 0xFF2040, .35f)
            big.blit(g, fx, fy, flip, tint, amount, rim = rim)
        } else {
            val notif = e.kind == Kind.NOTIF
            if (e.ground && !notif) shadow(g, fx, fy, (e.w * .9f).toInt())
            val sprite = if (e.elite) mid else small
            Creatures.draw(sprite, e.kind, act)
            val alpha = if (e.kind == Kind.GHOSTER && !winding) .78f else 1f
            sprite.blit(g, fx, fy + if (notif) 3f else 0f, flip, tint, amount, alpha, rim = rim)
            if (e.elite) { val y = (fy - e.h - 20).toInt(); g.rect(fx.toInt() - 4, y, 9, 3, INK); g.rect(fx.toInt() - 3, y + 1, 7, 1, 0xFFD030); g.rect(fx.toInt() - 3, y - 1, 1, 2, 0xFFD030); g.rect(fx.toInt(), y - 2, 1, 3, 0xFFD030); g.rect(fx.toInt() + 3, y - 1, 1, 2, 0xFFD030) }
            if (e.kind == Kind.DOOMSCROLLER) g.glow(fx + e.face * 12, fy - 11f, 14f, 0x80E0FF, .35f)
            if (notif) g.glow(fx, fy - 8f, 20f, 0xFF3858, .3f)
            if (e.kind == Kind.HYPE && winding) g.glow(fx, fy - 12f, 30f, 0xFF8030, .6f)
        }
        statusMarks(g, game, e, fx, fy)
        if (winding) {
            // Red !! = dodge it. White glint = now is the moment to parry.
            val unblockable = e.kind == Kind.HYPE || boss != null && (e.pattern == Pattern.CHARGE || e.pattern == Pattern.LEAP || e.pattern == Pattern.WAVE)
            val y = (e.y - cy).toInt() - if (boss != null) 48 else 26
            g.title(if (unblockable) "!!" else "!", fx.toInt(), y, if (unblockable) 0xFF3048 else 0xFFC040, 2)
            if (!unblockable && e.t < .2f) {
                val gx = fx + e.face * 10; val gy = fy - e.h * .7f
                g.line(gx - 10, gy, gx + 10, gy, 0xFFFFFF)
                g.line(gx, gy - 10, gx, gy + 10, 0xFFFFFF)
                g.rect(gx.toInt() - 2, gy.toInt() - 2, 5, 5, 0xFFFFFF)
                g.glow(gx, gy, 18f, 0xFFFFFF, .8f)
            }
        }
        if (boss == null && e.hp < e.maxHp) {
            val w = max(16, e.w.toInt() + 4)
            val y = (e.y - cy).toInt() - 13
            g.rect(fx.toInt() - w / 2 - 1, y - 1, w + 2, 5, INK)
            g.rect(fx.toInt() - w / 2, y, max(0, w * e.hp / e.maxHp), 3, if (e.elite) 0xFFB020 else 0xF03858)
            g.rect(fx.toInt() - w / 2, y, max(0, w * e.hp / e.maxHp), 1, if (e.elite) 0xFFE890 else 0xFF90A0)
        }
    }

    private fun statusMarks(g: Gfx, game: Game, e: Enemy, fx: Float, fy: Float) {
        for (i in 0 until 5) {
            val life = (game.time * 1.6f + i * .2f + e.x * .01f) % 1f
            val x = fx + sin(i * 2.6f) * e.w * .6f
            if (e.burn > 0f) g.disc(x, fy - 4 - life * e.h, 2.2f * (1 - life) + .5f, mix(0xFFF080, 0xE03010, life))
            if (e.bleed > 0f && i < 1 + e.bleedStacks) g.disc(x, fy - e.h * .6f + life * e.h * .6f, 1.1f, 0xE02048)
            if (e.soak > 0f) g.disc(x + 1, fy - e.h * .8f + life * e.h * .8f, .9f, 0x70B8FF)
            if (e.grease > 0f && i < 3) g.disc(x, fy - 1, 2.5f, 0xB89030, .8f)
        }
        if (e.shock > 0f && (game.time * 20).toInt() % 2 == 0) g.line(fx - 7, fy - e.h * .7f, fx + 6, fy - e.h * .3f, 0xFFFF80)
        if (e.freeze > 0f) {
            val w = e.w / 2 + 4
            for (i in 0..3) { val x = fx - w + i * w * .66f
                for (k in 0 until 9) g.rectA((x - 2 + k / 5f).toInt(), (fy - k - (i % 2) * 3).toInt(), max(1, 4 - k / 3), 1, 0xC0F0FF, .7f) }
            g.rectA((fx - w).toInt(), (fy - e.h).toInt(), (w * 2).toInt(), e.h.toInt(), 0x80D0FF, .22f)
        }
    }

    /** A hard-edged swing smear, thick at its leading end. Angles: 0 = down, positive = forward. */
    private fun crescent(g: Gfx, x: Float, y: Float, r: Float, from: Float, to: Float, dir: Int, thick: Float, c: Int, a: Float) {
        if (a <= 0f || thick <= 0f) return
        val n = 12
        val out = FloatArray((n + 1) * 4)
        for (i in 0..n) {
            val t = i / n.toFloat()
            val ang = (from + (to - from) * t) * D2R
            val inner = r - thick * t.pow(.8f) * if (i == n) .5f else 1f
            out[i * 2] = x + sin(ang) * r * dir; out[i * 2 + 1] = y + cos(ang) * r
            val j = (n + 1) * 2 + (n - i) * 2
            out[j] = x + sin(ang) * inner * dir; out[j + 1] = y + cos(ang) * inner
        }
        g.poly(c, min(1f, a), out)
    }

    private fun effects(g: Gfx, game: Game, cx: Int, cy: Int) {
        for (s in game.slashes) {
            val progress = min(1f, s.t / .05f)
            val alpha = if (s.t < .06f) 1f else max(0f, 1f - (s.t - .06f) / .09f)
            val end = s.from + (s.to - s.from) * progress
            crescent(g, s.x - cx, s.y - cy, s.r + 7f, s.from, end, s.dir, s.thick + 8f, mix(s.color, 0xFF3D80, .6f), alpha * .75f)
            crescent(g, s.x - cx, s.y - cy, s.r + 5f, s.from + (end - s.from) * .15f, end, s.dir, s.thick + 3f, mix(s.color, 0xFFD060, .5f), alpha)
            crescent(g, s.x - cx, s.y - cy, s.r + 3f, s.from + (end - s.from) * .4f, end, s.dir, s.thick - 1f, 0xFFF8D8, alpha)
            val a = end * D2R
            g.glow(s.x - cx + sin(a) * s.r * s.dir, s.y - cy + cos(a) * s.r, 20f, s.color, .45f * alpha)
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
                    g.line(x - s.vx * .03f, y - s.vy * .03f, x, y, s.color, .5f, (r * SS).toInt())
                    val gear = s.gear
                    if (gear != null && s.type != ShotType.PELLET) Art.drawIcon(g, gear.weapon.art, x, y)
                    else {
                        g.disc(x, y, r + 1f, if (s.friendly) 0x102030 else 0x600018)
                        g.disc(x, y, r, s.color)
                        g.disc(x - 1, y - 1, r * .4f, 0xFFFFFF)
                    }
                }
            }
        }
        for (r in game.rings) {
            val u = r.t / .25f
            g.ring(r.x - cx, r.y - cy, 4f + r.r * u, r.color, 1f - u, 3f * (1f - u) + .5f)
        }
        for (o in game.orbs) {
            g.glow(o.x - cx, o.y - cy, 6f, 0x40F0D0, .6f)
            g.rect((o.x - cx).toInt() - 1, (o.y - cy).toInt() - 1, 2, 2, 0xE0FFF8)
        }
        for (q in game.parts) {
            val x = (q.x - cx).toInt()
            val y = (q.y - cy).toInt()
            if (q.glow) {
                // Sparks stretch along their motion.
                g.line(q.x - cx - q.vx * .018f, q.y - cy - q.vy * .018f, q.x - cx, q.y - cy, q.color, 1f, q.size)
                if (q.size > 1) g.glow(x + 1f, y + 1f, 5f, q.color, .25f)
            } else g.rect(x, y, q.size, q.size, q.color)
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

    /** Crossroad signposts, town gates and dead-end signs. */
    private fun doors(g: Gfx, game: Game, cx: Int, cy: Int) {
        val area = game.town.areas.getOrNull(game.areaIndex) ?: return
        val floor = FLOOR * TILE - cy
        if (area.leaf && area.exit == null) Props.draw(g, Props.deadEnd, (game.level.exitX - cx).toInt() - 8, floor - 24)
        for (d in area.doors) {
            val x = (d.x - cx).toInt()
            if (x < -120 || x > g.w + 120) continue
            val near = game.nearbyDoor() === d
            if (d.to < 0) {
                Props.draw(g, Props.gate, x - 12, floor - 40)
                g.glow(x + 4f, floor - 16f, 40f, if (game.exitOpen) 0x60C0FF else 0xF04858, .35f)
            } else {
                Props.draw(g, Props.signpost, x - 8, floor - 32)
                if (game.town.dead(d.to)) Props.draw(g, Props.deadEnd, x + 14, floor - 24)
            }
            val label = game.doorLabel(d)
            val color = if (label == "DEAD END" || label == "LOCKED") 0xFF6070 else if (near) 0xFFF0A0 else 0xC0E8FF
            g.center(label, x + 4, floor - if (d.to < 0) 49 else 41, color)
        }
    }

    /** The FOMO: a purple tide of unread notifications. */
    private fun wall(g: Gfx, game: Game, cx: Int) {
        val edge = (game.wallX - cx).toInt()
        if (edge <= -20) {
            if (game.p.x - game.wallX < 200f && (game.time * 4).toInt() % 2 == 0) g.title("< FOMO", 30, 100, 0xFF4890, 1)
            return
        }
        val shift = (game.time * 40).toInt()
        for (y in 0 until VH) {
            val k = (y + shift) % 28
            val jag = (if (k < 14) k else 28 - k) + (sin(y * .11f + game.time * 5) * 4).toInt()
            val x = min(g.w, edge + jag - 6)
            if (x > -8) {
                g.rectA(0, y, x, 1, 0x12062A, .95f)
                g.rect(x - 7, y, 4, 1, 0x3C1478)
                g.rect(x - 3, y, 3, 1, 0x8A2AD0)
                g.rect(x, y, 1, 1, 0xE070FF)
            }
        }
        for (i in 0 until 6) {
            val h = hash(i + 5)
            val x = edge - 34 - h % 60 + (sin(game.time * 1.4f + i) * 4).toInt()
            val y = 8 + i * 36 + (sin(game.time * 2 + i * 2) * 5).toInt()
            val c = intArrayOf(0xF4ECFF, 0x54C8FF, 0xFF5CA8)[i % 3]
            g.frame(x, y, 30, 13, c, mix(c, 0xFFFFFF, .5f))
            g.disc(x + 7f, y + 6.5f, 3f, INK)
            g.rect(x + 13, y + 4, 13, 2, 0x5A3A80); g.rect(x + 13, y + 7, 9, 2, 0x5A3A80)
            g.disc(x + 29f, y.toFloat(), 3.5f, 0xFF2850); g.set(x + 29, y - 1, 0xFFFFFF); g.set(x + 29, y, 0xFFFFFF)
        }
        for (i in 0 until 3) g.glow(edge.toFloat(), 36f + i * 72, 50f, 0x9628FF, .35f)
        g.title("FOMO", edge - 34, 104, 0xFF5CA8, 2)
    }

    private var vig = IntArray(0)

    /** Integer maths: this touches every pixel of every frame. */
    private fun vignette(g: Gfx) {
        if (vig.size != g.pw * g.ph) vig = IntArray(g.pw * g.ph) { i ->
            val dx = (i % g.pw) / g.pw.toFloat() - .5f
            val dy = (i / g.pw) / g.ph.toFloat() - .5f
            (256 * (1f - max(0f, dx * dx + dy * dy - .14f) * 1.3f)).toInt()
        }
        val px = g.px
        for (i in px.indices) {
            val v = vig[i]
            if (v < 256) {
                val c = px[i]
                px[i] = OPAQUE or ((((c and 0xFF00FF) * v) ushr 8) and 0xFF00FF) or ((((c and 0x00FF00) * v) ushr 8) and 0x00FF00)
            }
        }
    }

    /** The hero at double size for the title screen. */
    fun portrait(g: Gfx, outfit: Outfit, time: Float, x: Int, y: Int, weapon: WeaponArt, scale: Int = 2) {
        Rig.hero(small, outfit, Poses.idle.to(Poses.idle2, (sin(time * 2.5f) + 1) / 2), weapon, time = time)
        g.glow(x.toFloat() + 6 * scale, y - 28f * scale, 14f * scale, outfit.eyes, .3f)
        small.blit(g, x.toFloat(), y.toFloat(), false, scale = scale)
    }
}
