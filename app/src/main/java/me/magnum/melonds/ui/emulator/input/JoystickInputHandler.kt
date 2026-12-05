package me.magnum.melonds.ui.emulator.input

import android.view.MotionEvent
import android.view.View
import me.magnum.melonds.common.vibration.TouchVibrator
import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.ui.emulator.input.view.VirtualJoystickView
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Semidynamic touch joystick.
 *
 * The joystick only emits the same four digital inputs used by the original D-pad.
 * It never sends analog values to the emulation core.
 */
class JoystickInputHandler(
    inputListener: IInputListener,
    enableHapticFeedback: Boolean,
    touchVibrator: TouchVibrator,
) : FeedbackInputHandler(inputListener, enableHapticFeedback, touchVibrator) {

    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private val pressedInputs = linkedSetOf<Input>()

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        val joystickView = view as? VirtualJoystickView ?: return false

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (activePointerId == MotionEvent.INVALID_POINTER_ID) {
                    val index = event.actionIndex
                    activePointerId = event.getPointerId(index)
                    joystickView.beginTouch(event.getX(index), event.getY(index))
                    updateDigitalInputs(view, joystickView, event.getX(index), event.getY(index))
                }
            }

            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(activePointerId)
                if (index >= 0) {
                    updateDigitalInputs(view, joystickView, event.getX(index), event.getY(index))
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

    private fun updateDigitalInputs(
        source: View,
        joystickView: VirtualJoystickView,
        pointerX: Float,
        pointerY: Float,
    ) {
        val displacement = joystickView.updateTouch(pointerX, pointerY)
        val radius = joystickView.movementRadius.coerceAtLeast(1f)
        val normalizedX = (displacement.first / radius).coerceIn(-1f, 1f)
        val normalizedY = (displacement.second / radius).coerceIn(-1f, 1f)
        val deadzone = 0.22f
        val diagonalRatio = 2.4142f
        val nextInputs = linkedSetOf<Input>()

        if (hypot(normalizedX.toDouble(), normalizedY.toDouble()) >= deadzone) {
            val absoluteX = abs(normalizedX)
            val absoluteY = abs(normalizedY)

            if (absoluteX > absoluteY * diagonalRatio) {
                nextInputs.add(if (normalizedX < 0f) Input.LEFT else Input.RIGHT)
            } else if (absoluteY > absoluteX * diagonalRatio) {
                nextInputs.add(if (normalizedY < 0f) Input.UP else Input.DOWN)
            } else {
                if (normalizedX < 0f) nextInputs.add(Input.LEFT) else nextInputs.add(Input.RIGHT)
                if (normalizedY < 0f) nextInputs.add(Input.UP) else nextInputs.add(Input.DOWN)
            }
        }

        val released = pressedInputs.filterNot { it in nextInputs }
        val pressed = nextInputs.filterNot { it in pressedInputs }

        released.forEach(inputListener::onKeyReleased)
        pressed.forEach(inputListener::onKeyPress)

        if (released.isNotEmpty()) performHapticFeedback(source, HapticFeedbackType.KEY_RELEASE)
        if (pressed.isNotEmpty()) performHapticFeedback(source, HapticFeedbackType.KEY_PRESS)

        pressedInputs.clear()
        pressedInputs.addAll(nextInputs)
    }

    private fun releaseAll(source: View, joystickView: VirtualJoystickView) {
        pressedInputs.forEach(inputListener::onKeyReleased)
        if (pressedInputs.isNotEmpty()) {
            performHapticFeedback(source, HapticFeedbackType.KEY_RELEASE)
        }
        pressedInputs.clear()
        activePointerId = MotionEvent.INVALID_POINTER_ID
        joystickView.endTouch()
    }
}
