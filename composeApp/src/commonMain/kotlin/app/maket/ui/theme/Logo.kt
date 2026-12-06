package app.maket.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The Makeit mark: an "M" built from soft tiles — two columns of rounded blocks joined by a bridge.
 * Designed in a 160 × 180 box.
 */

private const val MW = 160f
private const val MH = 180f

/** One piece of the mark: its box, corner radii (tl, tr, br, bl) and colour. */
private class Piece(val l: Float, val t: Float, val w: Float, val h: Float, val tl: Float, val tr: Float, val br: Float, val bl: Float, val color: Long)

private val PIECES = listOf(
    Piece(0f, 0f, 60f, 60f, 30f, 30f, 0f, 30f, 0xFF4F378B),     // top left
    Piece(0f, 60f, 60f, 60f, 30f, 0f, 30f, 30f, 0xFFB69DF8),    // middle left
    Piece(0f, 120f, 60f, 60f, 30f, 30f, 30f, 30f, 0xFF6750A4),  // bottom left
    Piece(100f, 0f, 60f, 60f, 30f, 30f, 30f, 0f, 0xFFB69DF8),   // top right
    Piece(100f, 60f, 60f, 60f, 0f, 30f, 30f, 30f, 0xFF4F378B),  // middle right
    Piece(100f, 120f, 60f, 60f, 30f, 30f, 30f, 30f, 0xFF9A82DB),// bottom right
    Piece(60f, 60.5f, 40.5f, 60f, 20f, 20f, 20f, 20f, 0xFFD0BCFF), // bridge
)

/**
 * Draws the mark centred in the draw area, [inset] px from its edges.
 * With [color] the whole mark is one colour (monochrome); otherwise the brand purples.
 */
fun DrawScope.drawMaketMark(color: Color? = null, inset: Float = 0f) {
    val aw = size.width - inset * 2
    val ah = size.height - inset * 2
    val s = minOf(aw / MW, ah / MH)
    val ox = (size.width - MW * s) / 2f
    val oy = (size.height - MH * s) / 2f
    for (p in PIECES) {
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(Offset(ox + p.l * s, oy + p.t * s), androidx.compose.ui.geometry.Size(p.w * s, p.h * s)),
                    CornerRadius(p.tl * s), CornerRadius(p.tr * s), CornerRadius(p.br * s), CornerRadius(p.bl * s),
                ),
            )
        }
        drawPath(path, color ?: Color(p.color))
    }
}

/** The app icon as a tile: the mark on a black rounded square. */
fun DrawScope.drawMaketTile() {
    val corner = size.minDimension * 0.28f
    drawRoundRect(Color.Black, cornerRadius = CornerRadius(corner, corner))
    drawMaketMark(inset = size.minDimension * 0.2f)
}

/** Logo tile like the app icon. */
@Composable
fun MaketLogo(size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawMaketTile() }
}

/** The bare mark, in brand colours or in one [color]. */
@Composable
fun MaketMark(size: Dp, color: Color? = null, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawMaketMark(color) }
}
