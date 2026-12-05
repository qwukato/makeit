package app.maket.editor

import androidx.compose.foundation.clickable
import app.maket.ui.components.fadingEdges
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ChangeHistory
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.drawWithContent
import app.maket.model.LayoutDirection
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.ancestors
import app.maket.platform.isDesktopPlatform
import app.maket.ui.components.ConfirmDialog
import app.maket.ui.components.HintText
import app.maket.ui.components.RenameDialog
import app.maket.ui.components.SectionHeader
import app.maket.ui.components.TipIconButton
import app.maket.ui.icons.MaketIcons
import app.maket.ui.tr
import kotlin.math.roundToInt

fun Node.icon(): ImageVector = if (isMask) MaketIcons.Mask else when (type) {
    NodeType.FRAME -> if (layout != null && layout.direction != LayoutDirection.NONE) MaketIcons.AutoLayout else MaketIcons.Frame
    NodeType.GROUP -> MaketIcons.Group
    NodeType.RECT -> MaketIcons.Rectangle
    NodeType.ELLIPSE -> MaketIcons.Ellipse
    NodeType.POLYGON -> MaketIcons.Polygon
    NodeType.STAR -> MaketIcons.Star
    NodeType.LINE -> if (arrowEnd) MaketIcons.Arrow else MaketIcons.Line
    NodeType.TEXT -> MaketIcons.Text
    NodeType.PATH -> MaketIcons.Vector
    NodeType.IMAGE -> MaketIcons.Image
}

private data class LayerRow(val node: Node, val depth: Int, val hasChildren: Boolean)

@Composable
fun LayersPanel(state: EditorState, modifier: Modifier = Modifier, onItemChosen: () -> Unit = {}) {
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var renaming by remember { mutableStateOf<Node?>(null) }
    var pageMenu by remember { mutableStateOf<String?>(null) }
    var renamingPage by remember { mutableStateOf<String?>(null) }
    var deletingPage by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }

    // Reveal the selection inside collapsed containers
    LaunchedEffect(state.selection) {
        val map = state.nodeMap
        state.selection.forEach { id -> map[id]?.let { n -> map.ancestors(n).forEach { expanded[it.id] = true } } }
    }

    val rows: List<LayerRow> = run {
        val tree = state.tree
        val out = mutableListOf<LayerRow>()
        fun walk(parent: String?, depth: Int) {
            tree[parent].orEmpty().asReversed().forEach { n ->
                val kids = tree[n.id].orEmpty().isNotEmpty()
                out += LayerRow(n, depth, kids)
                val open = expanded[n.id] ?: (depth == 0 && n.type == NodeType.FRAME)
                if (kids && open) walk(n.id, depth + 1)
            }
        }
        val q = query.trim()
        if (q.isEmpty()) walk(null, 0)
        else {
            // Search: every matching layer, flat, in z-order
            fun find(parent: String?) {
                tree[parent].orEmpty().asReversed().forEach { n ->
                    if (n.name.contains(q, ignoreCase = true)) out += LayerRow(n, 0, false)
                    find(n.id)
                }
            }
            find(null)
        }
        out
    }

    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Text(tr("Layers", "Слои"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 10.dp))
        // Pages: one row of chips, long-press a chip for its actions
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier.fadingEdges(horizontal = true, start = 12.dp, end = 24.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(state.document.pages.size, key = { state.document.pages[it].id }) { i ->
                val p = state.document.pages[i]
                val selected = p.id == state.pageId
                val bg by androidx.compose.animation.animateColorAsState(if (selected) colors.secondaryContainer else colors.surfaceContainerHighest, label = "pg")
                Box {
                    Row(
                        Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).background(bg)
                            .combinedClickable(
                                onClick = { app.maket.ui.Haptics.play(app.maket.ui.Haptic.TICK); state.selectPage(p.id) },
                                onDoubleClick = { renamingPage = p.id },
                                onLongClick = { app.maket.ui.Haptics.play(app.maket.ui.Haptic.LONG_PRESS); pageMenu = p.id },
                            )
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            p.name, style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant, maxLines = 1,
                        )
                    }
                    DropdownMenu(expanded = pageMenu == p.id, onDismissRequest = { pageMenu = null }, shape = RoundedCornerShape(20.dp), containerColor = colors.surfaceContainerHigh) {
                        MenuRow(Icons.Outlined.Edit, tr("Rename", "Переименовать"), onClick = { pageMenu = null; renamingPage = p.id })
                        MenuRow(Icons.Outlined.ContentCopy, tr("Duplicate", "Дублировать"), onClick = { pageMenu = null; state.duplicatePage(p.id) })
                        if (state.document.pages.size > 1) MenuRow(Icons.Outlined.Delete, tr("Delete", "Удалить"), onClick = { pageMenu = null; deletingPage = p.id })
                    }
                }
            }
            item {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceContainerHighest)
                        .clickable { app.maket.ui.Haptics.play(app.maket.ui.Haptic.CLICK); state.addPage() },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Add, tr("New page", "Новая страница"), Modifier.size(20.dp)) }
            }
        }
        // Search
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp))
                .background(colors.surfaceContainerHigh).padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text(tr("Find a layer", "Найти слой"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                androidx.compose.foundation.text.BasicTextField(
                    query, { query = it }, singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.primary), modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) IconButton(onClick = { query = "" }, modifier = Modifier.size(32.dp)) { Icon(Icons.Outlined.Close, tr("Clear", "Очистить"), Modifier.size(18.dp)) }
        }
        if (rows.isEmpty()) {
            HintText(
                if (query.isNotBlank()) tr("No layers match “$query”.", "Нет слоёв с «$query».")
                else tr("This page is empty. Pick a tool and draw something.", "На странице пока пусто. Выберите инструмент внизу и нарисуйте что-нибудь."),
            )
        }
        LayersList(state, rows, expanded, onRename = { renaming = it }, onItemChosen = onItemChosen)
    }

    renaming?.let { n ->
        RenameDialog(tr("Rename layer", "Переименовать слой"), n.name, onConfirm = { state.rename(n.id, it); renaming = null }, onDismiss = { renaming = null })
    }
    renamingPage?.let { id ->
        val p = state.document.pages.firstOrNull { it.id == id }
        if (p != null) RenameDialog(tr("Rename page", "Переименовать страницу"), p.name, onConfirm = { state.renamePage(id, it); renamingPage = null }, onDismiss = { renamingPage = null })
    }
    deletingPage?.let { id ->
        val p = state.document.pages.firstOrNull { it.id == id }
        if (p != null) ConfirmDialog(
            tr("Delete page?", "Удалить страницу?"),
            tr("“${p.name}” and everything on it will be deleted. You can undo this.", "Страница «${p.name}» и всё её содержимое будут удалены. Действие можно отменить."),
            tr("Delete", "Удалить"),
            onConfirm = { state.deletePage(id) },
            onDismiss = { deletingPage = null },
        )
    }
}

private enum class DropZone { ABOVE, INSIDE, BELOW }

@Composable
private fun LayersList(
    state: EditorState,
    rows: List<LayerRow>,
    expanded: MutableMap<String, Boolean>,
    onRename: (Node) -> Unit,
    onItemChosen: () -> Unit,
) {
    val rowHeight = if (isDesktopPlatform) 34.dp else 42.dp
    val rowPx = with(LocalDensity.current) { rowHeight.toPx() }
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragDy by remember { mutableFloatStateOf(0f) }
    var dragStart by remember { mutableFloatStateOf(0f) }
    var dropTarget by remember { mutableStateOf<Pair<String, DropZone>?>(null) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    val slopPx = with(LocalDensity.current) { 12.dp.toPx() }
    val listState = rememberLazyListState()
    fun updateTarget() {
        val id = dragId ?: return
        val centerY = dragStart + dragDy + rowPx / 2f
        val hit = listState.layoutInfo.visibleItemsInfo.firstOrNull { centerY >= it.offset && centerY < it.offset + it.size }
        val target = if (hit == null || hit.key == id) null else {
            val row = rows.firstOrNull { it.node.id == hit.key }
            if (row == null) null else {
                val r = (centerY - hit.offset) / hit.size
                val zone = when {
                    row.node.isContainer && r > 0.25f && r < 0.75f -> DropZone.INSIDE
                    r < 0.5f -> DropZone.ABOVE
                    else -> DropZone.BELOW
                }
                row.node.id to zone
            }
        }
        if (target != dropTarget) {
            if (target != null) app.maket.ui.Haptics.play(app.maket.ui.Haptic.TICK)
            dropTarget = target
        }
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(rows, key = { _, r -> r.node.id }) { index, row ->
            val n = row.node
            val selected = n.id in state.selection
            val dragging = dragId == n.id
            val colors = MaterialTheme.colorScheme
            val zone = dropTarget?.takeIf { it.first == n.id }?.second
            val indent = with(LocalDensity.current) { (16 + row.depth * 16).dp.toPx() }
            val lineColor = colors.primary
            val guide = colors.outlineVariant.copy(alpha = 0.6f)
            Row(
                Modifier
                    .zIndex(if (dragging) 1f else 0f)
                    .drawWithContent {
                        drawContent()
                        val stroke = 2.dp.toPx()
                        when (zone) {
                            DropZone.ABOVE -> {
                                drawLine(lineColor, androidx.compose.ui.geometry.Offset(indent, 1f), androidx.compose.ui.geometry.Offset(size.width - 8.dp.toPx(), 1f), stroke)
                                drawCircle(lineColor, 3.dp.toPx(), androidx.compose.ui.geometry.Offset(indent, 1f))
                            }
                            DropZone.BELOW -> {
                                val y = size.height - 1f
                                drawLine(lineColor, androidx.compose.ui.geometry.Offset(indent, y), androidx.compose.ui.geometry.Offset(size.width - 8.dp.toPx(), y), stroke)
                                drawCircle(lineColor, 3.dp.toPx(), androidx.compose.ui.geometry.Offset(indent, y))
                            }
                            DropZone.INSIDE -> drawRoundRect(
                                lineColor,
                                topLeft = androidx.compose.ui.geometry.Offset(8.dp.toPx(), 1f),
                                size = androidx.compose.ui.geometry.Size(size.width - 16.dp.toPx(), size.height - 2f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
                            )
                            null -> {}
                        }
                    }
                    .graphicsLayer { translationY = if (dragging) dragDy else 0f; shadowElevation = if (dragging) 8f else 0f }
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(rowHeight)
                    // Indent guides: a hairline per nesting level, like a tree
                    .drawBehind {
                        for (d in 0 until row.depth) {
                            val x = (22 + d * 16).dp.toPx()
                            drawLine(guide, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 1.dp.toPx())
                        }
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            dragging -> colors.surfaceContainerHighest
                            selected -> colors.secondaryContainer
                            state.hoverId == n.id -> colors.surfaceContainerHigh
                            else -> colors.surfaceContainerLow.copy(alpha = 0f)
                        }
                    )
                    .pointerInput(n.id, rows.size) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                app.maket.ui.Haptics.play(app.maket.ui.Haptic.LONG_PRESS)
                                // The menu is opened by onLongClick; moving on turns the press into a drag
                                dragId = n.id
                                dragDy = 0f
                                dragStart = (listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == n.id }?.offset ?: 0).toFloat()
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dragDy += amount.y
                                if (menuFor != null && kotlin.math.abs(dragDy) > slopPx) menuFor = null
                                updateTarget()
                            },
                            onDragEnd = {
                                // Rows are listed top-most first: "above" in the list means above in z-order
                                when (val t = dropTarget) {
                                    null -> {}
                                    else -> when (t.second) {
                                        DropZone.INSIDE -> state.moveIntoContainer(n.id, t.first)
                                        DropZone.ABOVE -> state.moveLayer(n.id, t.first, above = true)
                                        DropZone.BELOW -> state.moveLayer(n.id, t.first, above = false)
                                    }
                                }
                                dragId = null
                                dragDy = 0f
                                dropTarget = null
                            },
                            onDragCancel = { dragId = null; dragDy = 0f; dropTarget = null },
                        )
                    }
                    .combinedClickable(
                        onClick = {
                            state.select(n.id, state.multiSelect)
                            onItemChosen()
                        },
                        onDoubleClick = { onRename(n) },
                        // With a long-click handler, letting go after a hold is not a tap — the drawer stays open
                        onLongClick = {
                            app.maket.ui.Haptics.play(app.maket.ui.Haptic.LONG_PRESS)
                            if (n.id !in state.selection) state.selection = setOf(n.id)
                            menuFor = n.id
                        },
                    )
                    .padding(start = (8 + row.depth * 16).dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (row.hasChildren) {
                    val open = expanded[n.id] ?: (row.depth == 0 && n.type == NodeType.FRAME)
                    IconButton(onClick = { expanded[n.id] = !open }, modifier = Modifier.size(28.dp)) {
                        Icon(if (open) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight, if (open) tr("Collapse", "Свернуть") else tr("Expand", "Развернуть"), Modifier.size(18.dp))
                    }
                } else Spacer(Modifier.width(28.dp))
                val top = n.type == NodeType.FRAME && row.depth == 0
                if (top) {
                    Box(Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(if (selected) colors.onSecondaryContainer.copy(alpha = 0.12f) else colors.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                        Icon(n.icon(), null, Modifier.size(16.dp), tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant)
                    }
                } else Icon(n.icon(), null, Modifier.size(18.dp), tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Text(
                    n.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        !n.visible -> colors.onSurfaceVariant.copy(alpha = 0.6f)
                        selected -> colors.onSecondaryContainer
                        else -> colors.onSurface
                    },
                    fontWeight = if (n.type == NodeType.FRAME && row.depth == 0) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (n.locked) {
                    IconButton(onClick = { state.toggleLocked(listOf(n.id)) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Lock, tr("Unlock", "Разблокировать"), Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                    }
                }
                // The eye only where it matters: hidden layers, the selection, and on desktop always
                if (!n.visible || selected || isDesktopPlatform || state.hoverId == n.id) IconButton(onClick = { state.toggleVisible(listOf(n.id)) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (n.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        if (n.visible) tr("Hide", "Скрыть") else tr("Show", "Показать"),
                        Modifier.size(16.dp),
                        tint = colors.onSurfaceVariant,
                    )
                }
                if (menuFor == n.id) {
                    LayerMenu(state, n, onDismiss = { menuFor = null })
                }
            }
        }
    }
}


/** Long-press menu of a layer: one row of quick buttons and the few actions a layer needs. */
@Composable
private fun LayerMenu(state: EditorState, n: Node, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    fun act(a: () -> Unit): () -> Unit = { onDismiss(); app.maket.ui.Haptics.play(app.maket.ui.Haptic.CLICK); a() }
    fun only(a: () -> Unit): () -> Unit = act { state.selection = setOf(n.id); a() }
    DropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.surfaceContainerHigh,
        offset = androidx.compose.ui.unit.DpOffset(16.dp, 0.dp),
    ) {
        Column(Modifier.width(248.dp)) {
            app.maket.ui.components.ConnectedIcons(listOf(
                app.maket.ui.components.ConnectedIcon(androidx.compose.material.icons.Icons.Outlined.Edit, tr("Rename", "Переименовать"), onClick = act { state.renamingId = n.id }),
                app.maket.ui.components.ConnectedIcon(androidx.compose.material.icons.Icons.Outlined.ContentCopy, tr("Duplicate", "Дублировать"), onClick = only { state.duplicate() }),
                app.maket.ui.components.ConnectedIcon(
                    if (n.visible) androidx.compose.material.icons.Icons.Outlined.VisibilityOff else androidx.compose.material.icons.Icons.Outlined.Visibility,
                    if (n.visible) tr("Hide", "Скрыть") else tr("Show", "Показать"), onClick = act { state.toggleVisible(listOf(n.id)) },
                ),
                app.maket.ui.components.ConnectedIcon(
                    if (n.locked) androidx.compose.material.icons.Icons.Outlined.LockOpen else androidx.compose.material.icons.Icons.Outlined.Lock,
                    if (n.locked) tr("Unlock", "Открепить") else tr("Lock", "Закрепить"), onClick = act { state.toggleLocked(listOf(n.id)) },
                ),
                app.maket.ui.components.ConnectedIcon(androidx.compose.material.icons.Icons.Outlined.Delete, tr("Delete", "Удалить"), danger = true, onClick = only { state.deleteSelection() }),
            ), Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), height = 48.dp)
            HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = colors.outlineVariant)
            if (n.type == NodeType.GROUP) MenuRow(androidx.compose.material.icons.Icons.Outlined.LayersClear, tr("Ungroup", "Разгруппировать"), onClick = only { state.ungroup() })
            else MenuRow(MaketIcons.Group, tr("Group", "Сгруппировать"), onClick = act { if (n.id !in state.selection) state.selection = setOf(n.id); state.group() })
            MenuRow(MaketIcons.Mask, if (n.isMask) tr("Remove mask", "Снять маску") else tr("Use as mask", "Маска"), onClick = only { state.useAsMask() })
            MenuRow(androidx.compose.material.icons.Icons.Outlined.FlipToFront, tr("Order", "Порядок")) {
                app.maket.ui.components.ConnectedIcons(listOf(
                    app.maket.ui.components.ConnectedIcon(androidx.compose.material.icons.Icons.Outlined.FlipToFront, tr("Bring to front", "На передний план"), onClick = only { state.reorder(app.maket.model.ZOrder.FRONT) }),
                    app.maket.ui.components.ConnectedIcon(androidx.compose.material.icons.Icons.Outlined.FlipToBack, tr("Send to back", "На задний план"), onClick = only { state.reorder(app.maket.model.ZOrder.BACK) }),
                ), height = 34.dp, fill = false, itemWidth = 40.dp)
            }
            MenuRow(MaketIcons.Size, tr("Show on canvas", "Показать на холсте"), onClick = only { state.zoomToSelection() })
        }
    }
}
