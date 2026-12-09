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
 * Circular ABXY cluster inspired by the radial touch layouts used by Lemuroid.
 *
 * The four action buttons remain one layout component, so users can move and
 * resize the complete cluster while the input handler tracks each pointer
 * independently. The centre hub is decorative and deliberately has no input.
 */
class RadialButtonsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private data class ButtonStyle(
        val input: Input,
        val label: String,
        val normalColor: Int,
        val pressedColor: Int,
    )

    private val styles = listOf(
        ButtonStyle(Input.X, "X", 0xFF397ACB.toInt(), 0xFF69A7F2.toInt()),
        ButtonStyle(Input.A, "A", 0xFFD94D50.toInt(), 0xFFFF7778.toInt()),
        ButtonStyle(Input.B, "B", 0xFFD58A2E.toInt(), 0xFFFFB957.toInt()),
        ButtonStyle(Input.Y, "Y", 0xFF39966A.toInt(), 0xFF65C995.toInt()),
    )
    private val pressedInputs = mutableSetOf<Input>()

    private val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xD9142030.toInt()
        style = Paint.Style.FILL
    }
    private val plateRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x66FFFFFF
        style = Paint.Style.STROKE
    }
    private val buttonShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCC07101B.toInt()
        style = Paint.Style.FILL
    }
    private val buttonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val buttonRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        style = Paint.Style.STROKE
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x88FFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif-rounded",
            android.graphics.Typeface.BOLD
        )
    }
    private val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF172638.toInt()
        style = Paint.Style.FILL
    }
    private val hubRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        style = Paint.Style.STROKE
    }
    private val hubDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF52677F.toInt()
        style = Paint.Style.FILL
    }

    private var side = 0f
    private var originX = 0f
    private var originY = 0f
    private var centerX = 0f
    private var centerY = 0f
    private var buttonRadius = 0f
    private var hubRadius = 0f
    private val highlightRect = RectF()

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
        centerX = originX + side / 2f
        centerY = originY + side / 2f
        buttonRadius = side * 0.17f
        hubRadius = side * 0.115f

        plateRimPaint.strokeWidth = side * 0.012f
        buttonRimPaint.strokeWidth = side * 0.009f
        highlightPaint.strokeWidth = side * 0.012f
        labelPaint.textSize = side * 0.145f
        hubRimPaint.strokeWidth = side * 0.012f

        val highlightRadius = buttonRadius * 0.72f
        highlightRect.set(
            -highlightRadius,
            -highlightRadius,
            highlightRadius,
            highlightRadius
        )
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

        val offset = side * 0.285f
        drawButton(canvas, cx, cy - offset, styles[0])
        drawButton(canvas, cx + offset, cy, styles[1])
        drawButton(canvas, cx, cy + offset, styles[2])
        drawButton(canvas, cx - offset, cy, styles[3])

        // The small centre dial visually ties the four independent buttons
        // together without stealing their touch targets.
        canvas.drawCircle(cx, cy, hubRadius, hubPaint)
        canvas.drawCircle(cx, cy, hubRadius, hubRimPaint)
        canvas.drawCircle(cx, cy, hubRadius * 0.28f, hubDotPaint)

        canvas.restore()
    }

    private fun drawButton(canvas: Canvas, x: Float, y: Float, style: ButtonStyle) {
        val pressed = style.input in pressedInputs
        val radius = buttonRadius * if (pressed) 0.96f else 1f

        canvas.drawCircle(x, y + side * 0.008f, radius * 1.08f, buttonShadowPaint)
        buttonPaint.color = if (pressed) style.pressedColor else style.normalColor
        canvas.drawCircle(x, y, radius, buttonPaint)
        canvas.drawCircle(x, y, radius, buttonRimPaint)

        val highlightRadius = radius * 0.72f
        highlightRect.set(
            x - highlightRadius,
            y - highlightRadius,
            x + highlightRadius,
            y + highlightRadius
        )
        canvas.drawArc(highlightRect, 205f, 112f, false, highlightPaint)

        val baseline = y - (labelPaint.ascent() + labelPaint.descent()) / 2f
        canvas.drawText(style.label, x, baseline, labelPaint)
    }
}
