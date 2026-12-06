package app.maket.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.toSize
import app.maket.ui.Haptic
import app.maket.ui.Haptics

/**
 * "Press and slide" popup menus, like on Android: put a finger on a menu button and slide —
 * the menu opens under the finger, the item under it lights up, and letting go picks it.
 * A plain tap still just opens the menu.
 */
class DragMenuState {
    internal val items = mutableMapOf<Any, Pair<Rect, () -> Unit>>()
    var hovered by mutableStateOf<Any?>(null)
        internal set
    var sliding by mutableStateOf(false)
        internal set
    internal var anchor: LayoutCoordinates? = null
}

val LocalDragMenu = compositionLocalOf<DragMenuState?> { null }

@Composable
fun rememberDragMenuState() = remember { DragMenuState() }

/** Gives the menu's content access to the slide (wrap the content of the DropdownMenu with it). */
@Composable
fun DragMenuScope(state: DragMenuState, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDragMenu provides state, content = content)
}

/** On the button that opens the menu. [open] is called when the finger starts sliding. */
fun Modifier.slideToMenu(state: DragMenuState, open: () -> Unit, close: () -> Unit): Modifier =
    this
        .onGloballyPositioned { state.anchor = it }
        .pointerInput(state) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val slop = viewConfiguration.touchSlop
                var opened = false
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) break
                    if (!opened && (ch.position - down.position).getDistance() > slop) {
                        opened = true
                        state.sliding = true
                        Haptics.play(Haptic.CLICK)
                        open()
                    }
                    if (opened) {
                        ch.consume()
                        val a = state.anchor ?: continue
                        val screen = runCatching { a.localToScreen(ch.position) }.getOrNull() ?: continue
                        val hit = state.items.entries.firstOrNull { it.value.first.contains(screen) }?.key
                        if (hit != state.hovered) {
                            if (hit != null) Haptics.play(Haptic.TICK)
                            state.hovered = hit
                        }
                    }
                }
                if (opened) {
                    val h = state.hovered
                    state.sliding = false
                    state.hovered = null
                    val action = h?.let { state.items[it]?.second }
                    if (action != null) {
                        Haptics.play(Haptic.CONFIRM)
                        action()
                        close()
                    }
                }
            }
        }

/**
 * On a menu item: lets a sliding finger pick it, and lights it up while the finger is over it.
 * Does nothing outside a [DragMenuScope].
 */
fun Modifier.slideTarget(key: Any, onPick: () -> Unit): Modifier = composed {
    val st = LocalDragMenu.current ?: return@composed this
    DisposableEffect(st, key) { onDispose { st.items.remove(key) } }
    val on = st.hovered == key
    val bg by animateColorAsState(if (on) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f) else Color.Transparent, label = "slide")
    this
        .onGloballyPositioned { c ->
            val p = runCatching { c.localToScreen(Offset.Zero) }.getOrNull() ?: return@onGloballyPositioned
            st.items[key] = Rect(p, c.size.toSize()) to onPick
        }
        .background(bg)
}
