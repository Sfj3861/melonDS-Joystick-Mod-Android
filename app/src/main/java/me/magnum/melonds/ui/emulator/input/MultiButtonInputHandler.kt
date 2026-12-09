package me.magnum.melonds.ui.emulator.input

import android.view.MotionEvent
import android.view.View
import me.magnum.melonds.common.vibration.TouchVibrator
import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.ui.emulator.input.view.RadialButtonsView
import kotlin.math.min
import kotlin.math.pow

/**
 * Multi-touch handler for the radial ABXY cluster.
 *
 * Hit circles mirror the four visible button centres. Every pointer is tracked
 * independently, allowing two or more face buttons to stay pressed together.
 */
abstract class MultiButtonInputHandler(
    inputListener: IInputListener,
    enableHapticFeedback: Boolean,
    touchVibrator: TouchVibrator
) : FeedbackInputHandler(inputListener, enableHapticFeedback, touchVibrator) {

    private var areDimensionsInitialized = false
    private val buttonCircles = mutableListOf<ButtonCircle>()
    private val pressedInputs = mutableListOf<Input>()
    private val newPressedInputs = mutableListOf<Input>()
    private val trackedPointerIds = mutableSetOf<Int>()
    private val tempInputList = mutableListOf<Input>()

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        if (!areDimensionsInitialized && v.width > 0 && v.height > 0) {
            initDimensions(v.width, v.height)
            areDimensionsInitialized = true
        }
        if (!areDimensionsInitialized) return true

        newPressedInputs.clear()

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val index = event.actionIndex
                if (isWithinViewBounds(v, event.getX(index), event.getY(index))) {
                    trackedPointerIds.add(event.getPointerId(index))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                trackedPointerIds.remove(event.getPointerId(event.actionIndex))
            }
            MotionEvent.ACTION_CANCEL -> trackedPointerIds.clear()
        }

        for (pointerIndex in 0 until event.pointerCount) {
            if (event.getPointerId(pointerIndex) !in trackedPointerIds) continue

            val x = event.getX(pointerIndex)
            val y = event.getY(pointerIndex)
            buttonCircles.forEach { circle ->
                if (circle.input !in newPressedInputs && circle.containsPoint(x, y)) {
                    newPressedInputs.add(circle.input)
                }
            }
        }

        tempInputList.clear()
        pressedInputs.filterNotTo(tempInputList) { it in newPressedInputs }.forEach {
            inputListener.onKeyReleased(it)
        }
        if (tempInputList.isNotEmpty()) {
            performHapticFeedback(v, HapticFeedbackType.KEY_RELEASE)
        }

        tempInputList.clear()
        newPressedInputs.filterNotTo(tempInputList) { it in pressedInputs }.forEach {
            inputListener.onKeyPress(it)
        }
        if (tempInputList.isNotEmpty()) {
            performHapticFeedback(v, HapticFeedbackType.KEY_PRESS)
        }

        pressedInputs.clear()
        pressedInputs.addAll(newPressedInputs)
        (v as? RadialButtonsView)?.setPressedInputs(pressedInputs)

        return true
    }

    private fun initDimensions(viewWidth: Int, viewHeight: Int) {
        val side = min(viewWidth, viewHeight).toFloat()
        val originX = (viewWidth - side) / 2f
        val originY = (viewHeight - side) / 2f
        val centerX = originX + side / 2f
        val centerY = originY + side / 2f
        val offset = side * 0.285f
        val radiusSquared = (side * 0.20f).pow(2)

        buttonCircles.add(ButtonCircle(centerX, centerY - offset, radiusSquared, getTopInput()))
        buttonCircles.add(ButtonCircle(centerX - offset, centerY, radiusSquared, getLeftInput()))
        buttonCircles.add(ButtonCircle(centerX, centerY + offset, radiusSquared, getBottomInput()))
        buttonCircles.add(ButtonCircle(centerX + offset, centerY, radiusSquared, getRightInput()))
    }

    private fun isWithinViewBounds(view: View, x: Float, y: Float): Boolean {
        return x >= 0f && x < view.width && y >= 0f && y < view.height
    }

    private data class ButtonCircle(
        val centerX: Float,
        val centerY: Float,
        val radiusSquared: Float,
        val input: Input
    ) {
        fun containsPoint(pointX: Float, pointY: Float): Boolean {
            return (pointX - centerX).pow(2) + (pointY - centerY).pow(2) <= radiusSquared
        }
    }

    abstract fun getTopInput(): Input
    abstract fun getLeftInput(): Input
    abstract fun getBottomInput(): Input
    abstract fun getRightInput(): Input
}