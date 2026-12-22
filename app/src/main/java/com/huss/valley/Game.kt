package com.huss.valley
import kotlin.math.*
import kotlin.random.Random

enum class Screen { HUB, PLAY, PICK, OVER }
enum class Kind { WALKER, HOPPER, FLYER, THROWER, CHARGER, BOSS }
class Body(var x: Float, var y: Float, val w: Float, val h: Float, var vx: Float = 0f, var vy: Float = 0f)
class Enemy(val kind: Kind, val b: Body, var hp: Int) { var t = 0f; var hurt = 0f }
class Shot(val b: Body, val friendly: Boolean, val dmg: Int) { var life = 2.5f }
class Input { var left = false; var right = false; var jump = false; var attack = false; var huss = false }

class Game(val save: Save, private var rng: Random = Random.Default) {
    var screen = Screen.HUB
    val input = Input()
    var depth = 0
    var level = Level.generate(rng, 0)
    val p = Body(32f, 100f, 10f, 18f)
    var hp = 10; var maxHp = 10
    var stamina = 1f; var chaser = -120f; var face = 1; var swing = 0f; var invuln = 0f
    var earned = 0; var kos = 0; var won = false; var time = 0f
    val enemies = mutableListOf<Enemy>(); val shots = mutableListOf<Shot>()
    val relics = mutableListOf<String>(); var choices = listOf<Relic>()
    private var cool = 0f; private var dash = 0f; private var jumpWas = false; private var hussWas = false
    private var ground = false; private var airJump = false; private var safeX = 32f; private var revived = false

    val biome get() = Content.biomes[depth % Content.biomes.size]
    val weapon get() = Content.weapons[save.weapon]
    val boss get() = enemies.firstOrNull { it.kind == Kind.BOSS }
    private fun has(r: String) = r in relics

    fun startRun() {
        depth = 0; maxHp = 10; hp = 10; earned = 0; kos = 0; won = false; revived = false; relics.clear()
        loadLevel()
    }

    private fun loadLevel() {
        level = Level.generate(rng, depth)
        p.x = 32f; p.y = 100f; p.vx = 0f; p.vy = 0f; safeX = 32f
        chaser = -120f; stamina = 1f; enemies.clear(); shots.clear(); screen = Screen.PLAY
        val kinds = min(5, 2 + depth)
        var x = 18
        while (x < level.arena - 4) {
            if (level.ground[x] < ROWS && !level.spike[x]) {
                val k = Kind.values()[rng.nextInt(kinds)]
                val y = level.ground[x] * TILE - if (k == Kind.FLYER) 56f else 16f
                enemies.add(Enemy(k, Body(x * TILE.toFloat(), y, 12f, 16f, vx = -30f), 3 + depth + save.heat * 2))
            }
            x += rng.nextInt(7, max(8, 13 - depth - save.heat))
        }
        val bx = (level.width - 8) * TILE.toFloat()
        val by = level.ground[level.width - 8] * TILE - 32f
        enemies.add(Enemy(Kind.BOSS, Body(bx, by, 24f, 32f), 30 + depth * 18 + save.heat * 20))
    }

    fun pick(i: Int) {
        val r = choices.getOrNull(i) ?: return
        relics.add(r.name)
        if (r.name == "Protein") { maxHp += 2; hp = min(maxHp, hp + 2) }
        if (r.name == "Water Jug") hp = maxHp
        depth++; loadLevel()
    }

    private fun hit(n: Int) {
        if (invuln > 0f || dash > 0f) return
        hp -= n; invuln = if (has("Headband")) 1.6f else .9f
        if (hp > 0) return
        if (has("Second Wind") && !revived) { revived = true; hp = maxHp / 2; invuln = 2f } else end(false)
    }

    private fun end(win: Boolean) {
        won = win; screen = Screen.OVER
        save.aura += earned; save.best = max(save.best, depth + 1)
        if (win && save.heat == save.maxHeat) save.maxHeat++
    }

    private fun gain(n: Int) { earned += if (has("Aura Farm")) n * 3 / 2 else n }

    private fun damage(e: Enemy, n: Int) {
        if (e.hurt > 0f) return
        e.hp -= n; e.hurt = .18f
        if (e.hp > 0) return
        kos++; gain(if (e.kind == Kind.BOSS) 40 + depth * 15 + save.heat * 20 else 3 + save.heat)
        if (has("Leech Band") && kos % 6 == 0) hp = min(maxHp, hp + 1)
    }

    private fun overlap(a: Body, b: Body) = a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y

    fun step(dt: Float) {
        if (screen != Screen.PLAY) return
        time += dt
        cool -= dt; swing -= dt; invuln -= dt; dash -= dt
        stamina = min(1f, stamina + dt * if (has("Big Lungs")) .8f else .45f)
        var dir = 0
        if (input.left) dir--
        if (input.right) dir++
        if (dir != 0) face = dir
        if (input.huss && !hussWas && stamina >= .5f) { stamina -= .5f; dash = .22f }
        hussWas = input.huss
        p.vx = if (dash > 0f) face * 260f else dir * if (has("Fresh Kicks")) 112f else 90f
        if (input.jump && !jumpWas) {
            if (ground) p.vy = -265f else if (airJump) { p.vy = -240f; airJump = false }
        }
        jumpWas = input.jump
        move(dt)
        if (input.attack && cool <= 0f) attack()
        updateEnemies(dt)
        for (s in shots) {
            s.life -= dt; s.b.x += s.b.vx * dt
            if (s.friendly) for (e in enemies) { if (e.hp > 0 && overlap(s.b, e.b)) { damage(e, s.dmg); s.life = 0f } }
            else if (overlap(s.b, p)) { hit(1); s.life = 0f }
        }
        shots.removeAll { it.life <= 0f }
        val bossAlive = boss != null
        enemies.removeAll { it.hp <= 0 }
        // The FOMO wall stops at the boss arena.
        val limit = (level.arena - 8) * TILE.toFloat()
        chaser = min(limit, max(p.x - 220f, chaser + dt * (30f + depth * 4 + save.heat * 5)))
        if (p.x < chaser) { hit(2); p.x = chaser + 24f }
        if (screen == Screen.PLAY && bossAlive && boss == null) cleared()
    }

    private fun cleared() {
        if (depth == Content.biomes.lastIndex) { gain(150); end(true); return }
        hp = min(maxHp, hp + 3)
        choices = Content.relics.filter { save.has(it.name, it.cost) && (it.name !in relics || it.name in listOf("Protein", "Creatine", "Water Jug")) }
            .shuffled(rng).take(3)
        screen = Screen.PICK
    }

    private fun move(dt: Float) {
        val nx = (p.x + p.vx * dt).coerceIn(0f, level.width * TILE - p.w)
        val edge = if (p.vx > 0) nx + p.w else nx
        if (level.ground[level.col(edge)] * TILE >= p.y + p.h - 1) p.x = nx
        val old = p.y + p.h
        p.vy = min(360f, p.vy + 700f * dt); p.y += p.vy * dt
        ground = false
        val cols = listOf(level.col(p.x), level.col(p.x + p.w - 1))
        for (c in cols) for (row in intArrayOf(level.ground[c], level.plat[c])) {
            val top = row * TILE.toFloat()
            if (row in 0 until ROWS && p.vy >= 0 && old <= top + 1 && p.y + p.h >= top) {
                p.y = top - p.h; p.vy = 0f; ground = true
            }
        }
        if (ground) {
            airJump = has("Double Jump")
            val c = level.col(p.x + p.w / 2)
            if (level.spike[c] && p.y + p.h >= level.ground[c] * TILE - 1) hit(2)
            else if (cols.all { level.ground[it] < ROWS && !level.spike[it] }) safeX = p.x
        }
        if (p.y > ROWS * TILE + 20) { p.x = safeX; p.y = 60f; p.vy = 0f; invuln = 0f; dash = 0f; hit(2) }
    }

    private fun attack() {
        val w = weapon
        val dmg = w.dmg + relics.count { it == "Creatine" }
        cool = w.cool * if (has("Quick Hands")) .7f else 1f
        swing = .14f
        if (w.ranged) shots.add(Shot(Body(p.x, p.y + 6, 6f, 6f, vx = face * 220f), true, dmg))
        else {
            val box = Body(if (face > 0) p.x + p.w else p.x - w.reach, p.y - 4, w.reach, p.h + 8)
            for (e in enemies) if (overlap(box, e.b) || overlap(p, e.b)) damage(e, dmg)
        }
    }

    private fun updateEnemies(dt: Float) {
        for (e in enemies) {
            val b = e.b
            if (abs(b.x - p.x) > 220f) continue
            e.t += dt; e.hurt -= dt
            val to = if (p.x < b.x) -1f else 1f
            val floor = level.ground[level.col(b.x + b.w / 2)] * TILE - b.h
            when (e.kind) {
                Kind.WALKER, Kind.CHARGER -> {
                    if (e.kind == Kind.CHARGER) b.vx = to * if (e.t % 2.5f > 1.6f) 120f else 12f
                    val front = level.ground[level.col(if (b.vx > 0) b.x + b.w + 2 else b.x - 2)]
                    if (front * TILE == (b.y + b.h).toInt()) b.x += b.vx * dt else b.vx = -b.vx
                }
                Kind.HOPPER -> {
                    if (b.y >= floor && e.t > 1.3f) { b.vy = -220f; e.t = 0f }
                    b.vy += 700f * dt; b.y = min(floor, b.y + b.vy * dt)
                    val nx = b.x + to * 35f * dt
                    if (b.y < floor && level.ground[level.col(nx + b.w / 2)] < ROWS) b.x = nx
                }
                Kind.FLYER -> { b.x += to * 30f * dt; b.y += (sin(e.t * 3) * 40f + (p.y - b.y) * .3f) * dt }
                Kind.THROWER -> if (e.t > 2f) { e.t = 0f; throwAt(b, b.y + 6, to) }
                Kind.BOSS -> boss(e, dt, to, floor)
            }
            if (e.hp > 0 && overlap(p, b)) {
                if (dash > 0f && has("Huss Strike")) damage(e, 4) else hit(if (e.kind == Kind.BOSS) 2 else 1)
            }
        }
    }

    private fun throwAt(b: Body, y: Float, to: Float) =
        shots.add(Shot(Body(b.x, y, 5f, 5f, vx = to * (90f + depth * 8)), false, 1))

    private fun boss(e: Enemy, dt: Float, to: Float, floor: Float) {
        val b = e.b
        // Each biome's boss has its own mix of charging, jumping and throwing.
        val style = depth % 5
        if (e.t > 2.2f) {
            e.t = 0f
            if (style == 1 || style >= 3) b.vy = -250f
            if (style >= 2) { throwAt(b, b.y + 24, to); throwAt(b, b.y + 8, to) }
        }
        val speed = if (style == 0 && e.t > 1.4f) 110f else 25f
        b.x = (b.x + to * speed * dt).coerceIn(level.arena * TILE.toFloat(), (level.width - 2) * TILE.toFloat())
        b.vy += 700f * dt; b.y = min(floor, b.y + b.vy * dt)
    }
}
