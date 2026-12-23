package com.huss.valley

import kotlin.math.*

/** Draws the world. Holds only visual state (sprite buffers, tile art and the scarf). */
class Render {
    private val small = Sprite(128)
    private val mid = Sprite(192)
    private val big = Sprite(256)
    private val scarfX = FloatArray(12)
    private val scarfY = FloatArray(12)
    private var tileArt: Tiles? = null
    private var tileBiome = -1

    fun world(g: Gfx, game: Game) {
        val sx = if (game.shake > 0f) sin(game.time * 91f) * game.shake else 0f
        val sy = if (game.shake > 0f) cos(game.time * 77f) * game.shake * .6f else 0f
        val fcx = ((game.camX + sx) * SS).toInt() / SS.toFloat()
        val fcy = ((game.camY + sy) * SS).toInt() / SS.toFloat()
        val cx = fcx.toInt()
        val cy = fcy.toInt()
        background(g, game, cx, cy)
        tiles(g, game, fcx, fcy)
        props(g, game, cx, cy)
        ghosts(g, game, fcx, fcy)
        for (e in game.enemies) if (e.cx - cx > -80 && e.cx - cx < g.w + 80) enemy(g, game, e, fcx, fcy)
        player(g, game, fcx, fcy)
        effects(g, game, cx, cy)
        foreground(g, game, cx, cy)
        if (game.mod == Mod.BLACKOUT) darkness(g, game, cx, cy)
        wall(g, game, cx)
        bulletTime(g, game)
        vignette(g)
        for (f in game.floaters) g.center(f.text, (f.x - cx).toInt(), (f.y - cy).toInt(), f.color, f.scale)
    }

    /** Cool wash and speed lines while time is bent. */
    private fun bulletTime(g: Gfx, game: Game) {
        val rush = game.rushHits > 0
        if (!rush && game.flurryT <= 0f && !game.aiming) return
        g.rectA(0, 0, g.w, VH, 0x102860, .2f)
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
        val index = (game.depth / 2) % Content.biomes.size
        val dark = mix(Content.biomes[index].near, 0x000000, .72f)
        val shift = (cx * 1.35f).toInt()
        for (i in shift / 190 - 1..(shift + g.w) / 190 + 1) {
            val h = hash(i * 53 + index * 7)
            val x = i * 190 - shift + h % 80
            if (h % 3 == 0) {
                // Hanging cable or vine.
                val len = 22 + h % 40
                var px = x.toFloat()
                for (k in 0 until len step 3) { val nx = x + sin(game.time * 1.2f + h + k * .06f) * k * .09f
                    g.line(px, k - 3f - cy * .2f, nx, k - cy * .2f, dark); px = nx }
                g.disc(px, len - cy * .2f, 3f, dark)
            } else if (h % 3 == 1) {
                for (k in -4..4) g.line(x + k * 2f, VH.toFloat(), x + k * 4.5f + sin(game.time * 2 + k + h) * 2, VH - 15f + abs(k) * 2, dark)
            }
        }
    }

    fun background(g: Gfx, game: Game, cx: Int, cy: Int) {
        val index = (game.depth / 2) % Content.biomes.size
        val b = Content.biomes[index]
        val t = game.time
        for (y in 0 until VH * SS) g.fill(0, y, g.pw, 1, mix(b.skyTop, b.skyLow, y / (170f * SS)))
        for (i in 0 until 40) {
            val h = hash(i)
            if ((h + (t * 2).toInt()) % 7 != 0) g.blend(h % g.w, (h / 977) % 90, 0xFFFFFF, .5f)
        }
        val mx = g.w - 80
        g.glow(mx.toFloat(), 44f, 46f, b.light, .35f)
        g.disc(mx.toFloat(), 44f, 14f, mix(b.light, 0xFFFFFF, .6f))
        g.disc(mx - 5f, 40f, 12f, mix(b.skyTop, b.skyLow, .25f))

        // Slow cloud bands.
        for (i in 0 until 7) {
            val h = hash(i + 41)
            val x = Math.floorMod((h % 900 - cx * .06f - t * (2 + i % 3)).toInt(), g.w + 160) - 80
            val y = 18f + h / 911 % 76
            for (k in 0 until 5) g.disc(x + k * 13f, y + (hash(h + k) % 5), 6f + hash(h + k * 3) % 7, mix(b.skyLow, b.light, .25f), .13f)
        }
        // A faint, far-off layer for depth.
        val haze = mix(b.far, b.skyLow, .55f)
        for (i in (cx * .08f).toInt() / 26 - 1..((cx * .08f).toInt() + g.w) / 26 + 1) {
            val h = hash(i + 7777 + index)
            val x = i * 26 - (cx * .08f).toInt()
            g.rect(x, 62 + h % 40 - cy / 8, 22, VH, haze)
            if (h % 4 == 0) g.rect(x + 10, 48 + h % 40 - cy / 8, 2, 14, haze)
        }
        // Far skyline.
        var shift = (cx * .2f).toInt()
        for (i in shift / 40 - 1..(shift + g.w) / 40 + 1) {
            val h = hash(i + index * 1000)
            val x = i * 40 - shift
            val top = 72 + h % 56 - cy / 4
            g.rect(x, top, 34, VH - top, b.far)
            if (index == 0) for (k in 0 until 10) g.rect(x + k, top - k, 34 - k * 2, 1, b.far)
            else g.rect(x + 8 + h % 12, top - 8, 3, 8, b.far)
            g.rect(x, top, 2, VH - top, mix(b.far, b.light, .18f))
            for (k in 0 until 12) {
                val wh = hash(h + k)
                val wx = x + 5 + (k % 3) * 9; val wy = top + 6 + (k / 3) * 11
                if (wh % 4 == 0) { g.rect(wx, wy, 4, 5, mix(b.far, b.light, .65f)); g.rect(wx + 2, wy, 1, 5, b.far) }
                else g.rect(wx, wy, 4, 5, shade(b.far, .8f))
            }
        }
        // Ground haze between the layers.
        for (k in 0 until 12) g.rectA(0, 130 - cy / 3 + k * 5, g.w, 5, b.skyLow, .045f * k)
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
        // Shafts of light.
        for (k in 0 until 3) {
            val x = Math.floorMod((k * 190 - cx * .3f).toInt(), g.w + 120) - 60
            for (y in 0 until 180 step 6) g.rectA(x - y / 3, y, 14 + y / 9, 6, b.light, .05f * (1f - y / 200f))
        }
        // Drifting motes.
        for (i in 0 until 24) {
            val h = hash(i + 99)
            val x = Math.floorMod((h % 700 + t * (6 + h % 9) - cx * .7f).toInt(), g.w)
            val y = Math.floorMod((h / 701 % 200 + sin(t + i) * 6 + if (index == 1) t * 14 else -t * 5).toInt(), 190)
            g.blend(x, y, b.light, .6f)
        }
    }

    private fun tiles(g: Gfx, game: Game, cx: Float, cy: Float) {
        val l = game.level
        val b = game.biome
        val index = (game.depth / 2) % Content.biomes.size
        if (tileBiome != index) { tileBiome = index; tileArt = Tiles(b, index) }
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
                    if (l.tile(tx - 1, ty) != SOLID) { g.fill(x, y, 2, n, shade(b.ground, 1.6f)); g.fill(x + 2, y, 2, n, shade(b.ground, 1.15f)) }
                    if (l.tile(tx + 1, ty) != SOLID) g.fill(x + n - 5, y, 5, n, shade(b.ground, .48f))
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
                SPIKE -> for (k in 0 until 4) for (j in 0 until 18) {
                    val w = max(1, j * 7 / 18)
                    val sx = x + k * 8 + 4 - w / 2
                    g.fill(sx, y + 14 + j, w, 1, if (j < 3) 0xFFFFFF else 0xB0A8C8)
                    g.fill(sx + w / 2 + 1, y + 14 + j, w / 2, 1, if (j < 3) 0xE0E0F0 else 0x605878)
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
            g.line(bx, y, bx + sin(game.time * 2f + bx * .2f + h) * 1.4f, y - tall, shade(b.edge, .8f + k * .12f), 1f, 1)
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
        if (!l.boss || game.exitOpen) {
            val x = (l.exitX - cx).toInt()
            val y = FLOOR * TILE - cy
            g.disc(x + 10f, y - 34f, 14f, 0x100818); g.rect(x - 4, y - 34, 28, 34, 0x100818)
            g.disc(x + 10f, y - 34f, 11f, 0x5030A0); g.rect(x - 1, y - 34, 22, 34, 0x5030A0)
            for (k in 0 until 14) { val life = (game.time * .5f + k / 14f) % 1f
                g.disc(x + 10f + sin(k * 2.4f + game.time) * 9 * (1 - life * .5f), y - 2f - life * 40, 1.2f, 0x80F0FF, 1f - life) }
            g.disc(x + 10f, y - 24f, 5f + sin(game.time * 3), 0xC0F8FF, .7f)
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
            Rig.humanoid(small, heroLook(outfit), gh.pose, game.melee.weapon.art)
            small.blit(g, gh.x - cx, gh.y - cy, gh.face < 0, gh.color, 1f, (gh.t / .28f).coerceIn(0f, 1f) * .55f, solid = true)
        }
    }

    private fun heroLook(o: Outfit) = Look(o.body, 0x342F56, 0xE8B48C, Hat.HOOD, o.body, o.eyes, 1f, Kit.HERO, o.scarf)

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
        val anchorX = p.cx - game.face * 1f
        val anchorY = p.y + if (game.rollT > 0f) 16f else 6f
        if (abs(scarfX[0] - anchorX) > 60f) { scarfX.fill(anchorX); scarfY.fill(anchorY) }
        scarfX[0] = anchorX
        scarfY[0] = anchorY
        for (i in 1 until scarfX.size) {
            scarfX[i] += -game.face * .8f + sin(game.time * 9f + i) * .35f
            scarfY[i] += .4f + cos(game.time * 7f + i * .8f) * .2f
            val dx = scarfX[i] - scarfX[i - 1]
            val dy = scarfY[i] - scarfY[i - 1]
            val d = hypot(dx, dy)
            if (d > 2.4f) {
                scarfX[i] = scarfX[i - 1] + dx / d * 2.4f
                scarfY[i] = scarfY[i - 1] + dy / d * 2.4f
            }
        }
        // Two ribbons of glowing scarf.
        for (strand in 1 downTo 0) for (i in 1 until scarfX.size - strand * 3) {
            val c = shade(outfit.scarf, 1.2f - i * .05f - strand * .35f)
            g.disc(scarfX[i] - cx, scarfY[i] - cy + strand * 2.5f, 2.4f - i * .17f, c)
            if (strand == 0 && i < 8) g.disc(scarfX[i] - cx, scarfY[i] - cy - .8f, .8f, mix(c, 0xFFFFFF, .4f))
        }
        val shooting = game.shootT > 0f && game.swing == null
        val art = if (game.drinkT > 0f) WeaponArt.BOTTLE else if (shooting) game.ranged.weapon.art
            else if (game.parryT > 0f || game.guarding) game.shield.weapon.art else game.melee.weapon.art
        val pose = heroPose(game)
        game.heroPose = pose
        val idleShield = if (art == game.melee.weapon.art && game.rollT <= 0f) game.shield.weapon.art else WeaponArt.NONE
        Rig.humanoid(small, heroLook(outfit), pose, art, 1f, idleShield)
        val fx = p.cx - cx
        val fy = p.y + p.h - cy
        val blink = game.invuln > 0f && game.rollT <= 0f && game.rushHits == 0 && (game.time * 18).toInt() % 2 == 0
        val tint = if (game.hurtT > 0f) 0xFF4060 else if (game.rollT > 0f && game.perfectDone) 0x40F0D0
            else if (game.hype > 0f) 0xFF50A0 else -1
        if (p.ground) for (i in -6..6) g.blend((fx + i).toInt(), fy.toInt(), 0x000000, .45f - abs(i) * .05f)
        small.blit(g, fx, fy, game.face < 0, tint, .55f, if (blink) .45f else 1f, rim = mix(game.biome.light, outfit.eyes, .4f))
        g.glow(fx + game.face * 3, fy - 22f, 9f, outfit.eyes, .35f)
        g.glow(fx, fy - 14f, 30f, outfit.eyes, .08f)
        if (game.parryT > 0f) g.ring(fx + game.face * 8, fy - 13f, 11f + game.parryT * 20, 0xFFF0A0, .85f, 2f)
        if (game.guarding) {
            for (a in -5..5) g.disc(fx + game.face * (10f + cos(a * .2f) * 4), fy - 13f + a * 2.6f, 1f, 0x90C0FF, .7f)
        }
        // Guard and focus meter, only while it matters.
        if (game.stamina < 99f) {
            val x = (fx - 9).toInt(); val y = (fy - 34).toInt()
            g.rect(x - 1, y - 1, 20, 4, 0x100818)
            g.rect(x, y, (18 * game.stamina / 100f).toInt(), 2, if (game.guardBroken > 0f) 0xFF5060 else 0x60F090)
        }
        if (game.counter > 0f && game.rushHits == 0) g.glow(fx, fy - 12f, 18f, 0xFF60A0, .2f)
    }

    private fun looks(kind: Kind): Pair<Look, WeaponArt> = when (kind) {
        Kind.DOOMSCROLLER -> Look(0x68688C, 0x302C44, 0x9AB894, Hat.HOOD, 0x585478, 0x80E0FF, 1f, Kit.SCROLLER) to WeaponArt.PHONE
        Kind.HATER -> Look(0x94304C, 0x282838, 0xD0A080, Hat.SPIKES, 0x50D050, 0xFF3030, 1f, Kit.HATER) to WeaponArt.BOTTLE
        Kind.GYMBRO -> Look(0xD04048, 0x303048, 0xD8986C, Hat.BAND, 0xF0F0F0, 0x200810, 1.55f, Kit.GYM) to WeaponArt.PLATE
        Kind.BOUNCER -> Look(0x2C2C38, 0x20202A, 0xA87058, Hat.BALD, 0x181010, 0xFFFFFF, 1.45f, Kit.BOUNCER) to WeaponArt.SHIELD
        Kind.HYPE -> Look(0xF08030, 0x403060, 0xE8B890, Hat.MESSY, 0xFFE040, 0x200810, 1.05f, Kit.HYPE) to WeaponArt.NONE
        else -> Look(0xA8B0E0, 0x7078B0, 0xC8D0F0, Hat.HOOD, 0x9098D0, 0xFF4080, .95f, Kit.GHOST) to WeaponArt.DAGGER
    }

    private fun enemyPose(game: Game, e: Enemy): Pose = when (e.state) {
        State.WIND -> Poses.idle.to(Poses.wind[if (e.kind == Kind.GYMBRO) 1 else 0], ease(1f - e.t / max(.1f, e.kind.wind) + .2f))
        State.ACT -> if (e.kind == Kind.GYMBRO) runPose(game.time * 16f) else Poses.hit[0]
        State.STUN -> Poses.hurt
        State.REC -> Poses.hit[0].to(Poses.idle, 1f - e.t / max(.1f, e.kind.rec))
        else -> if (abs(e.vx) > 5f) runPose(e.walk / 7f) else Poses.idle.to(Poses.idle2, (sin(game.time * 2.5f + e.x) + 1) / 2)
    }

    private fun enemy(g: Gfx, game: Game, e: Enemy, cx: Float, cy: Float) {
        val fx = e.cx - cx
        val fy = e.y + e.h - cy
        val winding = e.state == State.WIND
        val tint = if (e.flash > 0f) 0xFFFFFF else if (e.freeze > 0f) 0x80D0FF
            else if (winding && (game.time * 14).toInt() % 2 == 0) 0xFF5050 else if (e.burn > 0f) 0xFF8030
            else if (e.grease > 0f) 0x806020 else if (e.soak > 0f) 0x3070E0 else -1
        val amount = if (e.flash > 0f) .95f else .5f
        val flip = e.face < 0
        val rim = if (e.elite) 0xFFC030 else game.biome.light
        if (e.elite) g.glow(fx, fy - e.h / 2, e.h, 0xFFB020, .28f)
        if (e.ground) for (i in -(e.w / 2).toInt() - 1..(e.w / 2).toInt() + 1) g.blend((fx + i).toInt(), fy.toInt(), 0x000000, .35f)
        val boss = e.boss
        if (boss != null) {
            val k = 1.8f
            val pose = if (e.state == State.STUN) Poses.hurt else when (e.state) {
                State.WIND -> Poses.wind[2]
                State.ACT -> if (e.pattern == Pattern.CHARGE) runPose(game.time * 14f)
                    else if (!e.ground) Poses.slam else if (e.pattern == Pattern.RING) Poses.jump else Poses.hit[2]
                else -> if (abs(e.vx) > 5f) runPose(e.walk / 12f) else Poses.idle.to(Poses.idle2, (sin(game.time * 2f) + 1) / 2)
            }
            Rig.humanoid(big, boss.look, pose, boss.weapon, k)
            if (e.hp < e.maxHp / 2) g.glow(fx, fy - 26f, 50f, 0xFF2040, .3f)
            big.blit(g, fx, fy, flip, tint, amount, rim = rim)
        } else when (e.kind) {
            Kind.BURGER -> {
                val squash = if (winding) 1f else if (!e.ground) -1f else sin(game.time * 6 + e.x) * .25f
                Rig.blob(small, squash, if (e.elite) 1.3f else 1f)
                small.blit(g, fx, fy, flip, tint, amount, rim = rim)
            }
            Kind.NOTIF -> {
                Rig.flyer(small, game.time * (if (winding) 30f else 14f) + e.x, if (e.elite) 1.3f else 1f)
                small.blit(g, fx, fy + 2, false, tint, amount, rim = rim)
                g.glow(fx, fy - 8f, 18f, 0xFF3858, .25f)
            }
            Kind.SPEAKER -> {
                Rig.speaker(small, if (winding) sin(game.time * 40) * 1.5f else 0f, if (e.elite) 1.3f else 1f)
                small.blit(g, fx, fy, false, tint, amount, rim = rim)
            }
            else -> {
                val (look, art) = looks(e.kind)
                var k = if (e.kind == Kind.GYMBRO || e.kind == Kind.BOUNCER) 1.15f else 1f
                if (e.elite) k *= 1.3f
                val sprite = if (k > 1.2f) mid else small
                Rig.humanoid(sprite, look, enemyPose(game, e), art, k)
                sprite.blit(g, fx, fy, flip, tint, amount, if (e.kind == Kind.GHOSTER && !winding) .72f else 1f, rim = rim)
                if (e.kind == Kind.DOOMSCROLLER) g.glow(fx + e.face * 6, fy - 15f, 12f, 0x80E0FF, .3f)
                if (e.kind == Kind.HYPE && winding) g.glow(fx, fy - 12f, 26f, 0xFF8030, .5f)
            }
        }
        statusMarks(g, game, e, fx, fy)
        if (winding) {
            // Red !! = dodge it. White glint = now is the moment to parry.
            val unblockable = e.kind == Kind.HYPE || boss != null && (e.pattern == Pattern.CHARGE || e.pattern == Pattern.LEAP || e.pattern == Pattern.WAVE)
            val y = (e.y - cy).toInt() - 18
            if (unblockable) g.text("!!", fx.toInt() - 7, y, 0xFF3040, 2) else g.text("!", fx.toInt() - 3, y, 0xFFB040, 2)
            if (!unblockable && e.t < .2f) {
                val gx = fx + e.face * 7; val gy = fy - e.h * .7f
                g.line(gx - 9, gy, gx + 9, gy, 0xFFFFFF)
                g.line(gx, gy - 9, gx, gy + 9, 0xFFFFFF)
                g.glow(gx, gy, 14f, 0xFFFFFF, .7f)
            }
        }
        if (boss == null && e.hp < e.maxHp) {
            val w = max(14, e.w.toInt() + 4)
            val y = (e.y - cy).toInt() - 6
            g.rect(fx.toInt() - w / 2 - 1, y - 1, w + 2, 4, 0x100810)
            g.rect(fx.toInt() - w / 2, y, max(0, w * e.hp / e.maxHp), 2, if (e.elite) 0xFFB020 else 0xE83858)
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

    private fun effects(g: Gfx, game: Game, cx: Int, cy: Int) {
        for (s in game.slashes) {
            val progress = min(1f, s.t / .05f)
            val alpha = if (s.t < .06f) .95f else max(0f, .95f * (1f - (s.t - .06f) / .08f))
            val end = s.from + (s.to - s.from) * progress
            g.arc(s.x - cx, s.y - cy, s.r + 3f, s.from, end, s.dir, s.color, alpha * .35f, s.thick + 4f)
            g.arc(s.x - cx, s.y - cy, s.r, s.from, end, s.dir, s.color, alpha, s.thick)
            val a = end * D2R
            g.glow(s.x - cx + sin(a) * s.r * s.dir, s.y - cy + cos(a) * s.r, 16f, s.color, .35f * alpha)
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

    /** Big animated hero for the title screen. */
    fun portrait(g: Gfx, outfit: Outfit, time: Float, x: Int, y: Int) {
        for (i in 1..16) g.disc(x - i * 3f, y - 38f + sin(time * 5 + i * .45f) * 3 + i * .6f, 5f - i * .25f, shade(outfit.scarf, 1.15f - i * .035f))
        Rig.humanoid(big, heroLook(outfit), Poses.idle.to(Poses.idle2, (sin(time * 2.5f) + 1) / 2), WeaponArt.SWORD, 2.2f)
        g.glow(x.toFloat(), y - 30f, 60f, outfit.eyes, .18f)
        big.blit(g, x.toFloat(), y.toFloat(), false, rim = outfit.scarf)
    }
}
