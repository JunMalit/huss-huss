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
            Screen.ROUTE -> routeMenu()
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
        for (t in touches.values) {
            if (t.stick) {
                val dx = t.x - t.ax
                val dy = t.y - t.ay
                if (dx < -7) on.add(Btn.LEFT)
                if (dx > 7) on.add(Btn.RIGHT)
                if (dy > 16) on.add(Btn.DOWN)
            } else {
                val c = t.control
                if (c != null) on.add(c)
            }
        }
        for (b in Btn.values()) game.input.set(b, b in on)
    }

    // ---- drawing helpers ----

    private fun panel(x: Int, y: Int, w: Int, h: Int, fill: Int = 0x221838, edge: Int = 0x6A50A0) {
        gfx.rect(x, y, w, h, edge)
        gfx.rect(x + 1, y + 1, w - 2, h - 2, fill)
        gfx.rect(x + 1, y + 1, w - 2, 1, shade(fill, 1.5f))
    }

    private fun button(label: String, x: Int, y: Int, w: Int, h: Int, fill: Int = 0x3A2860, action: () -> Unit) {
        panel(x, y, w, h, fill)
        gfx.center(label, x + w / 2, y + h / 2 - 2, 0xFFFFFF)
        hots.add(Hot(x, y, w, h, action))
    }

    private fun backdrop() {
        for (y in 0 until VH) gfx.rect(0, y, gfx.w, 1, mix(0x0E0A1E, 0x3A1E50, y / VH.toFloat()))
        for (i in 0 until 50) {
            val h = hash(i)
            gfx.blend(h % gfx.w, Math.floorMod((h / 613 % VH - time * (4 + h % 7)).toInt(), VH), 0x80F0E0, .45f)
        }
    }

    private fun meter(x: Int, y: Int, w: Int, h: Int, frac: Float, color: Int) {
        gfx.rect(x, y, (w * frac.coerceIn(0f, 1f)).toInt(), h, color)
        gfx.rect(x, y, (w * frac.coerceIn(0f, 1f)).toInt(), 1, shade(color, 1.4f))
    }

    // ---- screens ----

    private fun hud() {
        val w = gfx.w
        val barW = min(160, (game.maxHp * 1.1f).toInt())
        panel(5, 5, barW + 4, 10, 0x200C18, 0x000000)
        meter(7, 7, barW, 6, (game.hp + game.recover) / game.maxHp, 0xE89030)
        meter(7, 7, barW, 6, game.hp / game.maxHp, if (game.hp < game.maxHp * .3f) 0xFF3050 else 0x48D068)
        gfx.text("${max(0, ceil(game.hp).toInt())}/${game.maxHp.toInt()}", 10, 7, 0xFFFFFF)
        for (i in 0 until game.maxFlasks) {
            val x = 7 + i * 8
            gfx.rect(x + 1, 18, 3, 2, 0xC0C0D0)
            gfx.rect(x, 20, 5, 7, if (i < game.flasks) 0x40E080 else 0x302838)
        }
        slot(6, 30, game.melee, 0f)
        slot(29, 30, game.ranged, 0f)
        slot(52, 30, game.shield, 0f)
        panel(75, 30, 21, 21, 0x181028, game.skill.color)
        gfx.disc(85.5f, 40.5f, 7f * (1f - (game.skillCd / game.skill.cool).coerceIn(0f, 1f)), game.skill.color)
        for ((i, v) in Vibe.values().withIndex()) {
            gfx.disc(10f + i * 22, 58f, 3.5f, v.color)
            gfx.text("${game.stats[i]}", 16 + i * 22, 56, 0xFFFFFF)
        }
        gfx.center("${game.biome.name} ${game.depth % 2 + 1}  HEAT ${save.heat}", w / 2, 6, 0xD0C8E8)
        gfx.text("AURA ${game.earned}", w - 100, 6, 0x60F0D8)
        panel(w - 26, 4, 20, 16)
        gfx.rect(w - 20, 8, 3, 8, 0xFFFFFF)
        gfx.rect(w - 14, 8, 3, 8, 0xFFFFFF)

        val boss = game.boss
        if (boss != null && game.bossSeen) {
            val bw = w / 2
            panel(w / 4 - 2, 24, bw + 4, 9, 0x200C18, 0x000000)
            meter(w / 4, 26, bw, 5, boss.hp / boss.maxHp.toFloat(), 0xE83858)
            gfx.center(boss.boss?.name ?: "BOSS", w / 2, 36, 0xFF90A0)
        }
        if (game.bannerT > 0f) gfx.center(game.banner, w / 2, 62, 0xFFF0A0, if (gfx.width(game.banner, 2) < w - 20) 2 else 1)
        if (game.flurryT > 0f && (game.time * 30).toInt() % 3 != 0) gfx.center("PRESS HIT: FLURRY RUSH!", w / 2, 82, 0x80F8FF, 2)
        game.nearbyLoot()?.let { lootCard(it) }

        for (t in touches.values) if (t.stick) {
            gfx.disc(t.ax, t.ay, 24f, 0xFFFFFF, .12f)
            gfx.disc(t.ax + (t.x - t.ax).coerceIn(-18f, 18f), t.ay + (t.y - t.ay).coerceIn(-18f, 18f), 10f, 0xFFFFFF, .35f)
        }
        if (touches.values.none { it.stick }) {
            gfx.disc(50f, 176f, 24f, 0xFFFFFF, .08f)
            gfx.center("MOVE", 50, 174, 0xB0A8C8)
        }
        for (c in controls()) {
            val pressed = game.input.down(c.b)
            gfx.disc(c.x, c.y, c.r, 0x100818, .42f)
            val tone = if (c.b == Btn.USE) 0xF0C040 else if (c.b == Btn.PARRY) 0xFFE880 else if (c.b == Btn.MELEE && game.flurryT > 0f) 0x40F0FF else 0xFFFFFF
            gfx.disc(c.x, c.y, c.r - 2, tone, if (pressed || c.b == Btn.MELEE && game.flurryT > 0f) .5f else .15f)
            gfx.ring(c.x, c.y, c.r, tone, .35f)
            if (c.b == Btn.MELEE) Art.drawIcon(gfx, game.melee.weapon.art, c.x, c.y - 8)
            if (c.b == Btn.RANGED) Art.drawIcon(gfx, game.ranged.weapon.art, c.x, c.y - 6)
            if (c.b == Btn.PARRY) Art.drawIcon(gfx, game.shield.weapon.art, c.x, c.y - 7)
            if (c.b == Btn.SKILL) {
                gfx.disc(c.x, c.y, (c.r - 4) * (1f - (game.skillCd / game.skill.cool).coerceIn(0f, 1f)), game.skill.color, .45f)
            }
            val low = c.b == Btn.MELEE || c.b == Btn.RANGED || c.b == Btn.PARRY
            gfx.center(c.label, c.x.toInt(), c.y.toInt() + if (low) 7 else -2, 0xFFFFFF)
        }
    }

    private fun slot(x: Int, y: Int, gear: Gear, dim: Float) {
        panel(x, y, 21, 21, 0x181028, gear.color)
        Art.drawIcon(gfx, gear.weapon.art, x + 10.5f, y + 10.5f)
        for (i in 0 until gear.rarity) gfx.rect(x + 2 + i * 5, y + 18, 3, 2, gear.traits[i].color)
    }

    /** What is on the floor, next to what it would replace. */
    private fun lootCard(item: Loot) {
        val w = gfx.w
        val gear = item.gear
        val x = w / 2 - 92
        if (item.type == Drop.SKILL) {
            val k = Content.skills[item.skill]
            panel(x, 88, 184, 26, 0x1C1230, k.color)
            gfx.center("${k.name}: ${k.desc}", w / 2, 93, k.color)
            gfx.center("REPLACES ${game.skill.name}", w / 2, 104, 0x9080B0)
        } else if (item.type == Drop.SHARD) {
            gfx.center("VIBE SHARD: RAISE A BUILD STAT", w / 2, 100, 0xFFFFFF)
        } else if (gear != null) {
            val kind = gear.weapon.style
            val old = if (kind == Style.SHIELD) game.shield else if (kind.ranged) game.ranged else game.melee
            val h = 46 + gear.rarity * 8
            panel(x, 86, 184, h, 0x1C1230, gear.color)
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
        gfx.rectA(0, 0, w, VH, 0x08040E, .82f)
        gfx.center("PAUSED", w / 2, 8, 0xFFFFFF, 3)
        gfx.center("STAGE ${game.depth + 1}/${Content.STAGES}   KOS ${game.kos}   AURA ${game.earned}", w / 2, 30, 0x60F0D8)
        var y = 42
        for (gear in listOf(game.melee, game.ranged, game.shield)) {
            gfx.text("${gear.name}: ${gear.weapon.crit.text}", w / 2 - 180, y, gear.color)
            y += 8
            if (gear.traits.isNotEmpty()) { gfx.text(gear.traits.joinToString("  ") { it.desc }, w / 2 - 172, y, 0xB0A8D0); y += 8 }
            y += 2
        }
        gfx.text("${game.skill.name}: ${game.skill.desc}", w / 2 - 180, y, game.skill.color)
        game.perks.groupBy { it }.entries.toList().forEachIndexed { i, entry ->
            val count = if (entry.value.size > 1) " X${entry.value.size}" else ""
            gfx.text(entry.key + count, w / 2 - 180 + (i % 4) * 92, y + 12 + (i / 4) * 8, 0xC0B0E0)
        }
        button("RESUME", w / 2 - 110, 176, 100, 26, 0x2A7060) { game.screen = Screen.PLAY }
        button("GIVE UP", w / 2 + 10, 176, 100, 26, 0x702038) { game.end(false) }
        button(if (save.music == 1) "MUSIC ON" else "MUSIC OFF", w - 76, 6, 70, 18) { save.music = 1 - save.music }
    }

    private fun vibeMenu() {
        backdrop()
        gfx.center("VIBE CHECK", gfx.w / 2, 24, 0xFFFFFF, 3)
        gfx.center("WHAT ARE YOU BUILDING?", gfx.w / 2, 44, 0xC0B0E0)
        val v = Vibe.values()
        cards(v.map { "${it.title} ${game.stats[it.ordinal]}" }, v.map { it.desc }, 0xFFFFFF) { game.pickVibe(it) }
        val cw = (gfx.w - 40) / 3
        for ((i, x) in v.withIndex()) gfx.disc(10f + i * (cw + 10) + cw / 2, 150f, 10f, x.color)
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
            Row(x.name, "HOODIE COLOURS", shopState(x.name, x.cost, save.outfit == i, "WEAR"), x.body) {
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
        backdrop()
        val tabs = listOf("HOME", "WEAPONS", "SKILLS", "PERKS", "GYM", "FITS", "SHIELDS", "QUESTS")
        val tw = (w - 8) / tabs.size
        for ((i, name) in tabs.withIndex()) {
            button(name, 4 + i * tw, 4, tw - 2, 18, if (tab == i) 0x7048B0 else 0x2A1C48) { tab = i; page = 0 }
        }
        gfx.text("AURA ${save.aura}", 6, 28, 0x60F0D8, 2)
        if (tab == 0) {
            render.portrait(gfx, Content.outfits[save.outfit], time, 76, 176)
            val mid = w / 2 + 50
            gfx.center("HUSS VALLEY", mid + 2, 42, 0xB03070, 5)
            gfx.center("HUSS VALLEY", mid, 40, 0x60F0D8, 5)
            gfx.center("OUTRUN THE FOMO. REACH THE PARTY.", mid, 72, 0xD0C0E8)
            gfx.center("RUNS ${save.runs}  WINS ${save.wins}  BEST STAGE ${save.best}", mid, 86, 0xA090C0)
            button("RUN!", mid - 60, 102, 120, 36, 0x2A7060) { game.startRun() }
            button("HEAT ${save.heat} / ${save.maxHeat}", mid - 60, 146, 120, 22) { save.heat = (save.heat + 1) % (save.maxHeat + 1) }
            button(if (save.music == 1) "MUSIC ON" else "MUSIC OFF", mid - 60, 174, 120, 18) { save.music = 1 - save.music }
            gfx.center("PARRY AS A HIT LANDS.  ROLL AS A HIT LANDS, THEN HIT: FLURRY RUSH", w / 2, 204, 0x8878A8)
            return
        }
        val list = rows()
        val per = 7
        val pages = max(1, (list.size + per - 1) / per)
        page = page.coerceIn(0, pages - 1)
        for ((j, row) in list.drop(page * per).take(per).withIndex()) {
            val y = 42 + j * 22
            panel(4, y, w - 8, 20)
            if (row.art != null) Art.drawIcon(gfx, row.art, 11f, y + 10f) else gfx.rect(8, y + 4, 4, 12, row.color)
            gfx.text(row.name, 22, y + 7, 0xFFFFFF)
            gfx.text(row.desc, 118, y + 7, 0xB0A0D0)
            gfx.text(row.state, w - 10 - gfx.width(row.state), y + 7, 0xFFD870)
            hots.add(Hot(4, y, w - 8, 20, row.action))
        }
        if (pages > 1) {
            button("<", w / 2 - 70, 198, 40, 16) { page = (page + pages - 1) % pages }
            gfx.center("${page + 1}/$pages", w / 2, 204, 0xFFFFFF)
            button(">", w / 2 + 30, 198, 40, 16) { page = (page + 1) % pages }
        }
    }

    private fun cards(titles: List<String>, lines: List<String>, color: Int, pick: (Int) -> Unit) {
        val w = gfx.w
        val cw = (w - 40) / 3
        for (i in titles.indices) {
            val x = 10 + i * (cw + 10)
            panel(x, 56, cw, 120, 0x2A1C48, color)
            gfx.center(titles[i], x + cw / 2, 76, color)
            var line = ""
            var y = 104
            for (word in lines[i].split(" ")) {
                if (line.isNotEmpty() && gfx.width("$line $word") > cw - 12) {
                    gfx.center(line, x + cw / 2, y, 0xD8D0F0)
                    y += 9
                    line = word
                } else line = if (line.isEmpty()) word else "$line $word"
            }
            gfx.center(line, x + cw / 2, y, 0xD8D0F0)
            hots.add(Hot(x, 56, cw, 120) { pick(i) })
        }
    }

    private fun perkMenu() {
        backdrop()
        gfx.center("PICK A PERK", gfx.w / 2, 24, 0x60F0D8, 3)
        cards(game.perkChoices.map { it.name }, game.perkChoices.map { it.desc }, 0x60F0D8) { game.pickPerk(it) }
    }

    private fun routeMenu() {
        backdrop()
        gfx.center("WHICH WAY?", gfx.w / 2, 24, 0xFFD060, 3)
        gfx.center("STAGE ${game.depth + 2} OF ${Content.STAGES}", gfx.w / 2, 44, 0xC0B0E0)
        cards(game.routeChoices.map { it.title }, game.routeChoices.map { it.desc }, 0xFFD060) { game.pickRoute(it) }
    }

    private fun overMenu() {
        val w = gfx.w
        backdrop()
        gfx.center(if (game.won) "YOU MADE IT TO THE PARTY" else "THE FOMO GOT YOU", w / 2, 30, if (game.won) 0x60F0D8 else 0xFF5080, 3)
        gfx.center("STAGE ${game.depth + 1}/${Content.STAGES}   KOS ${game.kos}   +${game.earned} AURA", w / 2, 66, 0xFFFFFF)
        if (game.won) gfx.center("HEAT ${save.maxHeat} UNLOCKED", w / 2, 80, 0xFFD060)
        game.questNotes.take(6).forEachIndexed { i, s -> gfx.center("QUEST: $s", w / 2, 96 + i * 10, 0xFFD060) }
        button("BACK TO TOWN", w / 2 - 130, 170, 120, 28) { game.screen = Screen.TITLE; tab = 0 }
        button("RUN IT BACK", w / 2 + 10, 170, 120, 28, 0x2A7060) { game.startRun() }
    }
}
