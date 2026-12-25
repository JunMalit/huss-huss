package com.huss.valley

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import java.io.File
import kotlin.math.min

class MainActivity : Activity() {
    private lateinit var view: GameView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        view = GameView(this)
        setContentView(view)
    }

    @Suppress("DEPRECATION")
    private fun immersive() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) immersive()
    }

    override fun onResume() {
        super.onResume()
        immersive()
        view.resume()
    }

    override fun onPause() {
        view.halt()
        super.onPause()
    }

    override fun onDestroy() {
        view.release()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!view.back()) finish()
    }
}

/** Scales the game's small software frame up with no filtering, for crisp pixels. */
class GameView(context: Context) : View(context) {
    private val prefs = context.getSharedPreferences("huss", Context.MODE_PRIVATE)
    private val app = App(Save.decode(prefs.getString("save2", null)))
    private var frame = Bitmap.createBitmap(432 * SS, VH * SS, Bitmap.Config.ARGB_8888)
    private val paint = Paint().apply { isFilterBitmap = false }
    private val dst = RectF()
    private var last = 0L

    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val effects = IntArray(Snd.values().size)
    private val songs = IntArray(5)
    private var songStream = 0
    private var songPlaying = -1

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        for (s in Snd.values()) effects[s.ordinal] = load("fx${s.ordinal}.wav", Sfx.make(s))
        for (i in songs.indices) songs[i] = load("song$i.wav", Sfx.music(i))
    }

    private fun load(name: String, pcm: ShortArray): Int {
        val file = File(context.cacheDir, name)
        file.writeBytes(Sfx.wav(pcm))
        return pool.load(file.path, 1)
    }

    fun persist() {
        prefs.edit().putString("save2", app.save.encode()).apply()
        app.dirty = false
    }

    fun resume() {
        last = 0L
        pool.autoResume()
        requestFocus()
        invalidate()
    }

    fun halt() {
        app.pause()
        pool.autoPause()
        persist()
    }

    fun release() = pool.release()

    fun back(): Boolean = when (app.game.screen) {
        Screen.PLAY -> { app.pause(); true }
        Screen.PAUSE -> { app.game.screen = Screen.PLAY; true }
        Screen.OVER -> { app.game.screen = Screen.TITLE; true }
        Screen.TITLE -> false
        else -> true
    }

    private fun audio() {
        val game = app.game
        for (s in game.sounds.toSet()) {
            pool.play(effects[s.ordinal], .8f, .8f, 1, 0, 1f)
            if (s == Snd.HURT) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        game.sounds.clear()
        val want = if (app.save.music != 1) -1 else if (game.screen == Screen.TITLE) 0 else (game.depth / 2) % songs.size
        if (want != songPlaying) {
            if (songStream != 0) pool.stop(songStream)
            songStream = 0
            songPlaying = -1
            if (want >= 0) {
                // Returns 0 while the sample is still loading; we simply try again next frame.
                songStream = pool.play(songs[want], .45f, .45f, 2, -1, 1f)
                if (songStream != 0) songPlaying = want
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        val now = System.nanoTime()
        val dt = if (last == 0L) 0f else min(.05f, (now - last) / 1e9f)
        last = now

        val w = (width * VH / height).coerceIn(400, 520)
        if (frame.width != w * SS) frame = Bitmap.createBitmap(w * SS, VH * SS, Bitmap.Config.ARGB_8888)
        app.resize(w)
        app.frame(dt)
        audio()
        if (app.dirty) persist()

        frame.setPixels(app.gfx.px, 0, app.gfx.pw, 0, 0, app.gfx.pw, app.gfx.ph)
        val s = min(width / w.toFloat(), height / VH.toFloat())
        dst.set((width - w * s) / 2, (height - VH * s) / 2, (width + w * s) / 2, (height + VH * s) / 2)
        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(frame, null, dst, paint)
        postInvalidateOnAnimation()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val s = dst.width() / app.gfx.w
        if (s <= 0f) return true
        fun x(i: Int) = (event.getX(i) - dst.left) / s
        fun y(i: Int) = (event.getY(i) - dst.top) / s
        val index = event.actionIndex
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN ->
                app.pointerDown(event.getPointerId(index), x(index), y(index))
            MotionEvent.ACTION_MOVE ->
                for (i in 0 until event.pointerCount) app.pointerMove(event.getPointerId(i), x(i), y(i))
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> app.pointerUp(event.getPointerId(index))
            MotionEvent.ACTION_CANCEL -> app.cancel()
        }
        return true
    }

    private fun button(code: Int): Btn? = when (code) {
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> Btn.LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> Btn.RIGHT
        KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> Btn.DOWN
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> Btn.UP
        KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_BUTTON_A -> Btn.JUMP
        KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_BUTTON_X -> Btn.MELEE
        KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_BUTTON_Y -> Btn.RANGED
        KeyEvent.KEYCODE_L, KeyEvent.KEYCODE_BUTTON_B -> Btn.ROLL
        KeyEvent.KEYCODE_I, KeyEvent.KEYCODE_BUTTON_R1 -> Btn.SKILL
        KeyEvent.KEYCODE_H, KeyEvent.KEYCODE_BUTTON_L1 -> Btn.HEAL
        KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_BUTTON_R2 -> Btn.USE
        KeyEvent.KEYCODE_F, KeyEvent.KEYCODE_BUTTON_L2 -> Btn.PARRY
        else -> null
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val b = button(keyCode) ?: return super.onKeyDown(keyCode, event)
        app.key(b, true)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val b = button(keyCode) ?: return super.onKeyUp(keyCode, event)
        app.key(b, false)
        return true
    }
}
