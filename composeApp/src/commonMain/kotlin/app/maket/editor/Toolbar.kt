package app.maket.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowRightAlt
import androidx.compose.material.icons.outlined.ChangeHistory
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.maket.ui.components.TipIconButton
import app.maket.ui.components.TipToggleButton

fun Tool.icon(): ImageVector = when (this) {
    Tool.SELECT -> Icons.Outlined.NearMe
    Tool.HAND -> Icons.Outlined.PanTool
    Tool.FRAME -> Icons.Outlined.Tag
    Tool.RECT -> Icons.Outlined.CheckBoxOutlineBlank
    Tool.ELLIPSE -> Icons.Outlined.RadioButtonUnchecked
    Tool.LINE -> Icons.Outlined.HorizontalRule
    Tool.ARROW -> Icons.AutoMirrored.Outlined.ArrowRightAlt
    Tool.POLYGON -> Icons.Outlined.ChangeHistory
    Tool.STAR -> Icons.Outlined.StarBorder
    Tool.TEXT -> Icons.Outlined.Title
    Tool.PEN -> Icons.Outlined.Timeline
    Tool.PENCIL -> Icons.Outlined.Gesture
}

fun Tool.tooltip(): String = if (shortcut.isEmpty()) label else "$label ($shortcut)"

fun Tool.hint(): String = when (this) {
    Tool.SELECT -> "Нажмите, чтобы выбрать. Тяните, чтобы переместить."
    Tool.HAND -> "Тяните, чтобы двигать холст"
    Tool.FRAME -> "Протяните, чтобы нарисовать фрейм (экран)"
    Tool.RECT, Tool.ELLIPSE, Tool.POLYGON, Tool.STAR -> "Протяните, чтобы нарисовать. Нажатие — фигура 100×100"
    Tool.LINE, Tool.ARROW -> "Протяните от начала до конца"
    Tool.TEXT -> "Нажмите, где должен быть текст"
    Tool.PEN -> "Ставьте точки нажатиями. Нажмите на первую точку, чтобы замкнуть"
    Tool.PENCIL -> "Рисуйте пальцем или мышью"
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        IconToggleButton(
            checked = selected,
            onCheckedChange = { onClick() },
            modifier = Modifier.size(44.dp),
            colors = IconButtonDefaults.iconToggleButtonColors(
                checkedContainerColor = MaterialTheme.colorScheme.primary,
                checkedContentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(icon, contentDescription = label)
        }
    }
}

/** M3 Expressive style floating toolbar with drawing tools. */
@Composable
fun FloatingToolbar(state: EditorState, expanded: Boolean, onInsertImage: () -> Unit, modifier: Modifier = Modifier) {
    var shapesOpen by remember { mutableStateOf(false) }
    var drawOpen by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 3.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolButton(Tool.SELECT.icon(), Tool.SELECT.tooltip(), state.tool == Tool.SELECT, { state.tool = Tool.SELECT })
            if (expanded) ToolButton(Tool.HAND.icon(), Tool.HAND.tooltip(), state.tool == Tool.HAND, { state.tool = Tool.HAND })
            ToolButton(Tool.FRAME.icon(), Tool.FRAME.tooltip(), state.tool == Tool.FRAME, { state.tool = Tool.FRAME })
            Box {
                val shapeSelected = state.tool in ShapeTools
                val current = if (shapeSelected) state.tool else state.lastShapeTool
                ToolButton(
                    current.icon(),
                    current.tooltip() + " · ещё фигуры",
                    shapeSelected,
                    onClick = { if (shapeSelected) shapesOpen = true else state.tool = current },
                )
                DropdownMenu(expanded = shapesOpen, onDismissRequest = { shapesOpen = false }) {
                    ShapeTools.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t.label) },
                            leadingIcon = { Icon(t.icon(), null) },
                            trailingIcon = { if (t.shortcut.isNotEmpty()) Text(t.shortcut, style = MaterialTheme.typography.labelMedium) },
                            onClick = {
                                shapesOpen = false
                                state.tool = t
                                state.lastShapeTool = t
                            },
                        )
                    }
                }
            }
            ToolButton(Tool.TEXT.icon(), Tool.TEXT.tooltip(), state.tool == Tool.TEXT, { state.tool = Tool.TEXT })
            Box {
                val drawSelected = state.tool in DrawTools
                val current = if (drawSelected) state.tool else state.lastDrawTool
                ToolButton(
                    current.icon(),
                    current.tooltip() + " · ещё",
                    drawSelected,
                    onClick = { if (drawSelected) drawOpen = true else state.tool = current },
                )
                DropdownMenu(expanded = drawOpen, onDismissRequest = { drawOpen = false }) {
                    DrawTools.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t.label) },
                            leadingIcon = { Icon(t.icon(), null) },
                            trailingIcon = { Text(t.shortcut, style = MaterialTheme.typography.labelMedium) },
                            onClick = {
                                drawOpen = false
                                state.finishPen(close = false)
                                state.tool = t
                                state.lastDrawTool = t
                            },
                        )
                    }
                }
            }
            VerticalDivider(Modifier.height(24.dp).padding(horizontal = 2.dp))
            ToolButton(Icons.Outlined.Image, "Изображение", false, onInsertImage)
        }
    }
}

/** Contextual bar for the current selection on phones. */
@Composable
fun SelectionBar(
    state: EditorState,
    onProperties: () -> Unit,
    onLayers: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 2.dp,
    ) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = onProperties) {
                Icon(Icons.Outlined.Tune, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Свойства")
            }
            TipToggleButton(Icons.Outlined.SelectAll, "Выбор нескольких", state.multiSelect, { state.multiSelect = it }, size = 44.dp)
            TipIconButton(Icons.Outlined.ContentCopy, "Дублировать", { state.duplicate() })
            TipIconButton(Icons.Outlined.Delete, "Удалить", { state.deleteSelection() })
            TipIconButton(Icons.Outlined.MoreHoriz, "Ещё", onMore)
        }
    }
}

/** Bar shown while drawing with the pen. */
@Composable
fun PenBar(state: EditorState, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 2.dp) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { state.penPoints = emptyList(); state.penHover = null }) {
                Icon(Icons.Outlined.Close, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Отмена")
            }
            TextButton(onClick = { state.finishPen(close = true) }, enabled = state.penPoints.size >= 3) { Text("Замкнуть") }
            FilledTonalButton(onClick = { state.finishPen(close = false) }, enabled = state.penPoints.size >= 2) {
                Icon(Icons.Outlined.Done, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Готово")
            }
        }
    }
}

/** Compact multi-select toggle shown on touch screens. */
@Composable
fun MultiSelectChip(state: EditorState, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = CircleShape, color = if (state.multiSelect) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 2.dp) {
        TextButton(onClick = { state.multiSelect = !state.multiSelect }) {
            Icon(Icons.Outlined.SelectAll, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (state.multiSelect) "Несколько: вкл" else "Несколько")
        }
    }
}
