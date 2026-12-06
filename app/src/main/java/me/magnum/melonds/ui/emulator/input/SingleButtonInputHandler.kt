package me.magnum.melonds.ui.emulator.input

import android.view.MotionEvent
import android.view.View
import me.magnum.melonds.common.vibration.TouchVibrator
import me.magnum.melonds.domain.model.Input

class SingleButtonInputHandler(
    inputListener: IInputListener,
    private val input: Input,
    enableHapticFeedback: Boolean,
    touchVibrator: TouchVibrator
) : FeedbackInputHandler(inputListener, enableHapticFeedback, touchVibrator) {

    private var isInputPressed = false

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!isInputPressed) {
                    isInputPressed = true
                    v.isPressed = true
                    inputListener.onKeyPress(input)
                    performHapticFeedback(v, HapticFeedbackType.KEY_PRESS)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                releaseInput(v)
            }
        }
        return true
    }

    private fun releaseInput(view: View) {
        if (!isInputPressed) return
        isInputPressed = false
        view.isPressed = false
        inputListener.onKeyReleased(input)
        performHapticFeedback(view, HapticFeedbackType.KEY_RELEASE)
    }
}
