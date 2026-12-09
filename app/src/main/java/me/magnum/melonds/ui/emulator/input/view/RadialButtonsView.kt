package me.magnum.melonds.ui.emulator.input.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import me.magnum.melonds.domain.model.Input
import kotlin.math.min

/**
 * A compact, console-inspired ABXY cluster.
 *
 * The four buttons are drawn as separate physical-looking caps, while the
 * surrounding plate keeps the group visually unified. Input remains handled
 * independently by MultiButtonInputHandler.
 */
class RadialButtonsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private data class ButtonStyle(
        val input: Input,
        val label: String,
    )

    private val styles = listOf(
        ButtonStyle(Input.X, "X"),
        ButtonStyle(Input.A, "A"),
        ButtonStyle(Input.B, "B"),
        ButtonStyle(Input.Y, "Y"),
    )
    private val pressedInputs = mutableSetOf<Input>()

    private val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xE8171D25.toInt()
        style = Paint.Style.FILL
    }
    private val plateRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x667F8B9B
        style = Paint.Style.STROKE
    }
    private val plateInnerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x332D3948
        style = Paint.Style.STROKE
    }
    private val buttonShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCC080B10.toInt()
        style = Paint.Style.FILL
    }
    private val buttonBevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF59616C.toInt()
        style = Paint.Style.FILL
    }
    private val buttonFacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF303944.toInt()
        style = Paint.Style.FILL
    }
    private val buttonFacePressedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF202832.toInt()
        style = Paint.Style.FILL
    }
    private val buttonRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF111820.toInt()
        style = Paint.Style.STROKE
    }
    private val buttonHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x557F8B99
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val buttonLowerShadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x663B4653
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE6EBF1.toInt()
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif",
            android.graphics.Typeface.BOLD
        )
    }
    private val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF202832.toInt()
        style = Paint.Style.FILL
    }
    private val hubRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x557D8997
        style = Paint.Style.STROKE
    }
    private val hubDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF687687.toInt()
        style = Paint.Style.FILL
    }

    private var side = 0f
    private var originX = 0f
    private var originY = 0f
    private var buttonRadius = 0f
    private var hubRadius = 0f
    private val buttonRect = RectF()

    init {
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = "ABXY action buttons. Multi-touch supported."
    }

    fun setPressedInputs(inputs: Collection<Input>) {
        val changed = pressedInputs.size != inputs.size || !pressedInputs.containsAll(inputs)
        if (!changed) return
        pressedInputs.clear()
        pressedInputs.addAll(inputs)
        invalidate()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        side = min(width, height).toFloat()
        originX = (width - side) / 2f
        originY = (height - side) / 2f
        buttonRadius = side * 0.17f
        hubRadius = side * 0.105f

        plateRimPaint.strokeWidth = side * 0.012f
        plateInnerRimPaint.strokeWidth = side * 0.006f
        buttonRimPaint.strokeWidth = side * 0.012f
        buttonHighlightPaint.strokeWidth = side * 0.009f
        buttonLowerShadePaint.strokeWidth = side * 0.012f
        hubRimPaint.strokeWidth = side * 0.01f
        labelPaint.textSize = side * 0.135f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (side <= 0f) return

        canvas.save()
        canvas.translate(originX, originY)

        val cx = side / 2f
        val cy = side / 2f
        val plateRadius = side * 0.49f
        canvas.drawCircle(cx, cy, plateRadius, platePaint)
        canvas.drawCircle(cx, cy, plateRadius, plateRimPaint)
        canvas.drawCircle(cx, cy, plateRadius * 0.965f, plateInnerRimPaint)

        val offset = side * 0.285f
        drawButton(canvas, cx, cy - offset, styles[0])
        drawButton(canvas, cx + offset, cy, styles[1])
        drawButton(canvas, cx, cy + offset, styles[2])
        drawButton(canvas, cx - offset, cy, styles[3])

        // Decorative centre cap: it is not part of the touch hit areas.
        canvas.drawCircle(cx, cy, hubRadius, buttonShadowPaint)
        canvas.drawCircle(cx, cy, hubRadius * 0.91f, hubPaint)
        canvas.drawCircle(cx, cy, hubRadius * 0.91f, hubRimPaint)
        canvas.drawCircle(cx, cy, hubRadius * 0.22f, hubDotPaint)

        canvas.restore()
    }

    private fun drawButton(canvas: Canvas, x: Float, y: Float, style: ButtonStyle) {
        val pressed = style.input in pressedInputs
        val radius = buttonRadius * if (pressed) 0.975f else 1f
        val bevelRadius = radius * 1.075f

        canvas.drawCircle(x, y + side * 0.012f, bevelRadius * 1.04f, buttonShadowPaint)
        canvas.drawCircle(x, y, bevelRadius, buttonBevelPaint)
        canvas.drawCircle(
            x,
            y,
            radius,
            if (pressed) buttonFacePressedPaint else buttonFacePaint
        )
        canvas.drawCircle(x, y, radius, buttonRimPaint)

        val highlightRadius = radius * 0.78f
        buttonRect.set(
            x - highlightRadius,
            y - highlightRadius,
            x + highlightRadius,
            y + highlightRadius
        )
        canvas.drawArc(buttonRect, 205f, 105f, false, buttonHighlightPaint)
        canvas.drawArc(buttonRect, 25f, 105f, false, buttonLowerShadePaint)

        val baseline = y - (labelPaint.ascent() + labelPaint.descent()) / 2f
        canvas.drawText(style.label, x, baseline, labelPaint)
    }
}
