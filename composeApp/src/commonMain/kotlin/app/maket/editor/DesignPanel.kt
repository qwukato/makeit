package app.maket.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AlignHorizontalCenter
import androidx.compose.material.icons.automirrored.outlined.AlignHorizontalLeft
import androidx.compose.material.icons.automirrored.outlined.AlignHorizontalRight
import androidx.compose.material.icons.outlined.AlignVerticalBottom
import androidx.compose.material.icons.outlined.AlignVerticalCenter
import androidx.compose.material.icons.outlined.AlignVerticalTop
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.maket.model.AutoLayout
import app.maket.model.Fill
import app.maket.model.FontKind
import app.maket.model.FramePresets
import app.maket.model.LayoutAlign
import app.maket.model.LayoutDirection
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.Shadow
import app.maket.model.StrokeStyle
import app.maket.model.TextAlignment
import app.maket.model.ancestors
import app.maket.model.displayName
import app.maket.platform.exportFile
import app.maket.platform.ioDispatcher
import app.maket.ui.components.ColorSwatch
import app.maket.ui.components.HintText
import app.maket.ui.components.NumberField
import app.maket.ui.components.SectionHeader
import app.maket.ui.components.TipIconButton
import app.maket.ui.components.TipToggleButton
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private sealed interface ColorTarget {
    data class FillAt(val index: Int) : ColorTarget
    data class StrokeAt(val index: Int) : ColorTarget
    data object ShadowColor : ColorTarget
    data object PageBackground : ColorTarget
}

@Composable
fun DesignPanel(state: EditorState, compact: Boolean, modifier: Modifier = Modifier) {
    var colorTarget by remember { mutableStateOf<ColorTarget?>(null) }
    val sel = state.selectedNodes
    val n = sel.firstOrNull()
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        if (n == null) {
            PageSection(state) { colorTarget = ColorTarget.PageBackground }
        } else {
            SelectionHeader(state, sel)
            AlignSection(state, sel.size)
            Divider()
            GeometrySection(state, n, sel.size)
            if (n.type == NodeType.FRAME && sel.size == 1) {
                Divider()
                AutoLayoutSection(state, n)
            } else if (sel.size >= 1 && n.type != NodeType.FRAME) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OutlinedButton(onClick = { state.addAutoLayout() }) {
                        Icon(Icons.Outlined.ViewAgenda, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Добавить автолэйаут")
                    }
                }
            }
            Divider()
            LayerSection(state, n)
            if (n.type == NodeType.TEXT) {
                Divider()
                TextSection(state, n)
            }
            if (n.type == NodeType.POLYGON || n.type == NodeType.STAR) {
                Divider()
                PolygonSection(state, n)
            }
            if (n.type == NodeType.LINE) {
                Divider()
                SectionHeader("Линия")
                SwitchRow("Стрелка на конце", n.arrowEnd) { v -> state.updateSelected { it.copy(arrowEnd = v) } }
            }
            if (n.type != NodeType.GROUP) {
                Divider()
                FillSection(state, n) { colorTarget = it }
                Divider()
                StrokeSection(state, n) { colorTarget = it }
                Divider()
                EffectsSection(state, n) { colorTarget = it }
            }
        }
        Divider()
        ExportSection(state)
    }

    val target = colorTarget
    if (target != null) {
        val initial: Color = when (target) {
            is ColorTarget.FillAt -> n?.fills?.getOrNull(target.index)?.color?.toColor()
            is ColorTarget.StrokeAt -> n?.strokes?.getOrNull(target.index)?.color?.toColor()
            ColorTarget.ShadowColor -> n?.shadow?.color?.toColor()
            ColorTarget.PageBackground -> canvasBackground(state)
        } ?: Color.Black
        val docColors = remember(state.document) {
            state.document.pages.flatMap { p -> p.nodes.flatMap { nn -> nn.fills.map { it.color } + nn.strokes.map { it.color } } }
                .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
        }
        ColorPickerHost(
            title = when (target) {
                is ColorTarget.FillAt -> "Заливка"
                is ColorTarget.StrokeAt -> "Обводка"
                ColorTarget.ShadowColor -> "Цвет тени"
                ColorTarget.PageBackground -> "Фон страницы"
            },
            initial = initial,
            compact = compact,
            documentColors = docColors,
            onChange = { c ->
                val v = c.toArgbLong()
                when (target) {
                    is ColorTarget.FillAt -> state.updateSelected("fill-color") { nn ->
                        nn.copy(fills = nn.fills.mapIndexed { i, f -> if (i == target.index) f.copy(color = v) else f }.ifEmpty { listOf(Fill(v)) })
                    }
                    is ColorTarget.StrokeAt -> state.updateSelected("stroke-color") { nn ->
                        nn.copy(strokes = nn.strokes.mapIndexed { i, s -> if (i == target.index) s.copy(color = v) else s })
                    }
                    ColorTarget.ShadowColor -> state.updateSelected("shadow-color") { nn -> nn.copy(shadow = (nn.shadow ?: Shadow()).copy(color = v)) }
                    ColorTarget.PageBackground -> state.updatePage("page-bg") { it.copy(background = v) }
                }
            },
            onDismiss = { colorTarget = null },
        )
    }
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun FieldRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun <T> DropdownField(value: String, options: List<Pair<T, String>>, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Surface(
            onClick = { open = true },
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.fillMaxWidth().height(40.dp),
        ) {
            Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Outlined.ArrowDropDown, null)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (v, label) ->
                DropdownMenuItem(text = { Text(label) }, onClick = { open = false; onSelect(v) })
            }
        }
    }
}

@Composable
private fun PageSection(state: EditorState, onPickBackground: () -> Unit) {
    SectionHeader("Страница")
    FieldRow {
        ColorSwatch(canvasBackground(state), size = 32.dp, onClick = onPickBackground)
        Text(
            if (state.page.background == 0L) "Фон: авто" else "Фон: #" + state.page.background.toColor().toHex(),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).clickable(onClick = onPickBackground),
        )
        if (state.page.background != 0L) {
            TipIconButton(Icons.Outlined.Remove, "Сбросить фон", { state.updatePage("page-bg-reset") { it.copy(background = 0L) } })
        }
    }
    Divider()
    SectionHeader("Добавить фрейм")
    HintText("Выберите размер экрана — фрейм появится справа от остальных.")
    FramePresets.groupBy { it.group }.forEach { (group, presets) ->
        Text(group, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp))
        presets.forEach { p ->
            Row(
                Modifier.fillMaxWidth().clickable { state.insertPresetFrame(p.w, p.h, p.name) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(p.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text("${fmt(p.w)} × ${fmt(p.h)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SelectionHeader(state: EditorState, sel: List<Node>) {
    val n = sel.first()
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                if (sel.size == 1) n.name else "Выбрано: ${sel.size}",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (sel.size == 1) n.type.displayName() else "Несколько объектов",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val hidden = sel.all { !it.visible }
        TipIconButton(if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, if (hidden) "Показать" else "Скрыть", { state.toggleVisible() })
        val locked = sel.all { it.locked }
        TipIconButton(if (locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, if (locked) "Разблокировать" else "Заблокировать", { state.toggleLocked() })
    }
}

@Composable
private fun AlignSection(state: EditorState, count: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        val items: List<Triple<ImageVector, String, AlignOp>> = listOf(
            Triple(Icons.AutoMirrored.Outlined.AlignHorizontalLeft, "По левому краю", AlignOp.LEFT),
            Triple(Icons.Outlined.AlignHorizontalCenter, "По центру горизонтально", AlignOp.HCENTER),
            Triple(Icons.AutoMirrored.Outlined.AlignHorizontalRight, "По правому краю", AlignOp.RIGHT),
            Triple(Icons.Outlined.AlignVerticalTop, "По верхнему краю", AlignOp.TOP),
            Triple(Icons.Outlined.AlignVerticalCenter, "По центру вертикально", AlignOp.VCENTER),
            Triple(Icons.Outlined.AlignVerticalBottom, "По нижнему краю", AlignOp.BOTTOM),
        )
        items.forEach { (icon, label, op) -> TipIconButton(icon, label, { state.align(op) }) }
    }
    if (count >= 3) {
        Row(Modifier.padding(horizontal = 8.dp)) {
            TipIconButton(Icons.Outlined.SwapHoriz, "Распределить по горизонтали", { state.distribute(true) })
            TipIconButton(Icons.Outlined.SwapVert, "Распределить по вертикали", { state.distribute(false) })
        }
    }
}

@Composable
private fun GeometrySection(state: EditorState, n: Node, count: Int) {
    val b = state.selectionBounds
    val single = count == 1 && n.type != NodeType.GROUP
    val x = if (single) n.x else b?.left ?: 0f
    val y = if (single) n.y else b?.top ?: 0f
    val w = if (single) n.w else b?.width ?: 0f
    val h = if (single) n.h else b?.height ?: 0f
    SectionHeader("Расположение") {
        TipIconButton(Icons.Outlined.Flip, "Отразить по горизонтали", { state.flip(true) })
    }
    FieldRow {
        NumberField("X", x, { state.setGeometry(x = it) }, Modifier.weight(1f))
        NumberField("Y", y, { state.setGeometry(y = it) }, Modifier.weight(1f))
    }
    FieldRow {
        NumberField("Ш", w, { state.setGeometry(w = it) }, Modifier.weight(1f), min = 0f)
        NumberField("В", h, { state.setGeometry(h = it) }, Modifier.weight(1f), min = 0f, enabled = n.type != NodeType.TEXT || !n.autoWidth || !single)
    }
    FieldRow {
        NumberField("↻", n.rotation, { state.setRotation(it) }, Modifier.weight(1f), min = -360f, max = 360f, suffix = "°", enabled = single)
        val radiusAllowed = n.type == NodeType.RECT || n.type == NodeType.FRAME || n.type == NodeType.IMAGE
        NumberField("◜", n.cornerRadius, { v -> state.updateSelected("radius") { it.copy(cornerRadius = v) } }, Modifier.weight(1f), min = 0f, enabled = radiusAllowed)
    }
    if (n.type == NodeType.FRAME && count == 1) {
        FieldRow {
            DropdownField(
                value = "Размер фрейма",
                options = FramePresets.map { it to "${it.name} · ${fmt(it.w)}×${fmt(it.h)}" },
                onSelect = { p -> state.setGeometry(w = p.w, h = p.h) },
                modifier = Modifier.weight(1f),
            )
        }
        SwitchRow("Обрезать содержимое", n.clip) { v -> state.updateSelected { it.copy(clip = v) } }
    }
}

@Composable
private fun AutoLayoutSection(state: EditorState, n: Node) {
    val lay = n.layout
    SectionHeader("Автолэйаут") {
        if (lay == null) TipIconButton(Icons.Outlined.Add, "Добавить автолэйаут", { state.setAutoLayout(true) })
        else TipIconButton(Icons.Outlined.Remove, "Убрать автолэйаут", { state.setAutoLayout(false) })
    }
    if (lay == null) {
        HintText("Автолэйаут сам расставляет элементы в ряд или столбец с отступами — как в Figma.")
        return
    }
    fun upd(key: String, f: (AutoLayout) -> AutoLayout) = state.updateSelected(key) { it.copy(layout = f(it.layout ?: AutoLayout())) }
    FieldRow {
        SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
            SegmentedButton(
                selected = lay.direction == LayoutDirection.VERTICAL,
                onClick = { upd("dir") { it.copy(direction = LayoutDirection.VERTICAL) } },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                icon = {},
            ) { Icon(Icons.Outlined.ArrowDownward, "Вертикально", Modifier.size(18.dp)) }
            SegmentedButton(
                selected = lay.direction == LayoutDirection.HORIZONTAL,
                onClick = { upd("dir") { it.copy(direction = LayoutDirection.HORIZONTAL) } },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                icon = {},
            ) { Icon(Icons.AutoMirrored.Outlined.ArrowForward, "Горизонтально", Modifier.size(18.dp)) }
        }
    }
    FieldRow {
        NumberField("↔", lay.gap, { v -> upd("gap") { it.copy(gap = v) } }, Modifier.weight(1f), min = 0f)
        Text("Промежуток", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
    }
    FieldRow {
        NumberField("⇿", lay.paddingH, { v -> upd("padH") { it.copy(paddingH = v) } }, Modifier.weight(1f), min = 0f)
        NumberField("↕", lay.paddingV, { v -> upd("padV") { it.copy(paddingV = v) } }, Modifier.weight(1f), min = 0f)
    }
    FieldRow {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val opts = listOf(LayoutAlign.START to "Начало", LayoutAlign.CENTER to "Центр", LayoutAlign.END to "Конец")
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
    SwitchRow("Размер по содержимому", lay.hug) { v -> upd("hug") { it.copy(hug = v) } }
}

@Composable
private fun LayerSection(state: EditorState, n: Node) {
    SectionHeader("Слой")
    FieldRow {
        Slider(
            value = n.opacity,
            onValueChange = { v -> state.updateSelected("opacity") { it.copy(opacity = (v * 100).roundToInt() / 100f) } },
            modifier = Modifier.weight(1f),
        )
        NumberField(
            "",
            (n.opacity * 100).roundToInt().toFloat(),
            { v -> state.updateSelected("opacity") { it.copy(opacity = v / 100f) } },
            Modifier.width(88.dp),
            min = 0f, max = 100f, suffix = "%",
        )
    }
}

@Composable
private fun TextSection(state: EditorState, n: Node) {
    SectionHeader("Текст")
    FieldRow {
        DropdownField(
            value = fontLabel(n.font),
            options = FontKind.entries.map { it to fontLabel(it) },
            onSelect = { f -> state.updateSelected { it.copy(font = f) } },
            modifier = Modifier.weight(1f),
        )
    }
    FieldRow {
        DropdownField(
            value = weightLabel(n.fontWeight),
            options = listOf(300, 400, 500, 600, 700, 900).map { it to weightLabel(it) },
            onSelect = { wv -> state.updateSelected { it.copy(fontWeight = wv) } },
            modifier = Modifier.weight(1f),
        )
        NumberField("Aa", n.fontSize, { v -> state.updateSelected("font-size") { it.copy(fontSize = v) } }, Modifier.width(96.dp), min = 1f, max = 1000f)
    }
    FieldRow {
        NumberField("↕", n.lineHeight, { v -> state.updateSelected("line-height") { it.copy(lineHeight = v) } }, Modifier.weight(1f), min = 0f)
        NumberField("⇿", n.letterSpacing, { v -> state.updateSelected("letter") { it.copy(letterSpacing = v) } }, Modifier.weight(1f), min = -100f, max = 100f, step = 0.1f)
    }
    HintText("↕ — высота строки (0 = авто), ⇿ — межбуквенный интервал")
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
        TipToggleButton(Icons.Outlined.FormatItalic, "Курсив", n.italic, { v -> state.updateSelected { it.copy(italic = v) } })
    }
    SwitchRow("Автоширина", n.autoWidth) { v -> state.updateSelected { it.copy(autoWidth = v) } }
    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        OutlinedButton(onClick = { state.startTextEditing(n.id) }) { Text("Редактировать текст") }
    }
}

private fun fontLabel(f: FontKind) = when (f) {
    FontKind.SANS -> "Roboto (без засечек)"
    FontKind.SERIF -> "С засечками"
    FontKind.MONO -> "Моноширинный"
    FontKind.CURSIVE -> "Рукописный"
}

private fun weightLabel(w: Int) = when {
    w <= 300 -> "Light · 300"
    w <= 400 -> "Regular · 400"
    w <= 500 -> "Medium · 500"
    w <= 600 -> "SemiBold · 600"
    w <= 700 -> "Bold · 700"
    else -> "Black · 900"
}

@Composable
private fun PolygonSection(state: EditorState, n: Node) {
    SectionHeader(if (n.type == NodeType.STAR) "Звезда" else "Многоугольник")
    FieldRow {
        NumberField(if (n.type == NodeType.STAR) "Лучи" else "Углы", n.sides.toFloat(), { v -> state.updateSelected("sides") { it.copy(sides = v.roundToInt().coerceIn(3, 60)) } }, Modifier.weight(1f), min = 3f, max = 60f)
    }
    if (n.type == NodeType.STAR) {
        FieldRow {
            Text("Глубина", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(72.dp))
            Slider(
                value = n.innerRatio,
                onValueChange = { v -> state.updateSelected("ratio") { it.copy(innerRatio = v) } },
                valueRange = 0.1f..1f,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FillSection(state: EditorState, n: Node, pick: (ColorTarget) -> Unit) {
    val isOpen = n.type == NodeType.LINE || (n.type == NodeType.PATH && !n.closed)
    SectionHeader(if (n.type == NodeType.TEXT) "Цвет текста" else "Заливка") {
        if (!isOpen && n.type != NodeType.IMAGE) {
            TipIconButton(Icons.Outlined.Add, "Добавить заливку", {
                state.updateSelected { it.copy(fills = it.fills + Fill(if (it.fills.isEmpty()) 0xFFD9D9D9 else 0x33000000)) }
            })
        }
    }
    if (isOpen) {
        HintText("У открытых контуров нет заливки — используйте обводку.")
        return
    }
    if (n.fills.isEmpty()) HintText("Нет заливки")
    n.fills.forEachIndexed { i, f ->
        PaintRow(
            color = f.color,
            visible = f.visible,
            onPick = { pick(ColorTarget.FillAt(i)) },
            onAlpha = { a -> state.updateSelected("fill-alpha") { nn -> nn.copy(fills = nn.fills.mapIndexed { j, ff -> if (j == i) ff.copy(color = withAlpha(ff.color, a)) else ff }) } },
            onToggle = { state.updateSelected { nn -> nn.copy(fills = nn.fills.mapIndexed { j, ff -> if (j == i) ff.copy(visible = !ff.visible) else ff }) } },
            onRemove = { state.updateSelected { nn -> nn.copy(fills = nn.fills.filterIndexed { j, _ -> j != i }) } },
        )
    }
}

@Composable
private fun StrokeSection(state: EditorState, n: Node, pick: (ColorTarget) -> Unit) {
    SectionHeader("Обводка") {
        TipIconButton(Icons.Outlined.Add, "Добавить обводку", {
            state.updateSelected { it.copy(strokes = it.strokes + StrokeStyle(0xFF1D1B20, 1f)) }
        })
    }
    if (n.strokes.isEmpty()) HintText("Нет обводки")
    n.strokes.forEachIndexed { i, s ->
        PaintRow(
            color = s.color,
            visible = s.visible,
            onPick = { pick(ColorTarget.StrokeAt(i)) },
            onAlpha = { a -> state.updateSelected("stroke-alpha") { nn -> nn.copy(strokes = nn.strokes.mapIndexed { j, ss -> if (j == i) ss.copy(color = withAlpha(ss.color, a)) else ss }) } },
            onToggle = { state.updateSelected { nn -> nn.copy(strokes = nn.strokes.mapIndexed { j, ss -> if (j == i) ss.copy(visible = !ss.visible) else ss }) } },
            onRemove = { state.updateSelected { nn -> nn.copy(strokes = nn.strokes.filterIndexed { j, _ -> j != i }) } },
        )
        FieldRow {
            NumberField("Толщ.", s.width, { v -> state.updateSelected("stroke-width") { nn -> nn.copy(strokes = nn.strokes.mapIndexed { j, ss -> if (j == i) ss.copy(width = v) else ss }) } }, Modifier.weight(1f), min = 0f, max = 1000f)
        }
    }
}

@Composable
private fun EffectsSection(state: EditorState, n: Node, pick: (ColorTarget) -> Unit) {
    val sh = n.shadow
    SectionHeader("Эффекты") {
        if (sh == null) TipIconButton(Icons.Outlined.Add, "Добавить тень", { state.updateSelected { it.copy(shadow = Shadow()) } })
        else TipIconButton(Icons.Outlined.Remove, "Убрать тень", { state.updateSelected { it.copy(shadow = null) } })
    }
    if (sh == null) {
        HintText("Тень под объектом")
        return
    }
    PaintRow(
        color = sh.color,
        visible = sh.visible,
        onPick = { pick(ColorTarget.ShadowColor) },
        onAlpha = { a -> state.updateSelected("shadow-alpha") { nn -> nn.copy(shadow = nn.shadow?.let { s -> s.copy(color = withAlpha(s.color, a)) }) } },
        onToggle = { state.updateSelected { nn -> nn.copy(shadow = nn.shadow?.let { s -> s.copy(visible = !s.visible) }) } },
        onRemove = { state.updateSelected { it.copy(shadow = null) } },
        label = "Тень",
    )
    FieldRow {
        NumberField("X", sh.x, { v -> state.updateSelected("sh-x") { it.copy(shadow = it.shadow?.copy(x = v)) } }, Modifier.weight(1f))
        NumberField("Y", sh.y, { v -> state.updateSelected("sh-y") { it.copy(shadow = it.shadow?.copy(y = v)) } }, Modifier.weight(1f))
        NumberField("Р", sh.blur, { v -> state.updateSelected("sh-blur") { it.copy(shadow = it.shadow?.copy(blur = v)) } }, Modifier.weight(1f), min = 0f)
    }
    HintText("X, Y — смещение, Р — размытие")
}

private fun withAlpha(c: Long, alphaPercent: Float): Long {
    val a = (alphaPercent / 100f * 255f).roundToInt().coerceIn(0, 255).toLong()
    return (c and 0x00FFFFFF) or (a shl 24)
}

@Composable
private fun PaintRow(
    color: Long,
    visible: Boolean,
    onPick: () -> Unit,
    onAlpha: (Float) -> Unit,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
    label: String? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            onClick = onPick,
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.weight(1f).height(40.dp),
        ) {
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                ColorSwatch(color.toColor(), size = 24.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    label ?: color.toColor().toHex(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        NumberField("", (((color shr 24) and 0xFF) / 255f * 100f).roundToInt().toFloat(), onAlpha, Modifier.width(76.dp), min = 0f, max = 100f, suffix = "%")
        TipIconButton(if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, if (visible) "Скрыть" else "Показать", onToggle, Modifier.size(36.dp))
        TipIconButton(Icons.Outlined.Remove, "Удалить", onRemove, Modifier.size(36.dp))
    }
}

@Composable
private fun ExportSection(state: EditorState) {
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var scale by remember { mutableStateOf(2f) }
    val sel = state.selectedNodes
    val targets: List<Node> = if (sel.isNotEmpty()) {
        val map = state.nodeMap
        sel.filter { n -> map.ancestors(n).none { it.id in state.selection } }
    } else state.topFrames().ifEmpty { state.nodes.filter { it.parentId == null && it.visible } }
    SectionHeader("Экспорт")
    FieldRow {
        SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
            ExportFormat.entries.forEachIndexed { i, f ->
                SegmentedButton(selected = format == f, onClick = { format = f }, shape = SegmentedButtonDefaults.itemShape(i, ExportFormat.entries.size)) {
                    Text(f.label)
                }
            }
        }
    }
    if (format == ExportFormat.PNG) {
        FieldRow {
            SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                val scales = listOf(1f, 2f, 3f, 4f)
                scales.forEachIndexed { i, s ->
                    SegmentedButton(selected = scale == s, onClick = { scale = s }, shape = SegmentedButtonDefaults.itemShape(i, scales.size), icon = {}) {
                        Text("${s.toInt()}×")
                    }
                }
            }
        }
    }
    val what = when {
        targets.isEmpty() -> "Нечего экспортировать"
        targets.size == 1 -> "«${targets[0].name}»"
        sel.isEmpty() -> "все фреймы (${targets.size})"
        else -> "выделенное (${targets.size})"
    }
    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        FilledTonalButton(
            enabled = targets.isNotEmpty(),
            onClick = {
                val doc = state.document
                val pageNodes = state.nodes
                val measurer = state.measurer ?: return@FilledTonalButton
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
                        val base = (if (group.size == 1) group[0].name else doc.name).replace(Regex("[^\\p{L}\\p{N} _.-]"), "").trim().ifEmpty { "Maket" }
                        val suffix = if (format == ExportFormat.PNG && scale != 1f) " @${scale.toInt()}x" else ""
                        val name = "$base$suffix.${format.ext}"
                        val loc = withContext(ioDispatcher) { exportFile(name, bytes, format.mime) }
                        if (loc != null) { saved++; where = loc }
                    }
                    state.toast(if (saved > 0) "Сохранено ($saved): $where" else "Не удалось экспортировать")
                }
            },
        ) {
            Icon(Icons.Outlined.FileDownload, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Экспорт: $what", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
