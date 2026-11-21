package com.yogi.zen

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Process
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Nature sounds made from maths, not recordings: every sample is calculated live.
 * Noise colours (white / pink / brown) + filters + slow waves give rain, sea, wind, fire, crickets;
 * sine partials give the Om drone and the singing bowl.
 */
object Synth {
    const val RATE = 22050
    private const val TWO_PI = (2 * PI).toFloat()

    class Layer(val index: Int, val id: String, val name: String, val icon: String) {
        /** Wanted loudness 0..1 (set by the app). */
        @Volatile var volume = 0f
        /** Actual loudness, glides toward [volume] (no clicks). */
        var cur = 0f
    }

    val layers = listOf(
        Layer(0, "rain", "Rain", "🌧️"),
        Layer(1, "ocean", "Ocean", "🌊"),
        Layer(2, "wind", "Wind", "🍃"),
        Layer(3, "fire", "Campfire", "🔥"),
        Layer(4, "night", "Crickets", "🦗"),
        Layer(5, "stream", "Stream", "💧"),
        Layer(6, "brown", "Deep noise", "🌫️"),
        Layer(7, "om", "Om drone", "🕉️"),
        Layer(8, "bowl", "Singing bowl", "🔔")
    )

    /** Whole mix (used to fade out at the sleep timer). */
    @Volatile var master = 1f

    @Volatile private var running = false
    /** Each start gets a new number, so an old sound thread always ends. */
    @Volatile private var token = 0

    fun anyOn(): Boolean = layers.any { it.volume > 0f }
    fun isRunning(): Boolean = running

    fun allOff() { for (l in layers) l.volume = 0f }

    @Synchronized
    fun start() {
        if (running) return
        running = true
        val my = ++token
        Thread({ loop(my) }, "zen-synth").start()
    }

    @Synchronized
    fun stop() {
        running = false
        token++
    }

    @Suppress("DEPRECATION")
    private fun loop(my: Int) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val minBuf = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = try {
            AudioTrack(AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, 8192) * 2, AudioTrack.MODE_STREAM)
        } catch (_: Exception) {
            running = false
            return
        }
        val n = 1024
        val out = ShortArray(n)
        try {
            track.play()
            while (running && token == my) {
                for (i in 0 until n) {
                    var s = 0f
                    for (l in layers) {
                        l.cur += (l.volume * master - l.cur) * 0.00025f
                        if (l.cur > 0.0003f) s += l.cur * gen(l.index)
                    }
                    // soft limiter: never harsh, never clips
                    val y = s / (1f + abs(s) * 0.6f)
                    out[i] = (y * 26000f).toInt().coerceIn(-32767, 32767).toShort()
                }
                track.write(out, 0, n)
            }
        } catch (_: Exception) {
        } finally {
            try { track.stop() } catch (_: Exception) {}
            track.release()
        }
    }

    // ---------------- building blocks

    private var seed = 0x2545F491

    /** Fast random number in -1..1 (xorshift). */
    private fun white(): Float {
        var x = seed
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        seed = x
        return x * 4.656613e-10f
    }

    private fun rand(): Float = (white() + 1f) * 0.5f

    private class Pink {
        var b0 = 0f; var b1 = 0f; var b2 = 0f
        fun next(w: Float): Float {
            b0 = 0.99765f * b0 + w * 0.0990460f
            b1 = 0.96300f * b1 + w * 0.2965164f
            b2 = 0.57000f * b2 + w * 1.0526913f
            return (b0 + b1 + b2 + w * 0.1848f) * 0.22f
        }
    }

    private class Brown {
        var v = 0f
        fun next(w: Float): Float {
            v = (v + 0.02f * w) / 1.02f
            return v * 3.5f
        }
    }

    /** One-pole low-pass. */
    private class LP(val a: Float) {
        var y = 0f
        fun next(x: Float): Float {
            y += a * (x - y)
            return y
        }
    }

    /** Slow wave 0..1 with a period in seconds. */
    private class Lfo(seconds: Float, start: Float = 0f) {
        private val step = 1f / (seconds * RATE)
        var p = start
        fun next(): Float {
            p += step
            if (p >= 1f) p -= 1f
            return 0.5f + 0.5f * sin(TWO_PI * p)
        }
    }

    private fun gen(i: Int): Float = when (i) {
        0 -> rain()
        1 -> ocean()
        2 -> wind()
        3 -> fire()
        4 -> night()
        5 -> stream()
        6 -> brown.next(white()) * 0.9f
        7 -> om()
        else -> bowl()
    }

    // ---------------- 🌧 rain: bright hiss + random drops

    private val rainPink = Pink()
    private val rainLow = LP(0.02f)
    private val rainSoft = LP(0.5f)
    private var drop = 0f
    private var drop2 = 0f

    private fun rain(): Float {
        val p = rainPink.next(white())
        val hiss = rainSoft.next(p - rainLow.next(p)) * 1.6f
        if (rand() < 0.0012f) drop = 0.25f + rand() * 0.6f
        if (rand() < 0.004f) drop2 = 0.05f + rand() * 0.15f
        drop *= 0.992f
        drop2 *= 0.985f
        return hiss + white() * (drop * 0.4f + drop2 * 0.5f)
    }

    // ---------------- 🌊 ocean: brown noise swelling in slow waves + foam

    private val seaBrown = Brown()
    private val seaPink = Pink()
    private val wave = Lfo(9.5f)
    private val wave2 = Lfo(23f, 0.3f)

    private fun ocean(): Float {
        val w = wave.next()
        val env = 0.12f + 0.88f * w * w * (0.7f + 0.3f * wave2.next())
        val foam = seaPink.next(white()) * env * env * env * 0.6f
        return seaBrown.next(white()) * env * 1.1f + foam
    }

    // ---------------- 🍃 wind: noise through a moving resonant filter

    private val windPink = Pink()
    private val gust = Lfo(13f)
    private val gust2 = Lfo(5.3f, 0.6f)
    private var low = 0f
    private var band = 0f
    private var f = 0.1f
    private var windCount = 0

    private fun wind(): Float {
        val g = gust.next() * (0.6f + 0.4f * gust2.next())
        if (windCount++ % 32 == 0) f = 2f * sin((PI * (250f + 950f * g) / RATE).toFloat())
        val x = windPink.next(white())
        low += f * band
        val high = x - low - 0.35f * band
        band += f * high
        return band * (0.35f + 1.1f * g) * 1.4f
    }

    // ---------------- 🔥 fire: low rumble + crackles + pops

    private val fireBrown = Brown()
    private val firePink = Pink()
    private val fireLow = LP(0.05f)
    private var crack = 0f
    private var pop = 0f
    private val flicker = Lfo(3.7f)

    private fun fire(): Float {
        val rumble = fireBrown.next(white()) * (0.45f + 0.25f * flicker.next())
        if (rand() < 0.0005f) crack = 0.5f + rand() * 0.5f
        if (rand() < 0.003f) pop = rand() * 0.25f
        crack *= 0.955f
        pop *= 0.88f
        val p = firePink.next(white())
        val hiss = (p - fireLow.next(p)) * 0.12f
        return rumble + hiss + white() * (crack + pop)
    }

    // ---------------- 🦗 crickets: chirps of a high tone in groups of 3

    private class Cricket(val freq: Float, val cycle: Int) {
        var phase = 0f
        var t = 0
        var len = cycle
        var env = 0f
    }

    private val crickets = arrayOf(Cricket(4300f, (RATE * 0.95f).toInt()), Cricket(3900f, (RATE * 1.3f).toInt()))
    private val nightBed = Brown()

    private fun night(): Float {
        var s = nightBed.next(white()) * 0.08f
        for (c in crickets) {
            c.t++
            if (c.t >= c.len) {
                c.t = 0
                c.len = (c.cycle * (0.8f + rand() * 0.5f)).toInt()
            }
            val pulse = (RATE * 0.055f).toInt()
            val idx = c.t / pulse
            val on = idx < 3 && (c.t % pulse) < pulse * 0.6f
            c.env += ((if (on) 1f else 0f) - c.env) * 0.01f
            c.phase += c.freq / RATE
            if (c.phase >= 1f) c.phase -= 1f
            s += sin(TWO_PI * c.phase) * c.env * 0.22f
        }
        return s
    }

    // ---------------- 💧 stream: bubbly mid noise with fast wobble

    private val streamPink = Pink()
    private val streamLow = LP(0.08f)
    private val streamHigh = LP(0.6f)
    private var bubble = 0f
    private var bubblePhase = 0f
    private var bubbleFreq = 600f

    private fun stream(): Float {
        val p = streamPink.next(white())
        val mid = streamHigh.next(p - streamLow.next(p)) * 1.3f
        if (rand() < 0.002f) {
            bubble = 0.15f + rand() * 0.2f
            bubbleFreq = 400f + rand() * 900f
        }
        bubbleFreq *= 1.00008f
        bubble *= 0.9985f
        bubblePhase += bubbleFreq / RATE
        if (bubblePhase >= 1f) bubblePhase -= 1f
        return mid * (0.8f + 0.2f * white()) + sin(TWO_PI * bubblePhase) * bubble
    }

    private val brown = Brown()

    // ---------------- 🕉 Om drone: 136.1 Hz ("Om" tone) with harmonics, slowly breathing

    private val omFreq = floatArrayOf(68.05f, 136.1f, 204.15f, 272.2f, 408.3f, 136.6f)
    private val omAmp = floatArrayOf(0.30f, 0.45f, 0.14f, 0.12f, 0.05f, 0.18f)
    private val omPhase = FloatArray(6)
    private val omBreath = Lfo(11f)

    private fun om(): Float {
        var s = 0f
        for (k in omFreq.indices) {
            omPhase[k] += omFreq[k] / RATE
            if (omPhase[k] >= 1f) omPhase[k] -= 1f
            s += sin(TWO_PI * omPhase[k]) * omAmp[k]
        }
        return s * (0.65f + 0.35f * omBreath.next())
    }

    // ---------------- 🔔 singing bowl: struck every 10-16 s, rings out slowly

    private val bowlRatio = floatArrayOf(1f, 1.004f, 2.71f, 5.15f, 8.4f)
    private val bowlAmp = floatArrayOf(0.5f, 0.35f, 0.3f, 0.14f, 0.06f)
    private val bowlDecay = floatArrayOf(9f, 9f, 5f, 2.8f, 1.5f).map { exp(-1.0 / (it * RATE)).toFloat() }.toFloatArray()
    private val bowlEnv = FloatArray(5)
    private val bowlPhase = FloatArray(5)
    private var bowlBase = 220f
    private var bowlWait = RATE

    private fun bowl(): Float {
        if (--bowlWait <= 0) {
            bowlWait = (RATE * (10f + rand() * 6f)).toInt()
            bowlBase = if (rand() < 0.5f) 220f else 196f
            for (k in bowlEnv.indices) bowlEnv[k] = 1f
        }
        var s = 0f
        for (k in bowlRatio.indices) {
            bowlPhase[k] += bowlBase * bowlRatio[k] / RATE
            if (bowlPhase[k] >= 1f) bowlPhase[k] -= 1f
            bowlEnv[k] *= bowlDecay[k]
            s += sin(TWO_PI * bowlPhase[k]) * bowlAmp[k] * bowlEnv[k]
        }
        return s * 1.3f
    }
}

/** Short bell sounds for breathing, mala rounds and routines (played on their own). */
object Chime {
    private val cache = HashMap<Int, ShortArray>()

    private fun make(freq: Float): ShortArray {
        val rate = Synth.RATE
        val n = (rate * 2.2f).toInt()
        val d = ShortArray(n)
        val ratios = floatArrayOf(1f, 2.0f, 2.76f, 5.4f)
        val amps = floatArrayOf(0.6f, 0.2f, 0.25f, 0.08f)
        val decay = floatArrayOf(1.1f, 0.6f, 0.5f, 0.25f)
        for (i in 0 until n) {
            val t = i.toFloat() / rate
            var s = 0f
            for (k in ratios.indices) s += sin(2f * PI.toFloat() * freq * ratios[k] * t) * amps[k] * exp(-t / decay[k])
            val attack = (t / 0.004f).coerceAtMost(1f)
            d[i] = (s * attack * 15000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return d
    }

    /** Plays a bell of [freq] Hz in the background. */
    @Suppress("DEPRECATION")
    fun play(freq: Float = 528f) {
        Thread {
            try {
                val key = freq.toInt()
                val d = synchronized(cache) { cache.getOrPut(key) { make(freq) } }
                val t = AudioTrack(AudioManager.STREAM_MUSIC, Synth.RATE, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, d.size * 2, AudioTrack.MODE_STATIC)
                t.write(d, 0, d.size)
                t.play()
                Thread.sleep(d.size * 1000L / Synth.RATE + 200)
                t.release()
            } catch (_: Exception) {
            }
        }.start()
    }
}
