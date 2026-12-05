package me.magnum.melonds.ui.emulator.input

import android.view.MotionEvent
import android.view.View
import me.magnum.melonds.common.vibration.TouchVibrator
import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.ui.emulator.input.view.VirtualJoystickView
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Semidynamic touch joystick.
 *
 * The joystick emits only the same four digital inputs used by the original
 * D-pad. No analog values are sent to the emulation core.
 */
class JoystickInputHandler(
    inputListener: IInputListener,
    enableHapticFeedback: Boolean,
    touchVibrator: TouchVibrator,
) : FeedbackInputHandler(inputListener, enableHapticFeedback, touchVibrator) {

    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private val pressedInputs = linkedSetOf<Input>()
    private val nextInputs = linkedSetOf<Input>()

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
        val radius = joystickView.movementRadius.coerceAtLeast(1f)
        val normalizedX = (joystickView.displacementX / radius).coerceIn(-1f, 1f)
        val normalizedY = (joystickView.displacementY / radius).coerceIn(-1f, 1f)
        val deadzone = 0.22f
        val sectorHalfWidthDegrees = 22.49

        nextInputs.clear()

        if (normalizedX * normalizedX + normalizedY * normalizedY >= deadzone * deadzone) {
            // 0° = right; screen Y is inverted to make angles counter-clockwise.
            val angle = (Math.toDegrees(atan2(-normalizedY.toDouble(), normalizedX.toDouble())) + 360.0) % 360.0
            val nearestSector = (angle / 45.0).roundToInt() % 8
            val sectorCenter = nearestSector * 45.0
            val rawDifference = abs(angle - sectorCenter)
            val angularDifference = minOf(rawDifference, 360.0 - rawDifference)

            // The 0.02° gaps at sector borders intentionally produce neutral input.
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

        var releasedAny = false
        val iterator = pressedInputs.iterator()
        while (iterator.hasNext()) {
            val input = iterator.next()
            if (input !in nextInputs) {
                inputListener.onKeyReleased(input)
                iterator.remove()
                releasedAny = true
            }
        }

        var pressedAny = false
        for (input in nextInputs) {
            if (pressedInputs.add(input)) {
                inputListener.onKeyPress(input)
                pressedAny = true
            }
        }

        if (releasedAny) performHapticFeedback(source, HapticFeedbackType.KEY_RELEASE)
        if (pressedAny) performHapticFeedback(source, HapticFeedbackType.KEY_PRESS)
    }

    private fun releaseAll(source: View, joystickView: VirtualJoystickView) {
        val hadPressedInputs = pressedInputs.isNotEmpty()
        for (input in pressedInputs) {
            inputListener.onKeyReleased(input)
        }
        pressedInputs.clear()
        nextInputs.clear()
        activePointerId = MotionEvent.INVALID_POINTER_ID
        joystickView.endTouch()

        if (hadPressedInputs) {
            performHapticFeedback(source, HapticFeedbackType.KEY_RELEASE)
        }
    }
}
