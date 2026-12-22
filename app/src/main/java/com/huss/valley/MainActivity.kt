package com.huss.valley
import android.app.Activity
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class MainActivity : Activity() {
    private lateinit var view: GameView
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        view = GameView(this); setContentView(view)
    }
    override fun onResume() {
        super.onResume()
        view.last = 0L
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
    }
    override fun onPause() { view.persist(); super.onPause() }
}

/** Draws a 320x180 frame and scales it up without filtering, for crisp pixels. */
class GameView(context: Context) : View(context) {
    private val prefs = context.getSharedPreferences("huss", Context.MODE_PRIVATE)
    private val game = Game(Save.decode(prefs.getString("save", null)))
    private val frame = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
    private val c = Canvas(frame)
    private val paint = Paint().apply { typeface = Typeface.MONOSPACE; textSize = 8f; isAntiAlias = false }
    private val dst = RectF()
    var last = 0L
    private var acc = 0f
    private var tab = 0
    private var lock = 0f
    private var was = Screen.HUB
    private val pads = listOf(
        "<" to RectF(4f, 142f, 38f, 176f), ">" to RectF(42f, 142f, 76f, 176f),
        "HUSS" to RectF(204f, 146f, 238f, 176f), "HIT" to RectF(242f, 146f, 276f, 176f),
        "JUMP" to RectF(280f, 130f, 316f, 176f))

    fun persist() = prefs.edit().putString("save", game.save.encode()).apply()

    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        acc += if (last == 0L) 0f else min(.1f, (now - last) / 1e9f)
        last = now
        while (acc >= 1f / 60) { game.step(1f / 60); lock -= 1f / 60; acc -= 1f / 60 }
        if (was != game.screen) { was = game.screen; lock = .6f; persist() }
        when (game.screen) { Screen.HUB -> hub(); Screen.PLAY -> play(); Screen.PICK -> picker(); Screen.OVER -> over() }
        val s = min(width / 320f, height / 180f)
        dst.set((width - 320 * s) / 2, (height - 180 * s) / 2, (width + 320 * s) / 2, (height + 180 * s) / 2)
        canvas.drawColor(Color.BLACK)
        paint.isFilterBitmap = false
        canvas.drawBitmap(frame, null, dst, paint)
        postInvalidateOnAnimation()
    }

    private fun box(x: Float, y: Float, w: Float, h: Float, color: Long) {
        paint.color = color.toInt(); c.drawRect(x, y, x + w, y + h, paint)
    }
    private fun text(s: String, x: Float, y: Float, color: Long = 0xFFFFFFFF) {
        paint.color = color.toInt(); c.drawText(s, x, y, paint)
    }
    private fun sprite(rows: List<String>, x: Float, y: Float, color: Long, scale: Float, flip: Boolean) {
        for ((j, r) in rows.withIndex()) for (i in r.indices) {
            val ch = r[if (flip) r.length - 1 - i else i]
            if (ch == '.') continue
            val col = when (ch) { 'k' -> 0xFF17121F; 's' -> 0xFFF2C29B; 'w' -> 0xFFFFFFFF; else -> color }
            box(x + i * scale, y + j * scale, scale, scale, col)
        }
    }

    private val hero = listOf("..kkk...", ".wwwww..", ".kssss..", "..sksk..", "..ssss..",
        ".cccccc.", "s.cccc.s", "..cccc..", "..k..k..", "..k..k..")
    private val heroRun = hero.dropLast(2) + listOf(".k....k.", "k......k")
    private val foe = listOf("..cccc..", ".cccccc.", "cwkccwkc", "cccccccc", "cckkkkcc",
        ".cccccc.", "..cccc..", ".c....c.")
    private val wing = listOf("c......c", "cc....cc", "cccccccc", "cwkccwkc", ".cccccc.", "..kkkk..", "........", "........")

    private fun play() {
        val g = game; val l = g.level; val b = g.biome
        val cam = (g.p.x - 120f).coerceIn(0f, l.width * TILE - 320f).toInt().toFloat()
        box(0f, 0f, 320f, 180f, b.sky)
        box(250f, 20f, 18f, 18f, 0xFFF5E6B8)
        for (i in 0..12) {
            val x = i * 34f - (cam * .3f) % 34f - 34f
            val idx = i + (cam * .3f / 34f).toInt()
            val h = 40f + (idx * 37 % 45)
            box(x, 150f - h, 28f, h + 30f, b.far)
            if (idx % 3 == 0) box(x + 8, 160f - h, 4f, 5f, 0xFFFFD76A)
        }
        for (i in (cam / TILE).toInt()..min(l.width - 1, (cam / TILE).toInt() + 21)) {
            val x = i * TILE - cam
            val top = l.ground[i] * TILE.toFloat()
            if (l.ground[i] < ROWS) {
                box(x, top, 16f, 180f - top, b.ground); box(x, top, 16f, 4f, b.top)
                box(x + 3 + i % 5, top + 9, 3f, 2f, b.far)
            }
            if (l.plat[i] >= 0) box(x, l.plat[i] * TILE.toFloat(), 16f, 4f, b.top)
            if (l.spike[i]) for (k in 0..3) box(x + k * 4 + 1, top - 5, 2f, 5f, 0xFFE8E8F0)
        }
        for (e in g.enemies) {
            val color = if (e.hurt > 0) 0xFFFFFFFF else listOf(0xFF7BD66B, 0xFFE86FB0, 0xFF8C7BFF,
                0xFFE0B84A, 0xFFE05A4A, 0xFFB03060)[e.kind.ordinal]
            sprite(if (e.kind == Kind.FLYER) wing else foe, e.b.x - cam - 2 * (e.b.w / 12), e.b.y,
                color, if (e.kind == Kind.BOSS) 4f else 2f, e.b.x > g.p.x)
        }
        for (s in g.shots) box(s.b.x - cam, s.b.y, s.b.w, s.b.h, if (s.friendly) 0xFFE0773A else 0xFFFF5070)
        if (g.invuln <= 0 || (g.time * 16).toInt() % 2 == 0) {
            val run = (g.input.left || g.input.right) && (g.time * 8).toInt() % 2 == 0
            sprite(if (run) heroRun else hero, g.p.x - cam - 3, g.p.y - 2, 0xFF3CB4E0, 2f, g.face < 0)
        }
        if (g.swing > 0 && !g.weapon.ranged) {
            val x = if (g.face > 0) g.p.x + g.p.w else g.p.x - g.weapon.reach
            box(x - cam, g.p.y + 7, g.weapon.reach, 3f, 0xCCFFFFFF)
        }
        val wall = g.chaser - cam
        if (wall > 0) {
            box(0f, 0f, wall, 180f, 0xD0100818)
            for (i in 0..8) box(wall - 8, i * 20f + 6, 3f, 3f, 0xFFFF3060)
        }
        box(4f, 4f, 82f, 7f, 0xFF301020); box(5f, 5f, 80f * g.hp.coerceAtLeast(0) / g.maxHp, 5f, 0xFFE0455A)
        box(4f, 13f, 82f * g.stamina, 3f, 0xFF3CE0D0)
        text("${b.name}  ${g.depth + 1}/5  heat ${g.save.heat}", 100f, 11f)
        text("aura ${g.earned}", 260f, 11f, 0xFFFFD76A)
        g.boss?.let { if (it.b.x - cam < 320) text("${b.boss}  ${it.hp} HP", 110f, 24f, 0xFFFF8090) }
        for ((label, r) in pads) {
            box(r.left, r.top, r.width(), r.height(), 0x40FFFFFF)
            text(label, r.centerX() - label.length * 2.4f, r.centerY() + 3)
        }
    }

    private fun items(): List<Triple<String, String, Int>> =
        if (tab == 0) Content.weapons.map { Triple(it.name, "dmg ${it.dmg}", it.cost) }
        else Content.relics.filter { it.cost > 0 }.map { Triple(it.name, it.desc, it.cost) }

    private fun button(label: String, x: Float, y: Float, w: Float) {
        box(x, y, w, 18f, 0xFF55367A); text(label, x + 6, y + 12)
    }

    private fun hub() {
        val s = game.save
        box(0f, 0f, 320f, 180f, 0xFF1B1430)
        text("HUSS VALLEY", 8f, 14f, 0xFF3CE0D0)
        text("aura ${s.aura}   best stage ${s.best}", 100f, 14f, 0xFFFFD76A)
        button(if (tab == 0) "[WEAPONS]" else "WEAPONS", 8f, 20f, 70f)
        button(if (tab == 1) "[RELICS]" else "RELICS", 82f, 20f, 70f)
        button("HEAT ${s.heat}/${s.maxHeat}", 156f, 20f, 70f)
        button("RUN!", 250f, 20f, 62f)
        for ((i, it) in items().withIndex()) {
            val (name, desc, cost) = it
            val state = if (!s.has(name, cost)) "$cost aura" else if (tab == 1) "in pool"
                else if (s.weapon == i) "EQUIPPED" else "equip"
            val y = 44f + i * 19
            box(8f, y, 304f, 17f, 0xFF2D2148)
            text(name, 12f, y + 11); text(desc, 88f, y + 11, 0xFFB0A0D0); text(state, 262f, y + 11, 0xFFFFD76A)
        }
    }

    private fun picker() {
        box(0f, 0f, 320f, 180f, 0xFF1B1430)
        text("Boss down. Pick a relic:", 80f, 30f)
        for ((i, r) in game.choices.withIndex()) {
            button(r.name, 40f, 48f + i * 36, 240f); text(r.desc, 140f, 60f + i * 36, 0xFFFFD76A)
        }
    }

    private fun over() {
        box(0f, 0f, 320f, 180f, 0xFF180A20)
        text(if (game.won) "YOU MADE IT TO THE PARTY" else "THE FOMO GOT YOU", 100f, 60f, 0xFF3CE0D0)
        text("stage ${game.depth + 1}   KOs ${game.kos}   +${game.earned} aura", 80f, 84f)
        if (game.won) text("Heat ${game.save.maxHeat} unlocked", 110f, 100f, 0xFFFFD76A)
        button("back to town", 110f, 120f, 100f)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val s = dst.width() / 320f
        if (s <= 0) return true
        fun x(i: Int) = (e.getX(i) - dst.left) / s
        fun y(i: Int) = (e.getY(i) - dst.top) / s
        val action = e.actionMasked
        val held = mutableSetOf<String>()
        if (action != MotionEvent.ACTION_CANCEL) for (i in 0 until e.pointerCount) {
            val lifting = (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) && i == e.actionIndex
            if (!lifting) pads.firstOrNull { it.second.contains(x(i), y(i)) }?.let { held.add(it.first) }
        }
        game.input.left = "<" in held; game.input.right = ">" in held; game.input.jump = "JUMP" in held
        game.input.attack = "HIT" in held; game.input.huss = "HUSS" in held
        if (action == MotionEvent.ACTION_DOWN && lock <= 0) tap(x(0), y(0))
        return true
    }

    private fun tap(x: Float, y: Float) {
        val sv = game.save
        when (game.screen) {
            Screen.HUB -> if (y in 20f..38f) {
                if (x < 80) tab = 0 else if (x < 154) tab = 1
                else if (x < 228) sv.heat = (sv.heat + 1) % (sv.maxHeat + 1)
                else if (x >= 250) game.startRun()
            } else if (y >= 44) {
                val i = ((y - 44) / 19).toInt()
                val item = items().getOrNull(i) ?: return
                sv.buy(item.first, item.third)
                if (tab == 0 && sv.has(item.first, item.third)) sv.weapon = i
            }
            Screen.PICK -> if (y >= 48) game.pick(((y - 48) / 36).toInt())
            Screen.OVER -> if (y > 110) game.screen = Screen.HUB
            Screen.PLAY -> {}
        }
        persist()
    }
}
