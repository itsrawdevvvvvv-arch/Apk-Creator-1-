package app.voxa.dictation

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.ServiceCompat

/**
 * The floating talk key. Drag it anywhere; hold to talk, release to paste;
 * a quick tap locks recording on (hands-free) and a second tap finishes.
 */
class BubbleService : Service() {

    private lateinit var wm: WindowManager
    private var root: View? = null
    private var bubble: ImageView? = null
    private var label: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private val handler = Handler(Looper.getMainLooper())

    private var ptt: Runnable? = null
    private var downAt = 0L
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var dragging = false
    private var locked = false

    private val watcher: (String) -> Unit = { p -> handler.post { render(p) } }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Dictation.init(this)
        Notify.channel(this)
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        fg(specialUse(), "Voxa bubble is on", "Tap it to dictate")
        addBubble()
        Dictation.watch(watcher)
        render(Dictation.phase)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        Dictation.unwatch(watcher)
        if (Dictation.phase == "rec") Dictation.cancel(this)
        ptt?.let { handler.removeCallbacks(it) }
        root?.let {
            try {
                wm.removeView(it)
            } catch (e: Exception) {
                // already detached
            }
        }
        root = null
        super.onDestroy()
    }

    private fun specialUse(): Int =
        if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0

    private fun fg(type: Int, title: String, text: String) {
        try {
            val n = Notify.builder(this)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build()
            ServiceCompat.startForeground(this, 1, n, type)
        } catch (e: Exception) {
            Log.w("Voxa", "foreground: ${e.message}")
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun addBubble() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val lbl = TextView(this).apply {
            text = ""
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = GradientDrawable().apply {
                cornerRadius = dp(13).toFloat()
                setColor(0xE6151115.toInt())
                setStroke(dp(1), 0xFF4A1D38.toInt())
            }
            visibility = View.GONE
        }

        val iv = ImageView(this).apply {
            setImageResource(R.drawable.ic_mic)
            setColorFilter(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(PINK)
                setStroke(dp(2), 0xFF4A1D38.toInt())
            }
            setPadding(dp(17), dp(17), dp(17), dp(17))
            contentDescription = "Voxa talk key"
        }

        container.addView(lbl, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8) })
        container.addView(iv, LinearLayout.LayoutParams(dp(66), dp(66)))

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = dp(8)
        lp.y = resources.displayMetrics.heightPixels / 3

        iv.setOnTouchListener { _, e -> onTouch(e) }

        try {
            wm.addView(container, lp)
        } catch (e: Exception) {
            Log.w("Voxa", "overlay: ${e.message}")
            stopSelf()
            return
        }

        root = container
        bubble = iv
        label = lbl
        params = lp
    }

    private fun onTouch(e: MotionEvent): Boolean {
        val lp = params ?: return false
        val iv = bubble ?: return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downAt = System.currentTimeMillis()
                downX = e.rawX
                downY = e.rawY
                startX = lp.x
                startY = lp.y
                dragging = false
                if (Dictation.phase == "idle") {
                    val r = Runnable {
                        if (!dragging && Dictation.phase == "idle") {
                            locked = false
                            Dictation.start(this)
                        }
                    }
                    ptt = r
                    handler.postDelayed(r, 300)
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = (e.rawX - downX).toInt()
                val dy = (e.rawY - downY).toInt()
                val slop = dp(10)
                if (!dragging && (Math.abs(dx) > slop || Math.abs(dy) > slop)) {
                    dragging = true
                    ptt?.let { handler.removeCallbacks(it) }
                    ptt = null
                }
                if (dragging) {
                    lp.x = startX + dx
                    lp.y = startY + dy
                    try {
                        wm.updateViewLayout(root, lp)
                    } catch (x: Exception) {
                        // view detached
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                ptt?.let { handler.removeCallbacks(it) }
                ptt = null
                val quick = System.currentTimeMillis() - downAt < 300
                if (!dragging) {
                    when (Dictation.phase) {
                        "rec" -> {
                            if (!locked || quick) {
                                locked = false
                                Dictation.stop(this)
                            }
                        }
                        "idle" -> {
                            if (quick) {
                                locked = true
                                Dictation.start(this)
                            }
                        }
                    }
                }
                dragging = false
                iv.performClick()
                return true
            }
        }
        return false
    }

    private fun render(phase: String) {
        val iv = bubble ?: return
        val lbl = label ?: return
        when (phase) {
            "rec" -> {
                (iv.background as? GradientDrawable)?.setColor(Color.WHITE)
                iv.setColorFilter(PINK)
                lbl.visibility = View.VISIBLE
                lbl.text = if (locked) "Listening — tap to stop" else "Listening…"
                fg(ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE, "Listening…", "Let go to paste")
            }
            "busy" -> {
                (iv.background as? GradientDrawable)?.setColor(0xFF6B3554.toInt())
                iv.setColorFilter(Color.WHITE)
                lbl.visibility = View.VISIBLE
                lbl.text = Dictation.status
                fg(ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE, Dictation.status, "Working on your text")
            }
            else -> {
                (iv.background as? GradientDrawable)?.setColor(PINK)
                iv.setColorFilter(Color.WHITE)
                lbl.visibility = View.GONE
                fg(specialUse(), "Voxa bubble is on", "Tap it to dictate")
            }
        }
    }

    companion object {
        private const val PINK = 0xFFFF2E93.toInt()
        private const val ACTION_STOP = "app.voxa.dictation.STOP"

        fun canDraw(c: Context): Boolean = Settings.canDrawOverlays(c)

        fun on(c: Context) {
            if (!canDraw(c)) return
            val i = Intent(c, BubbleService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) c.startForegroundService(i) else c.startService(i)
            } catch (e: Exception) {
                Log.w("Voxa", "bubble start: ${e.message}")
            }
        }

        fun off(c: Context) {
            try {
                c.stopService(Intent(c, BubbleService::class.java))
            } catch (e: Exception) {
                Log.w("Voxa", "bubble stop: ${e.message}")
            }
        }
    }
}
