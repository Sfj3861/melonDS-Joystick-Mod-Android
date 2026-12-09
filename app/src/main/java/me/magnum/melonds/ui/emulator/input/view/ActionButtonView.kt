package me.magnum.melonds.ui.emulator.input.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * Individually resizable controller button.
 *
 * Uses the same graphite, bevel and restrained highlight language as the
 * radial ABXY cluster, so separately placed buttons still feel like one pad.
 */
class ActionButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    private val label: String = "A",
) : View(context, attrs) {

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCC080B10.toInt()
        style = Paint.Style.FILL
    }
    private val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF59616C.toInt()
        style = Paint.Style.FILL
    }
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF303944.toInt()
        style = Paint.Style.FILL
    }
    private val pressedFacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF202832.toInt()
        style = Paint.Style.FILL
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF111820.toInt()
        style = Paint.Style.STROKE
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x557F8B99
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val lowerShadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x663B4653
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE6EBF1.toInt()
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif",
            android.graphics.Typeface.BOLD
        )
    }

    private var radius = 0f
    private var centerX = 0f
    private var centerY = 0f
    private val highlightRect = RectF()

    init {
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = "Button $label"
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        val side = min(width, height).toFloat()
        radius = side * 0.39f
        centerX = width / 2f
        centerY = height / 2f

        shadowPaint.setShadowLayer(
            side * 0.025f,
            0f,
            side * 0.018f,
            0x99000000.toInt()
        )
        rimPaint.strokeWidth = side * 0.012f
        highlightPaint.strokeWidth = side * 0.009f
        lowerShadePaint.strokeWidth = side * 0.012f
        textPaint.textSize = side * 0.31f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (radius <= 0f) return

        val pressed = isPressed
        val faceRadius = radius * if (pressed) 0.965f else 1f
        val bevelRadius = faceRadius * 1.075f

        canvas.save()
        canvas.translate(0f, if (pressed) radius * 0.035f else 0f)

        canvas.drawCircle(centerX, centerY + radius * 0.055f, bevelRadius * 1.04f, shadowPaint)
        canvas.drawCircle(centerX, centerY, bevelRadius, bevelPaint)
        canvas.drawCircle(
            centerX,
            centerY,
            faceRadius,
            if (pressed) pressedFacePaint else facePaint
        )
        canvas.drawCircle(centerX, centerY, faceRadius, rimPaint)

        val highlightRadius = faceRadius * 0.78f
        highlightRect.set(
            centerX - highlightRadius,
            centerY - highlightRadius,
            centerX + highlightRadius,
            centerY + highlightRadius
        )
        canvas.drawArc(highlightRect, 205f, 105f, false, highlightPaint)
        canvas.drawArc(highlightRect, 25f, 105f, false, lowerShadePaint)

        val baseline = centerY - (textPaint.ascent() + textPaint.descent()) / 2f
        canvas.drawText(label, centerX, baseline, textPaint)
        canvas.restore()
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        invalidate()
    }
}
