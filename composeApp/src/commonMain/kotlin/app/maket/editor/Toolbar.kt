package app.maket.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.maket.platform.isDesktopPlatform
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import app.maket.ui.Motion
import app.maket.ui.icons.MaketIcons
import app.maket.ui.pressScale
import app.maket.ui.tr

fun Tool.icon(): ImageVector = when (this) {
    Tool.SELECT -> MaketIcons.Move
    Tool.HAND -> MaketIcons.Hand
    Tool.FRAME -> MaketIcons.Frame
    Tool.RECT -> MaketIcons.Rectangle
    Tool.ELLIPSE -> MaketIcons.Ellipse
    Tool.LINE -> MaketIcons.Line
    Tool.ARROW -> MaketIcons.Arrow
    Tool.POLYGON -> MaketIcons.Polygon
    Tool.STAR -> MaketIcons.Star
    Tool.TEXT -> MaketIcons.Text
    Tool.PEN -> MaketIcons.Pen
    Tool.PENCIL -> MaketIcons.Pencil
}

fun Tool.tooltip(): String = if (shortcut.isEmpty() || !isDesktopPlatform) label else "$label  $shortcut"

fun Tool.hint(): String = when (this) {
    Tool.SELECT -> tr("Tap to select, drag to move", "Нажмите, чтобы выбрать, тяните, чтобы двигать")
    Tool.HAND -> tr("Drag to move around the canvas", "Тяните, чтобы двигать холст")
    Tool.FRAME -> tr("Drag to draw a frame — a screen of your app", "Протяните, чтобы нарисовать фрейм — экран приложения")
    Tool.RECT, Tool.ELLIPSE, Tool.POLYGON, Tool.STAR -> tr("Drag to draw · tap for a 100×100 shape", "Протяните, чтобы нарисовать · нажатие — фигура 100×100")
    Tool.LINE, Tool.ARROW -> tr("Drag from start to end", "Протяните от начала до конца")
    Tool.TEXT -> tr("Tap where the text should go", "Нажмите, где должен быть текст")
    Tool.PEN -> tr("Tap to add points · tap the first point to close", "Ставьте точки · нажмите на первую, чтобы замкнуть")
    Tool.PENCIL -> tr("Draw freely with your finger", "Рисуйте пальцем")
}

/** Expressive tool button: the selected tool morphs into a wider, squarer primary pill. */
@Composable
fun ToolButton(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit, size: Dp = 48.dp) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val width by animateDpAsState(if (selected) size + 12.dp else size, Motion.fastSpatial(), label = "w")
    val corner by animateDpAsState(if (selected) 16.dp else size / 2, Motion.fastSpatial(), label = "r")
    val bg by animateColorAsState(if (selected) colors.primary else Color.Transparent, Motion.effects(), label = "bg")
    val fg by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, Motion.effects(), label = "fg")
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        Box(
            Modifier
                .pressScale(interaction, 0.88f)
                .size(width, size)
                .clip(RoundedCornerShape(corner))
                .background(bg)
                .clickable(interactionSource = interaction, indication = ripple(), onClick = {
                    Haptics.play(Haptic.TICK)
                    onClick()
                }),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun SubToolbar(tools: List<Tool>, state: EditorState, onPick: (Tool) -> Unit) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 3.dp) {
        Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            tools.forEach { t -> ToolButton(t.icon(), t.tooltip(), state.tool == t, { onPick(t) }, size = 44.dp) }
        }
    }
}

/** M3 Expressive floating toolbar. Shape and drawing variants slide out above it — no hidden menus. */
@Composable
fun FloatingToolbar(state: EditorState, expanded: Boolean, onInsertImage: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimatedVisibility(
            visible = state.tool in ShapeTools,
            enter = expandVertically(Motion.intSizeSpatial, expandFrom = Alignment.Bottom) + scaleIn(Motion.fastSpatial(), initialScale = 0.8f) + fadeIn(Motion.effects()),
            exit = shrinkVertically(Motion.intSizeSmooth, shrinkTowards = Alignment.Bottom) + scaleOut(targetScale = 0.9f) + fadeOut(Motion.effects()),
        ) {
            SubToolbar(ShapeTools, state) { t -> state.tool = t; state.lastShapeTool = t }
        }
        AnimatedVisibility(
            visible = state.tool in DrawTools,
            enter = expandVertically(Motion.intSizeSpatial, expandFrom = Alignment.Bottom) + scaleIn(Motion.fastSpatial(), initialScale = 0.8f) + fadeIn(Motion.effects()),
            exit = shrinkVertically(Motion.intSizeSmooth, shrinkTowards = Alignment.Bottom) + scaleOut(targetScale = 0.9f) + fadeOut(Motion.effects()),
        ) {
            SubToolbar(DrawTools, state) { t ->
                if (t != Tool.PEN) state.finishPen(close = false)
                state.tool = t
                state.lastDrawTool = t
            }
        }
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {
            Row(
                Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolButton(Tool.SELECT.icon(), Tool.SELECT.tooltip(), state.tool == Tool.SELECT, { state.tool = Tool.SELECT })
                if (expanded) ToolButton(Tool.HAND.icon(), Tool.HAND.tooltip(), state.tool == Tool.HAND, { state.tool = Tool.HAND })
                ToolButton(Tool.FRAME.icon(), Tool.FRAME.tooltip(), state.tool == Tool.FRAME, { state.tool = Tool.FRAME })
                val shapeTool = if (state.tool in ShapeTools) state.tool else state.lastShapeTool
                ToolButton(shapeTool.icon(), tr("Shapes", "Фигуры"), state.tool in ShapeTools, { state.tool = shapeTool })
                ToolButton(Tool.TEXT.icon(), Tool.TEXT.tooltip(), state.tool == Tool.TEXT, { state.tool = Tool.TEXT })
                val drawTool = if (state.tool in DrawTools) state.tool else state.lastDrawTool
                ToolButton(drawTool.icon(), tr("Draw", "Рисование"), state.tool in DrawTools, { state.tool = drawTool })
                VerticalDivider(Modifier.height(24.dp).padding(horizontal = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                ToolButton(MaketIcons.Image, tr("Place image", "Вставить изображение"), false, onInsertImage)
            }
        }
    }
}

/** Bar shown while drawing with the pen. */
@Composable
fun PenBar(state: EditorState, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 3.dp) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { state.penPoints = emptyList(); state.penHover = null }) {
                Icon(Icons.Outlined.Close, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Cancel", "Отмена"))
            }
            TextButton(onClick = { state.finishPen(close = true) }, enabled = state.penPoints.size >= 3) { Text(tr("Close shape", "Замкнуть")) }
            FilledTonalButton(onClick = { state.finishPen(close = false) }, enabled = state.penPoints.size >= 2) {
                Icon(Icons.Outlined.Done, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Done", "Готово"))
            }
        }
    }
}
