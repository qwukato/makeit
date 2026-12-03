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
import app.maket.ui.theme.drawMaketMark
import kotlinx.coroutines.runBlocking
import java.awt.Dimension

private object MaketIcon : Painter() {
    override val intrinsicSize: Size = Size(256f, 256f)
    override fun DrawScope.onDraw() {
        val r = size.minDimension * 0.22f
        drawRoundRect(Color(0xFF4F378B), cornerRadius = CornerRadius(r, r))
        drawMaketMark(Color(0xFFEADDFF), inset = size.minDimension * 0.2f)
    }
}

fun main() = application {
    val windowState = rememberWindowState(width = 1440.dp, height = 900.dp, position = WindowPosition(Alignment.Center))
    Window(
        onCloseRequest = {
            runBlocking { AppLifecycle.flush() }
            exitApplication()
        },
        title = "Makeit",
        icon = MaketIcon,
        state = windowState,
    ) {
        window.minimumSize = Dimension(480, 560)
        App()
    }
}
