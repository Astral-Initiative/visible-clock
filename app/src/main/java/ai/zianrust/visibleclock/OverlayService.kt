package ai.zianrust.visibleclock

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.format.DateFormat
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.time.Instant
import kotlin.math.hypot
import kotlin.math.roundToInt

class OverlayService : Service() {

    private val prefs by lazy { Prefs(this) }

    private var root: LinearLayout? = null
    private var timeView: TextView? = null
    private var weekdayView: TextView? = null
    private var dateView: TextView? = null

    private val windowManager: WindowManager by lazy {
        getSystemService(WindowManager::class.java)
    }

    private val layoutInflater: LayoutInflater by lazy {
        LayoutInflater.from(this)
    }

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockLoop = object : Runnable {
        override fun run() {
            ensureOverlayAttached()
            updateClockViews()
            clockHandler.postDelayed(this, 1000)
        }
    }

    private var activePointerId = -1
    private var dragStartRawX = 0f
    private var dragStartRawY = 0f
    private var dragStartParamsX = 0
    private var dragStartParamsY = 0
    private var dragged = false
    private val touchSlop by lazy { ViewConfiguration.get(this).scaledTouchSlop }
    private var lastTapTime = 0L

    private var textColor: Int = Color.BLACK
    private var autoTextColor = false
    private var separateLineColors = false
    private var timeTextColor: Int = Color.BLACK
    private var weekdayTextColor: Int = Color.BLACK
    private var dateTextColor: Int = Color.BLACK
    private var autoRestore = true
    private var attachBlockedLogged = false

    private var clockScale = 1f
    private var alignment = ALIGN_AUTO
    private var edgeSnap = true
    private var showMeridiem = true
    private var lineOrder = LineOrder.DEFAULT
    private var separateLineSizes = false
    private val lineSizeScales = floatArrayOf(1f, 1f, 1f)
    private val lineVisible = booleanArrayOf(true, true, true)
    private var secondLineMode = SECOND_LINE_SEPARATE
    private var snapAnimator: ValueAnimator? = null

    private var windowParams: WindowManager.LayoutParams? = null
    private var contentWidthPx = 0
    private var contentHeightPx = 0

    private var overlayAdded = false

    private var messageView: View? = null
    private val messageHandler = Handler(Looper.getMainLooper())
    private val removeMessage = Runnable {
        messageView?.let { view ->
            runCatching { windowManager.removeView(view) }
                .onFailure { VisibleClockLog.e("Failed to remove overlay message", it) }
        }
        messageView = null
    }

    override fun onCreate() {
        super.onCreate()
        // Prefs must not be touched in the constructor: the Service has no Context yet.
        VisibleClockLog.configure(prefs.getBoolean(Prefs.KEY_LOGGING, BuildConfig.DEV_LOGGING_DEFAULT))
        VisibleClockLog.d("OverlayService onCreate")
        syncClockFromPrefs()
        syncColorsFromPrefs()
        autoRestore = prefs.getBoolean(Prefs.KEY_AUTO_RESTORE, true)
        OverlayController.moveMode = prefs.getBoolean(KEY_MOVE_MODE, false)
        OverlayController.service = this
        startAsForeground()
    }

    /**
     * Run as a foreground service so the system does not stop the overlay while
     * the app is in the background (for example when the screen locks).
     */
    private fun startAsForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notification_channel_status),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_clock_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_running))
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onBind(intent: Intent?): android.os.IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        VisibleClockLog.d("onStartCommand action=${intent?.action}")
        if (intent?.action == ACTION_STOP) {
            prefs.setBooleanNow(Prefs.KEY_WAS_RUNNING, false)
            stopSelf()
            return START_NOT_STICKY
        }
        val canDraw = Settings.canDrawOverlays(this)
        VisibleClockLog.d("canDrawOverlays=$canDraw")
        if (!canDraw) {
            VisibleClockLog.w("Overlay permission not granted; requesting it")
            requestOverlayPermission()
            return START_NOT_STICKY
        }
        if (!overlayAdded) {
            if (intent == null && !prefs.getBoolean(Prefs.KEY_AUTO_RESTORE, true)) {
                VisibleClockLog.d("Service restarted with auto-restore off; not recreating overlay")
                stopSelf()
                return START_NOT_STICKY
            }
            try {
                createOverlay()
                // Remember that the user left the overlay running, so BootReceiver can
                // restore it after a reboot. Cleared by an explicit stop from the app.
                prefs.setBooleanNow(Prefs.KEY_WAS_RUNNING, true)
                VisibleClockLog.d("Overlay added successfully")
            } catch (t: Throwable) {
                VisibleClockLog.e("Failed to add overlay window", t)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        try {
            syncClockFromPrefs()
            applyClockScale()
            applyAlignment()
            startClock()
        } catch (t: Throwable) {
            VisibleClockLog.e("Failed to start clock loop", t)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    // Never take input focus (so the soft keyboard works) and let touches outside
    // the overlay reach the underlying app / system gesture areas.
    private val baseFlags: Int
        get() = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL

    // The view is added straight to the WindowManager, which provides the params.
    @SuppressLint("InflateParams")
    private fun createOverlay(): Boolean {
        val view = layoutInflater.inflate(R.layout.overlay_view, null)
        root = view.findViewById<LinearLayout>(R.id.overlay_root)
        timeView = view.findViewById(R.id.overlay_time)
        weekdayView = view.findViewById(R.id.overlay_weekday)
        dateView = view.findViewById(R.id.overlay_date)
        root?.setOnTouchListener { v, event ->
            val handled = onTouch(event)
            if (event.actionMasked == MotionEvent.ACTION_UP && !dragged) v.performClick()
            handled
        }
        root?.setOnClickListener { handleTap() }
        root?.background = if (OverlayController.moveMode) moveModeBackground() else null
        applyTextColor()
        applyLineOrder()
        applyLineVisibility()

        val params = WindowManager.LayoutParams()
        params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        params.format = PixelFormat.TRANSLUCENT
        params.gravity = Gravity.TOP or Gravity.END
        params.width = WindowManager.LayoutParams.WRAP_CONTENT
        params.height = WindowManager.LayoutParams.WRAP_CONTENT
        params.x = prefs.getInt(KEY_POS_X, 0)
        params.y = prefs.getInt(KEY_POS_Y, 0)
        params.flags = baseFlags
        if (!OverlayController.moveMode) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        windowParams = params
        root?.let { it.layoutParams = params }
        windowManager.addView(root, params)
        overlayAdded = true
        updateClockViews()
        applyClockScale()
        applySavedOrDefaultPosition()
        applyAlignment()
        clampPositionAndUpdate()
        return true
    }

    /**
     * Restores the saved position, or the first-launch default (right edge,
     * vertically centered) when no position has been saved yet.
     */
    private fun applySavedOrDefaultPosition() {
        val params = windowParams ?: return
        params.x = prefs.getInt(KEY_POS_X, 0)
        val savedY = prefs.getInt(KEY_POS_Y, -1)
        params.y = if (savedY >= 0) {
            savedY
        } else {
            ((resources.displayMetrics.heightPixels - contentHeightPx) / 2).coerceAtLeast(0)
        }
    }

    private fun onTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                snapAnimator?.cancel()
                activePointerId = event.getPointerId(0)
                dragStartRawX = event.rawX
                dragStartRawY = event.rawY
                val params = windowParams ?: return false
                dragStartParamsX = params.x
                dragStartParamsY = params.y
                dragged = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(activePointerId)
                if (index < 0) return false
                // Raw screen coordinates: view-local ones shift as the window
                // moves, which made the drag jitter and overshoot.
                val dx = event.getRawX(index) - dragStartRawX
                val dy = event.getRawY(index) - dragStartRawY
                if (!dragged && hypot(dx, dy) > touchSlop) dragged = true
                if (dragged) moveWindow(dragStartParamsX, dragStartParamsY, dx, dy)
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (dragged) settlePosition()
                activePointerId = -1
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                if (dragged) persistPosition()
                activePointerId = -1
                dragged = false
                return true
            }
            // Extra fingers do not restart or jump the drag.
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> return true
        }
        return false
    }

    private fun showOverlayMessage(text: String) {
        messageHandler.removeCallbacks(removeMessage)
        messageView?.let { view ->
            runCatching { windowManager.removeView(view) }
                .onFailure { VisibleClockLog.e("Failed to remove overlay message", it) }
        }
        messageView = null
        val view = TextView(applicationContext)
        view.text = text
        view.textSize = 14f
        view.setTextColor(effectiveTextColor())
        // A dark clock needs a light message background, and the other way round.
        view.setBackgroundColor(
            if (Color.luminance(effectiveTextColor()) > 0.5f) 0xAA000000.toInt() else 0xAAFFFFFF.toInt(),
        )
        view.setPadding(dpToPx(16), dpToPx(8), dpToPx(16), dpToPx(8))
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        )
        params.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        params.y = dpToPx(72)
        try {
            windowManager.addView(view, params)
            messageView = view
            messageHandler.postDelayed(removeMessage, 1500)
        } catch (t: Throwable) {
            VisibleClockLog.e("Could not show overlay message", t)
        }
    }

    private fun handleTap() {
        if (!OverlayController.moveMode) return
        val now = SystemClock.uptimeMillis()
        if (now - lastTapTime < DOUBLE_TAP_MS) {
            lastTapTime = 0L
            VisibleClockLog.d("Double tap on overlay: turning move mode off")
            showOverlayMessage(getString(R.string.move_mode_off))
            OverlayController.setMoveModeEnabled(false, fromOverlay = true)
        } else {
            lastTapTime = now
            VisibleClockLog.d("Tap in move mode: double-tap to exit move mode")
        }
    }

    private fun moveWindow(startX: Int, startY: Int, dx: Float, dy: Float) {
        val params = windowParams ?: return
        params.x = OverlayDrag.applyX(startX, dx.toInt())
        params.y = OverlayDrag.applyY(startY, dy.toInt())
        clampPosition(params)
        root?.let { windowManager.updateViewLayout(it, params) }
    }

    /**
     * Keeps the clock itself on screen, not the whole transparent window: the
     * empty part of a large overlay may leave the display, so the clock can
     * still be dragged to every edge without shrinking the area first.
     */
    private fun clampPosition(params: WindowManager.LayoutParams) {
        val metrics = resources.displayMetrics
        val contentWidth = contentWidthPx.takeIf { it > 0 } ?: params.width
        val contentHeight = contentHeightPx.takeIf { it > 0 } ?: params.height
        params.x = OverlayDrag.clampEndOffset(params.x, contentWidth, metrics.widthPixels)
        params.y = OverlayDrag.clampTopOffset(params.y, contentHeight, metrics.heightPixels)
    }

    private fun clampPositionAndUpdate(persist: Boolean = true) {
        val params = windowParams ?: return
        clampPosition(params)
        root?.let { windowManager.updateViewLayout(it, params) }
        if (persist) persistPosition()
    }

    private fun persistPosition() {
        val params = windowParams ?: return
        prefs.setInt(KEY_POS_X, params.x)
        prefs.setInt(KEY_POS_Y, params.y)
    }

    fun setMoveMode(enabled: Boolean) {
        OverlayController.moveMode = enabled
        lastTapTime = 0L
        root?.background = if (enabled) moveModeBackground() else null
        val params = windowParams ?: return
        params.flags = baseFlags
        if (!enabled) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        root?.let { windowManager.updateViewLayout(it, params) }
        VisibleClockLog.d("Move mode set to $enabled")
    }

    /** Translucent accent fill so the draggable area is visible in move mode. */
    private fun moveModeBackground(): GradientDrawable {
        val typed = TypedValue()
        theme.resolveAttribute(android.R.attr.colorAccent, typed, true)
        val accent = if (typed.resourceId != 0) getColor(typed.resourceId) else typed.data
        return GradientDrawable().apply {
            setColor((accent and 0x00FFFFFF) or 0x33000000)
            setStroke(dpToPx(1), (accent and 0x00FFFFFF) or 0x99000000.toInt())
            cornerRadius = dpToPx(8).toFloat()
        }
    }

    /** Clock text scale; the window wraps the content, so there is no dead area. */
    fun setClockScale(scale: Float, commit: Boolean = true) {
        clockScale = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        applyClockScale()
        applyAlignment()
        clampPositionAndUpdate(persist = commit)
    }

    fun setAlignment(mode: String) {
        alignment = mode
        applyAlignment()
    }

    fun setEdgeSnap(enabled: Boolean) {
        edgeSnap = enabled
    }

    fun setShowMeridiem(show: Boolean) {
        showMeridiem = show
        refitClock()
    }

    /** Reorders the lines; the caller persists the order. */
    fun setLineOrder(order: List<String>) {
        lineOrder = order
        applyLineOrder()
        refitClock()
    }

    fun setLineSizesSeparate(separate: Boolean) {
        separateLineSizes = separate
        refitClock()
    }

    /** "separate", "dayDate" ("MON 6") or "dayDateMonth" ("MON 6 APR") for the second line. */
    fun setSecondLineMode(mode: String) {
        secondLineMode = mode
        updateClockViews()
        applyLineVisibility()
        refitClock()
    }

    /** Per-line size multiplier (0 = time, 1 = weekday, 2 = date). */
    fun setLineSize(index: Int, scale: Float) {
        if (index !in lineSizeScales.indices) return
        lineSizeScales[index] = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        refitClock()
    }

    /** Shows or hides one line (0 = time, 1 = weekday, 2 = date). */
    fun setLineVisible(index: Int, visible: Boolean) {
        if (index !in lineVisible.indices) return
        lineVisible[index] = visible
        applyLineVisibility()
        refitClock()
    }

    private fun syncClockFromPrefs() {
        clockScale = prefs.getClockScale()
        alignment = prefs.getString(Prefs.KEY_CLOCK_ALIGN, ALIGN_AUTO)
        edgeSnap = prefs.getBoolean(Prefs.KEY_EDGE_SNAP, true)
        showMeridiem = prefs.getBoolean(Prefs.KEY_SHOW_MERIDIEM, true)
        lineOrder = prefs.getLineOrder()
        separateLineSizes = prefs.areLineSizesSeparate()
        lineSizeScales[0] = prefs.getLineSize(Prefs.KEY_LINE_SIZE_TIME)
        lineSizeScales[1] = prefs.getLineSize(Prefs.KEY_LINE_SIZE_WEEKDAY)
        lineSizeScales[2] = prefs.getLineSize(Prefs.KEY_LINE_SIZE_DATE)
        lineVisible[0] = prefs.getBoolean(Prefs.KEY_LINE_VISIBLE_TIME, true)
        lineVisible[1] = prefs.getBoolean(Prefs.KEY_LINE_VISIBLE_WEEKDAY, true)
        lineVisible[2] = prefs.getBoolean(Prefs.KEY_LINE_VISIBLE_DATE, true)
        secondLineMode = prefs.getString(Prefs.KEY_SECOND_LINE, SECOND_LINE_SEPARATE)
    }

    /** Re-reads persisted settings, for example after restoring a backup. */
    fun reloadSettings() {
        syncColorsFromPrefs()
        autoRestore = prefs.getBoolean(Prefs.KEY_AUTO_RESTORE, true)
        syncClockFromPrefs()
        applyTextColor()
        applyLineOrder()
        applyLineVisibility()
        applyClockScale()
        applySavedOrDefaultPosition()
        applyAlignment()
        clampPositionAndUpdate()
        VisibleClockLog.d("Settings reloaded")
    }

    fun setAutoRestore(enabled: Boolean) {        autoRestore = enabled
        prefs.setBoolean(Prefs.KEY_AUTO_RESTORE, enabled)
        attachBlockedLogged = false
        VisibleClockLog.d("Auto-restore set to $enabled")
        if (enabled) ensureOverlayAttached()
    }

    private fun syncColorsFromPrefs() {
        textColor = prefs.getOverlayTextColor()
        autoTextColor = prefs.isOverlayTextColorAuto()
        separateLineColors = prefs.areLineColorsSeparate()
        timeTextColor = prefs.getInt(Prefs.KEY_TEXT_COLOR_TIME, textColor)
        weekdayTextColor = prefs.getInt(Prefs.KEY_TEXT_COLOR_WEEKDAY, textColor)
        dateTextColor = prefs.getInt(Prefs.KEY_TEXT_COLOR_DATE, textColor)
    }

    private fun effectiveTextColor(): Int =
        if (autoTextColor) (if (isNightMode()) Color.WHITE else Color.BLACK) else textColor

    private fun applyTextColor() {
        val base = effectiveTextColor()
        timeView?.setTextColor(if (separateLineColors) timeTextColor else base)
        weekdayView?.setTextColor(if (separateLineColors) weekdayTextColor else base)
        dateView?.setTextColor(if (separateLineColors) dateTextColor else base)
    }

    /** Applies per-line color changes made in the settings screen. */
    fun refreshLineColors() {
        syncColorsFromPrefs()
        applyTextColor()
    }

    fun setTextColor(auto: Boolean, color: Int) {
        autoTextColor = auto
        textColor = color
        prefs.setOverlayTextColorAuto(auto)
        prefs.setOverlayTextColor(color)
        applyTextColor()
        VisibleClockLog.d(
            "Text color set to ${if (auto) "auto" else "#${"%06X".format(color and 0xFFFFFF)}"}",
        )
    }

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (autoTextColor) applyTextColor()
        // Rotation or a display change can leave a saved offset off-screen.
        clampPositionAndUpdate()
    }

    private fun updateClockViews() {
        val now = Instant.now()
        timeView?.text = timeText(now)
        weekdayView?.text = when (secondLineMode) {
            SECOND_LINE_DAY_DATE -> ClockFormat.dayAndDate(now)
            SECOND_LINE_DAY_DATE_MONTH -> ClockFormat.dayDateMonth(now)
            else -> ClockFormat.weekdayAbbr(now)
        }
        dateView?.text = ClockFormat.dateLine(now)
    }

    /** The time line, with a smaller AM/PM marker in 12-hour mode. */
    private fun timeText(now: Instant): CharSequence {
        val use24 = use24Hour()
        val text = ClockFormat.clockTime(now, use24Hour = use24, showMeridiem = showMeridiem)
        if (use24 || !showMeridiem) return text
        val space = text.lastIndexOf(' ')
        if (space < 0) return text
        return SpannableString(text).apply {
            setSpan(
                RelativeSizeSpan(MERIDIEM_SCALE),
                space + 1,
                text.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
    }

    /** Whether the time line uses a 24-hour clock, honoring the Auto setting. */
    private fun use24Hour(): Boolean =
        when (prefs.getString(KEY_CLOCK_FORMAT, CLOCK_FORMAT_AUTO)) {
            CLOCK_FORMAT_12H -> false
            CLOCK_FORMAT_24H -> true
            else -> DateFormat.is24HourFormat(this)
        }

    /** Re-measures the clock after the format changed from the settings screen. */
    fun refitClock() {
        updateClockViews()
        applyClockScale()
        clampPositionAndUpdate()
    }

    /**
     * Applies the clock text scale and keeps the clock inside the screen.
     *
     * The window wraps the content, so there is no fixed box to fill: the scale
     * chosen by the user is applied directly and only reduced when the clock
     * would be wider or taller than the display.
     *
     * Measured against worst-case placeholder text (widest digits, weekday and
     * month) so a later date change cannot start clipping. The real clock text
     * is restored afterwards.
     */
    private fun applyClockScale() {
        val content = root ?: return
        val entries = listOfNotNull(
            timeView?.let {
                Triple(it, BASE_TEXT_SIZES_SP[0], if (use24Hour()) "88:88" else "88:88 PM")
            },
            weekdayView?.let { Triple(it, BASE_TEXT_SIZES_SP[1], "WED") },
            dateView?.let { Triple(it, BASE_TEXT_SIZES_SP[2], "28 Sep 26") },
        )
        if (entries.isEmpty()) return
        val metrics = resources.displayMetrics
        // Leave a little slack for font metrics rounding up.
        val maxWidth = (metrics.widthPixels - dpToPx(4)).coerceAtLeast(1)
        val maxHeight = (metrics.heightPixels - dpToPx(2)).coerceAtLeast(1)
        try {
            entries.forEach { (view, _, probe) -> view.text = probe }
            var scale = clockScale
            for (i in 0 until 6) {
                entries.forEach { (view, base, _) -> view.textSize = base * scale * lineFactor(view) }
                // Measure unconstrained so the time stays on one line and we see
                // the natural size the content wants to be.
                content.measure(
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                )
                val width = content.measuredWidth
                val height = content.measuredHeight
                if (width <= 0 || height <= 0) break
                // Padding and margins are in dp and do not shrink with the text, so
                // iterate: apply, re-measure, and tighten until it fits (or settle).
                val ratio = minOf(
                    maxWidth.toFloat() / width,
                    maxHeight.toFloat() / height,
                    1f,
                )
                if (ratio >= 0.999f) break
                scale *= ratio
            }
            entries.forEach { (view, base, _) -> view.textSize = base * scale * lineFactor(view) }
        } finally {
            updateClockViews()
            // Clamp against what is really drawn: the probe above is worst-case
            // and would reserve too much room (especially for "88:88 PM").
            content.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            )
            contentWidthPx = content.measuredWidth
            contentHeightPx = content.measuredHeight
        }
    }

    /** Per-line size multiplier, applied on top of the clock size. */
    private fun lineFactor(view: TextView): Float = if (!separateLineSizes) {
        1f
    } else {
        when (view) {
            timeView -> lineSizeScales[0]
            weekdayView -> lineSizeScales[1]
            dateView -> lineSizeScales[2]
            else -> 1f
        }
    }

    /** Re-stacks the three lines in the saved top-to-bottom order. */
    private fun applyLineOrder() {
        val container = root ?: return
        val byLine = mapOf(
            LineOrder.TIME to timeView,
            LineOrder.WEEKDAY to weekdayView,
            LineOrder.DATE to dateView,
        )
        val ordered = lineOrder.mapNotNull { byLine[it] }
        if (ordered.size != 3) return
        container.removeAllViews()
        ordered.forEachIndexed { index, view ->
            // Only the first line sits flush; the others keep the usual spacing.
            (view.layoutParams as? LinearLayout.LayoutParams)?.topMargin = if (index == 0) 0 else dpToPx(4)
            container.addView(view)
        }
    }

    /** Shows or hides the lines; at least one always stays visible. */
    private fun applyLineVisibility() {
        if (lineVisible.none { it }) lineVisible[0] = true
        timeView?.visibility = if (lineVisible[0]) View.VISIBLE else View.GONE
        weekdayView?.visibility = if (lineVisible[1]) View.VISIBLE else View.GONE
        // A combined second line already carries the date.
        val dateOnItsOwnLine = secondLineMode == SECOND_LINE_SEPARATE && lineVisible[2]
        dateView?.visibility = if (dateOnItsOwnLine) View.VISIBLE else View.GONE
    }

    private fun applyAlignment() {
        val horizontal = when (currentAlignment()) {
            ALIGN_LEFT -> Gravity.START
            ALIGN_CENTER -> Gravity.CENTER_HORIZONTAL
            else -> Gravity.END
        }
        root?.gravity = Gravity.TOP or horizontal
    }

    /** Resolves Auto from how far the clock sits from the right edge. */
    private fun currentAlignment(): String {
        if (alignment != ALIGN_AUTO) return alignment
        val params = windowParams ?: return ALIGN_RIGHT
        val metrics = resources.displayMetrics
        val width = root?.width?.takeIf { it > 0 } ?: contentWidthPx
        if (width <= 0) return ALIGN_RIGHT
        val maxX = (metrics.widthPixels - width).coerceAtLeast(0)
        return when (OverlayDrag.autoAlignment(params.x, maxX)) {
            OverlayDrag.Alignment.LEFT -> ALIGN_LEFT
            OverlayDrag.Alignment.CENTER -> ALIGN_CENTER
            OverlayDrag.Alignment.RIGHT -> ALIGN_RIGHT
        }
    }

    /** Animates the clock to the nearest edge when snapping is enabled. */
    private fun settlePosition() {
        val params = windowParams ?: return
        val metrics = resources.displayMetrics
        val maxX = (metrics.widthPixels - (contentWidthPx.takeIf { it > 0 } ?: params.width))
            .coerceAtLeast(0)
        val maxY = (metrics.heightPixels - (contentHeightPx.takeIf { it > 0 } ?: params.height))
            .coerceAtLeast(0)
        val threshold = dpToPx(SNAP_THRESHOLD_DP)
        val targetX = if (edgeSnap) OverlayDrag.snapTarget(params.x, maxX, threshold) else params.x
        val targetY = if (edgeSnap) OverlayDrag.snapTarget(params.y, maxY, threshold) else params.y
        snapAnimator?.cancel()
        if (targetX == params.x && targetY == params.y) {
            persistPosition()
            applyAlignment()
            return
        }
        val startX = params.x
        val startY = params.y
        snapAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = SNAP_DURATION_MS
            addUpdateListener { animator ->
                val fraction = animator.animatedValue as Float
                params.x = (startX + (targetX - startX) * fraction).roundToInt()
                params.y = (startY + (targetY - startY) * fraction).roundToInt()
                root?.let { windowManager.updateViewLayout(it, params) }
            }
            addListener(
                object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        persistPosition()
                        applyAlignment()
                    }
                },
            )
            start()
        }
    }

    private fun ensureOverlayAttached() {
        if (!overlayAdded || !prefs.getBoolean(Prefs.KEY_AUTO_RESTORE, true)) return
        val view = root ?: return
        val params = windowParams ?: return
        if (view.isAttachedToWindow || view.parent != null) {
            attachBlockedLogged = false
            return
        }
        if (!Settings.canDrawOverlays(this)) return
        try {
            windowManager.addView(view, params)
            attachBlockedLogged = false
            VisibleClockLog.d("Overlay view re-attached after being hidden")
        } catch (t: Throwable) {
            // Some apps (e.g. secure banking screens) temporarily hide overlays.
            // Retry on the next tick; log only once per blocked period.
            if (!attachBlockedLogged) {
                VisibleClockLog.w("Overlay re-attach blocked: ${t.message}")
                attachBlockedLogged = true
            }
        }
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
        VisibleClockLog.d("Launching overlay permission settings")
        try {
            OverlayPermission.openSettings(this)
        } catch (t: Throwable) {
            VisibleClockLog.e("Could not launch overlay permission settings", t)
        }
    }

    override fun onDestroy() {
        VisibleClockLog.d("OverlayService onDestroy")
        stopForeground(STOP_FOREGROUND_REMOVE)
        clockHandler.removeCallbacks(clockLoop)
        messageHandler.removeCallbacks(removeMessage)
        messageView?.let { view ->
            runCatching { windowManager.removeView(view) }
                .onFailure { VisibleClockLog.e("Failed to remove overlay message", it) }
        }
        messageView = null
        root?.let { view ->
            runCatching { windowManager.removeView(view) }
                .onFailure { VisibleClockLog.e("Failed to remove overlay view", it) }
        }
        root = null
        windowParams = null
        OverlayController.service = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "stop"

        private const val CHANNEL_ID = "overlay_status"
        private const val NOTIFICATION_ID = 1

        const val KEY_MOVE_MODE = "moveMode"
        const val KEY_POS_X = "posX"
        const val KEY_POS_Y = "posY"
        // Retired window size, read once to migrate to KEY_CLOCK_SCALE.
        const val KEY_SIZE_WIDTH = "sizeWidthDp"
        const val KEY_SIZE_HEIGHT = "sizeHeightDp"
        const val KEY_CLOCK_FORMAT = "clockFormat"

        const val CLOCK_FORMAT_AUTO = "auto"
        const val CLOCK_FORMAT_12H = "12"
        const val CLOCK_FORMAT_24H = "24"

        const val SECOND_LINE_SEPARATE = "separate"
        const val SECOND_LINE_DAY_DATE = "dayDate"
        const val SECOND_LINE_DAY_DATE_MONTH = "dayDateMonth"

        const val MIN_SCALE = 0.5f
        const val MAX_SCALE = 2f

        const val ALIGN_AUTO = "auto"
        const val ALIGN_LEFT = "left"
        const val ALIGN_CENTER = "center"
        const val ALIGN_RIGHT = "right"

        const val DEFAULT_WIDTH_DP = 320

        private const val SNAP_THRESHOLD_DP = 16
        private const val SNAP_DURATION_MS = 150L
        private const val MERIDIEM_SCALE = 0.6f

        // Must match android:textSize in res/layout/overlay_view.xml (in sp).
        const val BASE_TIME_TEXT_SP = 48f
        private val BASE_TEXT_SIZES_SP = floatArrayOf(BASE_TIME_TEXT_SP, 20f, 14f)

        private const val DOUBLE_TAP_MS = 500L
    }
}
