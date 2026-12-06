package me.magnum.melonds.ui.emulator.input.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * Individually resizable DS action button.
 *
 * The artwork is drawn by one lightweight View so the layout editor can move
 * and scale A/B/X/Y independently without changing input semantics.
 */
class ActionButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    private val label: String = "A",
) : View(context, attrs) {

    private val palette = when (label) {
        "A" -> intArrayOf(0xFFFFB2A5.toInt(), 0xFFE65D58.toInt(), 0xFF8F282F.toInt())
        "B" -> intArrayOf(0xFFFFD79A.toInt(), 0xFFE49A3C.toInt(), 0xFF87501F.toInt())
        "X" -> intArrayOf(0xFFB7D9FF.toInt(), 0xFF568EDB.toInt(), 0xFF294B91.toInt())
        else -> intArrayOf(0xFFBCEBCB.toInt(), 0xFF53A979.toInt(), 0xFF246247.toInt())
    }

    private val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x990D1725.toInt()
        style = Paint.Style.FILL
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        style = Paint.Style.STROKE
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x88FFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-rounded", android.graphics.Typeface.BOLD)
        setShadowLayer(2.5f * resources.displayMetrics.density, 0f, 1f, 0x99000000.toInt())
    }

    private var radius = 0f
    private var centerX = 0f
    private var centerY = 0f

    init {
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = "Button $label"
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        val density = resources.displayMetrics.density
        radius = min(width, height) * 0.43f
        centerX = width / 2f
        centerY = height / 2f
        rimPaint.strokeWidth = maxOf(1f, radius * 0.045f)
        highlightPaint.strokeWidth = maxOf(1f, radius * 0.055f)
        textPaint.textSize = radius * 0.92f
        outerPaint.setShadowLayer(3f * density, 0f, 1.5f * density, 0x66000000)
        fillPaint.shader = RadialGradient(
            centerX - radius * 0.28f,
            centerY - radius * 0.34f,
            radius * 1.55f,
            palette,
            floatArrayOf(0f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (radius <= 0f) return

        val pressedScale = if (isPressed) 0.94f else 1f
        canvas.save()
        canvas.scale(pressedScale, pressedScale, centerX, centerY)

        canvas.drawCircle(centerX, centerY, radius * 1.08f, outerPaint)
        canvas.drawCircle(centerX, centerY, radius, fillPaint)
        canvas.drawCircle(centerX, centerY, radius, rimPaint)
        canvas.drawArc(
            centerX - radius * 0.78f,
            centerY - radius * 0.78f,
            centerX + radius * 0.78f,
            centerY + radius * 0.78f,
            205f,
            115f,
            false,
            highlightPaint
        )
        val baseline = centerY - (textPaint.ascent() + textPaint.descent()) / 2f
        canvas.drawText(label, centerX, baseline, textPaint)
        canvas.restore()
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        invalidate()
    }
}
