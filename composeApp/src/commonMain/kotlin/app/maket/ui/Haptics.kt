package app.maket.ui

import app.maket.platform.platformHaptic

enum class Haptic { TICK, CLICK, CONFIRM, LONG_PRESS, REJECT }

/** Vibration feedback. Can be turned off in Settings. */
object Haptics {
    var enabled = true

    fun play(kind: Haptic) {
        if (enabled) platformHaptic(kind)
    }
}
