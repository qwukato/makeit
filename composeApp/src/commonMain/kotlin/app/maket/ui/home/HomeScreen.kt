package app.maket.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.CropLandscape
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.maket.data.Repository
import app.maket.editor.ImageCache
import app.maket.editor.RenderEnv
import app.maket.editor.buildTree
import app.maket.editor.drawNode
import app.maket.editor.toColor
import app.maket.model.DocTemplate
import app.maket.model.DocTemplates
import app.maket.model.Document
import app.maket.model.DocumentMeta
import app.maket.model.unionBounds
import app.maket.platform.nowMillis
import app.maket.ui.components.ConfirmDialog
import app.maket.ui.components.RenameDialog
import app.maket.ui.theme.MaketLogo
import app.maket.ui.theme.MaketMark
import kotlin.math.min

@Composable
fun HomeScreen(
    docs: List<DocumentMeta>,
    loaded: Boolean,
    onOpen: (String) -> Unit,
    onCreate: (DocTemplate) -> Unit,
    onRename: (String, String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSettings: () -> Unit,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var creating by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<DocumentMeta?>(null) }
    var deleting by remember { mutableStateOf<DocumentMeta?>(null) }
    val thumbs = remember { mutableStateMapOf<String, Document?>() }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MaketLogo(32.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Maket")
                    }
                },
                actions = {
                    IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, "Настройки") }
                },
                scrollBehavior = scroll,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text("Новый дизайн") },
                expanded = scroll.state.collapsedFraction < 0.5f || docs.isEmpty(),
            )
        },
    ) { padding ->
        val filtered = docs.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
        if (loaded && docs.isEmpty()) {
            EmptyHome(Modifier.padding(padding).fillMaxSize()) { creating = true }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(176.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SearchField(query, { query = it }, Modifier.padding(bottom = 4.dp))
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        if (query.isBlank()) "Недавние" else "Найдено: ${filtered.size}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                    )
                }
                items(filtered, key = { it.id }) { meta ->
                    LaunchedEffect(meta.id, meta.updatedAt) {
                        thumbs[meta.id] = Repository.load(meta.id)
                    }
                    DocCard(
                        meta = meta,
                        doc = thumbs[meta.id],
                        onOpen = { onOpen(meta.id) },
                        onRename = { renaming = meta },
                        onDuplicate = { onDuplicate(meta.id) },
                        onDelete = { deleting = meta },
                    )
                }
            }
        }
    }

    if (creating) {
        NewDesignChooser(onDismiss = { creating = false }) { creating = false; onCreate(it) }
    }
    renaming?.let { m ->
        RenameDialog("Переименовать файл", m.name, onConfirm = { onRename(m.id, it); renaming = null }, onDismiss = { renaming = null })
    }
    deleting?.let { m ->
        ConfirmDialog(
            "Удалить файл?",
            "«${m.name}» будет удалён без возможности восстановления.",
            "Удалить",
            onConfirm = { onDelete(m.id) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = colors.surfaceContainerHigh, modifier = modifier.fillMaxWidth().height(56.dp)) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search, null, tint = colors.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text("Поиск файлов", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Outlined.Close, "Очистить") }
        }
    }
}

@Composable
private fun DocCard(
    meta: DocumentMeta,
    doc: Document?,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.combinedClickable(onClick = onOpen, onLongClick = { menu = true })) {
            Box(
                Modifier
                    .padding(8.dp)
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                if (doc != null) Thumbnail(doc) else MaketMark(28.dp, MaterialTheme.colorScheme.outlineVariant)
            }
            Row(Modifier.padding(start = 16.dp, end = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(meta.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ago(meta.updatedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Действия") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Открыть") }, onClick = { menu = false; onOpen() })
                        DropdownMenuItem(text = { Text("Переименовать") }, onClick = { menu = false; onRename() })
                        DropdownMenuItem(text = { Text("Дублировать") }, onClick = { menu = false; onDuplicate() })
                        DropdownMenuItem(text = { Text("Удалить") }, onClick = { menu = false; onDelete() })
                    }
                }
            }
        }
    }
}

@Composable
private fun Thumbnail(doc: Document) {
    val page = doc.pages.firstOrNull() ?: return
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val cache = remember(doc.id) { ImageCache() }
    val tree = remember(page) { buildTree(page.nodes) }
    val bounds = remember(page) { unionBounds(page.nodes.filter { it.parentId == null && it.visible }) }
    val bg = if (page.background != 0L) page.background.toColor() else MaterialTheme.colorScheme.surfaceContainerHighest
    if (bounds == null) {
        MaketMark(28.dp, MaterialTheme.colorScheme.outlineVariant)
        return
    }
    Canvas(Modifier.fillMaxSize().background(bg)) {
        val pad = 12.dp.toPx()
        val s = min((size.width - pad * 2) / maxOf(bounds.width, 1f), (size.height - pad * 2) / maxOf(bounds.height, 1f))
        val ox = (size.width - bounds.width * s) / 2f
        val oy = (size.height - bounds.height * s) / 2f
        val env = RenderEnv(measurer, doc.images, cache)
        withTransform({
            translate(ox, oy)
            scale(s, s, Offset.Zero)
            translate(-bounds.left, -bounds.top)
        }) {
            tree[null]?.forEach { drawNode(it, tree, env) }
        }
    }
}

private fun ago(t: Long): String {
    val d = (nowMillis() - t) / 1000
    return when {
        d < 60 -> "Изменён только что"
        d < 3600 -> "Изменён ${d / 60} мин назад"
        d < 86400 -> "Изменён ${d / 3600} ч назад"
        d < 86400 * 30 -> "Изменён ${d / 86400} дн назад"
        else -> "Изменён давно"
    }
}

@Composable
private fun EmptyHome(modifier: Modifier, onCreate: () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(32.dp).widthIn(max = 400.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            MaketMark(64.dp, MaterialTheme.colorScheme.primaryContainer)
            Spacer(Modifier.height(24.dp))
            Text("Здесь будут ваши макеты", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                "Создайте первый дизайн: экран приложения, сайт, презентацию или пост.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            FilledTonalButton(onClick = onCreate) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Новый дизайн")
            }
        }
    }
}

private fun DocTemplate.icon(): ImageVector = when (title) {
    "Телефон" -> Icons.Outlined.Smartphone
    "Планшет" -> Icons.Outlined.TabletAndroid
    "Компьютер" -> Icons.Outlined.Computer
    "Презентация" -> Icons.Outlined.CropLandscape
    "Пост" -> Icons.Outlined.CropSquare
    else -> Icons.Outlined.CropFree
}

@Composable
private fun TemplateList(onPick: (DocTemplate) -> Unit) {
    DocTemplates.forEach { t ->
        ListItem(
            headlineContent = { Text(t.title) },
            supportingContent = { Text(t.subtitle) },
            leadingContent = { Icon(t.icon(), null) },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0f)),
            modifier = Modifier.combinedClickable(onClick = { onPick(t) }),
        )
    }
}

@Composable
private fun NewDesignChooser(onDismiss: () -> Unit, onPick: (DocTemplate) -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints {
        if (maxWidth < 600.dp) {
            val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
                Text("Новый дизайн", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 24.dp, bottom = 8.dp))
                TemplateList(onPick)
                Spacer(Modifier.height(16.dp))
            }
        } else {
            Dialog(onDismissRequest = onDismiss) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.widthIn(max = 420.dp)) {
                    Column(Modifier.padding(vertical = 24.dp)) {
                        Text("Новый дизайн", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 24.dp))
                        Spacer(Modifier.height(8.dp))
                        TemplateList(onPick)
                        Row(Modifier.fillMaxWidth().padding(end = 16.dp, top = 8.dp), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onDismiss) { Text("Отмена") }
                        }
                    }
                }
            }
        }
    }
}
