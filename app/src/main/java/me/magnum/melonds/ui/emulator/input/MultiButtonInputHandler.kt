package me.magnum.melonds.ui.emulator.input

import android.view.MotionEvent
import android.view.View
import me.magnum.melonds.common.vibration.TouchVibrator
import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.ui.emulator.input.view.RadialButtonsView
import kotlin.math.min

/**
 * Multi-touch handler for the radial ABXY cluster.
 *
 * The touch targets are intentionally larger than the visible caps. Each
 * pointer is assigned to its nearest button, avoiding accidental diagonals
 * where enlarged hit areas overlap. Separate pointers can press separate
 * buttons simultaneously.
 */
abstract class MultiButtonInputHandler(
    inputListener: IInputListener,
    enableHapticFeedback: Boolean,
    touchVibrator: TouchVibrator
) : FeedbackInputHandler(inputListener, enableHapticFeedback, touchVibrator) {

    private var initializedWidth = 0
    private var initializedHeight = 0
    private val buttonCircles = mutableListOf<ButtonCircle>()
    private val pressedInputs = mutableListOf<Input>()
    private val newPressedInputs = mutableListOf<Input>()
    private val trackedPointerIds = mutableSetOf<Int>()
    private val pointerAssignments = mutableMapOf<Int, Input>()
    private val tempInputList = mutableListOf<Input>()

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        if (v.width <= 0 || v.height <= 0) return true

        if (initializedWidth != v.width || initializedHeight != v.height) {
            releasePressedInputs(v)
            trackedPointerIds.clear()
            pointerAssignments.clear()
            initDimensions(v.width, v.height)
        }

        newPressedInputs.clear()

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val index = event.actionIndex
                if (isWithinViewBounds(v, event.getX(index), event.getY(index))) {
                    trackedPointerIds.add(event.getPointerId(index))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val liftedPointerId = event.getPointerId(event.actionIndex)
                trackedPointerIds.remove(liftedPointerId)
                pointerAssignments.remove(liftedPointerId)
            }
            MotionEvent.ACTION_CANCEL -> {
                trackedPointerIds.clear()
                pointerAssignments.clear()
            }
        }

        // First preserve every finger's existing assignment. This is a
        // separate pass so an earlier pointer in MotionEvent order cannot
        // steal a button that belongs to a later pointer.
        for (pointerIndex in 0 until event.pointerCount) {
            val pointerId = event.getPointerId(pointerIndex)
            if (pointerId !in trackedPointerIds) continue

            val previousInput = pointerAssignments[pointerId] ?: continue
            val previousButton = buttonCircles.firstOrNull { it.input == previousInput }
            val retainedButton = previousButton?.takeIf {
                it.isWithinReleaseRadius(event.getX(pointerIndex), event.getY(pointerIndex))
            }

            if (retainedButton != null && retainedButton.input !in newPressedInputs) {
                newPressedInputs.add(retainedButton.input)
            } else {
                pointerAssignments.remove(pointerId)
            }
        }

        // Only fingers without a retained assignment may acquire a free
        // button. Existing owners always have priority, even when hit areas
        // overlap or Android changes pointer ordering.
        for (pointerIndex in 0 until event.pointerCount) {
            val pointerId = event.getPointerId(pointerIndex)
            if (pointerId !in trackedPointerIds || pointerAssignments.containsKey(pointerId)) {
                continue
            }

            val selectedButton = findNearestAvailableButton(
                event.getX(pointerIndex),
                event.getY(pointerIndex)
            )

            if (selectedButton != null) {
                pointerAssignments[pointerId] = selectedButton.input
                newPressedInputs.add(selectedButton.input)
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
        initializedWidth = viewWidth
        initializedHeight = viewHeight
        buttonCircles.clear()

        val side = min(viewWidth, viewHeight).toFloat()
        val originX = (viewWidth - side) / 2f
        val originY = (viewHeight - side) / 2f
        val centerX = originX + side / 2f
        val centerY = originY + side / 2f
        val offset = side * 0.285f

        // Visible caps are 0.17 * side in radius. A 0.235 * side
        // touch radius adds a generous 38% margin around each cap.
        val hitRadius = side * 0.235f
        val hitRadiusSquared = hitRadius * hitRadius

        buttonCircles.add(ButtonCircle(centerX, centerY - offset, hitRadiusSquared, getTopInput()))
        buttonCircles.add(ButtonCircle(centerX - offset, centerY, hitRadiusSquared, getLeftInput()))
        buttonCircles.add(ButtonCircle(centerX, centerY + offset, hitRadiusSquared, getBottomInput()))
        buttonCircles.add(ButtonCircle(centerX + offset, centerY, hitRadiusSquared, getRightInput()))
    }

    private fun findNearestAvailableButton(x: Float, y: Float): ButtonCircle? {
        var nearest: ButtonCircle? = null
        var nearestDistanceSquared = Float.MAX_VALUE

        for (circle in buttonCircles) {
            if (circle.input in newPressedInputs) continue

            val distanceSquared = circle.distanceSquaredTo(x, y)
            if (distanceSquared <= circle.radiusSquared && distanceSquared < nearestDistanceSquared) {
                nearest = circle
                nearestDistanceSquared = distanceSquared
            }
        }
        return nearest
    }

    private fun isWithinViewBounds(view: View, x: Float, y: Float): Boolean {
        return x >= 0f && x < view.width && y >= 0f && y < view.height
    }

    private fun releasePressedInputs(view: View) {
        if (pressedInputs.isEmpty()) return
        pressedInputs.forEach { inputListener.onKeyReleased(it) }
        pressedInputs.clear()
        newPressedInputs.clear()
        (view as? RadialButtonsView)?.setPressedInputs(emptyList())
        performHapticFeedback(view, HapticFeedbackType.KEY_RELEASE)
    }

    private data class ButtonCircle(
        val centerX: Float,
        val centerY: Float,
        val radiusSquared: Float,
        val input: Input
    ) {
        // A 15% wider release radius adds hysteresis without making initial
        // button acquisition less precise.
        fun isWithinReleaseRadius(pointX: Float, pointY: Float): Boolean {
            return distanceSquaredTo(pointX, pointY) <= radiusSquared * 1.3225f
        }

        fun distanceSquaredTo(pointX: Float, pointY: Float): Float {
            val dx = pointX - centerX
            val dy = pointY - centerY
            return dx * dx + dy * dy
        }
    }

    abstract fun getTopInput(): Input
    abstract fun getLeftInput(): Input
    abstract fun getBottomInput(): Input
    abstract fun getRightInput(): Input
}
