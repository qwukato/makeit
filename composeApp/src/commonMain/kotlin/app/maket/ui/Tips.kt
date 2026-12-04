package app.maket.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** One switch for every tip in the app: tool hints, explanations under settings, tip toasts. */
object Tips {
    var enabled by mutableStateOf(true)
}
