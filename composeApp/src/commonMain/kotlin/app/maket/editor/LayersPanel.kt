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

fun Node.icon(): ImageVector = when (type) {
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
    val listState = rememberLazyListState()
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(rows, key = { _, r -> r.node.id }) { index, row ->
            val n = row.node
            val selected = n.id in state.selection
            val dragging = dragId == n.id
            val colors = MaterialTheme.colorScheme
            Row(
                Modifier
                    .zIndex(if (dragging) 1f else 0f)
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
                            onDragStart = { dragId = n.id; dragDy = 0f },
                            onDrag = { change, amount -> change.consume(); dragDy += amount.y },
                            onDragEnd = {
                                val shift = (dragDy / rowPx).roundToInt()
                                val targetIndex = (index + shift).coerceIn(0, rows.size - 1)
                                if (shift != 0 && targetIndex != index) {
                                    val target = rows[targetIndex].node
                                    // rows are shown top-most first: moving up means "above" in z-order
                                    state.moveLayer(n.id, target.id, above = shift < 0)
                                }
                                dragId = null
                                dragDy = 0f
                            },
                            onDragCancel = { dragId = null; dragDy = 0f },
                        )
                    }
                    .combinedClickable(
                        onClick = {
                            state.select(n.id, state.multiSelect)
                            onItemChosen()
                        },
                        onDoubleClick = { onRename(n) },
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
            }
        }
    }
}
