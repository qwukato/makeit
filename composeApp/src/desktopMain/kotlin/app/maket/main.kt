package app.maket

import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.maket.data.AppLifecycle
import app.maket.ui.theme.drawMaketTile
import kotlinx.coroutines.runBlocking
import java.awt.Dimension

private object MaketIcon : Painter() {
    override val intrinsicSize: Size = Size(256f, 256f)
    override fun DrawScope.onDraw() {
        drawMaketTile()
    }
}

fun main() = application {
    // Opens as a normal floating window (about 80% of the screen), never covering it whole
    val screen = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    val w = (screen.width * 0.82f).coerceAtMost(1440f)
    val h = (screen.height * 0.84f).coerceAtMost(940f)
    val windowState = rememberWindowState(
        placement = androidx.compose.ui.window.WindowPlacement.Floating,
        width = w.dp, height = h.dp, position = WindowPosition(Alignment.Center),
    )
    Window(
        onCloseRequest = {
            runBlocking { AppLifecycle.flush() }
            exitApplication()
        },
        title = "Noderaft",
        icon = MaketIcon,
        state = windowState,
    ) {
        window.minimumSize = Dimension(480, 560)
        // Title bar in the app's colours (Windows 11), kept in step with the theme
        androidx.compose.runtime.DisposableEffect(window) {
            val restyle = { app.maket.platform.Dwm.style(window.windowHandle) }
            app.maket.platform.WindowChrome.apply = { java.awt.EventQueue.invokeLater(restyle) }
            restyle()
            onDispose { app.maket.platform.WindowChrome.apply = null }
        }
        App()
    }
}
