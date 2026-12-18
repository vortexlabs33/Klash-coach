package com.klashworld.coach

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import kotlin.math.abs

class KlashVolumeService : AccessibilityService() {

    private var upPressed = false
    private var downPressed = false
    private var upDownAt = 0L
    private var downDownAt = 0L
    private var lastTriggerAt = 0L

    private val comboWindowMs = 220L
    private val cooldownMs = 1000L

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code != KeyEvent.KEYCODE_VOLUME_UP && code != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return super.onKeyEvent(event)
        }

        val now = event.eventTime.takeIf { it > 0L } ?: SystemClock.uptimeMillis()

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (code == KeyEvent.KEYCODE_VOLUME_UP) {
                    upPressed = true
                    upDownAt = now
                } else {
                    downPressed = true
                    downDownAt = now
                }

                if (upPressed && downPressed &&
                    abs(upDownAt - downDownAt) <= comboWindowMs &&
                    now - lastTriggerAt >= cooldownMs
                ) {
                    lastTriggerAt = now
                    upPressed = false
                    downPressed = false
                    CoachController.onVolumeComboTriggered(this)
                    return true
                }
            }
            KeyEvent.ACTION_UP -> {
                if (code == KeyEvent.KEYCODE_VOLUME_UP) upPressed = false
                if (code == KeyEvent.KEYCODE_VOLUME_DOWN) downPressed = false
            }
        }
        return super.onKeyEvent(event)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
}
