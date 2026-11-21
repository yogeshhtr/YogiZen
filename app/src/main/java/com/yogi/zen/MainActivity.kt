package com.yogi.zen

import android.Manifest
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/** Five calm tabs on a night-sky background. */
class MainActivity : AppCompatActivity() {
    val handler = Handler(Looper.getMainLooper())

    /** Called 4 times a second while the app is open. */
    var ticker: (() -> Unit)? = null

    /** The Mala tab listens to the volume keys (count with eyes closed). */
    var volumeKeys: (() -> Unit)? = null

    private lateinit var content: FrameLayout
    private val nav = mutableListOf<Pair<TextView, TextView>>()
    var current = 0
        private set
    private val tabs = listOf("🌬️" to "Breathe", "🎧" to "Sounds", "📿" to "Mala", "🧘" to "Flow", "🌱" to "Grow")

    private val tick = object : Runnable {
        override fun run() {
            ticker?.invoke()
            handler.postDelayed(this, 250)
        }
    }

    private val back = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (current != 0) {
                show(0)
            } else {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Voice.init(this)
        window.statusBarColor = C.BG
        window.navigationBarColor = 0xFF140F30.toInt()

        val root = vbox()
        root.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(C.BG, C.BG2, 0xFF140F30.toInt()))
        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val bar = hbox()
        bar.setBackgroundColor(0xFF140F30.toInt())
        bar.setPadding(0, dp(6), 0, dp(6))
        tabs.forEachIndexed { i, (icon, name) ->
            val item = vbox()
            item.gravity = Gravity.CENTER
            item.background = ripple(0x00000000, 14f)
            item.setPadding(0, dp(4), 0, dp(4))
            item.setOnClickListener { if (i != current) { item.tick(); show(i) } }
            val ic = label(icon, 21f)
            ic.gravity = Gravity.CENTER
            val tx = label(name, 11f, C.SUB, true)
            tx.gravity = Gravity.CENTER
            item.addView(ic)
            item.addView(tx)
            bar.addView(item, LinearLayout.LayoutParams(0, WRAP, 1f))
            nav.add(ic to tx)
        }
        root.addView(bar, LinearLayout.LayoutParams(MATCH, WRAP))
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, back)
        show(intent.getIntExtra("tab", Store.int("tab", 0)).coerceIn(0, tabs.size - 1))
        Pillars.schedule(this)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.hasExtra("tab")) show(intent.getIntExtra("tab", 0).coerceIn(0, tabs.size - 1))
    }

    fun show(i: Int) {
        if (i != current) Flow.pause()   // leaving the Flow tab pauses a routine
        current = i
        Store.setInt("tab", i)
        ticker = null
        volumeKeys = null
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        content.removeAllViews()
        val v: View = when (i) {
            0 -> BreatheTab(this).build()
            1 -> SoundsTab(this).build()
            2 -> MalaTab(this).build()
            3 -> FlowTab(this).build()
            else -> JournalTab(this).build()
        }
        content.addView(v, FrameLayout.LayoutParams(MATCH, MATCH))
        nav.forEachIndexed { j, (ic, tx) ->
            val on = j == i
            tx.setTextColor(if (on) C.TEXT else C.SUB)
            ic.alpha = if (on) 1f else 0.5f
            ic.scaleX = if (on) 1.15f else 1f
            ic.scaleY = if (on) 1.15f else 1f
        }
    }

    fun refresh() {
        val y = (content.getChildAt(0) as? ScrollView)?.scrollY ?: 0
        show(current)
        val sv = content.getChildAt(0) as? ScrollView
        sv?.post { sv.scrollTo(0, y) }
    }

    fun keepScreenOn(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /** Android 13+: the sound notification needs permission (the sound plays either way). */
    fun askNotify() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
            Store.int("asked_notify") == 0
        ) {
            Store.setInt("asked_notify", 1)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 3)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val k = event.keyCode
        val count = volumeKeys
        if (count != null && (k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) count()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        back.isEnabled = true
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }
}
