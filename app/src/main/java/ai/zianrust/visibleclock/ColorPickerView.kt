package ai.zianrust.visibleclock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.roundToInt

/**
 * A self-contained HSV color picker: a saturation/value square above a hue
 * bar. Everything is drawn on canvas, so it needs no third-party library.
 */
class ColorPickerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val cornerRadius = 12 * density
    private val markerRadius = 8 * density
    private val hueBarHeight = 16 * density
    private val gap = 20 * density

    private var hue = 0f
    private var saturation = 1f
    private var value = 1f

    private var draggingSquare = false
    private var draggingHue = false

    private val squareRect = RectF()
    private val hueRect = RectF()

    private val squarePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val huePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val markerFill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val markerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * density
        color = Color.WHITE
    }
    private val markerShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1 * density
        color = Color.argb(90, 0, 0, 0)
    }

    /** Notified whenever the user changes the color by touch. */
    var onColorChanged: ((Int) -> Unit)? = null

    /** The currently picked color, always fully opaque. */
    var color: Int
        get() = Color.HSVToColor(floatArrayOf(hue, saturation, value))
        set(newColor) {
            val hsv = FloatArray(3)
            Color.colorToHSV(newColor or 0xFF000000.toInt(), hsv)
            // Keep the last hue for black, white and grays, where HSV loses it.
            if (hsv[1] > 0f && hsv[2] > 0f) hue = hsv[0]
            saturation = hsv[1]
            value = hsv[2]
            if (squareRect.width() > 0f) updateShaders()
            invalidate()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight = width + gap + hueBarHeight
        setMeasuredDimension(
            resolveSize(width, widthMeasureSpec),
            resolveSize(desiredHeight.roundToInt() + paddingTop + paddingBottom, heightMeasureSpec),
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val left = paddingLeft + markerRadius
        val right = w - paddingRight - markerRadius
        val top = paddingTop + markerRadius
        val side = (right - left).coerceAtLeast(0f)
        squareRect.set(left, top, right, top + side)
        hueRect.set(left, squareRect.bottom + gap, right, squareRect.bottom + gap + hueBarHeight)
        updateShaders()
    }

    private fun updateShaders() {
        squarePaint.shader = LinearGradient(
            squareRect.left, 0f, squareRect.right, 0f,
            Color.WHITE, Color.HSVToColor(floatArrayOf(hue, 1f, 1f)),
            Shader.TileMode.CLAMP,
        )
        shadePaint.shader = LinearGradient(
            0f, squareRect.top, 0f, squareRect.bottom,
            Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP,
        )
        huePaint.shader = LinearGradient(
            hueRect.left, 0f, hueRect.right, 0f,
            HUE_COLORS, null, Shader.TileMode.CLAMP,
        )
    }

    override fun onDraw(canvas: Canvas) {
        // Saturation/value square: white to the hue, then fading to black.
        canvas.drawRoundRect(squareRect, cornerRadius, cornerRadius, squarePaint)
        canvas.drawRoundRect(squareRect, cornerRadius, cornerRadius, shadePaint)

        // Hue bar.
        canvas.drawRoundRect(hueRect, hueBarHeight / 2, hueBarHeight / 2, huePaint)

        drawMarker(
            canvas,
            squareRect.left + saturation * squareRect.width(),
            squareRect.top + (1f - value) * squareRect.height(),
        )
        drawMarker(
            canvas,
            hueRect.left + hue / 360f * hueRect.width(),
            hueRect.centerY(),
        )
    }

    private fun drawMarker(canvas: Canvas, x: Float, y: Float) {
        markerFill.color = color
        canvas.drawCircle(x, y, markerRadius + 1.5f * density, markerShadow)
        canvas.drawCircle(x, y, markerRadius, markerFill)
        canvas.drawCircle(x, y, markerRadius, markerStroke)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                draggingHue = hueRect.contains(event.x, event.y)
                draggingSquare = !draggingHue && squareRect.contains(event.x, event.y)
                if (!draggingHue && !draggingSquare) return false
                parent?.requestDisallowInterceptTouchEvent(true)
                applyTouch(event.x, event.y)
            }

            MotionEvent.ACTION_MOVE -> {
                if (!draggingHue && !draggingSquare) return false
                applyTouch(event.x, event.y)
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                draggingHue = false
                draggingSquare = false
                if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
            }

            else -> return super.onTouchEvent(event)
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun applyTouch(x: Float, y: Float) {
        if (draggingHue) {
            hue = ((x - hueRect.left) / hueRect.width()).coerceIn(0f, 1f) * 359.9f
            updateShaders()
        } else {
            saturation = ((x - squareRect.left) / squareRect.width()).coerceIn(0f, 1f)
            value = 1f - ((y - squareRect.top) / squareRect.height()).coerceIn(0f, 1f)
        }
        invalidate()
        onColorChanged?.invoke(color)
    }

    private companion object {
        val HUE_COLORS = intArrayOf(
            Color.RED,
            Color.YELLOW,
            Color.GREEN,
            Color.CYAN,
            Color.BLUE,
            Color.MAGENTA,
            Color.RED,
        )
    }
}
