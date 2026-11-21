package com.yogi.zen

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

/** Guided breathing with the glowing orb. */
class BreatheTab(private val a: MainActivity) {
    private class Pattern(val name: String, val desc: String, val secs: IntArray, val color: Int)

    private val patterns = listOf(
        Pattern("😌 Relax", "4-7-8 · falls asleep easier, calms worry", intArrayOf(4, 7, 8, 0), C.ACCENT),
        Pattern("⬛ Box", "4-4-4-4 · focus under pressure", intArrayOf(4, 4, 4, 4), C.ACCENT2),
        Pattern("💓 Balance", "5-5 · steady heart, clear mind", intArrayOf(5, 0, 5, 0), C.PINK),
        Pattern("⚡ Energy", "4 in · 2 out · wakes you up", intArrayOf(4, 0, 2, 0), C.ORANGE),
        Pattern("🌙 Deep calm", "4-2-8-2 · long slow exhale", intArrayOf(4, 2, 8, 2), C.BLUE)
    )

    fun build(): View {
        val (sv, col) = a.page()
        var sel = Store.int("b_pat", 0).coerceIn(0, patterns.size - 1)
        var mins = Store.int("b_min", 3)
        val p = patterns[sel]
        col.addView(a.header("Breathe", "Follow the light. ${p.desc}"))

        val orb = BreathView(a)
        orb.pattern = p.secs
        orb.tint = p.color
        val size = a.dp(290)
        col.addView(orb, LinearLayout.LayoutParams(size, size).apply { gravity = Gravity.CENTER_HORIZONTAL })

        val status = a.label("", 14f, C.SUB, true)
        status.gravity = Gravity.CENTER
        col.addView(status.lin(t = a.dp(4)))

        var endAt = 0L
        var startedAt = 0L
        val startBtn = a.pill("▶  Start", p.color) {}
        fun finish(done: Boolean) {
            orb.stop()
            a.keepScreenOn(false)
            val m = ((System.currentTimeMillis() - startedAt) / 60_000L).toInt()
            if (done || m >= 1) {
                Stats.addMinutes(maxOf(m, if (done) mins else 0))
                Stats.addSession()
            }
            endAt = 0L
            startBtn.text = "▶  Start"
            status.text = if (done) "🙏 Well done. Notice how you feel." else ""
            if (done) Chime.play(396f)
        }
        orb.onPhase = { ph ->
            if (Store.int("b_vib", 1) == 1) orb.tick()
            if (Store.int("b_snd", 1) == 1 && (ph == 0 || ph == 2)) Chime.play(if (ph == 0) 528f else 396f)
        }
        startBtn.setOnClickListener {
            if (orb.running) {
                finish(false)
            } else {
                startedAt = System.currentTimeMillis()
                endAt = startedAt + mins * 60_000L
                orb.start()
                a.keepScreenOn(true)
                startBtn.text = "■  Stop"
            }
        }
        a.ticker = {
            if (endAt > 0) {
                val left = endAt - System.currentTimeMillis()
                if (left <= 0) finish(true)
                else status.text = String.format(java.util.Locale.US, "%d:%02d left", left / 60_000, (left / 1000) % 60)
            }
        }
        col.addView(startBtn.lin(l = a.dp(40), t = a.dp(12), r = a.dp(40)))

        col.addView(a.section("PATTERN"))
        val pr = a.hbox()
        pr.setPadding(a.dp(20), 0, a.dp(20), 0)
        patterns.forEachIndexed { i, pt ->
            pr.addView(a.chip(pt.name, i == sel) {
                sel = i
                Store.setInt("b_pat", i)
                a.refresh()
            })
        }
        col.addView(a.hscroll(pr))

        col.addView(a.section("LENGTH"))
        val lr = a.hbox()
        lr.setPadding(a.dp(20), 0, a.dp(20), 0)
        for (m in listOf(1, 3, 5, 10, 15)) {
            lr.addView(a.chip("$m min", m == mins) {
                mins = m
                Store.setInt("b_min", m)
                a.refresh()
            })
        }
        col.addView(a.hscroll(lr))

        col.addView(a.section("GUIDES"))
        val gr = a.hbox()
        gr.setPadding(a.dp(20), 0, a.dp(20), 0)
        val snd = Store.int("b_snd", 1) == 1
        val vib = Store.int("b_vib", 1) == 1
        gr.addView(a.chip(if (snd) "🔔 Bell on" else "🔕 Bell off", snd) { Store.setInt("b_snd", if (snd) 0 else 1); a.refresh() })
        gr.addView(a.chip(if (vib) "📳 Vibrate on" else "📴 Vibrate off", vib) { Store.setInt("b_vib", if (vib) 0 else 1); a.refresh() })
        col.addView(gr)

        val tip = a.card()
        tip.addView(a.label("💡 Tip", 15f, C.TEXT, true))
        tip.addView(a.label("Breathe through the nose, let the belly rise first. With the bell on you can close your eyes: " +
            "a high bell = breathe in, a low bell = breathe out.", 13f, C.SUB).lin(t = a.dp(4)))
        col.addView(tip)
        return sv
    }
}
