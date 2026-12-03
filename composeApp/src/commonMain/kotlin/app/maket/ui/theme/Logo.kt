package app.maket.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The Makeit mark: two rounded squares and two circles on a 2×2 grid.
 * Drawn in a unit box so it scales cleanly to any size.
 */
fun DrawScope.drawMaketMark(color: Color, inset: Float = 0f) {
    val s = size.minDimension - inset * 2
    val ox = (size.width - s) / 2f
    val oy = (size.height - s) / 2f
    val cell = s / 2f
    val r = cell * 0.265f
    drawRoundRect(color, Offset(ox, oy), Size(cell, cell), CornerRadius(r, r))
    drawRoundRect(color, Offset(ox + cell, oy + cell), Size(cell, cell), CornerRadius(r, r))
    val cr = cell * 0.446f
    drawCircle(color, cr, Offset(ox + cell * 1.5f, oy + cell * 0.5f))
    drawCircle(color, cr, Offset(ox + cell * 0.5f, oy + cell * 1.5f))
}

/** Logo tile like the app icon: primary-container mark on on-primary-container tile. */
@Composable
fun MaketLogo(size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.onPrimaryContainer
    val fg = MaterialTheme.colorScheme.primaryContainer
    Canvas(modifier.size(size)) {
        val corner = this.size.minDimension * 0.28f
        drawRoundRect(bg, cornerRadius = CornerRadius(corner, corner))
        drawMaketMark(fg, inset = this.size.minDimension * 0.22f)
    }
}

@Composable
fun MaketMark(size: Dp, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawMaketMark(color) }
}
