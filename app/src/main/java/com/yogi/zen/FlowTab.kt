package com.yogi.zen

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import java.util.Locale

class Step(val icon: String, val name: String, val how: String, val secs: Int)

class Routine(
    val icon: String, val name: String, val desc: String, val color: Int,
    val steps: List<Step>, val repeatable: Boolean = false, val meditation: Boolean = false
)

/** The routine that is playing (kept here so the tab can be rebuilt). */
object Flow {
    var routine: Routine? = null
    var steps: List<Step> = emptyList()
    var index = 0
    var stepEnd = 0L
    var pausedLeft = 0L      // > 0 = paused with this much time left
    var startedAt = 0L
    var rounds = 3
    var medMinutes = 10
    var medBell = 0          // interval bell every N minutes (0 = none)
    var nextBell = 0L

    fun active(): Boolean = routine != null
    fun paused(): Boolean = pausedLeft > 0

    fun pause() {
        if (active() && !paused()) {
            pausedLeft = (stepEnd - System.currentTimeMillis()).coerceAtLeast(1)
            Voice.stop()
        }
    }

    fun resume() {
        if (paused()) {
            stepEnd = System.currentTimeMillis() + pausedLeft
            pausedLeft = 0
        }
    }

    fun stop() {
        routine = null
        pausedLeft = 0
        Voice.stop()
    }
}

class FlowTab(private val a: MainActivity) {

    private val routines = listOf(
        Routine("☀️", "Surya Namaskar", "Sun salutation · 12 poses, spoken", C.ORANGE, listOf(
            Step("🙏", "Pranamasana", "Stand tall, palms together at your chest. Breathe out.", 8),
            Step("🙌", "Hasta Uttanasana", "Breathe in, lift your arms up and gently arch back.", 8),
            Step("🙇", "Hasta Padasana", "Breathe out, fold forward, hands toward your feet.", 8),
            Step("🦵", "Ashwa Sanchalanasana", "Breathe in, step the right leg back, look up.", 8),
            Step("📏", "Dandasana", "Hold your breath, bring the body into a straight plank.", 8),
            Step("🙇‍♂️", "Ashtanga Namaskara", "Breathe out, knees, chest and chin down to the floor.", 8),
            Step("🐍", "Bhujangasana", "Breathe in, slide forward and lift the chest. Cobra.", 8),
            Step("⛰️", "Parvatasana", "Breathe out, lift the hips up. Mountain pose.", 8),
            Step("🦵", "Ashwa Sanchalanasana", "Breathe in, bring the right foot forward between the hands.", 8),
            Step("🙇", "Hasta Padasana", "Breathe out, fold forward again.", 8),
            Step("🙌", "Hasta Uttanasana", "Breathe in, roll up, arms over the head.", 8),
            Step("🧍", "Tadasana", "Breathe out, arms down. Stand still and feel.", 8)
        ), repeatable = true),
        Routine("🌅", "Morning stretch", "6 minutes · wake the whole body", C.GOLD, listOf(
            Step("🧘", "Neck rolls", "Slowly roll your head in big circles. Change direction halfway.", 40),
            Step("💪", "Shoulder rolls", "Roll the shoulders back ten times, then forward.", 40),
            Step("🙆", "Reach up", "Interlace your fingers and push the palms to the sky. Stretch tall.", 40),
            Step("↩️", "Side bend left", "Right arm over the head, lean gently to the left.", 30),
            Step("↪️", "Side bend right", "Left arm over the head, lean gently to the right.", 30),
            Step("🙇", "Forward fold", "Bend the knees a little, let the upper body hang heavy.", 45),
            Step("🐈", "Cat and cow", "On hands and knees: round the back, then arch it, with the breath.", 50),
            Step("🧎", "Child's pose", "Sit back on your heels, arms long in front, forehead down.", 50),
            Step("🌬️", "Three deep breaths", "Stand up, breathe in deeply, breathe out slowly. Ready for the day.", 30)
        )),
        Routine("💺", "Desk break", "4 minutes · undo the sitting", C.ACCENT2, listOf(
            Step("🧍", "Stand and shake", "Stand up and shake out your arms and legs.", 20),
            Step("↩️", "Neck stretch left", "Ear toward the left shoulder, right shoulder down.", 25),
            Step("↪️", "Neck stretch right", "Ear toward the right shoulder, left shoulder down.", 25),
            Step("🫁", "Chest opener", "Hands behind your back, open the chest and look up a little.", 25),
            Step("✋", "Wrist circles", "Circle both wrists, then stretch the fingers back gently.", 25),
            Step("🔄", "Seated twist", "Sit, turn your upper body to the left, then to the right.", 40),
            Step("🦶", "Calf raises", "Rise onto your toes and down again, slowly.", 30),
            Step("🌬️", "Breathe", "Close your eyes and take five slow breaths. Back to work, fresh.", 30)
        )),
        Routine("👀", "Eye relax", "2½ minutes · for screen-tired eyes", C.BLUE, listOf(
            Step("🤲", "Palming", "Rub your hands warm and cup them over closed eyes. Darkness.", 30),
            Step("🏔️", "Look far away", "Look at the farthest point you can see, out of a window if possible.", 20),
            Step("🔃", "Circles", "Eyes only: slowly look around in a big circle.", 20),
            Step("🔁", "Other way", "Now circle the other way round.", 20),
            Step("☝️", "Near and far", "Look at your thumb, then far away. Switch with each breath.", 25),
            Step("😉", "Blink", "Blink quickly and gently twenty times.", 15),
            Step("😌", "Rest", "Close your eyes and let them soften.", 20)
        )),
        Routine("🌙", "Wind down", "6 minutes · a body scan for sleep", C.ACCENT, listOf(
            Step("🛏️", "Settle", "Lie down comfortably. Let the bed hold all your weight.", 40),
            Step("🦶", "Feet and legs", "Feel your feet. Let them relax. Now your calves, knees and thighs.", 45),
            Step("🫃", "Belly", "Feel the belly rise and fall with each breath. No effort.", 45),
            Step("🫁", "Chest and back", "Let the chest soften and the back melt into the bed.", 45),
            Step("💪", "Arms and hands", "Shoulders drop, arms are heavy, hands open.", 40),
            Step("😌", "Face", "Unclench the jaw. Soften the eyes and the forehead.", 40),
            Step("🌌", "Whole body", "Feel the whole body at once, calm and heavy.", 45),
            Step("🙏", "Gratitude", "Think of one good thing from today. Smile. Good night.", 40)
        )),
        Routine("🔔", "Meditation timer", "Silent sitting with bells", C.PINK, emptyList(), meditation = true)
    )

    fun build(): View {
        val (sv, col) = a.page()
        val r = Flow.routine
        if (r != null) {
            player(col, r)
            return sv
        }
        col.addView(a.header("Flow", "Guided routines. The phone speaks each step — just listen and move."))
        for (rt in routines) {
            val c = a.card()
            val row = a.hbox()
            val ic = a.label(rt.icon, 28f)
            ic.gravity = Gravity.CENTER
            ic.background = rounded((rt.color and 0x00FFFFFF) or 0x33000000, a.dpf(18f))
            row.addView(ic.lin(a.dp(56), a.dp(56), r = a.dp(14)))
            val mid = a.vbox()
            mid.addView(a.label(rt.name, 17f, C.TEXT, true))
            mid.addView(a.label(rt.desc, 13f, C.SUB))
            row.addView(mid.lin(0, WRAP, 1f))
            row.addView(a.label("▶", 20f, rt.color, true))
            c.addView(row)
            c.setOnClickListener { setup(rt) }
            col.addView(c)
        }
        col.addView(a.section("VOICE"))
        val vr = a.hbox()
        vr.setPadding(a.dp(20), 0, a.dp(20), 0)
        val on = Voice.on()
        vr.addView(a.chip(if (on) "🗣️ Voice on" else "🔇 Voice off", on) { Store.setInt("voice", if (on) 0 else 1); a.refresh() })
        col.addView(vr)
        col.addView(a.label("The voice is your phone's own text-to-speech. Bells mark each new step.", 12f, C.SUB)
            .apply { setPadding(a.dp(24), 0, a.dp(24), 0) })
        return sv
    }

    /** Options before starting (rounds / minutes), then start. */
    private fun setup(rt: Routine) {
        if (rt.meditation) {
            val body = a.vbox()
            val mr = a.hbox()
            val br = a.hbox()
            fun draw() {
                mr.removeAllViews()
                for (m in listOf(5, 10, 15, 20, 30, 45)) mr.addView(a.chip("$m min", m == Flow.medMinutes) { Flow.medMinutes = m; draw() })
                br.removeAllViews()
                for (b in listOf(0, 1, 5, 10)) br.addView(a.chip(if (b == 0) "No bells" else "Every $b min", b == Flow.medBell) { Flow.medBell = b; draw() })
            }
            draw()
            body.addView(a.label("SIT FOR", 11f, C.SUB, true))
            body.addView(a.hscroll(mr).lin(t = a.dp(6)))
            body.addView(a.label("INTERVAL BELL", 11f, C.SUB, true).lin(t = a.dp(8)))
            body.addView(a.hscroll(br).lin(t = a.dp(6)))
            var dlg: androidx.appcompat.app.AlertDialog? = null
            body.addView(a.pill("🔔  Begin", rt.color) {
                dlg?.dismiss()
                begin(rt, listOf(Step("🧘", "Sit", "Sit comfortably, close your eyes, and follow the breath.", Flow.medMinutes * 60)))
            }.lin(t = a.dp(12)))
            dlg = a.sheet("🔔 Meditation timer", body)
            return
        }
        if (rt.repeatable) {
            val body = a.vbox()
            val rr = a.hbox()
            fun draw() {
                rr.removeAllViews()
                for (n in listOf(1, 3, 5, 7, 12)) rr.addView(a.chip("$n", n == Flow.rounds) { Flow.rounds = n; draw() })
            }
            draw()
            body.addView(a.label("ROUNDS (one round = 12 poses, about 1½ min)", 11f, C.SUB, true))
            body.addView(a.hscroll(rr).lin(t = a.dp(6)))
            var dlg: androidx.appcompat.app.AlertDialog? = null
            body.addView(a.pill("▶  Begin", rt.color) {
                dlg?.dismiss()
                val all = ArrayList<Step>()
                repeat(Flow.rounds) { all.addAll(rt.steps) }
                begin(rt, all)
            }.lin(t = a.dp(12)))
            dlg = a.sheet("${rt.icon} ${rt.name}", body)
            return
        }
        begin(rt, rt.steps)
    }

    private fun begin(rt: Routine, steps: List<Step>) {
        Flow.routine = rt
        Flow.steps = steps
        Flow.index = 0
        Flow.pausedLeft = 0
        Flow.startedAt = System.currentTimeMillis()
        startStep()
        a.refresh()
    }

    private fun startStep() {
        val s = Flow.steps[Flow.index]
        Flow.stepEnd = System.currentTimeMillis() + s.secs * 1000L
        val rt = Flow.routine
        if (rt != null && rt.meditation) {
            Flow.nextBell = if (Flow.medBell > 0) System.currentTimeMillis() + Flow.medBell * 60_000L else 0L
            Chime.play(432f)
            Voice.say("Sit comfortably. Close your eyes.")
        } else {
            Chime.play(528f)
            Voice.say("${s.name}. ${s.how}")
        }
    }

    private fun player(col: LinearLayout, rt: Routine) {
        a.keepScreenOn(true)
        val top = a.hbox()
        top.setPadding(a.dp(22), a.dp(18), a.dp(22), a.dp(4))
        top.addView(a.label("${rt.icon} ${rt.name}", 20f, C.TEXT, true).lin(0, WRAP, 1f))
        val stepNo = a.label("", 13f, C.SUB, true)
        top.addView(stepNo)
        col.addView(top)

        val icon = a.label("", 64f)
        icon.gravity = Gravity.CENTER
        col.addView(icon.lin(t = a.dp(8)))
        val name = a.label("", 24f, C.TEXT, true)
        name.gravity = Gravity.CENTER
        col.addView(name)
        val how = a.label("", 15f, C.SUB)
        how.gravity = Gravity.CENTER
        how.setPadding(a.dp(28), a.dp(6), a.dp(28), 0)
        col.addView(how)

        val ring = RingView(a)
        ring.ringColor = rt.color
        val size = a.dp(200)
        col.addView(ring, LinearLayout.LayoutParams(size, size).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = a.dp(14)
        })

        val ctl = a.hbox()
        ctl.setPadding(a.dp(14), a.dp(16), a.dp(14), 0)
        val pause = a.pill("⏸  Pause", rt.color) {}
        ctl.addView(a.pill("■", C.CARD2) { finish(false) }.lin(0, WRAP, 0.6f, r = a.dp(6)))
        ctl.addView(pause.lin(0, WRAP, 1.4f, r = a.dp(6)))
        ctl.addView(a.pill("⏭", C.CARD2) { next() }.lin(0, WRAP, 0.6f))
        col.addView(ctl)

        fun show() {
            val s = Flow.steps.getOrNull(Flow.index) ?: return
            icon.text = s.icon
            name.text = s.name
            how.text = s.how
            stepNo.text = if (rt.meditation) "" else "${Flow.index + 1} / ${Flow.steps.size}"
            val left = if (Flow.paused()) Flow.pausedLeft else (Flow.stepEnd - System.currentTimeMillis()).coerceAtLeast(0)
            ring.progress = left.toFloat() / (s.secs * 1000f)
            ring.big = if (s.secs >= 60) String.format(Locale.US, "%d:%02d", left / 60_000, (left / 1000) % 60)
            else "${(left + 999) / 1000}"
            ring.small = if (Flow.paused()) "PAUSED" else ""
            ring.invalidate()
            pause.text = if (Flow.paused()) "▶  Resume" else "⏸  Pause"
        }
        pause.setOnClickListener {
            if (Flow.paused()) Flow.resume() else Flow.pause()
            show()
        }
        show()
        a.ticker = {
            if (Flow.active() && !Flow.paused()) {
                val now = System.currentTimeMillis()
                if (rt.meditation && Flow.nextBell in 1..now) {
                    Chime.play(396f)
                    Flow.nextBell = now + Flow.medBell * 60_000L
                }
                if (now >= Flow.stepEnd) next() else show()
            }
        }
    }

    private fun next() {
        if (Flow.index + 1 >= Flow.steps.size) {
            finish(true)
            return
        }
        Flow.index++
        Flow.pausedLeft = 0
        startStep()
        a.refresh()
    }

    private fun finish(done: Boolean) {
        val rt = Flow.routine
        val m = ((System.currentTimeMillis() - Flow.startedAt) / 60_000L).toInt()
        Flow.stop()
        a.keepScreenOn(false)
        if (m >= 1 || done) {
            Stats.addMinutes(maxOf(m, 1))
            Stats.addSession()
        }
        if (done) {
            Chime.play(396f)
            Voice.say("Well done. Take a moment to notice how you feel.")
            a.refresh()
            a.sheet("🎉 Well done", a.vbox().apply {
                addView(a.label(rt?.icon ?: "🙏", 56f).apply { gravity = Gravity.CENTER })
                addView(a.label("${rt?.name ?: "Routine"} complete", 18f, C.TEXT, true).apply { gravity = Gravity.CENTER })
                addView(a.label("${maxOf(m, 1)} calm minutes added · ${Stats.weekMinutes()} this week", 13f, C.SUB)
                    .apply { gravity = Gravity.CENTER }.lin(t = a.dp(6)))
            })
        } else {
            a.refresh()
        }
    }
}
