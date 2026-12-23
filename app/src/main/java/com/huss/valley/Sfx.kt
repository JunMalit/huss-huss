package com.huss.valley

import kotlin.math.*

/** Tiny synth: every sound and music loop is generated at start-up, so there are no audio files. */
object Sfx {
    const val RATE = 22050

    private fun tone(sec: Float, from: Float, to: Float, noise: Float, volume: Float): ShortArray {
        val n = (sec * RATE).toInt()
        var phase = 0f
        var seed = 12345
        return ShortArray(n) { i ->
            val t = i / n.toFloat()
            phase += (from + (to - from) * t) / RATE
            seed = seed * 1103515245 + 12345
            val square = if (phase % 1f < .5f) 1f else -1f
            val rand = ((seed shr 16) and 0x7fff) / 16384f - 1f
            val v = (square * (1 - noise) + rand * noise) * (1 - t) * (1 - t) * volume
            (v * 32000).toInt().coerceIn(-32000, 32000).toShort()
        }
    }

    fun make(s: Snd): ShortArray = when (s) {
        Snd.SWING -> tone(.09f, 500f, 150f, .85f, .25f)
        Snd.HIT -> tone(.1f, 220f, 60f, .5f, .5f)
        Snd.CRIT -> tone(.18f, 900f, 200f, .3f, .5f)
        Snd.HURT -> tone(.25f, 180f, 50f, .35f, .6f)
        Snd.JUMP -> tone(.1f, 260f, 520f, 0f, .15f)
        Snd.ROLL -> tone(.14f, 200f, 90f, .9f, .2f)
        Snd.KILL -> tone(.22f, 400f, 40f, .6f, .5f)
        Snd.PICK -> tone(.18f, 500f, 1200f, 0f, .25f)
        Snd.BOOM -> tone(.4f, 110f, 30f, .75f, .6f)
        Snd.UI -> tone(.05f, 800f, 900f, 0f, .15f)
        Snd.HEAL -> tone(.35f, 300f, 900f, 0f, .25f)
        Snd.BOSS -> tone(.9f, 90f, 45f, .25f, .7f)
        Snd.PARRY -> tone(.3f, 1500f, 1100f, .08f, .55f)
        Snd.BLOCK -> tone(.09f, 240f, 160f, .3f, .4f)
        Snd.FLURRY -> tone(.45f, 200f, 1400f, .15f, .35f)
    }

    /** A two-bar loop: bass, arpeggio, kick and hat. Each district has its own key and tempo. */
    fun music(biome: Int): ShortArray {
        val step = (RATE * 60f / (104 + biome * 8) / 4).toInt()
        val root = floatArrayOf(55f, 49f, 61.7f, 46.2f, 65.4f)[biome % 5]
        val bass = intArrayOf(0, 0, 0, 0, 3, 3, -2, -2)
        val arp = intArrayOf(0, 3, 7, 12, 10, 7, 3, 7)
        val out = ShortArray(step * 64)
        var seed = 99
        for (s in 0 until 64) {
            val bf = root * 2f.pow(bass[(s / 8) % 8] / 12f)
            val af = bf * 4 * 2f.pow(arp[(s + s / 16 * biome) % 8] / 12f)
            for (i in 0 until step) {
                val t = i / step.toFloat()
                val sec = i / RATE.toFloat()
                seed = seed * 1103515245 + 12345
                val rand = ((seed shr 16) and 0x7fff) / 16384f - 1f
                var v = 0f
                if (s % 2 == 0) v += (if ((sec * bf) % 1f < .5f) .16f else -.16f) * (1 - t * .6f)
                val tri = abs((sec * af) % 1f - .5f) * 4 - 1
                v += tri * .09f * (1 - t)
                if (s % 8 == 0) v += sin(sec * 6.2832f * (110f - 60f * t)) * .4f * (1 - t)
                if (s % 4 == 2) v += rand * .07f * (1 - t) * (1 - t) * (1 - t)
                out[s * step + i] = (v * 20000).toInt().coerceIn(-32000, 32000).toShort()
            }
        }
        return out
    }

    fun wav(pcm: ShortArray): ByteArray {
        val data = pcm.size * 2
        val b = ByteArray(44 + data)
        fun str(at: Int, s: String) { for (i in s.indices) b[at + i] = s[i].code.toByte() }
        fun int(at: Int, v: Int) { for (i in 0..3) b[at + i] = (v shr (8 * i)).toByte() }
        fun short(at: Int, v: Int) { b[at] = v.toByte(); b[at + 1] = (v shr 8).toByte() }
        str(0, "RIFF"); int(4, 36 + data); str(8, "WAVE"); str(12, "fmt "); int(16, 16)
        short(20, 1); short(22, 1); int(24, RATE); int(28, RATE * 2); short(32, 2); short(34, 16)
        str(36, "data"); int(40, data)
        for (i in pcm.indices) short(44 + i * 2, pcm[i].toInt())
        return b
    }
}
