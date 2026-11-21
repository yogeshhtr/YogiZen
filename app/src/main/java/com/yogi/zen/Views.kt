package com.yogi.zen

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The breathing orb. It grows while you breathe in, rests, shrinks while you breathe out.
 * [pattern] = seconds of in, hold, out, hold.
 */
class BreathView(ctx: Context) : View(ctx) {
    var pattern = intArrayOf(4, 4, 4, 4)
    var tint = C.ACCENT2
    var running = false
        private set
    private var startAt = 0L
    private var lastPhase = -1
    var onPhase: ((Int) -> Unit)? = null

    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = C.LINE }
    private val core = Paint(Paint.ANTI_ALIAS_FLAG)
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; color = 0xFFFFFFFF.toInt(); typeface = Typeface.DEFAULT_BOLD
    }
    private val sec = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = 0xDDFFFFFF.toInt() }

    fun start() {
        running = true
        startAt = System.currentTimeMillis()
        lastPhase = -1
        invalidate()
    }

    fun stop() {
        running = false
        invalidate()
    }

    private fun cycleMs(): Long = pattern.sum() * 1000L

    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val cx = width / 2f
        val cy = height / 2f
        val rMax = min(width, height) / 2f - 6 * d
        val rMin = rMax * 0.42f
        var scale = 0.0f
        var phase = -1
        var left = 0
        if (running && cycleMs() > 0) {
            var t = (System.currentTimeMillis() - startAt) % cycleMs()
            for (i in 0..3) {
                val len = pattern[i] * 1000L
                if (len == 0L) continue
                if (t < len) {
                    phase = i
                    val p = t.toFloat() / len
                    val e = p * p * (3 - 2 * p)   // smooth start and end
                    scale = when (i) { 0 -> e; 1 -> 1f; 2 -> 1f - e; else -> 0f }
                    left = ((len - t + 999) / 1000).toInt()
                    break
                }
                t -= len
            }
            if (phase != lastPhase && phase >= 0) {
                lastPhase = phase
                onPhase?.invoke(phase)
            }
        }
        val r = rMin + (rMax - rMin) * scale
        // soft halo
        glow.shader = RadialGradient(cx, cy, r * 1.35f + 1f, intArrayOf((tint and 0x00FFFFFF) or 0x55000000, 0x00000000), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r * 1.35f, glow)
        ring.strokeWidth = 2 * d
        c.drawCircle(cx, cy, rMax, ring)
        c.drawCircle(cx, cy, rMin, ring)
        core.shader = RadialGradient(cx, cy - r * 0.3f, r + 1f, intArrayOf(lighten(tint), tint, C.ACCENT), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, core)
        word.textSize = 24 * d
        sec.textSize = 40 * d
        if (!running) {
            c.drawText("Tap Start", cx, cy + 8 * d, word)
        } else {
            val name = when (phase) { 0 -> "Breathe in"; 1 -> "Hold"; 2 -> "Breathe out"; else -> "Rest" }
            c.drawText(name, cx, cy - 6 * d, word)
            c.drawText("$left", cx, cy + 38 * d, sec)
            postInvalidateOnAnimation()
        }
    }

    private fun lighten(c: Int): Int {
        val r = ((c shr 16 and 0xFF) + 255) / 2
        val g = ((c shr 8 and 0xFF) + 255) / 2
        val b = ((c and 0xFF) + 255) / 2
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}

/** 108 beads in a circle with the guru bead on top; counted beads glow gold. */
class MalaView(ctx: Context) : View(ctx) {
    var count = 0
    var rounds = 0
    var mantra = "ॐ"
    private val bead = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = C.TEXT; typeface = Typeface.DEFAULT_BOLD }
    private val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = C.SUB }
    private val thread = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = 0x55FFD27F }

    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val cx = width / 2f
        val cy = height / 2f
        val rr = min(width, height) / 2f - 16 * d
        val br = (rr * PI / 108 * 0.85).toFloat()
        thread.strokeWidth = 1.5f * d
        c.drawCircle(cx, cy, rr, thread)
        for (i in 0 until 108) {
            val ang = -PI / 2 + 2 * PI * (i + 0.5) / 108
            val x = cx + (rr * cos(ang)).toFloat()
            val y = cy + (rr * sin(ang)).toFloat()
            bead.color = when {
                i < count -> C.GOLD
                else -> 0xFF5A4A86.toInt()
            }
            c.drawCircle(x, y, if (i == count - 1) br * 1.35f else br, bead)
        }
        // guru bead
        bead.color = 0xFFFF9EC4.toInt()
        c.drawCircle(cx, cy - rr, br * 1.9f, bead)
        text.textSize = 30 * d
        c.drawText(mantra, cx, cy - rr * 0.32f, text)
        text.textSize = 64 * d
        c.drawText("$count", cx, cy + 22 * d, text)
        small.textSize = 14 * d
        c.drawText("of 108 · ${rounds} rounds today", cx, cy + 50 * d, small)
    }
}

/** Countdown ring for routines. */
class RingView(ctx: Context) : View(ctx) {
    var progress = 0f
    var big = ""
    var small = ""
    var ringColor = C.ACCENT2
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = C.CARD2 }
    private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val bigP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = C.TEXT }
    private val smallP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = C.SUB; typeface = Typeface.DEFAULT_BOLD }
    private val box = RectF()

    override fun onDraw(c: Canvas) {
        val s = min(width, height).toFloat()
        val sw = s * 0.05f
        track.strokeWidth = sw
        arc.strokeWidth = sw
        arc.color = ringColor
        val cx = width / 2f
        val cy = height / 2f
        val r = s / 2f - sw
        box.set(cx - r, cy - r, cx + r, cy + r)
        c.drawArc(box, 0f, 360f, false, track)
        c.drawArc(box, -90f, 360f * progress.coerceIn(0f, 1f), false, arc)
        bigP.textSize = s * 0.3f
        c.drawText(big, cx, cy + bigP.textSize * 0.35f, bigP)
        smallP.textSize = s * 0.07f
        c.drawText(small, cx, cy + s * 0.3f, smallP)
    }
}

/** Last 30 days of mood as coloured dots on 5 levels. */
class MoodChart(ctx: Context) : View(ctx) {
    var moods: List<Int> = emptyList()     // 0 = none, 1..5
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = C.LINE }
    private val colors = intArrayOf(C.RED, C.ORANGE, C.GOLD, C.ACCENT2, C.GREEN)

    override fun onDraw(c: Canvas) {
        if (moods.isEmpty()) return
        val d = resources.displayMetrics.density
        val n = moods.size
        val top = 8 * d
        val bottom = height - 8 * d
        line.strokeWidth = 1 * d
        for (lv in 0..4) {
            val y = bottom - (bottom - top) * lv / 4f
            c.drawLine(0f, y, width.toFloat(), y, line)
        }
        val step = width / n.toFloat()
        for (i in 0 until n) {
            val m = moods[i]
            if (m <= 0) continue
            val x = step * i + step / 2
            val y = bottom - (bottom - top) * (m - 1) / 4f
            dot.color = colors[m - 1]
            c.drawCircle(x, y, minOf(step * 0.38f, 6 * d), dot)
        }
    }
}
