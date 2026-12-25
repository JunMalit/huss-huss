package com.huss.valley

import kotlin.math.*

private class Hot(val x: Int, val y: Int, val w: Int, val h: Int, val action: () -> Unit)
private class Control(val b: Btn, val x: Float, val y: Float, val r: Float, val label: String)
private class Touch(var control: Btn?, val stick: Boolean, val ax: Float, val ay: Float, var x: Float, var y: Float)

/** Menus, HUD and touch controls. Pure Kotlin; the Activity only forwards pixels and pointers. */
class App(val save: Save) {
    val game = Game(save)
    val gfx = Gfx(432)
    private val render = Render()
    private val skyline = Backdrop()
    private val hots = mutableListOf<Hot>()
    private val touches = HashMap<Int, Touch>()
    private val keys = HashSet<Btn>()
    private var tab = 0
    private var page = 0
    private var lock = 0f
    private var last = Screen.TITLE
    private var time = 0f
    var dirty = false

    fun resize(width: Int) { gfx.resize(width); game.viewWidth = width }

    fun frame(dt: Float) {
        time += dt
        lock -= dt
        applyInput()
        var left = dt
        while (left > 0f) {
            val step = min(left, 1f / 60f)
            game.step(step)
            left -= step
        }
        if (game.screen != last) {
            last = game.screen
            lock = .45f
            dirty = true
            touches.clear()
            game.input.clear()
        }
        hots.clear()
        when (game.screen) {
            Screen.TITLE -> title()
            Screen.PLAY -> { render.world(gfx, game); hud() }
            Screen.PAUSE -> { render.world(gfx, game); pauseMenu() }
            Screen.PERK -> perkMenu()
            Screen.OVER -> overMenu()
            Screen.VIBE -> vibeMenu()
        }
    }

    fun pause() {
        if (game.screen == Screen.PLAY) game.screen = Screen.PAUSE
        touches.clear()
        keys.clear()
        game.input.clear()
    }

    // ---- input ----

    private fun controls(): List<Control> {
        val w = gfx.w.toFloat()
        val list = mutableListOf(
            Control(Btn.JUMP, w - 30, 180f, 23f, "JUMP"),
            Control(Btn.MELEE, w - 80, 190f, 22f, "HIT"),
            Control(Btn.RANGED, w - 68, 144f, 17f, "THROW"),
            Control(Btn.ROLL, w - 128, 190f, 20f, "ROLL"),
            Control(Btn.SKILL, w - 24, 130f, 17f, "SKILL"),
            Control(Btn.PARRY, w - 114, 148f, 19f, "PARRY"),
            Control(Btn.HEAL, w - 162, 194f, 13f, "HEAL"))
        if (game.nearbyLoot() != null || game.nearbyChest() != null) list.add(Control(Btn.USE, w / 2 + 6, 192f, 19f, "TAKE"))
        else if (game.nearbyDoor() != null) list.add(Control(Btn.USE, w / 2 + 6, 192f, 19f, "GO"))
        return list
    }

    private fun hitControl(x: Float, y: Float): Btn? =
        controls().filter { hypot(x - it.x, y - it.y) < it.r + 8 }.minByOrNull { hypot(x - it.x, y - it.y) - it.r }?.b

    fun pointerDown(id: Int, x: Float, y: Float) {
        if (game.screen != Screen.PLAY) {
            if (lock <= 0f) {
                val hot = hots.lastOrNull { x >= it.x && x < it.x + it.w && y >= it.y && y < it.y + it.h }
                if (hot != null) {
                    hot.action()
                    game.sound(Snd.UI)
                    dirty = true
                }
            }
            return
        }
        if (x > gfx.w - 34 && y < 30) { pause(); return }
        val control = hitControl(x, y)
        val stick = control == null && x < gfx.w * .45f
        touches[id] = Touch(control, stick, x, y, x, y)
        applyInput()
    }

    fun pointerMove(id: Int, x: Float, y: Float) {
        val t = touches[id] ?: return
        t.x = x
        t.y = y
        if (!t.stick) t.control = hitControl(x, y) ?: t.control
        applyInput()
    }

    fun pointerUp(id: Int) {
        touches.remove(id)
        applyInput()
    }

    fun cancel() {
        touches.clear()
        applyInput()
    }

    fun key(b: Btn, down: Boolean) {
        if (down) keys.add(b) else keys.remove(b)
        applyInput()
    }

    private fun applyInput() {
        if (game.screen != Screen.PLAY) return
        val on = HashSet(keys)
        var sx = (if (Btn.RIGHT in keys) 1f else 0f) - (if (Btn.LEFT in keys) 1f else 0f)
        var sy = (if (Btn.DOWN in keys) 1f else 0f) - (if (Btn.UP in keys) 1f else 0f)
        for (t in touches.values) {
            if (t.stick) {
                val dx = t.x - t.ax
                val dy = t.y - t.ay
                if (hypot(dx, dy) > 7f) { sx = dx; sy = dy }
                if (dy < -16) on.add(Btn.UP)
                if (dx < -7) on.add(Btn.LEFT)
                if (dx > 7) on.add(Btn.RIGHT)
                if (dy > 16) on.add(Btn.DOWN)
            } else {
                val c = t.control
                if (c != null) on.add(c)
            }
        }
        val length = hypot(sx, sy)
        game.input.aimX = if (length > 0f) sx / length else 0f
        game.input.aimY = if (length > 0f) sy / length else 0f
        for (b in Btn.values()) game.input.set(b, b in on)
    }

    // ---- drawing helpers ----

    private fun panel(x: Int, y: Int, w: Int, h: Int, fill: Int = 0x231444, edge: Int = 0x7A52B0) = gfx.frame(x, y, w, h, fill, edge)

    private fun button(label: String, x: Int, y: Int, w: Int, h: Int, fill: Int = 0x3A2468, big: Boolean = false, action: () -> Unit) {
        panel(x, y, w, h, fill, mix(fill, 0xFFF0D0, .35f))
        if (big) gfx.title(label, x + w / 2, y + h / 2 - 7, 0xFFF4D8, 2)
        else gfx.center(label, x + w / 2, y + h / 2 - 2, 0xFFFFFF)
        hots.add(Hot(x, y, w, h, action))
    }

    /** A night sky with slow embers, behind the menus between stages. */
    private fun backdrop() {
        skyline.draw(gfx, game.biomeIndex, time, (time * 8).toInt(), 0)
        gfx.rectA(0, 0, gfx.w, VH, 0x0C0622, .68f)
        for (i in 0 until 30) {
            val h = hash(i)
            gfx.set(h % gfx.w, Math.floorMod((h / 613 % VH - time * (5 + h % 9)).toInt(), VH), if (i % 3 == 0) 0xFFC878 else 0x80F0E0)
        }
    }

    // ---- screens ----

    private fun hud() {
        val w = gfx.w
        val barW = min(130, (game.maxHp * .95f).toInt())
        val hp = (game.hp / game.maxHp).coerceIn(0f, 1f)
        val back = ((game.hp + game.recover) / game.maxHp).coerceIn(0f, 1f)
        fun bar(frac: Float, color: Int) {
            val x = 8f + barW * frac
            if (frac > 0f) gfx.poly(color, 8f, 7f, x + 3, 7f, x, 14f, 8f, 14f)
        }
        gfx.poly(INK, 5f, 4f, barW + 16f, 4f, barW + 11f, 17f, 5f, 17f)
        bar(back, 0xF0A030)
        bar(hp, if (hp < .3f) 0xF03048 else 0xFF3D80)
        if (hp > 0f) gfx.rect(8, 7, (barW * hp).toInt() + 2, 2, 0xFF98B8)
        gfx.text("${max(0, ceil(game.hp).toInt())}", 11, 9, 0xFFFFFF)
        for (i in 0 until game.maxFlasks) {
            val x = 6 + i * 10
            val full = i < game.flasks
            gfx.rect(x + 2, 19, 5, 3, INK); gfx.rect(x, 21, 9, 12, INK)
            gfx.rect(x + 3, 20, 3, 2, 0xFF5C70)
            gfx.rect(x + 1, 22, 7, 10, if (full) 0x30C890 else 0x302050)
            if (full) { gfx.rect(x + 1, 22, 7, 2, 0x80FFD0); gfx.rect(x + 2, 24, 2, 7, 0xE8FFF4) }
        }
        slot(6, 36, game.melee)
        slot(29, 36, game.ranged)
        slot(52, 36, game.shield)
        panel(75, 36, 21, 21, 0x1A0E34, game.skill.color)
        gfx.disc(85.5f, 46.5f, 7f * (1f - (game.skillCd / game.skill.cool).coerceIn(0f, 1f)), game.skill.color)
        for ((i, v) in Vibe.values().withIndex()) {
            val x = 8 + i * 22
            gfx.poly(INK, x + 4f, 58f, x + 10f, 64f, x + 4f, 70f, x - 2f, 64f)
            gfx.poly(v.color, x + 4f, 60f, x + 8f, 64f, x + 4f, 68f, x + 0f, 64f)
            gfx.text("${game.stats[i]}", x + 11, 62, 0xFFFFFF)
        }
        track(w)
        val aura = "${game.earned}"
        val ax = w - 34 - gfx.titleWidth(aura, 1)
        gfx.title(aura, ax + gfx.titleWidth(aura, 1) / 2, 8, 0x54F0D8, 1)
        gfx.poly(INK, ax - 9f, 5f, ax - 2f, 12f, ax - 9f, 19f, ax - 16f, 12f)
        gfx.poly(0x54F0D8, ax - 9f, 8f, ax - 5f, 12f, ax - 9f, 16f, ax - 13f, 12f)
        panel(w - 26, 4, 21, 17)
        gfx.rect(w - 20, 8, 3, 9, 0xFFFFFF)
        gfx.rect(w - 14, 8, 3, 9, 0xFFFFFF)

        val boss = game.boss
        if (boss != null && game.bossSeen) {
            val bw = w / 2
            gfx.title(boss.boss?.name ?: "BOSS", w / 2, 30, 0xF8E8C0, 1)
            gfx.rect(w / 4 - 2, 41, bw + 4, 8, INK)
            gfx.rect(w / 4, 43, bw, 4, 0x501028)
            meter(w / 4, 43, bw, 4, boss.hp / boss.maxHp.toFloat(), 0xF03858)
            for (i in 1..2) gfx.rect(w / 4 + bw * i / 3, 42, 1, 6, INK)
        }
        minimap(w)
        if (game.parrySlow > 0f) parryFlash(w)
        if (game.introT > 0f) townCard(w)
        else if (game.bannerT > 0f) gfx.title(game.banner, w / 2, 78, 0xFFF0A0, if (gfx.titleWidth(game.banner, 2) < w - 20) 2 else 1)
        if (game.hussT > 0f && (game.time * 30).toInt() % 3 != 0) gfx.title("HIT: HUSS RUSH!", w / 2, 80, 0x80F8FF, 2)
        if (game.rushing) rushMeter(w)
        if (game.aiming) gfx.center("AIM WITH THE STICK.  LET GO TO THROW", w / 2, 72, 0xC0F0FF)
        game.nearbyLoot()?.let { lootCard(it) }

        val held = touches.values.firstOrNull { it.stick }
        val sx = held?.ax ?: 50f
        val sy = held?.ay ?: 176f
        gfx.disc(sx, sy, 24f, INK, .35f)
        gfx.ring(sx, sy, 24f, 0xFFF0DC, .55f)
        for ((dx, dy) in listOf(-1 to 0, 1 to 0, 0 to 1, 0 to -1)) gfx.rect((sx + dx * 18 - 1).toInt(), (sy + dy * 18 - 1).toInt(), 3, 3, 0xD8C8F0)
        val kx = if (held != null) (held.x - held.ax).coerceIn(-18f, 18f) else 0f
        val ky = if (held != null) (held.y - held.ay).coerceIn(-18f, 18f) else 0f
        gfx.disc(sx + kx, sy + ky, 10f, 0xFFF0DC, if (held != null) .6f else .3f)

        for (c in controls()) button(c)
    }

    /** One thumb button: a thin ring so the street shows through, with its picture inside. */
    private fun button(c: Control) {
        val pressed = game.input.down(c.b)
        val rush = c.b == Btn.MELEE && (game.hussT > 0f || game.rushing)
        val pulse = if (rush) 2f + sin(time * 18f) * 2f else 0f
        val tone = if (c.b == Btn.USE) 0xF0C040 else if (c.b == Btn.PARRY) 0xFFE880 else if (rush) 0x60F0FF else 0xFFF0DC
        gfx.disc(c.x, c.y, c.r, if (pressed || rush) tone else INK, if (pressed) .45f else .34f)
        gfx.ring(c.x, c.y, c.r + pulse, INK, .6f)
        gfx.ring(c.x, c.y, c.r - 1 + pulse, tone, .8f)
        val x = c.x.toInt(); val y = c.y.toInt()
        fun chevron(ox: Int, oy: Int, up: Boolean) {
            for (i in 0..6) {
                if (up) { gfx.rect(x + ox - i, y + oy + i, 2, 3, tone); gfx.rect(x + ox + i, y + oy + i, 2, 3, tone) }
                else { gfx.rect(x + ox + i, y + oy - 6 + i, 3, 2, tone); gfx.rect(x + ox + i, y + oy + 6 - i, 3, 2, tone) }
            }
        }
        when (c.b) {
            Btn.MELEE -> Art.drawIcon(gfx, game.melee.weapon.art, c.x, c.y)
            Btn.RANGED -> Art.drawIcon(gfx, game.ranged.weapon.art, c.x, c.y)
            Btn.PARRY -> Art.drawIcon(gfx, game.shield.weapon.art, c.x, c.y)
            Btn.JUMP -> { chevron(0, -8, true); chevron(0, -1, true) }
            Btn.ROLL -> { chevron(-7, 0, false); chevron(1, 0, false) }
            Btn.SKILL -> {
                val ready = (1f - (game.skillCd / game.skill.cool).coerceIn(0f, 1f))
                gfx.disc(c.x, c.y, (c.r - 5) * ready, game.skill.color, if (ready >= 1f) .9f else .45f)
                gfx.center("S", x, y - 2, 0xFFFFFF)
            }
            Btn.HEAL -> { gfx.rect(x - 2, y - 7, 4, 3, 0xFF5C70); gfx.rect(x - 4, y - 4, 8, 11, INK); gfx.rect(x - 3, y - 3, 6, 9, 0x30E0A0); gfx.rect(x - 2, y - 1, 2, 5, 0xE8FFF4) }
            else -> gfx.center(c.label, x, y - 2, 0xFFFFFF)
        }
    }

    /** Sits between the stick and the buttons so it never covers the fight. */
    private fun rushMeter(w: Int) {
        val x = w / 2 - 34
        val shake = if ((game.time * 30).toInt() % 2 == 0) 1 else 0
        gfx.title("MASH HIT!", x, 170 + shake, 0xFFF0A0, 2)
        gfx.rect(x - 56, 188, 112, 7, INK)
        gfx.rect(x - 55, 189, (110 * (game.rushLeft / game.rushTime).coerceIn(0f, 1f)).toInt(), 5, 0x60F0FF)
        gfx.title("${game.rushHits}/${game.rushMax}", x, 199, 0x80F8FF, 1)
    }

    /** The night so far: every town from home to the party. */
    private fun track(w: Int) {
        val width = min(170, w - 270)
        val x = w / 2 - width / 2
        val step = width / TOWNS.toFloat()
        val seen = game.town.areas.count { it.visited } / max(1, game.town.areas.size).toFloat()
        val here = (game.tier + seen * .9f) * step
        gfx.rect(x - 1, 8, width + 2, 5, INK)
        gfx.rect(x, 9, here.toInt(), 3, 0xFFD060)
        for (i in 1 until TOWNS) gfx.rect(x + (i * step).toInt(), 9, 1, 3, 0xF4ECFF)
        val hx = x + here.toInt()
        gfx.rect(hx - 3, 6, 7, 9, INK); gfx.rect(hx - 2, 7, 5, 7, 0x54F0D8); gfx.rect(hx - 1, 9, 3, 2, 0x1C0C34)
        val px = x + width + 7f
        gfx.poly(INK, px - 6, 9f, px, 3f, px + 7, 9f, px + 5, 9f, px + 5, 16f, px - 4, 16f, px - 4, 9f)
        gfx.poly(0xFF6AD0, px - 3, 9f, px, 6f, px + 4, 9f, px + 4, 15f, px - 3, 15f)
        gfx.rect(px.toInt() - 1, 11, 3, 4, 0xFFF0A0)
        gfx.center("${game.town.def.name}  HEAT ${save.heat}", w / 2, 18, 0xE0D0F8)
    }

    /** The streets found so far. Mint: you. Red cross: dead end. Gold: a way out. */
    private fun minimap(w: Int) {
        val areas = game.town.areas
        if (areas.isEmpty()) return
        val known = areas.indices.filter { game.town.known(it) }
        val step = 12
        val minX = known.minOf { areas[it].cellX }
        val maxX = known.maxOf { areas[it].cellX }
        val minY = known.minOf { areas[it].cellY }
        val maxY = known.maxOf { areas[it].cellY }
        val bw = (maxX - minX) * step + 15
        val bh = (maxY - minY) * step + 15
        val left = w - bw - 5
        val top = 25
        gfx.rectA(left, top, bw, bh, 0x0C0622, .6f)
        fun px(i: Int) = left + 7 + (areas[i].cellX - minX) * step
        fun py(i: Int) = top + 7 + (areas[i].cellY - minY) * step
        for (i in known) {
            val p = areas[i].parent
            if (p < 0) continue
            gfx.rect(min(px(i), px(p)), min(py(i), py(p)), abs(px(i) - px(p)) + 1, abs(py(i) - py(p)) + 1, 0x8070B0)
        }
        for (i in known) {
            val a = areas[i]
            val x = px(i); val y = py(i)
            val here = i == game.areaIndex
            val color = if (here) 0x54F0D8 else if (!a.visited) 0x403060 else if (a.exit != null) 0xFFC830 else 0xC0B0E8
            gfx.rect(x - 4, y - 4, 9, 9, if (here && (time * 4).toInt() % 2 == 0) 0xFFFFFF else INK)
            gfx.rect(x - 3, y - 3, 7, 7, color)
            if (!a.visited) gfx.center("?", x, y - 2, 0xD0C0F0)
            else if (a.exit != null && !here) gfx.center("E", x, y - 2, INK)
            else if (game.town.dead(i)) for (k in -2..2) { gfx.rect(x + k, y + k, 1, 1, 0xE02C50); gfx.rect(x + k, y - k, 1, 1, 0xE02C50) }
        }
    }

    /** "In this town..." on arrival. */
    private fun townCard(w: Int) {
        val lines = mutableListOf<String>()
        var line = ""
        for (word in "IN THIS TOWN, ${game.town.def.line}".split(" ")) {
            if (line.isNotEmpty() && gfx.width("$line $word") > 210) { lines.add(line); line = word }
            else line = if (line.isEmpty()) word else "$line $word"
        }
        lines.add(line)
        val h = 24 + lines.size * 9
        panel(w / 2 - 115, 44, 230, h, 0x231444, 0xFFD060)
        gfx.title(game.town.def.name, w / 2, 49, 0xFFF0A0, 1)
        lines.forEachIndexed { i, s -> gfx.center(s, w / 2, 63 + i * 9, 0xF4ECFF) }
    }

    /** A white snap, then black bars while the world crawls. */
    private fun parryFlash(w: Int) {
        val t = game.parrySlow / PARRY_SLOW
        if (t > .82f) gfx.rectA(0, 0, w, VH, 0xFFFFFF, (t - .82f) * 3f)
        val bar = (14 * min(1f, t * 2.5f)).toInt()
        gfx.rectA(0, 0, w, bar, 0x000000, .75f)
        gfx.rectA(0, VH - bar, w, bar, 0x000000, .75f)
        gfx.title("PARRY!", w / 2, 90, 0xFFF080, 3)
    }

    private fun meter(x: Int, y: Int, w: Int, h: Int, frac: Float, color: Int) {
        gfx.rect(x, y, (w * frac.coerceIn(0f, 1f)).toInt(), h, color)
        gfx.rect(x, y, (w * frac.coerceIn(0f, 1f)).toInt(), 1, mix(color, 0xFFFFFF, .5f))
    }

    private fun slot(x: Int, y: Int, gear: Gear) {
        panel(x, y, 21, 21, 0x1A0E34, gear.color)
        Art.drawIcon(gfx, gear.weapon.art, x + 10.5f, y + 10.5f)
        for (i in 0 until gear.rarity) gfx.rect(x + 3 + i * 5, y + 17, 3, 2, gear.traits[i].color)
    }

    /** What is on the floor, next to what it would replace. */
    private fun lootCard(item: Loot) {
        val w = gfx.w
        val gear = item.gear
        val x = w / 2 - 92
        if (item.type == Drop.SKILL) {
            val k = Content.skills[item.skill]
            panel(x, 88, 184, 26, 0x231444, k.color)
            gfx.center("${k.name}: ${k.desc}", w / 2, 93, k.color)
            gfx.center("REPLACES ${game.skill.name}", w / 2, 104, 0x9080B0)
        } else if (item.type == Drop.SHARD) {
            gfx.center("VIBE SHARD: RAISE A BUILD STAT", w / 2, 100, 0xFFFFFF)
        } else if (gear != null) {
            val kind = gear.weapon.style
            val old = if (kind == Style.SHIELD) game.shield else if (kind.ranged) game.ranged else game.melee
            val h = 48 + gear.rarity * 8
            panel(x, 86, 184, h, 0x231444, gear.color)
            Art.drawIcon(gfx, gear.weapon.art, x + 14f, 100f)
            gfx.text("${gear.name} LV${gear.level}", x + 28, 91, gear.color)
            gfx.text("${gear.weapon.vibe.title}  ${(gear.weapon.dmg * gear.quality).toInt()} DMG", x + 28, 100, gear.weapon.vibe.color)
            gfx.text(gear.weapon.crit.text + (gear.weapon.inflicts?.let { "  APPLIES ${it.name}" } ?: ""), x + 6, 111, 0xFFD080)
            gear.traits.forEachIndexed { i, t -> gfx.text("${t.title}: ${t.desc}", x + 6, 120 + i * 8, t.color) }
            gfx.text("DROPS ${old.name} (${(old.weapon.dmg * old.quality).toInt()} DMG)", x + 6, 86 + h - 8, 0x9080B0)
        }
    }

    private fun pauseMenu() {
        val w = gfx.w
        gfx.rectA(0, 0, w, VH, 0x0A0418, .8f)
        gfx.title("PAUSED", w / 2, 6, 0xFFF4D8, 3)
        gfx.center("TOWN ${game.tier + 1}/$TOWNS   KOS ${game.kos}   AURA ${game.earned}", w / 2, 32, 0x60F0D8)
        panel(w / 2 - 196, 40, 392, 130)
        var y = 48
        for (gear in listOf(game.melee, game.ranged, game.shield)) {
            Art.drawIcon(gfx, gear.weapon.art, w / 2 - 182f, y + 6f)
            gfx.text("${gear.name}: ${gear.weapon.crit.text}", w / 2 - 170, y, gear.color)
            y += 8
            if (gear.traits.isNotEmpty()) { gfx.text(gear.traits.joinToString("  ") { it.desc }, w / 2 - 170, y, 0xB0A8D0); y += 8 }
            y += 5
        }
        gfx.text("${game.skill.name}: ${game.skill.desc}", w / 2 - 182, y, game.skill.color)
        game.perks.groupBy { it }.entries.toList().forEachIndexed { i, entry ->
            val count = if (entry.value.size > 1) " X${entry.value.size}" else ""
            gfx.text(entry.key + count, w / 2 - 182 + (i % 4) * 94, y + 12 + (i / 4) * 8, 0xC0B0E0)
        }
        button("RESUME", w / 2 - 110, 176, 100, 28, 0x1F7A68) { game.screen = Screen.PLAY }
        button("GIVE UP", w / 2 + 10, 176, 100, 28, 0x80203C) { game.end(false) }
        button(if (save.music == 1) "MUSIC ON" else "MUSIC OFF", w - 76, 6, 70, 18) { save.music = 1 - save.music }
    }

    private fun vibeMenu() {
        backdrop()
        gfx.title("VIBE CHECK", gfx.w / 2, 16, 0xFFF4D8, 3)
        gfx.center("WHAT ARE YOU BUILDING?", gfx.w / 2, 42, 0xD0C0F0)
        val v = Vibe.values()
        cards(v.map { "${it.title} ${game.stats[it.ordinal]}" }, v.map { it.desc }, v.map { it.color }, 0) { game.pickVibe(it) }
    }

    private class Row(val name: String, val desc: String, val state: String, val color: Int, val art: WeaponArt? = null, val action: () -> Unit)

    private fun shopState(name: String, cost: Int, equipped: Boolean, equipLabel: String) =
        if (!save.has(name, cost)) "$cost AURA" else if (equipped) "EQUIPPED" else equipLabel

    private fun gearRows(shields: Boolean): List<Row> = Content.weapons.withIndex()
        .filter { it.index > 0 && (it.value.style == Style.SHIELD) == shields }.map { (i, x) ->
            val thrown = x.style.ranged
            val on = if (shields) save.shield == i else if (thrown) save.ranged == i else save.weapon == i
            Row(x.name, "${x.vibe.title} ${x.dmg}. ${x.crit.text}", shopState(x.name, x.cost, on, "EQUIP"), x.color, x.art) {
                save.buy(x.name, x.cost)
                if (save.has(x.name, x.cost)) { if (shields) save.shield = i else if (thrown) save.ranged = i else save.weapon = i }
                Unit
            }
        }

    private fun rows(): List<Row> = when (tab) {
        1 -> gearRows(false)
        6 -> gearRows(true)
        2 -> Content.skills.mapIndexed { i, x ->
            Row(x.name, x.desc, shopState(x.name, x.cost, save.skill == i, "EQUIP"), x.color) {
                save.buy(x.name, x.cost)
                if (save.has(x.name, x.cost)) save.skill = i
                Unit
            }
        }
        3 -> Content.perks.filter { it.cost > 0 }.map { x ->
            Row(x.name, x.desc, shopState(x.name, x.cost, false, "IN POOL"), 0xC0A0FF) { save.buy(x.name, x.cost); Unit }
        }
        4 -> Content.upgrades.mapIndexed { i, x ->
            val state = if (save.levels[i] >= x.max) "MAXED" else "${save.upgradeCost(i)} AURA"
            Row("${x.name} ${save.levels[i]}/${x.max}", x.desc, state, 0x80FF90) { save.upgrade(i); Unit }
        }
        5 -> Content.outfits.mapIndexed { i, x ->
            Row(x.name, "HOODIE AND SCARF COLOURS", shopState(x.name, x.cost, save.outfit == i, "WEAR"), x.body) {
                save.buy(x.name, x.cost)
                if (save.has(x.name, x.cost)) save.outfit = i
                Unit
            }
        }
        else -> Quests.all.map { q ->
            val state = if (q.name in save.claimed) "DONE" else "${min(q.progress(save), q.goal)}/${q.goal}"
            Row(q.name, "${q.desc} (+${q.reward})", state, 0xFFD060) {}
        }
    }

    private fun title() {
        val w = gfx.w
        bedroom()
        val tabs = listOf("HOME", "WEAPONS", "SKILLS", "PERKS", "GYM", "FITS", "SHIELDS", "QUESTS")
        val tw = (w - 8) / tabs.size
        for ((i, name) in tabs.withIndex()) {
            button(name, 4 + i * tw, 3, tw - 2, 19, if (tab == i) 0x8850C8 else 0x2A1A50) { tab = i; page = 0 }
        }
        if (tab == 0) {
            render.portrait(gfx, Content.outfits[save.outfit], time, w / 5 + 4, 192, Content.weapons[save.weapon].art, 3)
            val mid = w * 2 / 3
            val bob = (sin(time * 2f) * 1.5f).toInt()
            gfx.title("HUSS", mid, 28 + bob, 0x54F0D8, 4)
            gfx.title("VALLEY", mid, 60 + bob, 0xFF5CA8, 4)
            gfx.center("OUTRUN THE FOMO. REACH THE PARTY.", mid, 94, 0xF4ECFF)
            button("RUN!", mid - 65, 104, 130, 34, 0x1F8A70, true) { game.startRun() }
            button("HEAT ${save.heat} / ${save.maxHeat}", mid - 65, 142, 130, 21) { save.heat = (save.heat + 1) % (save.maxHeat + 1) }
            button(if (save.music == 1) "MUSIC ON" else "MUSIC OFF", mid - 65, 166, 130, 18) { save.music = 1 - save.music }
            gfx.center("RUNS ${save.runs}  WINS ${save.wins}  BEST STAGE ${save.best}", mid, 189, 0xE0D0F8)
            gfx.rect(0, 200, w, 16, INK)
            gfx.center("ROLL AS A HIT LANDS, HIT, THEN MASH: HUSS RUSH.", w / 2, 202, 0xC8B8F0)
            gfx.center("HOLD THROW IN THE AIR: BULLET TIME.", w / 2, 209, 0x80F0E0)
            aura(6, 28)
            return
        }
        gfx.rectA(0, 24, w, VH - 24, 0x0C0622, .62f)
        aura(6, 27)
        val list = rows()
        val per = 7
        val pages = max(1, (list.size + per - 1) / per)
        page = page.coerceIn(0, pages - 1)
        for ((j, row) in list.drop(page * per).take(per).withIndex()) {
            val y = 41 + j * 22
            panel(4, y, w - 8, 21, 0x211240, mix(row.color, 0x211240, .45f))
            if (row.art != null) Art.drawIcon(gfx, row.art, 14f, y + 10f) else { gfx.rect(10, y + 6, 8, 9, INK); gfx.rect(11, y + 7, 6, 7, row.color) }
            gfx.text(row.name, 26, y + 8, 0xFFFFFF)
            gfx.text(row.desc, 122, y + 8, 0xC0B0E8)
            gfx.text(row.state, w - 12 - gfx.width(row.state), y + 8, 0xFFD870)
            hots.add(Hot(4, y, w - 8, 21, row.action))
        }
        if (pages > 1) {
            button("<", w / 2 - 70, 198, 40, 16) { page = (page + pages - 1) % pages }
            gfx.center("${page + 1}/$pages", w / 2, 204, 0xFFFFFF)
            button(">", w / 2 + 30, 198, 40, 16) { page = (page + 1) % pages }
        }
    }

    private fun aura(x: Int, y: Int) {
        val s = "AURA ${save.aura}"
        gfx.title(s, x + gfx.titleWidth(s, 1) / 2 + 1, y + 2, 0x54F0D8, 1)
    }

    /** Home: your room at golden hour, the party visible out of the window. */
    private fun bedroom() {
        val w = gfx.w
        for (y in 0 until VH) gfx.rect(0, y, w, 1, mix(0x1C0E38, 0x4A2458, y / VH.toFloat()))
        var x = 6
        while (x < w) { gfx.rect(x, 0, 1, 170, 0x2A1448); x += 24 }
        // Window.
        val wx = w / 5 - 46; val wy = 46
        gfx.rect(wx - 4, wy - 4, 118, 86, INK); gfx.rect(wx - 2, wy - 2, 114, 82, 0xA8587C)
        val sky = Districts.of(0).sky
        for (j in 0 until 78) for (i in 0 until 110) {
            val t = j / 78f * (sky.size - 1)
            val k = t.toInt().coerceAtMost(sky.size - 2)
            gfx.set(wx + i, wy + j, sky[if (t - k > bayer(i, j)) k + 1 else k])
        }
        gfx.disc(wx + 40f, wy + 52f, 13f, 0xFFF0B0)
        gfx.poly(0x73305F, wx + 0f, wy + 78f, wx + 30f, wy + 58f, wx + 76f, wy + 42f, wx + 110f, wy + 46f, wx + 110f, wy + 78f)
        gfx.rect(wx + 78, wy + 31, 18, 13, 0x2E1648); gfx.poly(0x2E1648, wx + 76f, wy + 32f, wx + 87f, wy + 22f, wx + 98f, wy + 32f)
        for (i in 0..2) gfx.rect(wx + 81 + i * 5, wy + 35, 3, 4, if ((time * 3).toInt() % 3 == i) 0xFF6AD0 else 0xFFF0A0)
        for (i in 0 until 8) gfx.rect(wx + i * 14, wy + 66 + hash(i) % 8, if (i == 7) 12 else 13, 12 - hash(i) % 8, 0x3C1C52)
        gfx.rect(wx + 54, wy, 2, 78, 0xA8587C); gfx.rect(wx, wy + 38, 110, 2, 0xA8587C)
        gfx.rect(wx - 8, wy + 82, 126, 5, INK); gfx.rect(wx - 7, wy + 82, 124, 3, 0xD07890)
        gfx.glow(wx + 55f, wy + 40f, 120f, 0xFF8850, .3f)
        // Floor and rug.
        gfx.rect(0, 172, w, 44, 0x3A1C40); gfx.rect(0, 172, w, 2, 0xC87088)
        var fy = 182
        while (fy < VH) { gfx.rect(0, fy, w, 1, 0x2A1232); fy += 10 }
        val cx = w / 5f + 4
        gfx.poly(0x1F6A72, cx - 50, 186f, cx + 60, 186f, cx + 72, 198f, cx - 62, 198f)
        gfx.poly(0x2E8A8C, cx - 44, 189f, cx + 54, 189f, cx + 62, 195f, cx - 52, 195f)
        // Bed, a poster and a lamp.
        val bx = w - 70
        gfx.frame(bx + 4, 136, 14, 46, 0x6A3058, 0xA8587C); gfx.frame(bx + 10, 158, 58, 24, 0xE8485C, 0xFF90A0)
        gfx.frame(bx + 18, 150, 28, 12, 0xF4ECFF, 0xFFFFFF)
        gfx.frame(w - 50, 42, 40, 52, 0x141038, 0xFFD060); gfx.title("H", w - 30, 58, 0xFF5CA8, 3)
        gfx.glow(w - 26f, 120f, 46f, 0xFFB060, .4f)
    }

    private fun cards(titles: List<String>, lines: List<String>, colors: List<Int>, kind: Int, pick: (Int) -> Unit) {
        val w = gfx.w
        val cw = (w - 40) / 3
        for (i in titles.indices) {
            val x = 10 + i * (cw + 10)
            val y = 56 + (sin(time * 2.4f + i * 1.7f) * 2f).toInt()
            val color = colors[i]
            panel(x, y, cw, 140, 0x2A1854, color)
            val cx = x + cw / 2
            gfx.glow(cx.toFloat(), y + 40f, 44f, color, .35f)
            emblem(cx.toFloat(), y + 40f, color, kind, i)
            val title = titles[i]
            if (gfx.titleWidth(title, 1) < cw - 8) gfx.title(title, cx, y + 74, color, 1) else gfx.center(title, cx, y + 76, color)
            var line = ""
            var ly = y + 94
            for (word in lines[i].split(" ")) {
                if (line.isNotEmpty() && gfx.width("$line $word") > cw - 14) {
                    gfx.center(line, cx, ly, 0xE0D8F8)
                    ly += 9
                    line = word
                } else line = if (line.isEmpty()) word else "$line $word"
            }
            gfx.center(line, cx, ly, 0xE0D8F8)
            hots.add(Hot(x, 56, cw, 140) { pick(i) })
        }
    }

    /** The picture on a card: a gem for a vibe, a potion for a perk, a doorway for a route. */
    private fun emblem(x: Float, y: Float, c: Int, kind: Int, i: Int) {
        val light = mix(c, 0xFFFFFF, .5f)
        when (kind) {
            0 -> {
                gfx.poly(INK, x, y - 24, x + 18, y, x, y + 24, x - 18, y)
                gfx.poly(c, x, y - 21, x + 15, y, x, y + 21, x - 15, y)
                gfx.poly(light, x, y - 21, x, y, x - 15, y)
                gfx.poly(shade(c, .7f), x, y, x + 15, y, x, y + 21)
            }
            1 -> {
                gfx.rect(x.toInt() - 6, y.toInt() - 22, 12, 12, INK); gfx.rect(x.toInt() - 4, y.toInt() - 20, 8, 12, 0x9890C8)
                gfx.rect(x.toInt() - 5, y.toInt() - 24, 10, 5, 0xC07848)
                gfx.disc(x, y + 6, 18f, INK); gfx.disc(x, y + 6, 16f, 0x9890C8); gfx.disc(x, y + 8, 13f, c)
                for (b in 0..3) { val t = (time * .7f + b * .27f + i * .1f) % 1f; gfx.rect((x - 6 + b * 4).toInt(), (y + 16 - t * 18).toInt(), 2, 2, light) }
                gfx.rect(x.toInt() - 10, y.toInt() - 2, 3, 7, 0xFFFFFF)
            }
            else -> {
                gfx.disc(x, y - 8, 18f, INK); gfx.rect(x.toInt() - 18, y.toInt() - 8, 37, 32, INK)
                gfx.disc(x, y - 8, 15f, c); gfx.rect(x.toInt() - 15, y.toInt() - 8, 31, 32, c)
                gfx.disc(x, y - 6, 11f, shade(c, .4f)); gfx.rect(x.toInt() - 11, y.toInt() - 6, 23, 30, shade(c, .4f))
                for (k in 0 until 7) { val t = (time * .6f + k / 7f) % 1f; gfx.rect((x + sin(k * 2.4f + time) * 8).toInt(), (y + 20 - t * 30).toInt(), 2, 2, light) }
            }
        }
    }

    private fun perkMenu() {
        backdrop()
        gfx.title("PICK A PERK", gfx.w / 2, 22, 0x60F0D8, 3)
        val colors = intArrayOf(0x54F0D8, 0xFF5CA8, 0xFFD060)
        gfx.center("LEAVING ${game.town.def.name}.  ${game.perksLeft} TO PICK", gfx.w / 2, 46, 0xD0C0F0)
        cards(game.perkChoices.map { it.name }, game.perkChoices.map { it.desc }, game.perkChoices.indices.map { colors[it % 3] }, 1) { game.pickPerk(it) }
    }

    private fun overMenu() {
        val w = gfx.w
        skyline.draw(gfx, if (game.won) 4 else game.biomeIndex, time, (time * 10).toInt(), 0)
        if (game.won) {
            gfx.rect(0, 196, w, 20, 0x1C0830); gfx.rect(0, 196, w, 1, 0x40F0D0)
            render.portrait(gfx, Content.outfits[save.outfit], time * 3, 44, 196, Content.weapons[save.weapon].art, 2)
            for (i in 0 until 60) { val h = hash(i); gfx.rect(h % w, ((h / 911 % VH) + time * (20 + h % 30)).toInt() % VH, 2, 3, intArrayOf(0xFF60E0, 0x40F0FF, 0xFFF060)[i % 3]) }
        } else {
            gfx.rectA(0, 0, w, VH, 0x12062A, .7f)
            for (i in 0 until 14) {
                val h = hash(i + 31)
                val x = Math.floorMod((h % 900 + time * (8 + h % 12)).toInt(), w + 60) - 40
                val y = h / 977 % (VH - 14)
                gfx.frame(x, y, 30, 13, 0x3C1C68, 0x8A2AD0)
                gfx.rect(x + 6, y + 4, 18, 2, 0xA070D0); gfx.disc(x + 29f, y.toFloat(), 3f, 0xFF2850)
            }
        }
        val head = if (game.won) "YOU MADE IT" else "THE FOMO GOT YOU"
        gfx.title(head, w / 2, 24, if (game.won) 0x60F0D8 else 0xFF5C98, 3)
        gfx.center("TOWN ${game.tier + 1}/$TOWNS   KOS ${game.kos}   +${game.earned} AURA", w / 2, 60, 0xFFFFFF)
        if (game.won) gfx.center("TO THE PARTY.  HEAT ${save.maxHeat} UNLOCKED", w / 2, 74, 0xFFD060)
        game.questNotes.take(6).forEachIndexed { i, s -> gfx.center("QUEST: $s", w / 2, 92 + i * 10, 0xFFD060) }
        button("BACK HOME", w / 2 - 130, 166, 120, 28) { game.screen = Screen.TITLE; tab = 0 }
        button("RUN IT BACK", w / 2 + 10, 166, 120, 28, 0x1F8A70) { game.startRun() }
    }
}
