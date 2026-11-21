package com.yogi.zen

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Everything is saved on the phone. Parsed lists are kept in memory. */
object Store {
    private lateinit var sp: SharedPreferences
    private val cache = HashMap<String, Any>()

    fun init(ctx: Context) {
        if (!::sp.isInitialized) sp = ctx.applicationContext.getSharedPreferences("yogizen", Context.MODE_PRIVATE)
    }

    fun str(k: String, d: String = ""): String = sp.getString(k, d) ?: d
    fun setStr(k: String, v: String) {
        synchronized(cache) { cache.remove(k) }
        sp.edit().putString(k, v).apply()
    }
    fun int(k: String, d: Int = 0): Int = sp.getInt(k, d)
    fun setInt(k: String, v: Int) { sp.edit().putInt(k, v).apply() }
    fun long(k: String, d: Long = 0L): Long = sp.getLong(k, d)
    fun setLong(k: String, v: Long) { sp.edit().putLong(k, v).apply() }

    fun obj(k: String): JSONObject = synchronized(cache) {
        (cache[k] as? JSONObject) ?: (try { JSONObject(str(k, "{}")) } catch (_: Exception) { JSONObject() }).also { cache[k] = it }
    }
    fun setObj(k: String, o: JSONObject) {
        setStr(k, o.toString())
        synchronized(cache) { cache[k] = o }
    }
    fun arr(k: String): JSONArray = synchronized(cache) {
        (cache[k] as? JSONArray) ?: (try { JSONArray(str(k, "[]")) } catch (_: Exception) { JSONArray() }).also { cache[k] = it }
    }
}

object Day {
    private val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dayFmt = SimpleDateFormat("EEE", Locale.US)
    fun key(t: Long = System.currentTimeMillis()): String = synchronized(keyFmt) { keyFmt.format(Date(t)) }
    fun cal(daysAgo: Int): Calendar {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return c
    }
    fun ago(n: Int): String = key(cal(n).timeInMillis)
    fun weekday(n: Int): String = synchronized(dayFmt) { dayFmt.format(cal(n).time) }
}

/** Practice log: minutes of calm per day, mantras per day, and counters. */
object Stats {
    private fun add(k: String, v: Int) {
        val o = Store.obj(k)
        val d = Day.key()
        o.put(d, o.optInt(d) + v)
        Store.setObj(k, o)
    }

    fun addMinutes(m: Int) { if (m > 0) add("calm", m) }
    fun addMantras(n: Int) { if (n > 0) add("mantra", n) }
    fun addSession() { add("sessions", 1) }

    fun minutes(day: String): Int = Store.obj("calm").optInt(day)
    fun mantras(day: String): Int = Store.obj("mantra").optInt(day)
    fun weekMinutes(): Int = (0..6).sumOf { minutes(Day.ago(it)) }

    fun total(k: String): Int {
        val o = Store.obj(k)
        var s = 0
        o.keys().forEach { s += o.optInt(it) }
        return s
    }

    /** Days in a row with any practice (calm minutes, mantras or a journal entry). */
    fun streak(): Int {
        fun any(d: String) = minutes(d) > 0 || mantras(d) > 0 || Store.obj("journal").has(d)
        var i = if (any(Day.key())) 0 else 1
        var n = 0
        while (any(Day.ago(i))) { n++; i++ }
        return n
    }
}
