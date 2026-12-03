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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
    data object Shapes : ToolItem
    data object Draw : ToolItem
    data object Divider : ToolItem
    data object Image : ToolItem
}

private fun toolItems(expanded: Boolean): List<ToolItem> = listOfNotNull(
    ToolItem.T(Tool.SELECT),
    if (expanded) ToolItem.T(Tool.HAND) else null,
    ToolItem.T(Tool.FRAME),
    ToolItem.Shapes,
    ToolItem.T(Tool.TEXT),
    ToolItem.Draw,
    ToolItem.Divider,
    ToolItem.Image,
)

/** Small corner mark telling that a tool button holds a group of tools. */
@Composable
private fun GroupToolButton(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box {
        ToolButton(icon, label, selected, onClick)
        val tint by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, Motion.effects(), label = "mark")
        Canvas(Modifier.align(Alignment.BottomEnd).padding(end = 9.dp, bottom = 9.dp).size(6.dp)) {
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close()
            }
            drawPath(p, tint)
        }
    }
}

@Composable
private fun SubToolbar(tools: List<Tool>, state: EditorState, onPick: (Tool) -> Unit) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 4.dp) {
        Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            tools.forEach { t -> ToolButton(t.icon(), t.tooltip(), state.tool == t, { onPick(t) }, size = 44.dp) }
        }
    }
}

@Composable
private fun FadingRow(listState: androidx.compose.foundation.lazy.LazyListState, modifier: Modifier = Modifier, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    val fadeStart by animateFloatAsState(if (listState.canScrollBackward) 1f else 0f, Motion.effects(), label = "fs")
    val fadeEnd by animateFloatAsState(if (listState.canScrollForward) 1f else 0f, Motion.effects(), label = "fe")
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fadingEdges(fadeStart, fadeEnd),
        content = content,
    )
}

/** Fades the left/right edge of scrolling content instead of cutting it hard. */
fun Modifier.fadingEdges(start: Float, end: Float, width: Dp = 28.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val f = width.toPx()
        if (start > 0f) drawRect(
            Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 1f - start), Color.Black), startX = 0f, endX = f),
            size = Size(f, size.height), blendMode = BlendMode.DstIn,
        )
        if (end > 0f) drawRect(
            Brush.horizontalGradient(listOf(Color.Black, Color.Black.copy(alpha = 1f - end)), startX = size.width - f, endX = size.width),
            topLeft = Offset(size.width - f, 0f), size = Size(f, size.height), blendMode = BlendMode.DstIn,
        )
    }

/**
 * Bottom bar: an M3 Expressive floating toolbar with a FAB.
 * Nothing selected → tools and "+" (insert). Something selected → quick actions and "✓" (done).
 * Both states live in the same pill, so it cross-fades in place instead of jumping.
 */
@Composable
fun BottomBar(
    state: EditorState,
    expanded: Boolean,
    showSelection: Boolean,
    onInsertImage: () -> Unit,
    onInsert: () -> Unit,
    selectionMenu: @Composable (onDismiss: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val showShapes = !showSelection && state.tool in ShapeTools
        val showDraw = !showSelection && state.tool in DrawTools
        AnimatedVisibility(
            visible = showShapes,
            enter = fadeIn(Motion.effects()) + expandVertically(Motion.intSizeSmooth, expandFrom = Alignment.Bottom),
            exit = fadeOut(Motion.effects()) + shrinkVertically(Motion.intSizeSmooth, shrinkTowards = Alignment.Bottom),
        ) {
            SubToolbar(ShapeTools, state) { t -> state.tool = t; state.lastShapeTool = t }
        }
        AnimatedVisibility(
            visible = showDraw,
            enter = fadeIn(Motion.effects()) + expandVertically(Motion.intSizeSmooth, expandFrom = Alignment.Bottom),
            exit = fadeOut(Motion.effects()) + shrinkVertically(Motion.intSizeSmooth, shrinkTowards = Alignment.Bottom),
        ) {
            SubToolbar(DrawTools, state) { t ->
                if (t != Tool.PEN) state.finishPen(close = false)
                state.tool = t
                state.lastDrawTool = t
            }
        }
        BoxWithConstraints {
            val maxBar = maxWidth - 56.dp - 12.dp
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = CircleShape, color = colors.surfaceContainer, shadowElevation = 6.dp, modifier = Modifier.widthIn(max = maxBar)) {
                    AnimatedContent(
                        targetState = showSelection,
                        transitionSpec = { fadeIn(Motion.effects()).togetherWith(fadeOut(Motion.effects())).using(SizeTransform(clip = false) { _, _ -> Motion.intSizeSmooth }) },
                        label = "bar",
                    ) { sel ->
                        if (sel) SelectionActions(state, selectionMenu) else ToolsRow(state, expanded, onInsertImage)
                    }
                }
                val fabInteraction = remember { MutableInteractionSource() }
                FloatingActionButton(
                    onClick = {
                        Haptics.play(Haptic.CLICK)
                        if (showSelection) state.clearSelection() else onInsert()
                    },
                    containerColor = if (showSelection) colors.primary else colors.primaryContainer,
                    contentColor = if (showSelection) colors.onPrimary else colors.onPrimaryContainer,
                    interactionSource = fabInteraction,
                    modifier = Modifier.pressScale(fabInteraction, 0.9f),
                ) {
                    AnimatedContent(
                        targetState = showSelection,
                        transitionSpec = {
                            (fadeIn(Motion.effects()) + scaleIn(Motion.fastSpatial(), initialScale = 0.6f))
                                .togetherWith(fadeOut(Motion.effects()) + scaleOut(targetScale = 0.6f))
                        },
                        label = "fab",
                    ) { sel ->
                        if (sel) Icon(Icons.Outlined.Check, tr("Done", "Готово"))
                        else Icon(Icons.Outlined.Add, tr("Insert", "Добавить"))
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsRow(state: EditorState, expanded: Boolean, onInsertImage: () -> Unit) {
    val items = toolItems(expanded)
    val listState = rememberLazyListState()
    FadingRow(listState) {
        items(items.size) { i ->
            when (val item = items[i]) {
                is ToolItem.T -> ToolButton(item.tool.icon(), item.tool.tooltip(), state.tool == item.tool, {
                    state.finishPen(close = false)
                    state.tool = item.tool
                })
                ToolItem.Shapes -> {
                    val sel = state.tool in ShapeTools
                    val t = if (sel) state.tool else state.lastShapeTool
                    GroupToolButton(t.icon(), tr("Shapes", "Фигуры"), sel) { state.finishPen(close = false); state.tool = t }
                }
                ToolItem.Draw -> {
                    val sel = state.tool in DrawTools
                    val t = if (sel) state.tool else state.lastDrawTool
                    GroupToolButton(t.icon(), tr("Pen & pencil", "Перо и карандаш"), sel) { state.tool = t }
                }
                ToolItem.Divider -> VerticalDivider(Modifier.height(24.dp).padding(horizontal = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                ToolItem.Image -> ToolButton(MaketIcons.Image, tr("Place image", "Вставить изображение"), false, onInsertImage)
            }
        }
    }
}

/** Quick actions for the current selection; full properties open only when asked. */
@Composable
private fun SelectionActions(state: EditorState, selectionMenu: @Composable (onDismiss: () -> Unit) -> Unit) {
    val n = state.selectedNodes.firstOrNull()
    var menu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    FadingRow(listState) {
        item {
            val fill = n?.fills?.firstOrNull { it.visible }?.color ?: n?.strokes?.firstOrNull { it.visible }?.color
            val interaction = remember { MutableInteractionSource() }
            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = { PlainTooltip { Text(tr("Color", "Цвет")) } },
                state = rememberTooltipState(),
            ) {
                Box(
                    Modifier.size(48.dp).pressScale(interaction, 0.86f).clip(CircleShape)
                        .clickable(interactionSource = interaction, indication = ripple()) {
                            state.openDock(if (n?.fills?.isNotEmpty() == true || n?.type == app.maket.model.NodeType.TEXT) Section.FILL else Section.STROKE)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (fill != null) ColorDot(fill.toColor(), 26.dp) else Icon(MaketIcons.Fill, null, Modifier.size(24.dp))
                }
            }
        }
        item { ToolButton(Icons.Outlined.Tune, tr("Properties", "Свойства"), false, { state.openDock() }) }
        item { ToolButton(Icons.Outlined.ContentCopy, tr("Duplicate", "Дублировать"), false, { state.duplicate() }) }
        item { ToolButton(Icons.Outlined.Delete, tr("Delete", "Удалить"), false, { state.deleteSelection() }) }
        item { ToolButton(Icons.Outlined.SelectAll, tr("Select several", "Выбрать несколько"), state.multiSelect, { state.multiSelect = !state.multiSelect }) }
        item {
            Box {
                ToolButton(Icons.Outlined.MoreHoriz, tr("More actions", "Ещё действия"), false, { menu = true })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, shape = MaterialTheme.shapes.large) {
                    selectionMenu { menu = false }
                }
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
