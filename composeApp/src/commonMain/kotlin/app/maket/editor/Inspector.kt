package app.maket.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AlignHorizontalLeft
import androidx.compose.material.icons.automirrored.outlined.AlignHorizontalRight
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AlignHorizontalCenter
import androidx.compose.material.icons.outlined.AlignVerticalBottom
import androidx.compose.material.icons.outlined.AlignVerticalCenter
import androidx.compose.material.icons.outlined.AlignVerticalTop
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.maket.model.AutoLayout
import app.maket.model.Fill
import app.maket.model.FontKind
import app.maket.model.FramePresets
import app.maket.model.LayoutAlign
import app.maket.model.LayoutDirection
import app.maket.model.Node
import app.maket.model.normalizedPath
import app.maket.model.NodeType
import app.maket.model.PresetGroup
import app.maket.model.Shadow
import app.maket.model.StrokeStyle
import app.maket.model.TextAlignment
import app.maket.model.ZOrder
import app.maket.model.ancestors
import app.maket.model.displayName
import app.maket.model.title
import app.maket.platform.exportFile
import app.maket.platform.ioDispatcher
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import app.maket.ui.Motion
import app.maket.ui.components.ColorSwatch
import app.maket.ui.components.ConnectedActions
import app.maket.ui.components.GroupLabel
import app.maket.model.FillType
import app.maket.model.GradientStop
import app.maket.model.ImageScale
import androidx.compose.ui.input.pointer.pointerInput
import app.maket.ui.components.NumberField
import app.maket.ui.components.TipIconButton
import app.maket.ui.components.TipToggleButton
import app.maket.ui.icons.MaketIcons
import app.maket.ui.pressScale
import app.maket.ui.tr
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ======================================================================= sections

enum class Section { TEXT, IMAGE, VECTOR, SHAPE, FILL, STROKE, LAYOUT, CORNERS, OPACITY, EFFECTS, AUTO_LAYOUT, ARRANGE, EXPORT }

fun sectionsFor(sel: List<Node>): List<Section> {
    val n = sel.firstOrNull() ?: return emptyList()
    val out = mutableListOf<Section>()
    if (n.type == NodeType.TEXT) out += Section.TEXT
    if (n.type == NodeType.IMAGE) out += Section.IMAGE
    if (n.type == NodeType.POLYGON || n.type == NodeType.STAR) out += Section.SHAPE
    if (n.type != NodeType.GROUP && n.type != NodeType.IMAGE) out += Section.FILL
    if (n.type != NodeType.GROUP) out += Section.STROKE
    if ((n.type == NodeType.PATH || n.type == NodeType.LINE) && n.segs.isEmpty()) out += Section.VECTOR
    out += Section.LAYOUT
    val roundable = n.type == NodeType.RECT || n.type == NodeType.FRAME || n.type == NodeType.IMAGE ||
        n.type == NodeType.POLYGON || n.type == NodeType.STAR || n.type == NodeType.PATH
    if (roundable) out += Section.CORNERS
    out += Section.OPACITY
    if (n.type != NodeType.GROUP) out += Section.EFFECTS
    out += Section.AUTO_LAYOUT
    out += Section.ARRANGE
    out += Section.EXPORT
    return out
}

fun Section.title(n: Node?): String = when (this) {
    Section.TEXT -> tr("Text", "Текст")
    Section.IMAGE -> tr("Image", "Изображение")
    Section.VECTOR -> tr("Points", "Точки")
    Section.SHAPE -> tr("Shape", "Форма")
    Section.FILL -> if (n?.type == NodeType.TEXT) tr("Color", "Цвет") else tr("Fill", "Заливка")
    Section.STROKE -> tr("Stroke", "Обводка")
    Section.LAYOUT -> tr("Size", "Размер")
    Section.CORNERS -> tr("Corners", "Углы")
    Section.OPACITY -> tr("Opacity", "Прозрачность")
    Section.EFFECTS -> tr("Shadow", "Тень")
    Section.AUTO_LAYOUT -> tr("Auto layout", "Автолэйаут")
    Section.ARRANGE -> tr("Arrange", "Порядок")
    Section.EXPORT -> tr("Export", "Экспорт")
}

fun Section.icon(): ImageVector = when (this) {
    Section.TEXT -> MaketIcons.Text
    Section.IMAGE -> MaketIcons.Image
    Section.VECTOR -> MaketIcons.Vector
    Section.SHAPE -> MaketIcons.Star
    Section.FILL -> MaketIcons.Fill
    Section.STROKE -> MaketIcons.Stroke
    Section.LAYOUT -> MaketIcons.Size
    Section.CORNERS -> MaketIcons.Corner
    Section.OPACITY -> MaketIcons.Opacity
    Section.EFFECTS -> MaketIcons.Effects
    Section.AUTO_LAYOUT -> MaketIcons.AutoLayout
    Section.ARRANGE -> MaketIcons.Arrange
    Section.EXPORT -> MaketIcons.Export
}

sealed interface ColorTarget {
    data class FillAt(val index: Int) : ColorTarget
    data class StrokeAt(val index: Int) : ColorTarget
    data class StopAt(val fill: Int, val stop: Int) : ColorTarget
    data object ShadowColor : ColorTarget
    data object PageBackground : ColorTarget
}

// ======================================================================= phone dock

/**
 * Figma-mobile style property dock: header with the selection, a row of property tabs,
 * and the editor of the chosen property right below — no hidden menus.
 */
@Composable
fun PropertyDock(state: EditorState, modifier: Modifier = Modifier) {
    val sel = state.selectedNodes
    val n = sel.firstOrNull() ?: return
    val sections = sectionsFor(sel)
    var colorTarget by remember { mutableStateOf<ColorTarget?>(null) }
    val active = state.dockSection?.takeIf { it in sections } ?: sections.first()
    val colors = MaterialTheme.colorScheme
    // Pull-down to dismiss: the sheet follows the finger and closes past a threshold
    var dragY by remember { mutableStateOf(0f) }
    val settle = remember { androidx.compose.animation.core.Animatable(0f) }
    val dragScope = rememberCoroutineScope()
    val dismissPx = with(androidx.compose.ui.platform.LocalDensity.current) { 72.dp.toPx() }
    val dragState = rememberDraggableState { d -> dragY = (dragY + d).coerceAtLeast(0f) }
    val dragMod = Modifier.draggable(
        dragState,
        Orientation.Vertical,
        onDragStarted = { settle.snapTo(0f) },
        onDragStopped = { v ->
            if (dragY > dismissPx || v > 900f) {
                Haptics.play(Haptic.CLICK)
                state.dockOpen = false
            } else {
                val from = dragY
                dragScope.launch {
                    settle.snapTo(from)
                    settle.animateTo(0f, Motion.smooth()) { dragY = value }
                }
            }
        },
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .graphicsLayer { translationY = dragY; alpha = 1f - (dragY / (dismissPx * 4f)).coerceIn(0f, 0.4f) },
        shape = RoundedCornerShape(32.dp),
        color = colors.surfaceContainerLow,
        shadowElevation = 8.dp,
    ) {
        Column {
            // Drag handle — tap or swipe to collapse / expand
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .then(dragMod)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { state.dockOpen = false },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(32.dp, 4.dp).clip(CircleShape).background(colors.onSurfaceVariant.copy(alpha = 0.4f)))
            }
            // Header
            Row(Modifier.fillMaxWidth().then(dragMod).padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(colors.secondaryContainer), contentAlignment = Alignment.Center) {
                    Icon(if (sel.size > 1) MaketIcons.Group else n.icon(), null, Modifier.size(20.dp), tint = colors.onSecondaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (sel.size == 1) n.name else tr("${sel.size} layers", "Слоёв: ${sel.size}"),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val b = state.selectionBounds
                    Text(
                        (if (sel.size == 1) n.type.displayName() else tr("Mixed", "Разные")) +
                            (b?.let { " · ${fmt(if (sel.size == 1) n.w else it.width)} × ${fmt(if (sel.size == 1) n.h else it.height)}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                TipIconButton(Icons.Outlined.ContentCopy, tr("Duplicate", "Дублировать"), { state.duplicate() })
                TipIconButton(Icons.Outlined.Delete, tr("Delete", "Удалить"), { state.deleteSelection() })
                TipIconButton(Icons.Outlined.KeyboardArrowDown, tr("Hide properties", "Скрыть свойства"), { state.dockOpen = false })
            }
            Spacer(Modifier.height(8.dp))
            // Property tabs
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(sections, key = { it.name }) { sec ->
                    PropertyTab(
                        section = sec,
                        node = n,
                        selected = sec == active,
                        onClick = {
                            Haptics.play(Haptic.TICK)
                            state.dockSection = sec
                        },
                    )
                }
            }
            run {
                AnimatedContent(
                    targetState = active,
                    transitionSpec = {
                        val dir = if (sections.indexOf(targetState) >= sections.indexOf(initialState)) 1 else -1
                        (slideInHorizontally(Motion.intOffsetSmooth) { it / 8 * dir } + fadeIn(Motion.effects()))
                            .togetherWith(slideOutHorizontally(Motion.intOffsetSmooth) { -it / 8 * dir } + fadeOut(Motion.effects()))
                            .using(SizeTransform(clip = true) { _, _ -> Motion.intSizeSmooth })
                    },
                    label = "dock",
                ) { sec ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SectionBody(sec, state, compact = true) { colorTarget = it }
                    }
                }
            }
        }
    }
    ColorPickerFor(state, colorTarget, compact = true) { colorTarget = null }
}

@Composable
private fun PropertyTab(section: Section, node: Node, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (selected) colors.secondaryContainer else colors.surfaceContainerHigh, Motion.effects(), label = "tabBg")
    val fg by animateColorAsState(if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant, Motion.effects(), label = "tabFg")
    Row(
        Modifier
            .pressScale(interaction, 0.94f)
            .height(40.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val swatch = when (section) {
            Section.FILL -> node.fills.firstOrNull { it.visible }?.color
            Section.STROKE -> node.strokes.firstOrNull { it.visible }?.color
            else -> null
        }
        if (swatch != null) {
            ColorDot(swatch.toColor(), 18.dp)
        } else {
            Icon(section.icon(), null, Modifier.size(18.dp), tint = fg)
        }
        Spacer(Modifier.width(8.dp))
        Text(section.title(node), style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
    }
}

@Composable
fun ColorDot(color: Color, size: Dp, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    Canvas(modifier.size(size).clip(CircleShape)) {
        if (color.alpha < 1f) {
            val c = this.size.width / 4f
            for (i in 0 until 4) for (j in 0 until 4) {
                drawRect(if ((i + j) % 2 == 0) Color.White else Color(0xFFD9D9D9), androidx.compose.ui.geometry.Offset(i * c, j * c), androidx.compose.ui.geometry.Size(c, c))
            }
        }
        drawCircle(color)
        drawCircle(outline, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
    }
}

// ======================================================================= desktop panel

@Composable
fun DesignPanel(state: EditorState, compact: Boolean, modifier: Modifier = Modifier) {
    var colorTarget by remember { mutableStateOf<ColorTarget?>(null) }
    val sel = state.selectedNodes
    val n = sel.firstOrNull()
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        if (n == null) {
            PageSection(state) { colorTarget = it }
        } else {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (sel.size == 1) n.name else tr("${sel.size} layers", "Слоёв: ${sel.size}"), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (sel.size == 1) n.type.displayName() else tr("Mixed", "Разные"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val hidden = sel.all { !it.visible }
                TipIconButton(if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, if (hidden) tr("Show", "Показать") else tr("Hide", "Скрыть"), { state.toggleVisible() })
                val locked = sel.all { it.locked }
                TipIconButton(if (locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, if (locked) tr("Unlock", "Разблокировать") else tr("Lock", "Заблокировать"), { state.toggleLocked() })
            }
            sectionsFor(sel).forEach { sec ->
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(sec.icon(), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Text(sec.title(n), style = MaterialTheme.typography.titleSmall)
                }
                Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionBody(sec, state, compact = compact) { colorTarget = it }
                }
            }
        }
    }
    ColorPickerFor(state, colorTarget, compact) { colorTarget = null }
}

// ======================================================================= shared section bodies

private val H = 16.dp

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = H))
}

@Composable
private fun FieldRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = H),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = H, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = { Haptics.play(Haptic.TICK); onChange(it) })
    }
}

@Composable
private fun ChipRow(options: List<Pair<Float, String>>, value: Float, onPick: (Float) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = H),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (v, label) ->
            FilterChip(selected = kotlin.math.abs(value - v) < 0.5f, onClick = { Haptics.play(Haptic.TICK); onPick(v) }, label = { Text(label) })
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    suffix: String = "",
    fieldRange: ClosedFloatingPointRange<Float> = range,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = H)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            NumberField("", value, onChange, Modifier.width(96.dp), min = fieldRange.start, max = fieldRange.endInclusive, suffix = suffix)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = { onChange(it.roundToInt().toFloat()) }, valueRange = range)
    }
}

@Composable
private fun <T> ChipRow(options: List<Pair<T, String>>, selected: T?, onPick: (T) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = H), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { (v, label) ->
            FilterChip(
                selected = v == selected,
                onClick = { Haptics.play(Haptic.TICK); onPick(v) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(),
            )
        }
    }
}

@Composable
fun SectionBody(section: Section, state: EditorState, compact: Boolean, onPickColor: (ColorTarget) -> Unit) {
    val sel = state.selectedNodes
    val n = sel.firstOrNull() ?: return
    when (section) {
        Section.TEXT -> TextBody(state, n)
        Section.IMAGE -> ImageBody(state, n)
        Section.VECTOR -> VectorBody(state, n)
        Section.SHAPE -> ShapeBody(state, n)
        Section.FILL -> FillBody(state, n, onPickColor)
        Section.STROKE -> StrokeBody(state, n, onPickColor)
        Section.LAYOUT -> LayoutBody(state, n, sel.size)
        Section.CORNERS -> CornersBody(state, n)
        Section.OPACITY -> {
            SliderRow(tr("Layer opacity", "Непрозрачность слоя"), (n.opacity * 100f).roundToInt().toFloat(), 0f..100f, "%") { v ->
                state.updateSelected("opacity") { it.copy(opacity = v / 100f) }
            }
            ChipRow(listOf(25, 50, 75, 100).map { it to "$it%" }, (n.opacity * 100).roundToInt()) { v ->
                state.updateSelected { it.copy(opacity = v / 100f) }
            }
        }
        Section.EFFECTS -> EffectsBody(state, n, onPickColor)
        Section.AUTO_LAYOUT -> AutoLayoutBody(state, n, sel.size)
        Section.ARRANGE -> ArrangeBody(state, sel.size)
        Section.EXPORT -> ExportBody(state)
    }
}

// ---------------------------------------------------------------- color

private fun withAlpha(c: Long, alphaPercent: Float): Long {
    val a = (alphaPercent / 100f * 255f).roundToInt().coerceIn(0, 255).toLong()
    return (c and 0x00FFFFFF) or (a shl 24)
}

private fun alphaPercent(c: Long): Float = (((c shr 24) and 0xFF) / 255f * 100f).roundToInt().toFloat()

@Composable
private fun documentColors(state: EditorState): List<Long> = remember(state.document.pages) {
    state.document.pages.flatMap { p -> p.nodes.flatMap { nn -> nn.fills.map { it.color } + nn.strokes.map { it.color } } }
        .map { it or 0xFF000000 }
        .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(10)
}

/** One-tap color strip: custom picker, colors already used in the file, then the palette. */
@Composable
private fun SwatchStrip(state: EditorState, current: Long?, onPick: (Long) -> Unit, onCustom: () -> Unit) {
    val docColors = documentColors(state)
    val all = (docColors + PaletteColors).distinct()
    val cur = current?.let { it or 0xFF000000 }
    LazyRow(contentPadding = PaddingValues(horizontal = H), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        item {
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .pressScale(interaction)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brush.sweepGradient(listOf(0f, 60f, 120f, 180f, 240f, 300f, 359f).map { Color.hsv(it, 0.55f, 1f) }))
                    .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onCustom),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, tr("Custom color", "Свой цвет"), Modifier.size(18.dp))
                }
            }
        }
        items(all) { c ->
            val selected = c == cur
            val interaction = remember { MutableInteractionSource() }
            val ring by animateFloatAsState(if (selected) 1f else 0f, Motion.fastSpatial(), label = "ring")
            Box(
                Modifier
                    .pressScale(interaction)
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = ring), CircleShape)
                    .clickable(interactionSource = interaction, indication = null) {
                        Haptics.play(Haptic.TICK)
                        onPick(c)
                    },
                contentAlignment = Alignment.Center,
            ) {
                ColorDot(c.toColor(), 40.dp - 10.dp * ring)
            }
        }
    }
}

/** Figma-style paint field: the swatch sits inside the field, tap it for the full picker, type a hex next to it. */
@Composable
private fun HexField(color: Long, onColor: (Long) -> Unit, onSwatch: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    var text by remember(color) { mutableStateOf(color.toColor().toHex()) }
    Surface(color = colors.surfaceContainerHighest, shape = MaterialTheme.shapes.medium, modifier = modifier.height(44.dp)) {
        Row(Modifier.padding(start = 8.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp).clip(MaterialTheme.shapes.small).clickable(onClick = onSwatch)) {
                ColorSwatch(color.toColor(), size = 28.dp)
            }
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = text,
                onValueChange = { t ->
                    text = t.removePrefix("#").take(6).uppercase()
                    parseHex(t, 1f)?.let { c -> onColor((c.toArgbLong() and 0x00FFFFFF) or (color and 0xFF000000)) }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {}),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PaintEditor(
    state: EditorState,
    color: Long,
    visible: Boolean,
    keyPrefix: String,
    onColor: (Long, String) -> Unit,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
    onCustom: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = H, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HexField(color, { onColor(it, "$keyPrefix-hex") }, onCustom, Modifier.weight(1f))
        NumberField("", alphaPercent(color), { a -> onColor(withAlpha(color, a), "$keyPrefix-alpha") }, Modifier.width(72.dp), min = 0f, max = 100f, suffix = "%")
        IconButton(onClick = onToggle, modifier = Modifier.size(36.dp)) {
            Icon(if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, if (visible) tr("Hide", "Скрыть") else tr("Show", "Показать"), Modifier.size(20.dp))
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.Close, tr("Remove", "Убрать"), Modifier.size(20.dp))
        }
    }
    SwatchStrip(state, color, onPick = { c -> onColor((c and 0x00FFFFFF) or (color and 0xFF000000).let { if (it == 0L) 0xFF000000 else it }, "$keyPrefix-swatch") }, onCustom = onCustom)
}

@Composable
private fun AddButton(label: String, onClick: () -> Unit) {
    Row(Modifier.padding(horizontal = H)) {
        FilledTonalButton(onClick = { Haptics.play(Haptic.CLICK); onClick() }) {
            Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label)
        }
    }
}

@Composable
private fun FillBody(state: EditorState, n: Node, pick: (ColorTarget) -> Unit) {
    val isOpen = n.type == NodeType.LINE || (n.type == NodeType.PATH && !n.closed)
    if (isOpen) {
        Hint(tr("Lines and open paths have no fill. Use Stroke to color them.", "У линий и открытых контуров нет заливки — цвет задаётся в «Обводке»."))
        return
    }
    if (n.fills.isEmpty()) {
        Hint(tr("This layer has no fill.", "У этого слоя нет заливки."))
        AddButton(tr("Add fill", "Добавить заливку")) {
            state.updateSelected { it.copy(fills = listOf(Fill(if (it.type == NodeType.TEXT) 0xFF1D1B20 else 0xFFD9D9D9))) }
        }
        return
    }
    n.fills.forEachIndexed { i, f ->
        fun updFill(key: String?, g: (Fill) -> Fill) {
            val upd: (Node) -> Node = { nn -> nn.copy(fills = nn.fills.mapIndexed { j, ff -> if (j == i) g(ff) else ff }) }
            if (key != null) state.updateSelected(key, upd) else state.updateSelected(f = upd)
        }
        FieldRow {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val opts = listOf(FillType.SOLID to tr("Solid", "Цвет"), FillType.LINEAR to tr("Linear", "Линейный"), FillType.RADIAL to tr("Radial", "Радиальный"))
                opts.forEachIndexed { k, (t, label) ->
                    SegmentedButton(
                        selected = f.type == t,
                        onClick = {
                            updFill(null) { ff ->
                                val stops = ff.stops.ifEmpty { listOf(GradientStop(0f, ff.color or 0xFF000000), GradientStop(1f, 0xFFD0BCFF)) }
                                ff.copy(type = t, stops = stops)
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(k, opts.size),
                        icon = {},
                    ) { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
        if (f.type == FillType.SOLID) {
            PaintEditor(
                state, f.color, f.visible, "fill$i",
                onColor = { c, key -> updFill(key) { it.copy(color = c) } },
                onToggle = { updFill(null) { it.copy(visible = !it.visible) } },
                onRemove = { state.updateSelected { nn -> nn.copy(fills = nn.fills.filterIndexed { j, _ -> j != i }) } },
                onCustom = { pick(ColorTarget.FillAt(i)) },
            )
        } else {
            GradientEditor(state, f, "fill$i", onCustom = { stop -> pick(ColorTarget.StopAt(i, stop)) }) { key, g -> updFill(key, g) }
        }
    }
    if (n.type != NodeType.TEXT && n.type != NodeType.IMAGE) {
        Row(Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = { state.updateSelected { it.copy(fills = it.fills + Fill(0x33000000)) } }) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Add another fill", "Ещё заливка"))
            }
        }
    }
}

@Composable
private fun StrokeBody(state: EditorState, n: Node, pick: (ColorTarget) -> Unit) {
    if (n.strokes.isEmpty()) {
        Hint(tr("Add an outline around the layer.", "Добавьте контур вокруг слоя."))
        AddButton(tr("Add stroke", "Добавить обводку")) { state.updateSelected { it.copy(strokes = listOf(StrokeStyle(0xFF1D1B20, 1f))) } }
        return
    }
    n.strokes.forEachIndexed { i, s ->
        PaintEditor(
            state, s.color, s.visible, "stroke$i",
            onColor = { c, key -> state.updateSelected(key) { nn -> nn.copy(strokes = nn.strokes.mapIndexed { j, ss -> if (j == i) ss.copy(color = c) else ss }) } },
            onToggle = { state.updateSelected { nn -> nn.copy(strokes = nn.strokes.mapIndexed { j, ss -> if (j == i) ss.copy(visible = !ss.visible) else ss }) } },
            onRemove = { state.updateSelected { nn -> nn.copy(strokes = nn.strokes.filterIndexed { j, _ -> j != i }) } },
            onCustom = { pick(ColorTarget.StrokeAt(i)) },
        )
        SliderRow(tr("Weight", "Толщина"), s.width, 0f..48f, fieldRange = 0f..2000f) { v ->
            state.updateSelected("stroke-width$i") { nn -> nn.copy(strokes = nn.strokes.mapIndexed { j, ss -> if (j == i) ss.copy(width = v) else ss }) }
        }
    }
    if (n.type == NodeType.LINE) SwitchRow(tr("Arrow at the end", "Стрелка на конце"), n.arrowEnd) { v -> state.updateSelected { it.copy(arrowEnd = v) } }
}

/** Gradient editor: preview bar with draggable stops, color of the selected stop, angle. */
@Composable
private fun GradientEditor(state: EditorState, f: Fill, key: String, onCustom: (Int) -> Unit, update: (String?, (Fill) -> Fill) -> Unit) {
    var selected by remember { mutableStateOf(0) }
    val stops = f.stops.ifEmpty { listOf(GradientStop(0f, f.color), GradientStop(1f, 0xFFD0BCFF)) }
    val sel = selected.coerceIn(0, stops.lastIndex)
    val colors = MaterialTheme.colorScheme
    val current by androidx.compose.runtime.rememberUpdatedState(stops)
    Box(Modifier.fillMaxWidth().padding(horizontal = H).height(56.dp)) {
        Canvas(
            Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp, horizontal = 14.dp)
                .clip(MaterialTheme.shapes.medium)
        ) {
            val sorted = stops.sortedBy { it.pos }
            drawRect(Brush.horizontalGradient(*sorted.map { it.pos to it.color.toColor() }.toTypedArray()))
        }
        // Stop handles
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(stops.size) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val w = size.width - 28.dp.toPx()
                        fun posOf(x: Float) = ((x - 14.dp.toPx()) / w).coerceIn(0f, 1f)
                        val near = current.indices.minByOrNull { kotlin.math.abs(current[it].pos - posOf(down.position.x)) } ?: 0
                        val tapPos = posOf(down.position.x)
                        val onHandle = kotlin.math.abs(current[near].pos - tapPos) * w < 20.dp.toPx()
                        if (onHandle) selected = near else {
                            // Tap on the bar adds a stop there
                            update(null) { ff -> ff.copy(stops = (ff.stops.ifEmpty { current } + GradientStop(tapPos, current[near].color))) }
                            selected = current.size
                        }
                        Haptics.play(Haptic.TICK)
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            val p = posOf(ch.position.x)
                            val idx = selected
                            update("$key-stop") { ff -> ff.copy(stops = ff.stops.ifEmpty { current }.mapIndexed { j, s -> if (j == idx) s.copy(pos = p) else s }) }
                            ch.consume()
                        }
                    }
                }
        ) {
            val w = size.width - 28.dp.toPx()
            stops.forEachIndexed { j, st ->
                val x = 14.dp.toPx() + st.pos * w
                val c = Offset(x, size.height / 2f)
                drawCircle(Color.White, 11.dp.toPx(), c)
                drawCircle(st.color.toColor(), 8.dp.toPx(), c)
                drawCircle(if (j == sel) colors.primary else colors.outline, 11.dp.toPx(), c, style = androidx.compose.ui.graphics.drawscope.Stroke(if (j == sel) 2.5.dp.toPx() else 1.dp.toPx()))
            }
        }
    }
    val st = stops[sel]
    FieldRow {
        NumberField(
            tr("Stop", "Точка"),
            (st.pos * 100f).roundToInt().toFloat(),
            { v -> update("$key-pos") { ff -> ff.copy(stops = ff.stops.ifEmpty { stops }.mapIndexed { j, s -> if (j == sel) s.copy(pos = v / 100f) else s }) } },
            Modifier.weight(1f),
            min = 0f, max = 100f, suffix = "%",
        )
        FilledTonalButton(onClick = {
            // New stop halfway to the next one (or before the last), in a blend of their colours
            val sorted = stops.sortedBy { it.pos }
            val k = sorted.indexOf(st).coerceAtMost(sorted.size - 2)
            val a = sorted[k]
            val b = sorted[k + 1]
            val mid = GradientStop((a.pos + b.pos) / 2f, lerpArgb(a.color, b.color))
            update(null) { ff -> ff.copy(stops = ff.stops.ifEmpty { stops } + mid) }
            selected = stops.size
            Haptics.play(Haptic.TICK)
        }) {
            Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Stop", "Точка"))
        }
    }
    PaintEditor(
        state, st.color, f.visible, "$key-stopcolor",
        onColor = { c, k -> update(k) { ff -> ff.copy(stops = ff.stops.ifEmpty { stops }.mapIndexed { j, s -> if (j == sel) s.copy(color = c) else s }) } },
        onToggle = { update(null) { it.copy(visible = !it.visible) } },
        onRemove = {
            if (stops.size > 2) {
                update(null) { ff -> ff.copy(stops = ff.stops.ifEmpty { stops }.filterIndexed { j, _ -> j != sel }) }
                selected = 0
            } else Haptics.play(Haptic.REJECT)
        },
        onCustom = {
            // Make sure the stops exist in the model before opening the picker on one of them
            if (f.stops.isEmpty()) update(null) { it.copy(stops = stops) }
            onCustom(sel)
        },
    )
    if (f.type == FillType.LINEAR) {
        SliderRow(tr("Angle", "Угол"), f.angle, 0f..360f, "°") { v -> update("$key-angle") { it.copy(angle = v, from = null, to = null) } }
        ChipRow(listOf(0f, 45f, 90f, 135f, 180f).map { it to "${it.toInt()}°" }, f.angle) { v -> update(null) { it.copy(angle = v, from = null, to = null) } }
    }
    Text(
        tr("Tap the bar to add a stop, drag stops to move them. On the canvas, drag the two handles to place the gradient.", "Нажмите на полосу — новая точка, тяните точки, чтобы сдвинуть. На холсте тяните два маркера, чтобы задать направление и размер."),
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = H),
    )
}

@Composable
private fun ImageBody(state: EditorState, n: Node) {
    FieldRow {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val opts = listOf(
                ImageScale.FILL to tr("Fill", "Заполнить"),
                ImageScale.FIT to tr("Fit", "Вписать"),
                ImageScale.STRETCH to tr("Stretch", "Растянуть"),
                ImageScale.CROP to tr("Crop", "Обрезка"),
            )
            opts.forEachIndexed { i, (m, label) ->
                SegmentedButton(
                    selected = n.imageScale == m,
                    onClick = { state.setImageScale(m) },
                    shape = SegmentedButtonDefaults.itemShape(i, opts.size),
                    icon = {},
                ) { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
    Hint(
        when (n.imageScale) {
            ImageScale.FILL -> tr("Covers the layer, cropping the longer side.", "Заполняет слой, обрезая длинную сторону.")
            ImageScale.FIT -> tr("Whole picture is visible, never cropped.", "Картинка видна целиком и не обрезается.")
            ImageScale.STRETCH -> tr("Squeezes the picture to exactly the layer size.", "Сжимает картинку точно под размер слоя.")
            ImageScale.CROP -> tr("Works like a mask: resizing only changes the visible window, the picture stays put.", "Работает как маска: размер меняет только видимую область, картинка остаётся на месте.")
        }
    )
    Row(Modifier.padding(horizontal = 8.dp)) {
        TextButton(onClick = { state.resetImageSize() }) { Text(tr("Original proportions", "Исходные пропорции")) }
    }
}

@Composable
private fun VectorBody(state: EditorState, n: Node) {
    Row(Modifier.padding(horizontal = H)) {
        FilledTonalButton(onClick = { state.startPointEditing(n.id) }, modifier = Modifier.fillMaxWidth()) {
            Icon(MaketIcons.Vector, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Edit points", "Редактировать точки"))
        }
    }
    Hint(tr("Drag points and their handles. Tap a midpoint to add a point, double-tap a point to switch corner ↔ smooth, long press to delete.", "Тяните точки и их усики. Середина отрезка — новая точка, двойной тап — угол ↔ плавная, долгое нажатие — удалить."))
    if (n.type == NodeType.PATH) {
        val smoothNow = n.smooth || (n.points.isNotEmpty() && n.points.all { it.m != 0 })
        SwitchRow(tr("Smooth all points", "Сгладить все точки"), smoothNow) { v ->
            state.updateSelected { nn ->
                val pts = if (v) nn.points.indices.map { autoHandles(nn.points.map { p -> p.copy(ix = 0f, iy = 0f, ox = 0f, oy = 0f) }, nn.closed, it).copy(m = 1, r = nn.points[it].r) }
                else nn.points.map { it.copy(ix = 0f, iy = 0f, ox = 0f, oy = 0f, m = 0) }
                nn.copy(points = pts, smooth = false).let { if (it.rotation == 0f) it.normalizedPath() else it }
            }
        }
        SwitchRow(tr("Closed shape", "Замкнутый контур"), n.closed) { v ->
            state.updateSelected { it.copy(closed = v, fills = if (v && it.fills.isEmpty()) listOf(Fill(0xFFD9D9D9)) else it.fills) }
        }
    }
}

// ---------------------------------------------------------------- text

@Composable
private fun TextBody(state: EditorState, n: Node) {
    Row(Modifier.padding(horizontal = H)) {
        FilledTonalButton(onClick = { state.startTextEditing(n.id) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Edit, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Edit text", "Изменить текст"))
        }
    }
    ChipRow(
        FontKind.entries.map {
            it to when (it) {
                FontKind.SANS -> "Google Sans"
                FontKind.ROBOTO -> "Roboto"
                FontKind.SERIF -> tr("Serif", "С засечками")
                FontKind.MONO -> tr("Mono", "Моноширинный")
                FontKind.CURSIVE -> tr("Handwriting", "Рукописный")
            }
        },
        n.font,
    ) { f -> state.updateSelected { it.copy(font = f) } }
    FieldRow {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val opts = listOf(300 to tr("Light", "Тонкий"), 400 to tr("Regular", "Обычный"), 500 to tr("Medium", "Средний"), 700 to tr("Bold", "Жирный"))
            opts.forEachIndexed { i, (w, label) ->
                SegmentedButton(
                    selected = n.fontWeight == w,
                    onClick = { state.updateSelected { it.copy(fontWeight = w) } },
                    shape = SegmentedButtonDefaults.itemShape(i, opts.size),
                    icon = {},
                ) { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
    SliderRow(tr("Font size", "Размер шрифта"), n.fontSize, 6f..200f, fieldRange = 1f..5000f) { v -> state.updateSelected("font-size") { it.copy(fontSize = v) } }
    FieldRow {
        SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
            val opts = listOf(
                TextAlignment.LEFT to Icons.AutoMirrored.Outlined.FormatAlignLeft,
                TextAlignment.CENTER to Icons.Outlined.FormatAlignCenter,
                TextAlignment.RIGHT to Icons.AutoMirrored.Outlined.FormatAlignRight,
            )
            opts.forEachIndexed { i, (a, icon) ->
                SegmentedButton(
                    selected = n.textAlign == a,
                    onClick = { state.updateSelected { it.copy(textAlign = a) } },
                    shape = SegmentedButtonDefaults.itemShape(i, opts.size),
                    icon = {},
                ) { Icon(icon, null, Modifier.size(18.dp)) }
            }
        }
        TipToggleButton(Icons.Outlined.FormatItalic, tr("Italic", "Курсив"), n.italic, { v -> state.updateSelected { it.copy(italic = v) } }, size = 44.dp)
    }
    FieldRow {
        NumberField(tr("Line", "Строка"), n.lineHeight, { v -> state.updateSelected("line-height") { it.copy(lineHeight = v) } }, Modifier.weight(1f), min = 0f)
        NumberField(tr("Letter", "Буквы"), n.letterSpacing, { v -> state.updateSelected("letter") { it.copy(letterSpacing = v) } }, Modifier.weight(1f), min = -50f, max = 100f, step = 0.1f)
    }
    SwitchRow(tr("Auto width", "Автоширина"), n.autoWidth) { v -> state.updateSelected { it.copy(autoWidth = v) } }
}

// ---------------------------------------------------------------- layout

@Composable
private fun LayoutBody(state: EditorState, n: Node, count: Int) {
    val b = state.selectionBounds
    val single = count == 1 && n.type != NodeType.GROUP
    FieldRow {
        NumberField("X", if (single) n.x else b?.left ?: 0f, { state.setGeometry(x = it) }, Modifier.weight(1f))
        NumberField("Y", if (single) n.y else b?.top ?: 0f, { state.setGeometry(y = it) }, Modifier.weight(1f))
    }
    FieldRow {
        NumberField(tr("W", "Ш"), if (single) n.w else b?.width ?: 0f, { state.setGeometry(w = it) }, Modifier.weight(1f), min = 0f)
        NumberField(tr("H", "В"), if (single) n.h else b?.height ?: 0f, { state.setGeometry(h = it) }, Modifier.weight(1f), min = 0f, enabled = !(single && n.type == NodeType.TEXT))
    }
    FieldRow {
        NumberField("°", n.rotation, { state.setRotation(it) }, Modifier.weight(1f), min = -360f, max = 360f, enabled = single)
        TipIconButton(Icons.Outlined.RotateRight, tr("Rotate 90°", "Повернуть на 90°"), { state.setRotation(n.rotation + 90f) }, enabled = single)
        TipIconButton(Icons.Outlined.Flip, tr("Flip horizontal", "Отразить по горизонтали"), { state.flip(true) })
        IconButton(onClick = { state.flip(false) }) {
            Icon(Icons.Outlined.Flip, tr("Flip vertical", "Отразить по вертикали"), Modifier.graphicsLayer { rotationZ = 90f })
        }
    }
    if (n.type == NodeType.FRAME && count == 1) {
        Text(tr("Resize to device", "Размер устройства"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = H))
        ChipRow(FramePresets.map { it to it.name }, FramePresets.firstOrNull { it.w == n.w && it.h == n.h }) { p ->
            state.setGeometry(w = p.w, h = p.h)
        }
        SwitchRow(tr("Clip content", "Обрезать содержимое"), n.clip) { v -> state.updateSelected { it.copy(clip = v) } }
    }
}

@Composable
private fun CornersBody(state: EditorState, n: Node) {
    val boxy = n.type == NodeType.RECT || n.type == NodeType.FRAME || n.type == NodeType.IMAGE
    val maxR = max(1f, min(n.w, n.h) / 2f).roundToInt().toFloat()
    val pointPath = n.isPointEditable()
    val independent = if (pointPath) n.points.any { it.r >= 0f } else n.cornerRadii.isNotEmpty()
    SliderRow(tr("Corner radius", "Радиус скругления"), min(n.cornerRadius, maxR), 0f..maxR, fieldRange = 0f..10000f) { v ->
        state.updateSelected("radius") { it.copy(cornerRadius = v, cornerRadii = emptyList(), points = it.points.map { p -> p.copy(r = -1f) }) }
    }
    ChipRow(listOf(0f, 4f, 8f, 12f, 16f, 28f, maxR).distinct().map { it to if (it == maxR && it > 28f) tr("Full", "Макс.") else fmt(it) }, n.cornerRadius) { v ->
        state.updateSelected { it.copy(cornerRadius = v, cornerRadii = emptyList(), points = it.points.map { p -> p.copy(r = -1f) }) }
    }
    SwitchRow(tr("Each corner separately", "Каждый угол отдельно"), independent) { on ->
        state.updateSelected { nn ->
            if (!on) nn.copy(cornerRadii = emptyList(), points = nn.points.map { it.copy(r = -1f) })
            else if (nn.isPointEditable()) nn.copy(points = nn.points.map { it.copy(r = nn.cornerRadius) })
            else nn.copy(cornerRadii = List(nn.cornerVertices().size) { nn.cornerRadius })
        }
    }
    if (!independent) {
        Hint(tr("Works for any shape — even merged ones and pen drawings.", "Работает для любых фигур — и объединённых, и нарисованных пером."))
        return
    }
    fun radiusOf(i: Int): Float = if (pointPath) n.points.getOrNull(i)?.r?.takeIf { it >= 0f } ?: n.cornerRadius else n.radiusAt(i)
    fun setRadius(i: Int, v: Float) {
        state.cornerFocus = i
        state.updateSelected("corner$i") { nn ->
            if (nn.isPointEditable()) nn.copy(points = nn.points.mapIndexed { j, p -> if (j == i) p.copy(r = v) else p })
            else {
                val size = nn.cornerVertices().size
                val list = MutableList(size) { j -> nn.cornerRadii.getOrNull(j) ?: nn.cornerRadius }
                if (i in list.indices) list[i] = v
                nn.copy(cornerRadii = list)
            }
        }
    }
    val indices = if (boxy) listOf(0, 1, 2, 3) else n.sharpVertexIndices()
    val labels = if (boxy) listOf("↖", "↗", "↘", "↙") else indices.mapIndexed { k, _ -> "${k + 1}" }
    if (!boxy) Hint(tr("Numbers match the dots on the canvas.", "Номера совпадают с точками на холсте."))
    indices.chunked(2).forEachIndexed { row, pair ->
        FieldRow {
            pair.forEachIndexed { k, i ->
                NumberField(labels[row * 2 + k], radiusOf(i), { v -> setRadius(i, v) }, Modifier.weight(1f), min = 0f, max = 10000f)
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ShapeBody(state: EditorState, n: Node) {
    val star = n.type == NodeType.STAR
    FieldRow {
        Text(if (star) tr("Points", "Лучи") else tr("Corners", "Углы"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = { state.updateSelected { it.copy(sides = (it.sides - 1).coerceAtLeast(3), cornerRadii = emptyList()) } }, enabled = n.sides > 3) {
            Icon(Icons.Outlined.Remove, tr("Fewer", "Меньше"))
        }
        NumberField("", n.sides.toFloat(), { v -> state.updateSelected("sides") { it.copy(sides = v.roundToInt().coerceIn(3, 60), cornerRadii = emptyList()) } }, Modifier.width(80.dp), min = 3f, max = 60f)
        FilledTonalIconButton(onClick = { state.updateSelected { it.copy(sides = (it.sides + 1).coerceAtMost(60), cornerRadii = emptyList()) } }, enabled = n.sides < 60) {
            Icon(Icons.Outlined.Add, tr("More", "Больше"))
        }
    }
    ChipRow(listOf(3f, 4f, 5f, 6f, 8f, 12f).map { it to fmt(it) }, n.sides.toFloat()) { v -> state.updateSelected { it.copy(sides = v.roundToInt(), cornerRadii = emptyList()) } }
    if (star) {
        SliderRow(tr("Inner radius", "Внутренний радиус"), (n.innerRatio * 100f).roundToInt().toFloat(), 5f..100f, "%") { v ->
            state.updateSelected("ratio") { it.copy(innerRatio = v / 100f) }
        }
    }
}

// ---------------------------------------------------------------- effects

private val ElevationPresets = listOf(
    Shadow(0x26000000, 0f, 1f, 3f),
    Shadow(0x26000000, 0f, 2f, 6f),
    Shadow(0x26000000, 0f, 4f, 8f),
    Shadow(0x26000000, 0f, 6f, 10f),
    Shadow(0x26000000, 0f, 8f, 12f),
)

@Composable
private fun EffectsBody(state: EditorState, n: Node, pick: (ColorTarget) -> Unit) {
    val sh = n.shadow
    SwitchRow(tr("Drop shadow", "Тень"), sh != null) { on -> state.updateSelected { it.copy(shadow = if (on) ElevationPresets[2] else null) } }
    if (sh == null) return
    Text(tr("Material elevation", "Уровни Material"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = H))
    ChipRow(ElevationPresets.mapIndexed { i, s -> s to tr("Level ${i + 1}", "Уровень ${i + 1}") }, ElevationPresets.firstOrNull { it.y == sh.y && it.blur == sh.blur }) { p ->
        state.updateSelected { it.copy(shadow = p.copy(color = it.shadow?.color ?: p.color)) }
    }
    FieldRow {
        NumberField("X", sh.x, { v -> state.updateSelected("sh-x") { it.copy(shadow = it.shadow?.copy(x = v)) } }, Modifier.weight(1f))
        NumberField("Y", sh.y, { v -> state.updateSelected("sh-y") { it.copy(shadow = it.shadow?.copy(y = v)) } }, Modifier.weight(1f))
        NumberField(tr("Blur", "Размытие"), sh.blur, { v -> state.updateSelected("sh-blur") { it.copy(shadow = it.shadow?.copy(blur = v)) } }, Modifier.weight(1.3f), min = 0f)
    }
    PaintEditor(
        state, sh.color, sh.visible, "shadow",
        onColor = { c, key -> state.updateSelected(key) { nn -> nn.copy(shadow = nn.shadow?.copy(color = c)) } },
        onToggle = { state.updateSelected { nn -> nn.copy(shadow = nn.shadow?.let { s -> s.copy(visible = !s.visible) }) } },
        onRemove = { state.updateSelected { it.copy(shadow = null) } },
        onCustom = { pick(ColorTarget.ShadowColor) },
    )
}

// ---------------------------------------------------------------- auto layout

@Composable
private fun AutoLayoutBody(state: EditorState, n: Node, count: Int) {
    val lay = n.layout
    if (n.type != NodeType.FRAME || count > 1 || lay == null) {
        Hint(
            tr(
                "Auto layout stacks layers in a row or column with even spacing — like a real app layout.",
                "Автолэйаут выстраивает слои в ряд или колонку с равными отступами — как в настоящем приложении.",
            )
        )
        AddButton(tr("Add auto layout", "Добавить автолэйаут")) { state.addAutoLayout() }
        return
    }
    fun upd(key: String, f: (AutoLayout) -> AutoLayout) = state.updateSelected(key) { it.copy(layout = f(it.layout ?: AutoLayout())) }
    FieldRow {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = lay.direction == LayoutDirection.VERTICAL,
                onClick = { upd("dir") { it.copy(direction = LayoutDirection.VERTICAL) } },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                icon = { Icon(Icons.Outlined.ArrowDownward, null, Modifier.size(18.dp)) },
            ) { Text(tr("Vertical", "Колонка")) }
            SegmentedButton(
                selected = lay.direction == LayoutDirection.HORIZONTAL,
                onClick = { upd("dir") { it.copy(direction = LayoutDirection.HORIZONTAL) } },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                icon = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp)) },
            ) { Text(tr("Horizontal", "Ряд")) }
        }
    }
    SliderRow(tr("Gap between items", "Промежуток"), lay.gap, 0f..96f) { v -> upd("gap") { it.copy(gap = v) } }
    FieldRow {
        NumberField(tr("Pad X", "Поля X"), lay.paddingH, { v -> upd("padH") { it.copy(paddingH = v) } }, Modifier.weight(1f), min = 0f)
        NumberField(tr("Pad Y", "Поля Y"), lay.paddingV, { v -> upd("padV") { it.copy(paddingV = v) } }, Modifier.weight(1f), min = 0f)
    }
    FieldRow {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val opts = listOf(LayoutAlign.START to tr("Start", "Начало"), LayoutAlign.CENTER to tr("Center", "Центр"), LayoutAlign.END to tr("End", "Конец"))
            opts.forEachIndexed { i, (a, label) ->
                SegmentedButton(
                    selected = lay.align == a,
                    onClick = { upd("align") { it.copy(align = a) } },
                    shape = SegmentedButtonDefaults.itemShape(i, opts.size),
                    icon = {},
                ) { Text(label, maxLines = 1) }
            }
        }
    }
    SwitchRow(tr("Hug contents", "По содержимому"), lay.hug) { v -> upd("hug") { it.copy(hug = v) } }
    Row(Modifier.padding(horizontal = 8.dp)) {
        TextButton(onClick = { state.setAutoLayout(false) }) { Text(tr("Remove auto layout", "Убрать автолэйаут")) }
    }
}

// ---------------------------------------------------------------- arrange

@Composable
private fun ActionTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, iconRotation: Float = 0f) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(interaction, 0.92f)
            .clip(MaterialTheme.shapes.large)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple()) { Haptics.play(Haptic.TICK); onClick() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(56.dp, 40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp).graphicsLayer { rotationZ = iconRotation }, tint = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun TileGroup(title: String, tiles: List<Triple<ImageVector, String, () -> Unit>>, rotations: Map<Int, Float> = emptyMap()) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = H))
    tiles.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            row.forEachIndexed { i, (icon, label, action) ->
                ActionTile(icon, label, action, Modifier.weight(1f), rotations[tiles.indexOf(row[i])] ?: 0f)
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun ArrangeBody(state: EditorState, count: Int) {
    val sel = state.selectedNodes
    GroupLabel(tr("Align", "Выровнять"))
    ConnectedActions(listOf(
        Triple(Icons.AutoMirrored.Outlined.AlignHorizontalLeft, tr("Left", "Слева")) { state.align(AlignOp.LEFT) },
        Triple(Icons.Outlined.AlignHorizontalCenter, tr("Center", "Центр")) { state.align(AlignOp.HCENTER) },
        Triple(Icons.AutoMirrored.Outlined.AlignHorizontalRight, tr("Right", "Справа")) { state.align(AlignOp.RIGHT) },
    ))
    ConnectedActions(listOf(
        Triple(Icons.Outlined.AlignVerticalTop, tr("Top", "Сверху")) { state.align(AlignOp.TOP) },
        Triple(Icons.Outlined.AlignVerticalCenter, tr("Middle", "Середина")) { state.align(AlignOp.VCENTER) },
        Triple(Icons.Outlined.AlignVerticalBottom, tr("Bottom", "Снизу")) { state.align(AlignOp.BOTTOM) },
    ))
    if (count >= 3) {
        ConnectedActions(listOf(
            Triple(Icons.Outlined.SwapHoriz, tr("Spread horizontally", "Распределить ↔")) { state.distribute(true) },
            Triple(Icons.Outlined.SwapVert, tr("Spread vertically", "Распределить ↕")) { state.distribute(false) },
        ))
    }
    if (count >= 2) {
        GroupLabel(tr("Boolean", "Булевы операции"))
        ConnectedActions(listOf(
            Triple(MaketIcons.BoolUnion, tr("Union", "Объединить")) { state.booleanOp(app.maket.model.BoolOp.UNION) },
            Triple(MaketIcons.BoolSubtract, tr("Subtract", "Вычесть")) { state.booleanOp(app.maket.model.BoolOp.SUBTRACT) },
            Triple(MaketIcons.BoolIntersect, tr("Intersect", "Пересечь")) { state.booleanOp(app.maket.model.BoolOp.INTERSECT) },
            Triple(MaketIcons.BoolExclude, tr("Exclude", "Исключить")) { state.booleanOp(app.maket.model.BoolOp.EXCLUDE) },
        ))
        ConnectedActions(listOf(
            Triple(MaketIcons.ShapeBuilder, tr("Shape builder — split by lines and overlaps", "Конструктор фигур — деление линиями")) { state.startShapeBuilder() },
        ))
    }
    GroupLabel(tr("Layer order", "Порядок слоёв"))
    ConnectedActions(listOf(
        Triple(Icons.Outlined.FlipToFront, tr("To front", "Наверх")) { state.reorder(ZOrder.FRONT) },
        Triple(Icons.Outlined.ArrowUpward, tr("Forward", "Выше")) { state.reorder(ZOrder.FORWARD) },
        Triple(Icons.Outlined.ArrowDownward, tr("Backward", "Ниже")) { state.reorder(ZOrder.BACKWARD) },
        Triple(Icons.Outlined.FlipToBack, tr("To back", "Вниз")) { state.reorder(ZOrder.BACK) },
    ))
    GroupLabel(tr("Structure", "Структура"))
    ConnectedActions(listOf(
        Triple(MaketIcons.Group, tr("Group", "Группа")) { state.group() },
        Triple(Icons.Outlined.LayersClear, tr("Ungroup", "Разгруппир.")) { state.ungroup() },
        Triple(MaketIcons.Frame, tr("Frame it", "Во фрейм")) { state.wrapInFrame() },
        Triple(MaketIcons.AutoLayout, tr("Auto layout", "Автолэйаут")) { state.addAutoLayout() },
    ))
    val hidden = sel.all { !it.visible }
    val locked = sel.all { it.locked }
    ConnectedActions(
        listOf(
            Triple(Icons.Outlined.Flip, tr("Flip H", "Отразить ↔")) { state.flip(true) },
            Triple(Icons.Outlined.Flip, tr("Flip V", "Отразить ↕")) { state.flip(false) },
            Triple(if (hidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, if (hidden) tr("Show", "Показать") else tr("Hide", "Скрыть")) { state.toggleVisible() },
            Triple(if (locked) Icons.Outlined.LockOpen else Icons.Outlined.Lock, if (locked) tr("Unlock", "Открепить") else tr("Lock", "Закрепить")) { state.toggleLocked() },
        ),
        rotations = mapOf(1 to 90f),
    )
}

// ---------------------------------------------------------------- export

@Composable
private fun ExportBody(state: EditorState) {
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var scale by remember { mutableStateOf(2f) }
    val sel = state.selectedNodes
    val targets: List<Node> = if (sel.isNotEmpty()) {
        val map = state.nodeMap
        sel.filter { n -> map.ancestors(n).none { it.id in state.selection } }
    } else state.topFrames().ifEmpty { state.nodes.filter { it.parentId == null && it.visible } }
    FieldRow {
        SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
            ExportFormat.entries.forEachIndexed { i, f ->
                SegmentedButton(selected = format == f, onClick = { format = f }, shape = SegmentedButtonDefaults.itemShape(i, ExportFormat.entries.size)) { Text(f.label) }
            }
        }
    }
    if (format == ExportFormat.PNG) {
        FieldRow {
            SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                val scales = listOf(1f, 2f, 3f, 4f)
                scales.forEachIndexed { i, s ->
                    SegmentedButton(selected = scale == s, onClick = { scale = s }, shape = SegmentedButtonDefaults.itemShape(i, scales.size), icon = {}) { Text("${s.toInt()}×") }
                }
            }
        }
    }
    val what = when {
        targets.isEmpty() -> tr("Nothing to export", "Нечего экспортировать")
        targets.size == 1 -> targets[0].name
        sel.isEmpty() -> tr("All frames (${targets.size})", "Все фреймы (${targets.size})")
        else -> tr("Selection (${targets.size})", "Выделение (${targets.size})")
    }
    Row(Modifier.padding(horizontal = H)) {
        FilledTonalButton(
            enabled = targets.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val doc = state.document
                val pageNodes = state.nodes
                val measurer = state.measurer ?: return@FilledTonalButton
                Haptics.play(Haptic.CLICK)
                scope.launch {
                    val single = sel.isNotEmpty() || targets.size == 1
                    val groups = if (single) listOf(targets) else targets.map { listOf(it) }
                    var saved = 0
                    var where: String? = null
                    groups.forEach { group ->
                        val bytes = when (format) {
                            ExportFormat.PNG -> renderPng(group, doc, pageNodes, measurer, state.imageCache, scale)
                            ExportFormat.SVG -> renderSvg(group, doc, pageNodes)
                        } ?: return@forEach
                        val base = (if (group.size == 1) group[0].name else doc.name).replace(Regex("[^\\p{L}\\p{N} _.-]"), "").trim().ifEmpty { "Makeit" }
                        val suffix = if (format == ExportFormat.PNG && scale != 1f) " @${scale.toInt()}x" else ""
                        val loc = withContext(ioDispatcher) { exportFile("$base$suffix.${format.ext}", bytes, format.mime) }
                        if (loc != null) { saved++; where = loc }
                    }
                    if (saved > 0) Haptics.play(Haptic.CONFIRM)
                    state.toast(if (saved > 0) tr("Saved to $where", "Сохранено: $where") else tr("Export failed", "Не удалось экспортировать"))
                }
            },
        ) {
            Icon(Icons.Outlined.FileDownload, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Export ", "Экспорт: ") + what, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---------------------------------------------------------------- page (nothing selected, desktop)

@Composable
private fun PageSection(state: EditorState, pick: (ColorTarget) -> Unit) {
    Text(tr("Page", "Страница"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = H, top = 16.dp, bottom = 8.dp))
    FieldRow {
        Box(Modifier.size(44.dp).clip(MaterialTheme.shapes.medium).clickable { pick(ColorTarget.PageBackground) }) {
            ColorSwatch(canvasBackground(state), size = 44.dp)
        }
        Text(
            if (state.page.background == 0L) tr("Background: auto", "Фон: авто") else tr("Background", "Фон") + " #" + state.page.background.toColor().toHex(),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (state.page.background != 0L) TextButton(onClick = { state.updatePage("page-bg-reset") { it.copy(background = 0L) } }) { Text(tr("Reset", "Сброс")) }
    }
    Spacer(Modifier.height(8.dp))
    SwatchStrip(state, state.page.background.takeIf { it != 0L }, onPick = { c -> state.updatePage("page-bg") { it.copy(background = c) } }, onCustom = { pick(ColorTarget.PageBackground) })
    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
    Text(tr("Add a frame", "Добавить фрейм"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = H))
    Text(
        tr("Pick a screen size — the frame appears next to the others.", "Выберите размер экрана — фрейм появится рядом с остальными."),
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = H, vertical = 4.dp),
    )
    PresetGroup.entries.forEach { group ->
        Text(group.title(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = H, top = 12.dp, bottom = 4.dp))
        FramePresets.filter { it.group == group }.forEach { p ->
            Row(
                Modifier.fillMaxWidth().clickable { state.insertPresetFrame(p.w, p.h, p.name) }.padding(horizontal = H, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(p.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text("${fmt(p.w)} × ${fmt(p.h)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------- picker host

@Composable
fun ColorPickerFor(state: EditorState, target: ColorTarget?, compact: Boolean, onDismiss: () -> Unit) {
    if (target == null) return
    val n = state.selectedNodes.firstOrNull()
    val initial: Color = when (target) {
        is ColorTarget.FillAt -> n?.fills?.getOrNull(target.index)?.color?.toColor()
        is ColorTarget.StrokeAt -> n?.strokes?.getOrNull(target.index)?.color?.toColor()
        is ColorTarget.StopAt -> n?.fills?.getOrNull(target.fill)?.stops?.getOrNull(target.stop)?.color?.toColor()
        ColorTarget.ShadowColor -> n?.shadow?.color?.toColor()
        ColorTarget.PageBackground -> canvasBackground(state)
    } ?: Color.Black
    ColorPickerHost(
        title = when (target) {
            is ColorTarget.FillAt -> if (n?.type == NodeType.TEXT) tr("Text color", "Цвет текста") else tr("Fill", "Заливка")
            is ColorTarget.StrokeAt -> tr("Stroke", "Обводка")
            is ColorTarget.StopAt -> tr("Gradient stop", "Точка градиента")
            ColorTarget.ShadowColor -> tr("Shadow color", "Цвет тени")
            ColorTarget.PageBackground -> tr("Page background", "Фон страницы")
        },
        initial = initial,
        compact = compact,
        documentColors = documentColors(state),
        onChange = { c ->
            val v = c.toArgbLong()
            when (target) {
                is ColorTarget.FillAt -> state.updateSelected("fill-color") { nn ->
                    nn.copy(fills = nn.fills.mapIndexed { i, f -> if (i == target.index) f.copy(color = v) else f }.ifEmpty { listOf(Fill(v)) })
                }
                is ColorTarget.StrokeAt -> state.updateSelected("stroke-color") { nn ->
                    nn.copy(strokes = nn.strokes.mapIndexed { i, s -> if (i == target.index) s.copy(color = v) else s })
                }
                is ColorTarget.StopAt -> state.updateSelected("stop-color") { nn ->
                    nn.copy(fills = nn.fills.mapIndexed { i, f ->
                        if (i == target.fill) f.copy(stops = f.stops.mapIndexed { j, st -> if (j == target.stop) st.copy(color = v) else st }) else f
                    })
                }
                ColorTarget.ShadowColor -> state.updateSelected("shadow-color") { nn -> nn.copy(shadow = (nn.shadow ?: Shadow()).copy(color = v)) }
                ColorTarget.PageBackground -> state.updatePage("page-bg") { it.copy(background = v) }
            }
        },
        onDismiss = onDismiss,
    )
}

private fun lerpArgb(a: Long, b: Long): Long {
    fun ch(v: Long, sh: Int) = (v shr sh) and 0xFF
    fun mix(sh: Int) = ((ch(a, sh) + ch(b, sh)) / 2) shl sh
    return mix(24) or mix(16) or mix(8) or mix(0)
}
