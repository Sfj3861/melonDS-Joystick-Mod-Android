package me.magnum.melonds.ui.emulator.input.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import me.magnum.melonds.R
import android.util.AttributeSet
import android.view.View
import kotlin.math.hypot
import kotlin.math.min

/**
 * Minimal, semidynamic joystick artwork. The whole view bounds are the invisible
 * acquisition hitbox; the visible base appears where the first finger touches.
 */
class VirtualJoystickView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val dpadDrawable = context.getDrawable(R.drawable.keypad)

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x557F8792
        style = Paint.Style.FILL
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x887F8792.toInt()
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density * 1.5f
    }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCF2F4F7.toInt()
        style = Paint.Style.FILL
    }
    private val knobRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xAA343A40.toInt()
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density
    }

    private var active = false
    private var joystickEnabled = true
    private var baseX = 0f
    private var baseY = 0f
    private var knobX = 0f
    private var knobY = 0f
    private var baseRadius = 0f
    var movementRadius: Float = 0f
        private set

    init {
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = "Virtual directional joystick"
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val shortestSide = min(w, h).toFloat()
        baseRadius = shortestSide * 0.29f
        movementRadius = shortestSide * 0.19f
        if (!active) {
            baseX = w / 2f
            baseY = h / 2f
            knobX = baseX
            knobY = baseY
        }
    }

    fun setJoystickEnabled(enabled: Boolean) {
        joystickEnabled = enabled
        active = false
        invalidate()
    }

    fun beginTouch(x: Float, y: Float) {
        active = true
        // Keep the visual base inside the component while preserving a generous
        // invisible hitbox across the entire component.
        baseX = x
        baseY = y
        knobX = baseX
        knobY = baseY
        invalidate()
    }

    /** Returns the clamped X/Y displacement from the touch's dynamic origin. */
    fun updateTouch(x: Float, y: Float): Pair<Float, Float> {
        if (!active) return 0f to 0f
        var dx = x - baseX
        var dy = y - baseY
        val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (distance > movementRadius && distance > 0f) {
            val scale = movementRadius / distance
            dx *= scale
            dy *= scale
        }
        knobX = baseX + dx
        knobY = baseY + dy
        invalidate()
        return dx to dy
    }

    fun endTouch() {
        active = false
        knobX = baseX
        knobY = baseY
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!joystickEnabled) {
            dpadDrawable?.let {
                it.setBounds(0, 0, width, height)
                it.draw(canvas)
            }
            return
        }
        if (!active) return

        canvas.drawCircle(baseX, baseY, baseRadius, basePaint)
        canvas.drawCircle(baseX, baseY, baseRadius, rimPaint)
        canvas.drawCircle(knobX, knobY, baseRadius * 0.34f, knobPaint)
        canvas.drawCircle(knobX, knobY, baseRadius * 0.43f, knobRimPaint)
    }
}
