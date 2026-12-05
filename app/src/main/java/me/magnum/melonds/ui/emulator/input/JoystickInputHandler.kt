package me.magnum.melonds.ui.emulator.input

import android.view.MotionEvent
import android.view.View
import me.magnum.melonds.common.vibration.TouchVibrator
import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.ui.emulator.input.view.VirtualJoystickView
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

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
        val sectorHalfWidthDegrees = 22.49
        val nextInputs = linkedSetOf<Input>()

        if (hypot(normalizedX.toDouble(), normalizedY.toDouble()) >= deadzone) {
            // 0° = right; angles increase counter-clockwise, so screen Y is inverted.
            val angle = (Math.toDegrees(atan2(-normalizedY.toDouble(), normalizedX.toDouble())) + 360.0) % 360.0
            val nearestSector = (angle / 45.0).roundToInt() % 8
            val sectorCenter = nearestSector * 45.0
            val rawDifference = abs(angle - sectorCenter)
            val angularDifference = minOf(rawDifference, 360.0 - rawDifference)

            // Accept directions only within ±22.49°. The 0.02° gaps at sector
            // borders intentionally produce neutral input instead of ambiguity.
            if (angularDifference <= sectorHalfWidthDegrees) {
                when (nearestSector) {
                    0 -> nextInputs.add(Input.RIGHT)
                    1 -> {
                        nextInputs.add(Input.RIGHT)
                        nextInputs.add(Input.UP)
                    }
                    2 -> nextInputs.add(Input.UP)
                    3 -> {
                        nextInputs.add(Input.LEFT)
                        nextInputs.add(Input.UP)
                    }
                    4 -> nextInputs.add(Input.LEFT)
                    5 -> {
                        nextInputs.add(Input.LEFT)
                        nextInputs.add(Input.DOWN)
                    }
                    6 -> nextInputs.add(Input.DOWN)
                    7 -> {
                        nextInputs.add(Input.RIGHT)
                        nextInputs.add(Input.DOWN)
                    }
                }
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
