package ai.zianrust.visibleclock

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import java.time.Instant

class OverlayService : Service() {

    private val prefs by lazy { Prefs(this) }

    private var root: View? = null
    private var timeView: TextView? = null
    private var weekdayView: TextView? = null
    private var dateView: TextView? = null

    private val windowManager: WindowManager by lazy {
        getSystemService(WindowManager::class.java)
    }

    private val layoutInflater: LayoutInflater by lazy {
        getSystemService(LayoutInflater::class.java)
    }

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockLoop = object : Runnable {
        override fun run() {
            updateClockViews()
            clockHandler.postDelayed(this, 1000)
        }
    }

    private var dragging = false
    private var lastX = 0
    private var lastY = 0

    private var sizeWidthDp = DEFAULT_WIDTH_DP
    private var sizeHeightDp = DEFAULT_HEIGHT_DP

    private var windowParams: WindowManager.LayoutParams? = null

    private var overlayAdded = false

    init {
        val stored = prefs
        sizeWidthDp = stored.getInt(KEY_SIZE_WIDTH, DEFAULT_WIDTH_DP)
        sizeHeightDp = stored.getInt(KEY_SIZE_HEIGHT, DEFAULT_HEIGHT_DP)
    }

    override fun onBind(intent: Intent?): android.os.IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        OverlayController.service = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
            return START_NOT_STICKY
        }
        if (!overlayAdded) {
            createOverlay()
        }
        syncSizeFromPrefs()
        startClock()
        return START_STICKY
    }

    private fun createOverlay(): Boolean {
        val view = layoutInflater.inflate(R.layout.overlay_view, null)
        root = view.findViewById(R.id.overlay_root)
        timeView = view.findViewById(R.id.overlay_time)
        weekdayView = view.findViewById(R.id.overlay_weekday)
        dateView = view.findViewById(R.id.overlay_date)
        root?.setOnTouchListener { v, event -> onTouch(event) }

        val params = WindowManager.LayoutParams()
        params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        params.format = PixelFormat.TRANSLUCENT
        params.gravity = Gravity.TOP or Gravity.RIGHT
        params.width = dpToPx(sizeWidthDp)
        params.height = dpToPx(sizeHeightDp)
        params.x = prefs.getInt(KEY_POS_X, 0)
        params.y = prefs.getInt(KEY_POS_Y, 0)
        if (!OverlayController.moveMode) {
            params.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        windowParams = params
        root?.let { it.layoutParams = params }
        windowManager.addView(root, params)
        overlayAdded = true
        updateClockViews()
        return true
    }

    private fun onTouch(event: MotionEvent): Boolean {
        return when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                dragging = true
                lastX = event.x.toInt()
                lastY = event.y.toInt()
                true
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragging) {
                    val dx = (event.x - lastX).toInt()
                    val dy = (event.y - lastY).toInt()
                    moveWindow(dx, dy)
                    lastX = event.x.toInt()
                    lastY = event.y.toInt()
                }
                true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    dragging = false
                    persistPosition()
                }
                true
            }
            else -> false
        }
    }

    private fun moveWindow(dx: Int, dy: Int) {
        val params = windowParams ?: return
        params.x = OverlayDrag.applyX(params.x, dx)
        params.y = OverlayDrag.applyY(params.y, dy)
        root?.let { windowManager.updateViewLayout(it, params) }
        persistPosition()
    }

    private fun persistPosition() {
        val params = windowParams ?: return
        prefs.setInt(KEY_POS_X, params.x)
        prefs.setInt(KEY_POS_Y, params.y)
    }

    fun setMoveMode(enabled: Boolean) {
        OverlayController.moveMode = enabled
        val params = windowParams ?: return
        if (enabled) {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        root?.let { windowManager.updateViewLayout(it, params) }
    }

    fun setSize(widthDp: Int, heightDp: Int) {
        sizeWidthDp = widthDp
        sizeHeightDp = heightDp
        prefs.setInt(KEY_SIZE_WIDTH, widthDp)
        prefs.setInt(KEY_SIZE_HEIGHT, heightDp)
        val params = windowParams ?: return
        params.width = dpToPx(widthDp)
        params.height = dpToPx(heightDp)
        root?.let { windowManager.updateViewLayout(it, params) }
    }

    private fun syncSizeFromPrefs() {
        val stored = prefs
        sizeWidthDp = stored.getInt(KEY_SIZE_WIDTH, DEFAULT_WIDTH_DP)
        sizeHeightDp = stored.getInt(KEY_SIZE_HEIGHT, DEFAULT_HEIGHT_DP)
    }

    private fun updateClockViews() {
        val now = Instant.now()
        timeView?.text = ClockFormat.clockTime(now)
        weekdayView?.text = ClockFormat.weekdayAbbr(now)
        dateView?.text = ClockFormat.dateLine(now)
    }

    private fun startClock() {
        updateClockViews()
        clockHandler.removeCallbacks(clockLoop)
        clockHandler.postDelayed(clockLoop, 1000)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    private fun requestOverlayPermission() {
        val intent = Intent("android.settings.APPLICATION_OVERLAY_PERMISSION")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    override fun onDestroy() {
        clockHandler.removeCallbacks(clockLoop)
        root?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        root = null
        windowParams = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "stop"

        const val KEY_MOVE_MODE = "moveMode"
        const val KEY_POS_X = "posX"
        const val KEY_POS_Y = "posY"
        const val KEY_SIZE_WIDTH = "sizeWidthDp"
        const val KEY_SIZE_HEIGHT = "sizeHeightDp"

        const val DEFAULT_WIDTH_DP = 320
        const val DEFAULT_HEIGHT_DP = 180
    }
}
