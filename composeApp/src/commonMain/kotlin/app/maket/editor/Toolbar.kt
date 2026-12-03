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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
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
    Tool.FRAME -> tr("Drag to draw a frame (a screen)", "Протяните — фрейм (экран)")
    Tool.RECT, Tool.ELLIPSE, Tool.POLYGON, Tool.STAR -> tr("Drag to draw · tap for 100×100", "Протяните — фигура, нажатие — 100×100")
    Tool.LINE, Tool.ARROW -> tr("Drag from start to end", "Протяните от начала до конца")
    Tool.TEXT -> tr("Tap where the text should go", "Нажмите, где должен быть текст")
    Tool.PEN -> tr("Tap to add points, tap the first to close", "Ставьте точки, первая — замкнуть")
    Tool.PENCIL -> tr("Draw freely with your finger", "Рисуйте пальцем")
}

/** Round M3 tool button. The selected tool gets a filled circle that pops in with a spring. */
@Composable
fun ToolButton(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit, size: Dp = 48.dp) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val indicator by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 700f), label = "ind")
    val fg by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, Motion.effects(), label = "fg")
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        Box(
            Modifier
                .size(size)
                .pressScale(interaction, 0.86f)
                .clip(CircleShape)
                .clickable(interactionSource = interaction, indication = ripple(bounded = true), onClick = {
                    Haptics.play(Haptic.TICK)
                    onClick()
                }),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = 0.4f + 0.6f * indicator
                        scaleY = 0.4f + 0.6f * indicator
                        alpha = indicator.coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(colors.primary)
            )
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(24.dp))
        }
    }
}

private sealed interface ToolItem {
    data class T(val tool: Tool) : ToolItem
    data object Divider : ToolItem
    data object Image : ToolItem
}

private val ToolItems: List<ToolItem> = listOf(
    ToolItem.T(Tool.SELECT), ToolItem.T(Tool.HAND), ToolItem.T(Tool.FRAME), ToolItem.Divider,
    ToolItem.T(Tool.RECT), ToolItem.T(Tool.ELLIPSE), ToolItem.T(Tool.LINE), ToolItem.T(Tool.ARROW),
    ToolItem.T(Tool.POLYGON), ToolItem.T(Tool.STAR), ToolItem.Divider,
    ToolItem.T(Tool.TEXT), ToolItem.T(Tool.PEN), ToolItem.T(Tool.PENCIL), ToolItem.Divider, ToolItem.Image,
)

/**
 * M3 Expressive floating toolbar with every tool in one swipeable row, plus a FAB for the insert panel.
 * The row fades at the edges when there is more to scroll.
 */
@Composable
fun FloatingToolbar(state: EditorState, expanded: Boolean, onInsertImage: () -> Unit, onInsert: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    // Keep the active tool in view when it changes from a shortcut or the insert panel
    LaunchedEffect(state.tool) {
        val idx = ToolItems.indexOfFirst { it is ToolItem.T && it.tool == state.tool }
        val visible = listState.layoutInfo.visibleItemsInfo
        if (idx >= 0 && visible.isNotEmpty() && (idx <= visible.first().index || idx >= visible.last().index)) {
            listState.animateScrollToItem((idx - 2).coerceAtLeast(0))
        }
    }
    BoxWithConstraints(modifier) {
        val fabSpace = 56.dp + 12.dp
        val maxBar = maxWidth - fabSpace
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = colors.surfaceContainer, shadowElevation = 6.dp, modifier = Modifier.widthIn(max = maxBar)) {
                val fadeStart by animateFloatAsState(if (listState.canScrollBackward) 1f else 0f, Motion.effects(), label = "fs")
                val fadeEnd by animateFloatAsState(if (listState.canScrollForward) 1f else 0f, Motion.effects(), label = "fe")
                LazyRow(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val f = 28.dp.toPx()
                            if (fadeStart > 0f) drawRect(
                                Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 1f - fadeStart), Color.Black), startX = 0f, endX = f),
                                size = Size(f, size.height), blendMode = BlendMode.DstIn,
                            )
                            if (fadeEnd > 0f) drawRect(
                                Brush.horizontalGradient(listOf(Color.Black, Color.Black.copy(alpha = 1f - fadeEnd)), startX = size.width - f, endX = size.width),
                                topLeft = Offset(size.width - f, 0f), size = Size(f, size.height), blendMode = BlendMode.DstIn,
                            )
                        },
                ) {
                    items(ToolItems.size) { i ->
                        when (val item = ToolItems[i]) {
                            is ToolItem.T -> ToolButton(item.tool.icon(), item.tool.tooltip(), state.tool == item.tool, {
                                if (item.tool != Tool.PEN) state.finishPen(close = false)
                                state.tool = item.tool
                                if (item.tool in ShapeTools) state.lastShapeTool = item.tool
                                if (item.tool in DrawTools) state.lastDrawTool = item.tool
                            })
                            ToolItem.Divider -> VerticalDivider(Modifier.height(24.dp).padding(horizontal = 6.dp), color = colors.outlineVariant)
                            ToolItem.Image -> ToolButton(MaketIcons.Image, tr("Place image", "Вставить изображение"), false, onInsertImage)
                        }
                    }
                }
            }
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = { Haptics.play(Haptic.CLICK); onInsert() },
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
                interactionSource = fabInteraction,
                modifier = Modifier.pressScale(fabInteraction, 0.9f),
            ) {
                Icon(Icons.Outlined.Add, tr("Insert", "Добавить"))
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
