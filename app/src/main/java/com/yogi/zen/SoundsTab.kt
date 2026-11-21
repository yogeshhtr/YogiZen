package com.yogi.zen

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import java.util.Locale

/** Mix your own nature sounds. Everything is synthesized live (see Synth). */
class SoundsTab(private val a: MainActivity) {

    private class Preset(val name: String, val mix: Map<String, Float>)

    private val presets = listOf(
        Preset("🌧️ Rainy night", mapOf("rain" to 0.7f, "night" to 0.25f, "brown" to 0.2f)),
        Preset("🏖️ Beach", mapOf("ocean" to 0.8f, "wind" to 0.25f)),
        Preset("🛕 Temple", mapOf("om" to 0.5f, "bowl" to 0.6f)),
        Preset("🏕️ Campfire", mapOf("fire" to 0.7f, "night" to 0.3f, "wind" to 0.15f)),
        Preset("🏔️ Himalaya", mapOf("wind" to 0.6f, "stream" to 0.5f, "bowl" to 0.25f)),
        Preset("🎯 Deep focus", mapOf("brown" to 0.7f, "rain" to 0.2f)),
        Preset("😴 Sleep", mapOf("rain" to 0.45f, "ocean" to 0.35f, "brown" to 0.3f))
    )

    fun build(): View {
        val (sv, col) = a.page()
        col.addView(a.header("Sounds", "Mix nature around you. Made live from pure maths — no recordings."))

        // ---------- now playing
        val now = a.card(0x33000000)
        val playing = Synth.layers.filter { it.volume > 0f }
        if (playing.isEmpty()) {
            now.addView(a.label("🎧 Tap any sound below, or pick a mix.", 15f, C.TEXT, true))
            now.addView(a.label("Use headphones for the best feeling. It keeps playing with the screen off.", 12f, C.SUB).lin(t = a.dp(4)))
        } else {
            now.addView(a.label("Now playing", 12f, C.SUB, true))
            for (l in playing) {
                val row = a.hbox()
                row.addView(a.label(l.icon, 22f).lin(WRAP, WRAP, r = a.dp(10)))
                row.addView(a.label(l.name, 14f, C.TEXT, true).lin(a.dp(96), WRAP))
                val bar = SeekBar(a)
                bar.max = 100
                bar.progress = (l.volume * 100).toInt()
                bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) l.volume = maxOf(p, 1) / 100f
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
                row.addView(bar.lin(0, WRAP, 1f))
                now.addView(row.lin(t = a.dp(6)))
            }
            val ctl = a.hbox()
            ctl.addView(a.pill("■  Stop all", 0xFFB0506A.toInt()) {
                Synth.allOff()
                SoundService.sync(a)
                a.refresh()
            }.lin(0, WRAP, 1f, r = a.dp(6)))
            ctl.addView(a.pill(sleepText(), C.CARD2) { sleepMenu() }.lin(0, WRAP, 1f, l = a.dp(6)))
            now.addView(ctl.lin(t = a.dp(12)))
        }
        col.addView(now)
        if (playing.isNotEmpty()) {
            val left = a.label("", 12f, C.SUB)
            left.gravity = Gravity.CENTER
            col.addView(left)
            a.ticker = {
                val at = SoundService.sleepAt
                left.text = if (at > 0) {
                    val ms = (at - System.currentTimeMillis()).coerceAtLeast(0)
                    String.format(Locale.US, "🌙 Fading out in %d:%02d", ms / 60_000, (ms / 1000) % 60)
                } else ""
                if (!Synth.anyOn()) a.refresh()   // stopped from the notification / timer
            }
        }

        // ---------- sounds grid
        col.addView(a.section("SOUNDS"))
        for (rowLayers in Synth.layers.chunked(3)) {
            val r = a.hbox()
            r.setPadding(a.dp(10), 0, a.dp(10), 0)
            for (l in rowLayers) {
                val on = l.volume > 0f
                val t = a.vbox()
                t.gravity = Gravity.CENTER
                t.background = a.ripple(if (on) 0x668C6DFF else C.CARD, 22f)
                t.setPadding(a.dp(6), a.dp(16), a.dp(6), a.dp(14))
                t.addView(a.label(l.icon, 30f).apply { gravity = Gravity.CENTER })
                t.addView(a.label(l.name, 13f, if (on) C.TEXT else C.SUB, true).apply { gravity = Gravity.CENTER }.lin(t = a.dp(6)))
                t.setOnClickListener {
                    t.tick()
                    l.volume = if (on) 0f else 0.6f
                    if (!on) a.askNotify()
                    SoundService.sync(a)
                    a.refresh()
                }
                r.addView(t.lin(0, WRAP, 1f, a.dp(4), a.dp(4), a.dp(4), a.dp(4)))
            }
            col.addView(r)
        }

        // ---------- mixes
        col.addView(a.section("READY MIXES"))
        val pr = a.hbox()
        pr.setPadding(a.dp(20), 0, a.dp(20), 0)
        for (p in presets) {
            pr.addView(a.chip(p.name, false) {
                for (l in Synth.layers) l.volume = p.mix[l.id] ?: 0f
                a.askNotify()
                SoundService.sync(a)
                a.refresh()
            })
        }
        col.addView(a.hscroll(pr))

        val info = a.card()
        info.addView(a.label("🔬 How is this possible?", 15f, C.TEXT, true))
        info.addView(a.label(
            "Rain is pink noise with random drops. The ocean is brown noise rising in 9-second waves. Wind is noise " +
                "through a moving filter. Crickets are 4 kHz chirps in threes. The Om drone is 136.1 Hz with its " +
                "harmonics, and the singing bowl is five ringing sine tones. Over 20,000 sound samples are calculated " +
                "every second, so it never repeats.",
            13f, C.SUB).lin(t = a.dp(4)))
        col.addView(info)
        return sv
    }

    private fun sleepText(): String = if (SoundService.sleepAt > 0) "🌙 Timer on" else "🌙 Sleep timer"

    private fun sleepMenu() {
        val opts = arrayOf("15 minutes", "30 minutes", "45 minutes", "1 hour", "2 hours", "Off")
        val mins = intArrayOf(15, 30, 45, 60, 120, 0)
        androidx.appcompat.app.AlertDialog.Builder(a)
            .setTitle("Fade out after…")
            .setItems(opts) { _, w ->
                SoundService.sleepAt = if (mins[w] == 0) 0L else System.currentTimeMillis() + mins[w] * 60_000L
                a.refresh()
            }
            .show()
    }
}
