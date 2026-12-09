package me.magnum.melonds.ui.emulator.input

import android.view.MotionEvent
import android.view.View
import me.magnum.melonds.common.vibration.TouchVibrator
import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.ui.emulator.input.view.VirtualJoystickView

/**
 * Low-allocation semidynamic touch joystick.
 *
 * The joystick emits only the four digital inputs used by the original D-pad.
 * Direction selection uses integer bit flags and simple float comparisons:
 * no collections, iterators, atan2, degree conversion or temporary objects
 * are needed while a finger moves.
 */
class JoystickInputHandler(
    inputListener: IInputListener,
    enableHapticFeedback: Boolean,
    touchVibrator: TouchVibrator,
) : FeedbackInputHandler(inputListener, enableHapticFeedback, touchVibrator) {

    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var pressedMask = 0

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        val joystickView = view as? VirtualJoystickView ?: return false

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (activePointerId == MotionEvent.INVALID_POINTER_ID) {
                    val index = event.actionIndex
                    activePointerId = event.getPointerId(index)
                    joystickView.beginTouch(event.getX(index), event.getY(index))
                    updateDigitalInputs(view, joystickView)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(activePointerId)
                if (index >= 0) {
                    joystickView.updateTouch(event.getX(index), event.getY(index))
                    updateDigitalInputs(view, joystickView)
                }
            }

            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP -> {
                if (event.getPointerId(event.actionIndex) == activePointerId) {
                    releaseAll(view, joystickView)
                }
            }

            MotionEvent.ACTION_CANCEL -> releaseAll(view, joystickView)
        }

        return true
    }

    private fun updateDigitalInputs(source: View, joystickView: VirtualJoystickView) {
        val radius = joystickView.movementRadius
        if (radius <= 0f) return

        val x = joystickView.displacementX / radius
        val y = joystickView.displacementY / radius
        val distanceSquared = x * x + y * y
        val deadzone = if (pressedMask == 0) DEADZONE_ENTER else DEADZONE_EXIT
        var nextMask = 0

        // A smaller acquisition deadzone makes short movements register sooner.
        // The lower release threshold prevents inputs flickering when the thumb
        // hovers close to the center.
        if (distanceSquared >= deadzone * deadzone) {
            val absX = kotlin.math.abs(x)
            val absY = kotlin.math.abs(y)

            // Compare the minor axis with the major axis to select straight
            // directions or the diagonal sector without angle calculations.
            val minorToMajor = minOf(absX, absY) / maxOf(absX, absY)
            val wasDiagonal = Integer.bitCount(pressedMask) == 2

            // Use a small angular hysteresis band around the 22.5° sector
            // boundaries. A diagonal is entered at ~25.6° and retained until
            // the thumb returns below ~18.8°, preventing rapid flicker.
            val diagonalThreshold = if (wasDiagonal) DIAGONAL_EXIT_RATIO else DIAGONAL_ENTER_RATIO

            if (minorToMajor >= diagonalThreshold) {
                nextMask = if (x > 0f) RIGHT_MASK else LEFT_MASK
                nextMask = nextMask or if (y < 0f) UP_MASK else DOWN_MASK
            } else if (absX > absY) {
                nextMask = if (x > 0f) RIGHT_MASK else LEFT_MASK
            } else {
                nextMask = if (y < 0f) UP_MASK else DOWN_MASK
            }
        }

        val releasedMask = pressedMask and nextMask.inv()
        val pressedNowMask = nextMask and pressedMask.inv()

        if (releasedMask != 0) {
            if ((releasedMask and RIGHT_MASK) != 0) inputListener.onKeyReleased(Input.RIGHT)
            if ((releasedMask and UP_MASK) != 0) inputListener.onKeyReleased(Input.UP)
            if ((releasedMask and LEFT_MASK) != 0) inputListener.onKeyReleased(Input.LEFT)
            if ((releasedMask and DOWN_MASK) != 0) inputListener.onKeyReleased(Input.DOWN)
        }

        if (pressedNowMask != 0) {
            if ((pressedNowMask and RIGHT_MASK) != 0) inputListener.onKeyPress(Input.RIGHT)
            if ((pressedNowMask and UP_MASK) != 0) inputListener.onKeyPress(Input.UP)
            if ((pressedNowMask and LEFT_MASK) != 0) inputListener.onKeyPress(Input.LEFT)
            if ((pressedNowMask and DOWN_MASK) != 0) inputListener.onKeyPress(Input.DOWN)
        }

        pressedMask = nextMask

        if (releasedMask != 0) performHapticFeedback(source, HapticFeedbackType.KEY_RELEASE)
        if (pressedNowMask != 0) performHapticFeedback(source, HapticFeedbackType.KEY_PRESS)
    }

    private fun releaseAll(source: View, joystickView: VirtualJoystickView) {
        val hadPressedInputs = pressedMask != 0

        if ((pressedMask and RIGHT_MASK) != 0) inputListener.onKeyReleased(Input.RIGHT)
        if ((pressedMask and UP_MASK) != 0) inputListener.onKeyReleased(Input.UP)
        if ((pressedMask and LEFT_MASK) != 0) inputListener.onKeyReleased(Input.LEFT)
        if ((pressedMask and DOWN_MASK) != 0) inputListener.onKeyReleased(Input.DOWN)

        pressedMask = 0
        activePointerId = MotionEvent.INVALID_POINTER_ID
        joystickView.endTouch()

        if (hadPressedInputs) {
            performHapticFeedback(source, HapticFeedbackType.KEY_RELEASE)
        }
    }

    private companion object {
        const val RIGHT_MASK = 1
        const val UP_MASK = 1 shl 1
        const val LEFT_MASK = 1 shl 2
        const val DOWN_MASK = 1 shl 3
        const val DEADZONE_ENTER = 0.18f
        const val DEADZONE_EXIT = 0.14f
        const val DIAGONAL_ENTER_RATIO = 0.48f
        const val DIAGONAL_EXIT_RATIO = 0.34f
    }
}
