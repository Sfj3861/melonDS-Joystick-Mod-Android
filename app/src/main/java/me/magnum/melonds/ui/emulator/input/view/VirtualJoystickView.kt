package me.magnum.melonds.ui.emulator.input.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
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
 *
 * The layered gradients and guide marks are created only when the view changes
 * size, keeping the per-frame drawing path allocation-free.
 */
class VirtualJoystickView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val dpadDrawable = context.getDrawable(R.drawable.keypad)

    private val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x333D4B5B
        style = Paint.Style.STROKE
    }
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xAA202B3A.toInt()
        style = Paint.Style.FILL
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x887F8B99.toInt()
        style = Paint.Style.STROKE
    }
    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x557F8B99
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x443B4653
        style = Paint.Style.STROKE
    }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF303944.toInt()
        style = Paint.Style.FILL
    }
    private val knobRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF111820.toInt()
        style = Paint.Style.STROKE
    }
    private val knobHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x557F8B99
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private var active = false
    private var joystickEnabled = true
    private var baseX = 0f
    private var baseY = 0f
    private var knobX = 0f
    private var knobY = 0f
    // Preserve the finger's initial offset when the semidynamic base must be
    // clamped near an edge of the component.
    private var touchOffsetX = 0f
    private var touchOffsetY = 0f
    private var baseRadius = 0f
    private var guideInnerRadius = 0f
    private var guideOuterRadius = 0f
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
        guideInnerRadius = baseRadius * 0.70f
        guideOuterRadius = baseRadius * 0.82f
        val density = resources.displayMetrics.density
        outerGlowPaint.strokeWidth = 3f * density
        rimPaint.strokeWidth = 1.6f * density
        guidePaint.strokeWidth = 1.35f * density
        innerRingPaint.strokeWidth = 1f * density
        knobRimPaint.strokeWidth = 1.4f * density
        knobHighlightPaint.strokeWidth = 1f * density

        baseX = w / 2f
        baseY = h / 2f
        knobX = baseX
        knobY = baseY
        displacementX = 0f
        displacementY = 0f
        touchOffsetX = 0f
        touchOffsetY = 0f

        updateShaders()
    }

    private fun updateShaders() {
        // Runtime layout settings can be applied before the first measurement.
        if (baseRadius <= 0f) return

        basePaint.shader = RadialGradient(
            baseX - baseRadius * 0.22f,
            baseY - baseRadius * 0.28f,
            baseRadius * 1.45f,
            intArrayOf(0x667C8797, 0x55434F5E, 0xAA171D25.toInt()),
            floatArrayOf(0f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        knobPaint.shader = RadialGradient(
            baseX - baseRadius * 0.10f,
            baseY - baseRadius * 0.14f,
            baseRadius * 0.58f,
            intArrayOf(0xFF59616C.toInt(), 0xFF303944.toInt(), 0xFF202832.toInt()),
            floatArrayOf(0f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )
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
        touchOffsetX = x - baseX
        touchOffsetY = y - baseY
        displacementX = 0f
        displacementY = 0f
        updateShaders()
        invalidate()
    }

    /** Updates the knob without allocating a Pair for every MotionEvent. */
    fun updateTouch(x: Float, y: Float) {
        if (!active) return

        // Measure movement from the original finger position, not from the
        // clamped visual base. This avoids an artificial initial deflection
        // when the user touches close to an edge.
        var dx = x - baseX - touchOffsetX
        var dy = y - baseY - touchOffsetY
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
        touchOffsetX = 0f
        touchOffsetY = 0f
        updateShaders()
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

        // Premium layered artwork, with all Paint and Shader objects reused.
        canvas.drawCircle(baseX, baseY, baseRadius * 1.04f, outerGlowPaint)
        canvas.drawCircle(baseX, baseY, baseRadius, basePaint)
        canvas.drawCircle(baseX, baseY, baseRadius, rimPaint)
        canvas.drawCircle(baseX, baseY, guideInnerRadius, innerRingPaint)

        val tickStart = guideInnerRadius
        val tickEnd = guideOuterRadius
        val diagonalStart = tickStart * 0.70710678f
        val diagonalEnd = tickEnd * 0.70710678f
        canvas.drawLine(baseX, baseY - tickStart, baseX, baseY - tickEnd, guidePaint)
        canvas.drawLine(baseX + tickStart, baseY, baseX + tickEnd, baseY, guidePaint)
        canvas.drawLine(baseX, baseY + tickStart, baseX, baseY + tickEnd, guidePaint)
        canvas.drawLine(baseX - tickStart, baseY, baseX - tickEnd, baseY, guidePaint)
        canvas.drawLine(baseX + diagonalStart, baseY - diagonalStart, baseX + diagonalEnd, baseY - diagonalEnd, guidePaint)
        canvas.drawLine(baseX + diagonalStart, baseY + diagonalStart, baseX + diagonalEnd, baseY + diagonalEnd, guidePaint)
        canvas.drawLine(baseX - diagonalStart, baseY + diagonalStart, baseX - diagonalEnd, baseY + diagonalEnd, guidePaint)
        canvas.drawLine(baseX - diagonalStart, baseY - diagonalStart, baseX - diagonalEnd, baseY - diagonalEnd, guidePaint)

        val knobRadius = baseRadius * 0.37f
        canvas.drawCircle(knobX, knobY, knobRadius * 1.16f, knobRimPaint)
        canvas.drawCircle(knobX, knobY, knobRadius, knobPaint)
        canvas.drawArc(
            knobX - knobRadius * 0.72f,
            knobY - knobRadius * 0.72f,
            knobX + knobRadius * 0.72f,
            knobY + knobRadius * 0.72f,
            205f,
            125f,
            false,
            knobHighlightPaint
        )
    }
}
