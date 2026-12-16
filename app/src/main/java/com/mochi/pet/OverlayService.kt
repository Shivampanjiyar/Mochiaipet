package com.mochi.pet

import android.annotation.SuppressLint
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.*
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.*
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.*
import androidx.savedstate.*
import java.util.Locale
import kotlin.math.abs

class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val controller = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry
    fun start() { controller.performRestore(null); registry.currentState = Lifecycle.State.RESUMED }
    fun stop() { registry.currentState = Lifecycle.State.DESTROYED }
}

class OverlayService : Service() {
    private val owner = OverlayOwner()
    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("mochi", MODE_PRIVATE) }
    private var root: View? = null
    private var tts: TextToSpeech? = null
    private var ready = false
    private var lastTouch = SystemClock.elapsedRealtime()
    private var lastTap = 0L
    private var quickTaps = 0
    private var pending = ""

    private val hideLine = Runnable { CatState.line = "" }
    private val idle = object : Runnable {
        override fun run() {
            val quiet = SystemClock.elapsedRealtime() - lastTouch
            if (quiet > 60_000) {
                if (CatState.mood != Mood.SLEEPY) say(Mood.SLEEPY, "Haaww... neend aa rahi hai.", "Main so rahi hoon, shhh.")
            } else if (quiet > 18_000) {
                say(Mood.HAPPY, "Oye, phone chhodo, mujhe dekho!", "Maine kuch nahi giraya... shayad.", "Ek machhli milegi kya?")
            }
            handler.postDelayed(this, 20_000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        goForeground()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        if (root == null) {
            tts = TextToSpeech(this) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale("en", "IN")
                    tts?.setPitch(1.6f)
                    ready = true
                    speak(pending)
                }
            }
            showCat()
            val away = System.currentTimeMillis() - prefs.getLong("lastSeen", System.currentTimeMillis())
            if (away > 6 * 3_600_000) say(Mood.ANGRY, "Itni der kahan the? Main gussa hoon!")
            else say(Mood.HAPPY, "Meow! Mochi aa gayi!")
            handler.postDelayed(idle, 20_000)
        }
        return START_NOT_STICKY
    }

    private fun goForeground() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("mochi", "Mochi", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0, Intent(this, OverlayService::class.java).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE
        )
        val note = NotificationCompat.Builder(this, "mochi")
            .setSmallIcon(android.R.drawable.star_on)
            .setContentTitle("Mochi screen par hai")
            .addAction(0, "Stop", stop)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, 1, note, type)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showCat() {
        val wm = getSystemService(WindowManager::class.java)
        val d = resources.displayMetrics.density
        val w = (170 * d).toInt()
        val h = (215 * d).toInt()
        val lp = WindowManager.LayoutParams(
            w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 300 }

        owner.start()
        val frame = FrameLayout(this)
        frame.setViewTreeLifecycleOwner(owner)
        frame.setViewTreeSavedStateRegistryOwner(owner)
        frame.addView(ComposeView(this).apply { setContent { CatView() } })

        val gestures = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean { tapped(); return true }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                count("plays")
                say(Mood.EXCITED, "Yayy! Pakdam pakdai!", "Ball pheko, jaldi!", "Uchhal kood time!")
                return true
            }
            override fun onLongPress(e: MotionEvent) {
                count("pets")
                say(Mood.HAPPY, "Purrr... aur sehlao na.", "Aww, tum best ho!")
            }
        })
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var dragging = false
        val touch = View(this)
        touch.setOnTouchListener { _, e ->
            lastTouch = SystemClock.elapsedRealtime()
            gestures.onTouchEvent(e)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; startX = lp.x; startY = lp.y; dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > slop || abs(dy) > slop) dragging = true
                    if (dragging) {
                        val screen = resources.displayMetrics
                        lp.x = (startX + dx.toInt()).coerceIn(0, (screen.widthPixels - w).coerceAtLeast(0))
                        lp.y = (startY + dy.toInt()).coerceIn(0, (screen.heightPixels - h).coerceAtLeast(0))
                        wm.updateViewLayout(frame, lp)
                    }
                }
            }
            true
        }
        frame.addView(touch)
        wm.addView(frame, lp)
        root = frame
    }

    private fun tapped() {
        count("taps")
        val now = SystemClock.elapsedRealtime()
        quickTaps = if (now - lastTap < 2000) quickTaps + 1 else 1
        lastTap = now
        when {
            CatState.mood == Mood.SLEEPY -> say(Mood.ANGRY, "Arre! Sone bhi nahi dete!")
            quickTaps >= 4 -> say(Mood.ANGRY, "Bas karo! Panja maar dungi!", "Hisss! Tang mat karo.")
            else -> say(Mood.HAPPY, "Meow! Kya hua?", "Hehe, gudgudi hoti hai.", "Bolo boss!")
        }
    }

    private fun count(key: String) = prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply()

    private fun say(mood: Mood, vararg lines: String) {
        CatState.mood = mood
        CatState.line = lines.random()
        speak(CatState.line)
        handler.removeCallbacks(hideLine)
        handler.postDelayed(hideLine, 4000)
    }

    private fun speak(text: String) {
        if (ready) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mochi") else pending = text
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        root?.let {
            getSystemService(WindowManager::class.java).removeView(it)
            owner.stop()
            prefs.edit().putLong("lastSeen", System.currentTimeMillis()).apply()
        }
        tts?.shutdown()
        super.onDestroy()
    }
}
