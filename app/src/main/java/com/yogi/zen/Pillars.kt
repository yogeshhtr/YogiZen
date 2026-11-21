package com.yogi.zen

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The five pillars of a well-developed life. Each day: one core habit + two rotating tiny actions per pillar.
 * Small enough to do even on a low-motivation day — consistency beats intensity.
 */
class Pillar(
    val id: String, val icon: String, val name: String, val color: Int,
    val goal: String, val defaultWhy: String, val core: String, val pool: List<String>
)

object Pillars {
    val list = listOf(
        Pillar("body", "💪", "Physical", 0xFFFF9E7A.toInt(),
            "Good sleep · healthy food · enough exercise",
            "A strong, rested body gives me energy for everything else.",
            "😴 Sleep 7–8 hours (in bed before 11)",
            listOf(
                "🚶 Walk or exercise for 30 minutes",
                "☀️ Do 3 rounds of Surya Namaskar (Flow tab)",
                "💧 Drink 8 glasses of water",
                "🥗 Vegetables or fruit with two meals",
                "🚫 No sugary drinks or junk food today",
                "📵 No screens 30 minutes before bed",
                "🌅 10 minutes of morning sunlight",
                "🍽️ Finish dinner 2–3 hours before sleep",
                "🧘 5-minute stretch (Flow → Morning stretch)",
                "🪜 Take the stairs, stand up every hour"
            )),
        Pillar("mind", "🧠", "Mental", 0xFF7FB2FF.toInt(),
            "Creativity · knowledge · rational thinking",
            "A curious, clear mind helps me see the truth and create new things.",
            "📚 Read or learn for 20 minutes",
            listOf(
                "💡 Write down 10 ideas about anything (creativity muscle)",
                "🔍 Before believing something, ask: what is the evidence?",
                "⚖️ Write one decision with pros, cons and a worst case",
                "🎯 25 minutes of deep work, phone in another room",
                "✏️ Make something: sketch, write, build, cook",
                "🌍 Learn one thing outside your own field",
                "🪞 Name one belief you hold and argue the other side",
                "🗣️ Explain something you learned to someone else",
                "🧩 Solve a puzzle or a hard problem without help",
                "❓ Ask 'why?' five times about one problem"
            )),
        Pillar("spirit", "🕉️", "Spiritual", 0xFF4FC9B8.toInt(),
            "Present in the moment · calm Buddha mind · grounded",
            "When I am present and calm, life stops being a race.",
            "🌬️ 5 minutes of stillness (Breathe, Mala or Flow)",
            listOf(
                "🍵 Eat one meal slowly, no phone, taste every bite",
                "👂 Walk 10 minutes and notice 5 sounds",
                "⏸️ Take 3 breaths before reacting to anything",
                "🎯 Do one ordinary task with full attention",
                "☁️ Watch a thought come and go without judging it",
                "🌳 Spend time in nature, barefoot on the ground if you can",
                "🕊️ Let go of one small grudge",
                "📿 Complete one mala round (Mala tab)",
                "🙏 Write 3 good things (below)",
                "🌙 Before sleep, recall the day without judging it"
            )),
        Pillar("people", "🤝", "Relational", 0xFFFF9EC4.toInt(),
            "Win friends · understand people · be valued",
            "Good relationships make life rich, and people help people they like.",
            "❤️ Make someone feel genuinely valued",
            listOf(
                "📛 Use people's names when you talk to them",
                "👂 Listen more than you talk: ask 3 questions about them",
                "🌟 Give one sincere and specific appreciation",
                "📞 Call a family member or an old friend",
                "😊 Smile and greet people first",
                "🧠 Remember something someone told you and follow up",
                "🙇 Admit one mistake quickly and honestly",
                "🔄 See it from their side before disagreeing",
                "🤲 Help someone without being asked",
                "🤐 A whole day with no criticizing or complaining"
            )),
        Pillar("money", "💰", "Financial", 0xFFFFD27F.toInt(),
            "Earn · save · invest · freedom from money worry",
            "Money freedom means I can choose my time and help the people I love.",
            "🧾 Write down everything you spend today",
            listOf(
                "🏦 Pay yourself first: save before you spend",
                "⏳ 24-hour rule: wait a day before any non-essential purchase",
                "📈 Learn one money idea (compound interest, index funds…)",
                "✂️ Cancel or cut one bill or subscription",
                "🛟 Add something to your emergency fund",
                "💼 Think of one way to earn more (skill, side income, raise)",
                "📊 Check your net worth or your budget",
                "🚫 A no-spend day (only essentials)",
                "🔎 Compare prices before you buy",
                "🎓 Spend 15 minutes on a skill people pay for"
            ))
    )

    private val levels = listOf(
        0 to "🌰 Seed", 100 to "🌱 Sprout", 300 to "🌿 Seedling", 700 to "🪴 Sapling",
        1500 to "🌳 Tree", 3000 to "🌲 Great tree", 6000 to "✨ Bodhi tree"
    )

    private fun dayOfYear(daysAgo: Int = 0) = Day.cal(daysAgo).get(Calendar.DAY_OF_YEAR) + Day.cal(daysAgo).get(Calendar.YEAR) * 366

    /** Today's 3 actions for a pillar: the core habit + 2 that change every day. */
    fun actions(p: Pillar, daysAgo: Int = 0): List<String> {
        val d = dayOfYear(daysAgo)
        val i = (d * 2) % p.pool.size
        return listOf(p.core, p.pool[i], p.pool[(i + 1) % p.pool.size])
    }

    private fun dayObj(day: String): JSONObject = Store.obj("grow").optJSONObject(day) ?: JSONObject()

    fun mask(p: Pillar, day: String): Int = dayObj(day).optInt(p.id)

    fun toggle(p: Pillar, bit: Int) {
        val all = Store.obj("grow")
        val today = Day.key()
        val d = all.optJSONObject(today) ?: JSONObject()
        d.put(p.id, d.optInt(p.id) xor (1 shl bit))
        all.put(today, d)
        Store.setObj("grow", all)
    }

    fun done(p: Pillar, day: String): Int = Integer.bitCount(mask(p, day))

    /** 0..1: how much of this pillar was done over the last 7 days. */
    fun week(p: Pillar): Float = (0..6).sumOf { done(p, Day.ago(it)) } / 21f

    fun streak(p: Pillar): Int {
        var i = if (done(p, Day.key()) > 0) 0 else 1
        var n = 0
        while (done(p, Day.ago(i)) > 0) { n++; i++ }
        return n
    }

    fun weakest(): Pillar = list.minByOrNull { week(it) } ?: list[0]

    /** 10 growth points per tiny action ever done. */
    fun xp(): Int {
        val all = Store.obj("grow")
        var s = 0
        for (k in all.keys()) {
            val d = all.optJSONObject(k) ?: continue
            for (p in list) s += Integer.bitCount(d.optInt(p.id))
        }
        return s * 10
    }

    /** (title, xp at this level, xp at next level or -1) */
    fun level(xp: Int): Triple<String, Int, Int> {
        var i = 0
        while (i + 1 < levels.size && xp >= levels[i + 1].first) i++
        return Triple(levels[i].second, levels[i].first, if (i + 1 < levels.size) levels[i + 1].first else -1)
    }

    fun why(p: Pillar): String = Store.str("why_" + p.id, p.defaultWhy)

    // ---------------- morning nudge

    fun nudgeMinutes(): Int = Store.int("g_rem", -1)

    fun nudgeText(): String {
        val m = nudgeMinutes()
        if (m < 0) return "Off"
        val h = m / 60
        return String.format(Locale.US, "%d:%02d %s", if (h % 12 == 0) 12 else h % 12, m % 60, if (h < 12) "AM" else "PM")
    }

    private fun pending(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 31, Intent(ctx, NudgeReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx)
        val m = nudgeMinutes()
        if (m < 0) {
            am.cancel(pi)
            return
        }
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, m / 60)
        c.set(Calendar.MINUTE, m % 60)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis() + 1000) c.add(Calendar.DAY_OF_YEAR, 1)
        try {
            if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.timeInMillis, pi)
            else am.set(AlarmManager.RTC_WAKEUP, c.timeInMillis, pi)
        } catch (_: Exception) {
        }
    }

    fun nudge(ctx: Context) {
        val p = weakest()
        val step = actions(p)[1]
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel("nudge", "Daily growth nudge", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = PendingIntent.getActivity(ctx, 32, Intent(ctx, MainActivity::class.java).putExtra("tab", 4),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val text = "${p.icon} ${p.name} needs you most this week. One tiny step: $step"
        val n = NotificationCompat.Builder(ctx, "nudge")
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(C.ACCENT)
            .setContentTitle("🌱 A new day to grow")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(33, n)
        } catch (_: SecurityException) {
        }
    }
}

class NudgeReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        Pillars.nudge(ctx)
        Pillars.schedule(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        Pillars.schedule(ctx)
    }
}

/** Pentagon "balance wheel": how full each pillar was this week. */
class BalanceWheel(ctx: Context) : View(ctx) {
    var values = FloatArray(5)
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = C.LINE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x558C6DFF }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = C.ACCENT }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val icon = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val path = Path()

    private fun pt(i: Int, r: Float, cx: Float, cy: Float): Pair<Float, Float> {
        val ang = -PI / 2 + 2 * PI * i / 5
        return (cx + r * cos(ang)).toFloat() to (cy + r * sin(ang)).toFloat()
    }

    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val cx = width / 2f
        val cy = height / 2f + 6 * d
        val rMax = min(width, height) / 2f - 30 * d
        grid.strokeWidth = 1 * d
        edge.strokeWidth = 2.5f * d
        for (ring in 1..4) {
            path.reset()
            for (i in 0..4) {
                val (x, y) = pt(i, rMax * ring / 4f, cx, cy)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            c.drawPath(path, grid)
        }
        for (i in 0..4) {
            val (x, y) = pt(i, rMax, cx, cy)
            c.drawLine(cx, cy, x, y, grid)
        }
        path.reset()
        for (i in 0..4) {
            val (x, y) = pt(i, rMax * (0.06f + 0.94f * values[i].coerceIn(0f, 1f)), cx, cy)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        c.drawPath(path, fill)
        c.drawPath(path, edge)
        icon.textSize = 20 * d
        for (i in 0..4) {
            val p = Pillars.list[i]
            val (x, y) = pt(i, rMax * (0.06f + 0.94f * values[i].coerceIn(0f, 1f)), cx, cy)
            dot.color = p.color
            c.drawCircle(x, y, 5 * d, dot)
            val (lx, ly) = pt(i, rMax + 18 * d, cx, cy)
            c.drawText(p.icon, lx, ly + 7 * d, icon)
        }
    }
}

/** The "Grow" part of the Journal tab. */
class PillarsSection(private val a: MainActivity) {

    fun addTo(col: LinearLayout) {
        // ---------- level
        val xp = Pillars.xp()
        val (title, from, to) = Pillars.level(xp)
        val lv = a.card(0x33FFD27F)
        val top = a.hbox()
        top.addView(a.label(title, 20f, C.TEXT, true).lin(0, WRAP, 1f))
        top.addView(a.label("$xp XP", 14f, C.GOLD, true))
        lv.addView(top)
        if (to > 0) {
            lv.addView(a.bar((xp - from).toFloat() / (to - from), C.GOLD, 8))
            lv.addView(a.label("${to - xp} XP to the next level · every tiny action = 10 XP", 11f, C.SUB).lin(t = a.dp(4)))
        } else {
            lv.addView(a.label("You reached the top. Keep shining. 🙏", 12f, C.SUB).lin(t = a.dp(4)))
        }
        col.addView(lv)

        // ---------- balance wheel
        col.addView(a.section("YOUR BALANCE · LAST 7 DAYS"))
        val wc = a.card()
        val wheel = BalanceWheel(a)
        wheel.values = FloatArray(5) { Pillars.week(Pillars.list[it]) }
        wc.addView(wheel, LinearLayout.LayoutParams(MATCH, a.dp(250)))
        val weak = Pillars.weakest()
        val strong = Pillars.list.maxByOrNull { Pillars.week(it) } ?: weak
        val msg = if (Pillars.week(strong) == 0f) "Start with one tiny action in any pillar. Every great tree began as a seed."
        else "${strong.icon} ${strong.name} is your strongest side this week. ${weak.icon} ${weak.name} needs a little love: try one of its actions today."
        wc.addView(a.label(msg, 13f, C.TEXT).lin(t = a.dp(6)))
        col.addView(wc)

        // ---------- today's tiny actions
        col.addView(a.section("TODAY'S TINY ACTIONS"))
        val today = Day.key()
        for (p in Pillars.list) {
            val c = a.card()
            val head = a.hbox()
            val ic = a.label(p.icon, 24f)
            ic.gravity = Gravity.CENTER
            ic.background = rounded((p.color and 0x00FFFFFF) or 0x33000000, a.dpf(14f))
            head.addView(ic.lin(a.dp(44), a.dp(44), r = a.dp(12)))
            val mid = a.vbox()
            mid.addView(a.label(p.name, 17f, C.TEXT, true))
            mid.addView(a.label(p.goal, 11f, C.SUB))
            head.addView(mid.lin(0, WRAP, 1f))
            val s = Pillars.streak(p)
            if (s > 0) head.addView(a.label("🔥$s", 15f, C.GOLD, true))
            c.addView(head)
            val why = a.label("“${Pillars.why(p)}”  ✎", 13f, p.color)
            why.setPadding(0, a.dp(8), 0, a.dp(4))
            why.setOnClickListener { editWhy(p) }
            c.addView(why)
            if (p.id == "spirit") {
                val calm = Stats.minutes(today)
                val mant = Stats.mantras(today)
                if (calm > 0 || mant > 0) c.addView(a.label("Today so far: 🧘 $calm calm min · 📿 $mant mantras", 12f, C.SUB))
            }
            val mask = Pillars.mask(p, today)
            Pillars.actions(p).forEachIndexed { bit, text ->
                val on = (mask and (1 shl bit)) != 0
                val row = a.hbox()
                row.background = a.ripple(if (on) ((p.color and 0x00FFFFFF) or 0x26000000) else 0x00000000, 12f)
                row.setPadding(a.dp(6), a.dp(9), a.dp(6), a.dp(9))
                row.addView(a.label(if (on) "✅" else "⬜", 18f).lin(WRAP, WRAP, r = a.dp(10)))
                row.addView(a.label(text, 14f, if (on) C.TEXT else C.SUB, on).lin(0, WRAP, 1f))
                if (bit == 0) row.addView(a.label("daily", 10f, C.SUB, true))
                row.setOnClickListener {
                    row.tick()
                    Pillars.toggle(p, bit)
                    if (!on && Pillars.done(p, today) == 3) {
                        Chime.play(528f)
                        a.toast("${p.icon} ${p.name}: all done today! +30 XP")
                    }
                    a.refresh()
                }
                c.addView(row.lin(t = a.dp(2)))
            }
            col.addView(c)
        }

        val nr = a.hbox()
        nr.setPadding(a.dp(20), a.dp(6), a.dp(20), 0)
        nr.addView(a.chip("⏰ Morning nudge: ${Pillars.nudgeText()}", Pillars.nudgeMinutes() >= 0) { nudgeTime() })
        col.addView(nr)
        col.addView(a.label("Two actions change every day. Missed a day? No guilt: the wheel shows where to go next.",
            11f, C.SUB).apply { setPadding(a.dp(24), 0, a.dp(24), 0) })
    }

    private fun editWhy(p: Pillar) {
        val inp = a.textArea("Why does ${p.name.lowercase(Locale.US)} health matter to you?", Pillars.why(p), 3)
        AlertDialog.Builder(a)
            .setTitle("${p.icon} My why: ${p.name}")
            .setMessage("When motivation fades, your reason keeps you going. Write it in your own words.")
            .setView(a.padded(inp))
            .setPositiveButton("Save") { _, _ ->
                Store.setStr("why_" + p.id, inp.text.toString().trim().ifEmpty { p.defaultWhy })
                a.refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun nudgeTime() {
        val m = Pillars.nudgeMinutes().let { if (it < 0) 7 * 60 else it }
        val d = TimePickerDialog(a, { _, h, min ->
            Store.setInt("g_rem", h * 60 + min)
            Pillars.schedule(a)
            a.askNotify()
            a.toast("⏰ Morning nudge at ${Pillars.nudgeText()}")
            a.refresh()
        }, m / 60, m % 60, false)
        d.setTitle("Daily nudge for your weakest pillar")
        if (Pillars.nudgeMinutes() >= 0) {
            d.setButton(DialogInterface.BUTTON_NEUTRAL, "Turn off") { _, _ ->
                Store.setInt("g_rem", -1)
                Pillars.schedule(a)
                a.refresh()
            }
        }
        d.show()
    }
}
