package com.yogi.zen

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

/** A 108-bead mala: tap anywhere on the beads (or press a volume key) for each mantra. */
class MalaTab(private val a: MainActivity) {
    private val mantras = listOf(
        "ॐ" to "Om",
        "ॐ नमः शिवाय" to "Om Namah Shivaya",
        "ॐ मणि पद्मे हूँ" to "Om Mani Padme Hum",
        "हरे कृष्ण" to "Hare Krishna",
        "ॐ गं गणपतये नमः" to "Om Gam Ganapataye Namah",
        "राम" to "Ram",
        "🙏" to "Thank you (gratitude)"
    )

    fun build(): View {
        val (sv, col) = a.page()
        col.addView(a.header("Mala", "Tap the beads or press a volume key — eyes can stay closed."))
        val m = Store.int("mala_m", 0).coerceIn(0, mantras.size - 1)
        val mala = MalaView(a)
        mala.mantra = mantras[m].first
        mala.count = Store.int("mala_c", 0)
        mala.rounds = Store.obj("rounds").optInt(Day.key())
        val size = a.dp(320)
        col.addView(mala, LinearLayout.LayoutParams(size, size).apply { gravity = Gravity.CENTER_HORIZONTAL })
        val today = a.label("", 13f, C.SUB, true)
        today.gravity = Gravity.CENTER
        col.addView(today.lin(t = a.dp(6)))
        fun showToday() {
            today.text = "Today: ${Stats.mantras(Day.key())} mantras · all time ${Stats.total("mantra")}"
        }
        showToday()

        val count: () -> Unit = {
            mala.count++
            Stats.addMantras(1)
            if (mala.count >= 108) {
                mala.count = 0
                val r = Store.obj("rounds")
                r.put(Day.key(), r.optInt(Day.key()) + 1)
                Store.setObj("rounds", r)
                mala.rounds = r.optInt(Day.key())
                Chime.play(432f)
                mala.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            } else {
                mala.tick()
            }
            Store.setInt("mala_c", mala.count)
            mala.invalidate()
            showToday()
        }
        mala.setOnClickListener { count() }
        a.volumeKeys = count
        a.keepScreenOn(true)

        col.addView(a.section("MANTRA"))
        val mr = a.hbox()
        mr.setPadding(a.dp(20), 0, a.dp(20), 0)
        mantras.forEachIndexed { i, (deva, latin) ->
            mr.addView(a.chip(if (i == 0) "ॐ Om" else latin, i == m) {
                Store.setInt("mala_m", i)
                a.refresh()
            })
        }
        col.addView(a.hscroll(mr))
        col.addView(a.label(mantras[m].second, 13f, C.SUB).apply { gravity = Gravity.CENTER }.lin(t = a.dp(2)))

        val ctl = a.hbox()
        ctl.setPadding(a.dp(14), a.dp(10), a.dp(14), 0)
        ctl.addView(a.pill("↺  Restart beads", C.CARD2) {
            Store.setInt("mala_c", 0)
            a.refresh()
        }.lin(0, WRAP, 1f))
        col.addView(ctl)

        val tip = a.card()
        tip.addView(a.label("📿 Why 108?", 15f, C.TEXT, true))
        tip.addView(a.label("A traditional mala has 108 beads plus the guru bead (pink, on top). One full circle is one " +
            "round; a bell rings when you finish it. Counting stays where you left it.", 13f, C.SUB).lin(t = a.dp(4)))
        col.addView(tip)
        return sv
    }
}
