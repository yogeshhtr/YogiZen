package com.yogi.zen

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Grow: the five pillars of life, plus mood, gratitude and a few words a day. */
class JournalTab(private val a: MainActivity) {
    private val faces = listOf("😞", "😕", "😐", "🙂", "😄")
    private val words = listOf("Low", "Meh", "Okay", "Good", "Great")

    private val affirmations = listOf(
        "I am calm, I am steady, I am enough.",
        "This breath is the only one I need to take right now.",
        "I let go of what I cannot control.",
        "Small steps every day become big changes.",
        "I choose peace over worry.",
        "My mind is clear like a still Himalayan lake.",
        "I am grateful for this body and all it does for me.",
        "Today I will be kind — to others and to myself.",
        "I don't have to be perfect to be good.",
        "Whatever comes, I can meet it with an open heart.",
        "Rest is part of the work.",
        "I am exactly where I need to be.",
        "Like the river, I keep moving gently around obstacles.",
        "Joy is found in simple things: tea, sunlight, a friend's voice."
    )

    fun build(): View {
        val (sv, col) = a.page()
        val today = Day.key()
        col.addView(a.header("Grow", SimpleDateFormat("EEEE, d MMMM", Locale.US).format(Calendar.getInstance().time)))

        // ---------- affirmation
        val aff = a.card(0x338C6DFF)
        aff.addView(a.label("✨ Today's affirmation", 12f, C.SUB, true))
        aff.addView(a.label(affirmations[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % affirmations.size], 18f, C.TEXT, true).lin(t = a.dp(6)))
        col.addView(aff)

        // ---------- numbers
        val st = a.hbox()
        st.setPadding(a.dp(10), a.dp(4), a.dp(10), 0)
        st.addView(box("🔥", "${Stats.streak()}", "day streak"))
        st.addView(box("🧘", "${Stats.weekMinutes()}", "min this week"))
        st.addView(box("📿", "${Stats.mantras(today)}", "mantras today"))
        st.addView(box("🌱", "${Stats.total("sessions")}", "sessions"))
        col.addView(st)

        // ---------- the five pillars: physical, mental, spiritual, relational, financial
        PillarsSection(a).addTo(col)

        // ---------- today's entry
        val all = Store.obj("journal")
        val entry = all.optJSONObject(today) ?: JSONObject()
        col.addView(a.section("HOW DO YOU FEEL?"))
        val moodCard = a.card()
        val fr = a.hbox()
        val mood = entry.optInt("m")
        for (i in faces.indices) {
            val f = a.vbox()
            f.gravity = Gravity.CENTER
            f.background = a.ripple(if (mood == i + 1) 0x668C6DFF else 0x00000000, 16f)
            f.setPadding(0, a.dp(8), 0, a.dp(8))
            f.addView(a.label(faces[i], if (mood == i + 1) 36f else 30f).apply { gravity = Gravity.CENTER })
            f.addView(a.label(words[i], 11f, if (mood == i + 1) C.TEXT else C.SUB, mood == i + 1).apply { gravity = Gravity.CENTER })
            f.setOnClickListener {
                f.tick()
                val e = all.optJSONObject(today) ?: JSONObject()
                e.put("m", i + 1)
                all.put(today, e)
                Store.setObj("journal", all)
                a.refresh()
            }
            fr.addView(f.lin(0, WRAP, 1f))
        }
        moodCard.addView(fr)
        col.addView(moodCard)

        col.addView(a.section("3 GOOD THINGS TODAY"))
        val gCard = a.card()
        val g = entry.optJSONArray("g") ?: JSONArray()
        val inputs = (0..2).map { i -> a.input("${i + 1}. I'm grateful for…", value = g.optString(i, "")) }
        for (inp in inputs) gCard.addView(inp)
        val note = a.textArea("A few words about today (optional)", entry.optString("n"), 3)
        gCard.addView(note)
        gCard.addView(a.pill("💾  Save today") {
            val e = all.optJSONObject(today) ?: JSONObject()
            val arr = JSONArray()
            for (inp in inputs) arr.put(inp.text.toString().trim())
            e.put("g", arr)
            e.put("n", note.text.toString().trim())
            all.put(today, e)
            Store.setObj("journal", all)
            a.toast("🙏 Saved")
            a.refresh()
        }.lin(t = a.dp(8)))
        col.addView(gCard)

        // ---------- mood chart
        col.addView(a.section("MOOD · LAST 30 DAYS"))
        val cc = a.card()
        val chart = MoodChart(a)
        chart.moods = (29 downTo 0).map { all.optJSONObject(Day.ago(it))?.optInt("m") ?: 0 }
        cc.addView(chart, LinearLayout.LayoutParams(MATCH, a.dp(110)))
        val logged = chart.moods.filter { it > 0 }
        cc.addView(a.label(
            if (logged.isEmpty()) "Pick a face each day and your mood map appears here."
            else "Average: ${faces[(logged.average().toFloat() + 0.5f).toInt().coerceIn(1, 5) - 1]}  ·  ${logged.size} days logged",
            12f, C.SUB).lin(t = a.dp(8)))
        col.addView(cc)

        // ---------- past days
        val past = a.card()
        var shown = 0
        val fmt = SimpleDateFormat("EEE, d MMM", Locale.US)
        for (d in 1..90) {
            if (shown >= 14) break
            val k = Day.ago(d)
            val e = all.optJSONObject(k) ?: continue
            val gs = e.optJSONArray("g")
            val good = (0 until (gs?.length() ?: 0)).map { gs!!.optString(it) }.filter { it.isNotEmpty() }
            val n = e.optString("n")
            val m = e.optInt("m")
            val row = a.hbox()
            row.gravity = Gravity.TOP
            row.setPadding(0, a.dp(8), 0, a.dp(8))
            row.addView(a.label(if (m in 1..5) faces[m - 1] else "📝", 24f).lin(WRAP, WRAP, r = a.dp(12)))
            val mid = a.vbox()
            mid.addView(a.label(fmt.format(Day.cal(d).time), 13f, C.TEXT, true))
            if (good.isNotEmpty()) mid.addView(a.label("🙏 " + good.joinToString(" · "), 13f, C.SUB))
            if (n.isNotEmpty()) mid.addView(a.label(n, 13f, C.SUB).apply { maxLines = 3 })
            row.addView(mid.lin(0, WRAP, 1f))
            past.addView(row)
            shown++
        }
        if (shown > 0) {
            col.addView(a.section("EARLIER DAYS"))
            col.addView(past)
        }
        return sv
    }

    private fun box(icon: String, value: String, what: String): View {
        val v = a.vbox()
        v.gravity = Gravity.CENTER
        v.background = rounded(C.CARD, a.dpf(18f))
        v.setPadding(a.dp(4), a.dp(10), a.dp(4), a.dp(10))
        v.addView(a.label(icon, 18f).apply { gravity = Gravity.CENTER })
        v.addView(a.label(value, 17f, C.TEXT, true).apply { gravity = Gravity.CENTER })
        v.addView(a.label(what, 10f, C.SUB).apply { gravity = Gravity.CENTER; maxLines = 1 })
        return v.lin(0, WRAP, 1f, a.dp(3), 0, a.dp(3), 0)
    }
}
