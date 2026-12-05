package me.magnum.melonds.ui.emulator.input.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import me.magnum.melonds.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Lightweight semidynamic joystick artwork.
 *
 * The control remains visible while idle. Its visual origin follows the initial
 * touch while pressed, then returns to the component center on release.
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

    var displacementX: Float = 0f
        private set
    var displacementY: Float = 0f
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
        baseX = w / 2f
        baseY = h / 2f
        knobX = baseX
        knobY = baseY
        displacementX = 0f
        displacementY = 0f
    }

    fun setJoystickEnabled(enabled: Boolean) {
        if (joystickEnabled == enabled) return
        joystickEnabled = enabled
        active = false
        resetToCenter()
        invalidate()
    }

    fun beginTouch(x: Float, y: Float) {
        active = true
        val margin = baseRadius + rimPaint.strokeWidth
        baseX = x.coerceIn(margin, max(margin, width - margin))
        baseY = y.coerceIn(margin, max(margin, height - margin))
        knobX = baseX
        knobY = baseY
        displacementX = 0f
        displacementY = 0f
        invalidate()
    }

    /** Updates the knob without allocating a Pair for every MotionEvent. */
    fun updateTouch(x: Float, y: Float) {
        if (!active) return

        var dx = x - baseX
        var dy = y - baseY
        val distanceSquared = dx * dx + dy * dy
        val radiusSquared = movementRadius * movementRadius
        if (distanceSquared > radiusSquared && distanceSquared > 0f) {
            val scale = movementRadius / sqrt(distanceSquared)
            dx *= scale
            dy *= scale
        }

        if (dx == displacementX && dy == displacementY) return

        displacementX = dx
        displacementY = dy
        knobX = baseX + dx
        knobY = baseY + dy
        invalidate()
    }

    fun endTouch() {
        if (!active) return
        active = false
        resetToCenter()
        invalidate()
    }

    private fun resetToCenter() {
        baseX = width / 2f
        baseY = height / 2f
        knobX = baseX
        knobY = baseY
        displacementX = 0f
        displacementY = 0f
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

        // Draw even while idle: the control is never invisible.
        canvas.drawCircle(baseX, baseY, baseRadius, basePaint)
        canvas.drawCircle(baseX, baseY, baseRadius, rimPaint)
        canvas.drawCircle(knobX, knobY, baseRadius * 0.34f, knobPaint)
        canvas.drawCircle(knobX, knobY, baseRadius * 0.43f, knobRimPaint)
    }
}
