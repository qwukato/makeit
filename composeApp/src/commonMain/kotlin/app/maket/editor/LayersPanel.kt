package app.maket.editor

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
    var pagesOpen by remember { mutableStateOf(true) }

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
        walk(null, 0)
        out
    }

    Column(modifier) {
        // Pages
        SectionHeader(tr("Pages", "Страницы")) {
            TipIconButton(Icons.Outlined.Add, tr("New page", "Новая страница"), { state.addPage() })
            TipIconButton(if (pagesOpen) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight, if (pagesOpen) tr("Collapse", "Свернуть") else tr("Expand", "Развернуть"), { pagesOpen = !pagesOpen })
        }
        if (pagesOpen) {
            Column(Modifier.heightIn(max = 200.dp)) {
                state.document.pages.forEach { p ->
                    val selected = p.id == state.pageId
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .height(40.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0f))
                            .combinedClickable(
                                onClick = { state.selectPage(p.id); onItemChosen() },
                                onDoubleClick = { renamingPage = p.id },
                                onLongClick = { pageMenu = p.id },
                            )
                            .padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Description, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            p.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box {
                            IconButton(onClick = { pageMenu = p.id }) {
                                Icon(Icons.Outlined.MoreVert, tr("Page actions", "Действия со страницей"), Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = pageMenu == p.id, onDismissRequest = { pageMenu = null }) {
                                DropdownMenuItem(text = { Text(tr("Rename", "Переименовать")) }, onClick = { pageMenu = null; renamingPage = p.id })
                                DropdownMenuItem(text = { Text(tr("Duplicate", "Дублировать")) }, onClick = { pageMenu = null; state.duplicatePage(p.id) })
                                DropdownMenuItem(
                                    text = { Text(tr("Delete", "Удалить")) },
                                    enabled = state.document.pages.size > 1,
                                    onClick = { pageMenu = null; deletingPage = p.id },
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
        SectionHeader(tr("Layers", "Слои"))
        if (rows.isEmpty()) {
            HintText(tr("This page is empty. Pick a tool and draw something.", "На странице пока пусто. Выберите инструмент внизу и нарисуйте что-нибудь."))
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
    val rowHeight = if (isDesktopPlatform) 36.dp else 44.dp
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
                    .clip(MaterialTheme.shapes.medium)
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
                Icon(n.icon(), null, Modifier.size(18.dp), tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(
                    n.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        !n.visible -> colors.onSurfaceVariant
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
                IconButton(onClick = { state.toggleVisible(listOf(n.id)) }, modifier = Modifier.size(32.dp)) {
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


/** Long-press menu of a layer: the few actions you need on a layer, nothing more. */
@Composable
private fun LayerMenu(state: EditorState, n: Node, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    fun act(a: () -> Unit): () -> Unit = { onDismiss(); app.maket.ui.Haptics.play(app.maket.ui.Haptic.CLICK); a() }
    DropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = colors.surfaceContainer,
        offset = androidx.compose.ui.unit.DpOffset(16.dp, 0.dp),
    ) {
        // Header: what this menu is about
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp).widthIn(min = 200.dp, max = 260.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(n.icon(), null, Modifier.size(18.dp), tint = colors.primary)
            Spacer(Modifier.width(10.dp))
            Text(n.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = colors.outlineVariant)
        @Composable
        fun item(icon: ImageVector, label: String, tint: androidx.compose.ui.graphics.Color = colors.onSurfaceVariant, textColor: androidx.compose.ui.graphics.Color = colors.onSurface, onClick: () -> Unit) =
            DropdownMenuItem(
                text = { Text(label, color = textColor) },
                leadingIcon = { Icon(icon, null, Modifier.size(20.dp), tint = tint) },
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 16.dp),
            )
        item(androidx.compose.material.icons.Icons.Outlined.Edit, tr("Rename", "Переименовать"), onClick = act { state.renamingId = n.id })
        item(androidx.compose.material.icons.Icons.Outlined.ContentCopy, tr("Duplicate", "Дублировать"), onClick = act { state.selection = setOf(n.id); state.duplicate() })
        item(
            if (n.visible) androidx.compose.material.icons.Icons.Outlined.VisibilityOff else androidx.compose.material.icons.Icons.Outlined.Visibility,
            if (n.visible) tr("Hide", "Скрыть") else tr("Show", "Показать"),
            onClick = act { state.toggleVisible(listOf(n.id)) },
        )
        item(
            if (n.locked) androidx.compose.material.icons.Icons.Outlined.LockOpen else androidx.compose.material.icons.Icons.Outlined.Lock,
            if (n.locked) tr("Unlock", "Открепить") else tr("Lock", "Закрепить"),
            onClick = act { state.toggleLocked(listOf(n.id)) },
        )
        HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = colors.outlineVariant)
        if (n.type == NodeType.GROUP) item(androidx.compose.material.icons.Icons.Outlined.LayersClear, tr("Ungroup", "Разгруппировать"), onClick = act { state.selection = setOf(n.id); state.ungroup() })
        else item(MaketIcons.Group, tr("Group", "Сгруппировать"), onClick = act { if (n.id !in state.selection) state.selection = setOf(n.id); state.group() })
        item(MaketIcons.Mask, if (n.isMask) tr("Remove mask", "Снять маску") else tr("Use as mask", "Сделать маской"), onClick = act { state.selection = setOf(n.id); state.useAsMask() })
        item(androidx.compose.material.icons.Icons.Outlined.FlipToFront, tr("Bring to front", "На передний план"), onClick = act { state.selection = setOf(n.id); state.reorder(app.maket.model.ZOrder.FRONT) })
        item(androidx.compose.material.icons.Icons.Outlined.FlipToBack, tr("Send to back", "На задний план"), onClick = act { state.selection = setOf(n.id); state.reorder(app.maket.model.ZOrder.BACK) })
        item(MaketIcons.Size, tr("Show on canvas", "Показать на холсте"), onClick = act { state.selection = setOf(n.id); state.zoomToSelection() })
        HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = colors.outlineVariant)
        item(androidx.compose.material.icons.Icons.Outlined.Delete, tr("Delete", "Удалить"), tint = colors.error, textColor = colors.error, onClick = act { state.selection = setOf(n.id); state.deleteSelection() })
    }
}
