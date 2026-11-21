package com.yogi.zen

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Locale

/** Keeps the sounds playing with the screen off, shows a "Stop" notification, runs the sleep timer. */
class SoundService : Service() {
    companion object {
        private const val ACTION_STOP = "com.yogi.zen.STOP"
        private const val CHANNEL = "sounds"
        private const val ID = 21

        /** When the sounds fade out (0 = no sleep timer). */
        @Volatile var sleepAt = 0L

        /** Starts or stops the service to match the mixer. */
        fun sync(ctx: Context) {
            val i = Intent(ctx, SoundService::class.java)
            if (Synth.anyOn()) {
                try {
                    ContextCompat.startForegroundService(ctx, i)
                } catch (_: Exception) {
                    Synth.start()   // fallback: play without the service
                }
            } else {
                sleepAt = 0L
                ctx.stopService(i)
                Synth.stop()
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var wake: PowerManager.WakeLock? = null

    private val sleepCheck = object : Runnable {
        override fun run() {
            val at = sleepAt
            if (at > 0 && System.currentTimeMillis() >= at) {
                // gentle 30 s fade, then stop
                Synth.master = (Synth.master - 0.0067f).coerceAtLeast(0f)
                if (Synth.master <= 0f) {
                    Synth.allOff()
                    Synth.master = 1f
                    sleepAt = 0L
                    stopSelf()
                    return
                }
                handler.postDelayed(this, 200)
                return
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            Synth.allOff()
            sleepAt = 0L
            stopSelf()
            return START_NOT_STICKY
        }
        val n = notification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(ID, n)
        }
        Synth.master = 1f
        Synth.start()
        if (wake == null) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "yogizen:sounds").also {
                it.setReferenceCounted(false)
                it.acquire(10 * 60 * 60 * 1000L)
            }
        }
        handler.removeCallbacks(sleepCheck)
        handler.post(sleepCheck)
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Nature sounds", NotificationManager.IMPORTANCE_LOW))
        }
        val names = Synth.layers.filter { it.volume > 0f }.joinToString(" · ") { it.icon + " " + it.name }
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, SoundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(C.ACCENT)
            .setContentTitle("Yogi Zen is playing")
            .setContentText(names.ifEmpty { "Nature sounds" })
            .setContentIntent(open)
            .addAction(0, "Stop", stop)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        Synth.stop()
        wake?.let { if (it.isHeld) it.release() }
        wake = null
        super.onDestroy()
    }
}

/** Android's built-in voice reads the routine steps aloud. */
object Voice {
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false

    fun init(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                val t = tts
                if (t != null) {
                    val r = t.setLanguage(Locale.getDefault())
                    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) t.setLanguage(Locale.US)
                    t.setSpeechRate(0.88f)
                }
            }
        }
    }

    fun on(): Boolean = Store.int("voice", 1) == 1

    fun say(text: String) {
        if (ready && on()) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "zen")
    }

    fun stop() {
        tts?.stop()
    }
}
