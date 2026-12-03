package app.maket.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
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
import app.maket.editor.fadingEdges
import app.maket.editor.toColor
import app.maket.model.DocTemplate
import app.maket.model.DocTemplates
import app.maket.model.Document
import app.maket.model.DocumentMeta
import app.maket.model.TemplateKind
import app.maket.model.unionBounds
import app.maket.platform.nowMillis
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import app.maket.ui.Motion
import app.maket.ui.components.ConfirmDialog
import app.maket.ui.components.RenameDialog
import app.maket.ui.icons.MaketIcons
import app.maket.ui.pressScale
import app.maket.ui.theme.MaketLogo
import app.maket.ui.theme.MaketMark
import app.maket.ui.tr
import kotlinx.coroutines.delay
import kotlin.math.min

@Composable
fun HomeScreen(
    docs: List<DocumentMeta>,
    loaded: Boolean,
    onOpen: (String) -> Unit,
    onCreate: (DocTemplate) -> Unit,
    onOpenExample: () -> Unit,
    onRename: (String, String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSettings: () -> Unit,
) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    var creating by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<DocumentMeta?>(null) }
    var deleting by remember { mutableStateOf<DocumentMeta?>(null) }
    val thumbs = remember { mutableStateMapOf<String, Document?>() }
    val grid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MaketLogo(36.dp)
                        Spacer(Modifier.width(14.dp))
                        Text("Maket", style = MaterialTheme.typography.headlineSmall)
                    }
                },
                actions = { IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, tr("Settings", "Настройки")) } },
                scrollBehavior = scroll,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { Haptics.play(Haptic.CLICK); creating = true },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(tr("New design", "Новый дизайн")) },
                expanded = grid.firstVisibleItemIndex < 2,
            )
        },
    ) { padding ->
        val filtered = docs.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
        LazyVerticalGrid(
            state = grid,
            columns = GridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "search") {
                SearchField(query, { query = it })
            }
            if (query.isBlank()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "createTitle") {
                    SectionTitle(tr("Start something new", "Создать новое"))
                }
                item(span = { GridItemSpan(maxLineSpan) }, key = "templates") {
                    val ls = androidx.compose.foundation.lazy.rememberLazyListState()
                    LazyRow(
                        state = ls,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fadingEdges(if (ls.canScrollBackward) 1f else 0f, if (ls.canScrollForward) 1f else 0f, 24.dp),
                    ) {
                        items(DocTemplates) { t -> TemplateCard(t) { Haptics.play(Haptic.CLICK); onCreate(t) } }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "recentTitle") {
                SectionTitle(
                    if (query.isBlank()) tr("Recent files", "Недавние файлы") else tr("Results: ${filtered.size}", "Найдено: ${filtered.size}"),
                    trailing = if (docs.isNotEmpty() && query.isBlank()) "${docs.size}" else null,
                )
            }
            if (loaded && filtered.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                    EmptyRecents(searching = query.isNotBlank(), onExample = onOpenExample)
                }
            }
            itemsIndexed(filtered, key = { _, m -> m.id }) { index, meta ->
                LaunchedEffect(meta.id, meta.updatedAt) { thumbs[meta.id] = Repository.load(meta.id) }
                Box(Modifier.animateItem()) {
                    DocCard(
                        meta = meta,
                        doc = thumbs[meta.id],
                        onOpen = { Haptics.play(Haptic.CLICK); onOpen(meta.id) },
                        onRename = { renaming = meta },
                        onDuplicate = { onDuplicate(meta.id) },
                        onDelete = { deleting = meta },
                    )
                }
            }
            if (query.isBlank()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "tipsTitle") {
                    SectionTitle(tr("Gestures & tips", "Жесты и советы"))
                }
                item(span = { GridItemSpan(maxLineSpan) }, key = "tips") {
                    val ls = androidx.compose.foundation.lazy.rememberLazyListState()
                    LazyRow(
                        state = ls,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fadingEdges(if (ls.canScrollBackward) 1f else 0f, if (ls.canScrollForward) 1f else 0f, 24.dp),
                    ) {
                        items(tips()) { TipCard(it) }
                    }
                }
            }
        }
    }

    if (creating) NewDesignChooser(onDismiss = { creating = false }, onExample = { creating = false; onOpenExample() }) { creating = false; onCreate(it) }
    renaming?.let { m ->
        RenameDialog(tr("Rename file", "Переименовать файл"), m.name, onConfirm = { onRename(m.id, it); renaming = null }, onDismiss = { renaming = null })
    }
    deleting?.let { m ->
        ConfirmDialog(
            tr("Delete file?", "Удалить файл?"),
            tr("“${m.name}” will be deleted permanently.", "«${m.name}» будет удалён без возможности восстановления."),
            tr("Delete", "Удалить"),
            onConfirm = { onDelete(m.id) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun SectionTitle(text: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp))
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = colors.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().height(56.dp)) {
        Row(Modifier.padding(start = 20.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search, null, tint = colors.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(tr("Search files", "Поиск файлов"), style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Outlined.Close, tr("Clear", "Очистить")) }
        }
    }
}

// ------------------------------------------------------------------ templates

@Composable
private fun TemplateCard(t: DocTemplate, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .width(148.dp)
            .pressScale(interaction, 0.95f)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(112.dp).clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            TemplatePreview(t.kind)
        }
        Spacer(Modifier.height(10.dp))
        Text(t.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 8.dp), maxLines = 1)
        Text(t.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 6.dp))
    }
}

/** Small device illustrations drawn from the theme's tonal roles. */
@Composable
private fun TemplatePreview(kind: TemplateKind) {
    val c = MaterialTheme.colorScheme
    val surface = c.surfaceContainerLowest
    val outline = c.outlineVariant
    val primary = c.primary
    val pc = c.primaryContainer
    val sc = c.secondaryContainer
    val tc = c.tertiaryContainer
    Canvas(Modifier.fillMaxSize().padding(14.dp)) {
        fun device(w: Float, h: Float, r: Float): Offset {
            val s = min(size.width / w, size.height / h)
            val dw = w * s
            val dh = h * s
            val o = Offset((size.width - dw) / 2f, (size.height - dh) / 2f)
            drawRoundRect(surface, o, Size(dw, dh), CornerRadius(r * s, r * s))
            drawRoundRect(outline, o, Size(dw, dh), CornerRadius(r * s, r * s), style = Stroke(1.dp.toPx()))
            return o
        }
        fun block(o: Offset, s: Float, x: Float, y: Float, w: Float, h: Float, color: Color, r: Float = 3f) =
            drawRoundRect(color, Offset(o.x + x * s, o.y + y * s), Size(w * s, h * s), CornerRadius(r * s, r * s))
        when (kind) {
            TemplateKind.PHONE -> {
                val w = 46f; val h = 84f
                val s = min(size.width / w, size.height / h)
                val o = device(w, h, 8f)
                block(o, s, 5f, 8f, 22f, 4f, primary, 2f)
                block(o, s, 5f, 16f, 36f, 20f, pc, 5f)
                block(o, s, 5f, 40f, 36f, 8f, sc, 3f)
                block(o, s, 5f, 51f, 36f, 8f, sc, 3f)
                block(o, s, 30f, 62f, 11f, 11f, tc, 3.5f)
                block(o, s, 0f, 76f, 46f, 8f, sc.copy(alpha = 0.6f), 0f)
            }
            TemplateKind.TABLET -> {
                val w = 70f; val h = 92f
                val s = min(size.width / w, size.height / h)
                val o = device(w, h, 7f)
                block(o, s, 6f, 8f, 30f, 5f, primary, 2f)
                block(o, s, 6f, 18f, 58f, 26f, pc, 5f)
                block(o, s, 6f, 48f, 27f, 36f, sc, 4f)
                block(o, s, 37f, 48f, 27f, 36f, tc, 4f)
            }
            TemplateKind.DESKTOP -> {
                val w = 110f; val h = 72f
                val s = min(size.width / w, size.height / h)
                val o = device(w, h, 5f)
                block(o, s, 0f, 0f, 24f, 72f, sc.copy(alpha = 0.7f), 5f)
                block(o, s, 5f, 8f, 14f, 3f, primary, 1.5f)
                block(o, s, 30f, 8f, 40f, 5f, c.onSurfaceVariant.copy(alpha = 0.5f), 2f)
                block(o, s, 30f, 18f, 74f, 22f, pc, 4f)
                block(o, s, 30f, 44f, 23f, 20f, sc, 3f)
                block(o, s, 56f, 44f, 23f, 20f, tc, 3f)
                block(o, s, 82f, 44f, 22f, 20f, sc, 3f)
            }
            TemplateKind.SLIDES -> {
                val w = 112f; val h = 63f
                val s = min(size.width / w, size.height / h)
                val o = device(w, h, 4f)
                block(o, s, 10f, 14f, 50f, 8f, primary, 2f)
                block(o, s, 10f, 27f, 40f, 4f, c.onSurfaceVariant.copy(alpha = 0.4f), 2f)
                block(o, s, 10f, 34f, 34f, 4f, c.onSurfaceVariant.copy(alpha = 0.4f), 2f)
                drawCircle(pc, 15f * s, Offset(o.x + 84f * s, o.y + 32f * s))
            }
            TemplateKind.POST -> {
                val w = 80f; val h = 80f
                val s = min(size.width / w, size.height / h)
                val o = device(w, h, 6f)
                block(o, s, 0f, 0f, 80f, 52f, pc, 6f)
                drawCircle(tc, 14f * s, Offset(o.x + 40f * s, o.y + 26f * s))
                block(o, s, 8f, 58f, 44f, 6f, primary, 2f)
                block(o, s, 8f, 68f, 30f, 4f, c.onSurfaceVariant.copy(alpha = 0.4f), 2f)
            }
            TemplateKind.BLANK -> {
                val step = 10.dp.toPx()
                var x = step / 2
                while (x < size.width) {
                    var y = step / 2
                    while (y < size.height) {
                        drawCircle(outline, 1.2.dp.toPx(), Offset(x, y))
                        y += step
                    }
                    x += step
                }
                drawCircle(pc, 18.dp.toPx(), center)
                val l = 7.dp.toPx()
                drawLine(c.onPrimaryContainer, Offset(center.x - l, center.y), Offset(center.x + l, center.y), 2.dp.toPx())
                drawLine(c.onPrimaryContainer, Offset(center.x, center.y - l), Offset(center.x, center.y + l), 2.dp.toPx())
            }
        }
    }
}

// ------------------------------------------------------------------ files

@Composable
private fun DocCard(meta: DocumentMeta, doc: Document?, onOpen: () -> Unit, onRename: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth().pressScale(interaction, 0.97f),
    ) {
        Column(
            Modifier.combinedClickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = onOpen,
                onLongClick = { Haptics.play(Haptic.LONG_PRESS); menu = true },
            )
        ) {
            Box(
                Modifier.padding(8.dp).fillMaxWidth().aspectRatio(4f / 3f).clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                if (doc != null) Thumbnail(doc) else MaketMark(28.dp, MaterialTheme.colorScheme.outlineVariant)
            }
            Row(Modifier.padding(start = 16.dp, end = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(meta.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ago(meta.updatedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, tr("File actions", "Действия с файлом")) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(tr("Open", "Открыть")) }, onClick = { menu = false; onOpen() })
                        DropdownMenuItem(text = { Text(tr("Rename", "Переименовать")) }, onClick = { menu = false; onRename() })
                        DropdownMenuItem(text = { Text(tr("Duplicate", "Дублировать")) }, onClick = { menu = false; onDuplicate() })
                        DropdownMenuItem(text = { Text(tr("Delete", "Удалить")) }, onClick = { menu = false; onDelete() })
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
        d < 60 -> tr("Edited just now", "Изменён только что")
        d < 3600 -> tr("Edited ${d / 60} min ago", "${d / 60} мин назад")
        d < 86400 -> tr("Edited ${d / 3600} h ago", "${d / 3600} ч назад")
        d < 86400 * 30 -> tr("Edited ${d / 86400} d ago", "${d / 86400} дн назад")
        else -> tr("Edited a while ago", "Давно")
    }
}

@Composable
private fun EmptyRecents(searching: Boolean, onExample: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            MaketMark(44.dp, MaterialTheme.colorScheme.primaryContainer)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(if (searching) tr("Nothing found", "Ничего не найдено") else tr("No files yet", "Файлов пока нет"), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (searching) tr("Try another name", "Попробуйте другое название") else tr("Pick a template above or explore the example file.", "Выберите шаблон выше или откройте пример."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!searching) {
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = onExample) { Text(tr("Open example", "Открыть пример")) }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ tips

private data class Tip(val icon: ImageVector, val title: String, val body: String)

private fun tips() = listOf(
    Tip(MaketIcons.Fill, tr("Change a color", "Сменить цвет"), tr("Select a layer and tap the color dot in the bottom bar.", "Выберите слой и нажмите на цветной кружок в нижней панели.")),
    Tip(Icons.Outlined.TouchApp, tr("Two-finger tap", "Касание двумя пальцами"), tr("Undo instantly. Three fingers redo.", "Мгновенная отмена. Тремя пальцами — повтор.")),
    Tip(MaketIcons.Layers, tr("Reorder layers", "Порядок слоёв"), tr("Open Layers and long-press a row to drag it.", "Откройте «Слои» и потяните строку после долгого нажатия.")),
    Tip(MaketIcons.AutoLayout, tr("Auto layout", "Автолэйаут"), tr("Stack items with even spacing, like real app UI.", "Ровные отступы между элементами, как в настоящем интерфейсе.")),
    Tip(MaketIcons.Export, tr("Export", "Экспорт"), tr("Save frames as PNG up to 4× or as SVG.", "Сохраняйте фреймы в PNG до 4× или в SVG.")),
)

@Composable
private fun TipCard(t: Tip) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.width(232.dp).height(148.dp)) {
        Column(Modifier.padding(18.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
                Icon(t.icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Spacer(Modifier.height(12.dp))
            Text(t.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.height(2.dp))
            Text(t.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f), maxLines = 3)
        }
    }
}

// ------------------------------------------------------------------ chooser

@Composable
private fun ChooserContent(onPick: (DocTemplate) -> Unit, onExample: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        DocTemplates.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                row.forEach { t ->
                    Box(Modifier.weight(1f)) { TemplateCardWide(t) { onPick(t) } }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        TextButton(onClick = onExample) { Text(tr("Open the example file", "Открыть файл-пример")) }
    }
}

@Composable
private fun TemplateCardWide(t: DocTemplate, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.96f)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .padding(8.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(96.dp).clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
            TemplatePreview(t.kind)
        }
        Spacer(Modifier.height(8.dp))
        Text(t.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 8.dp))
        Text(t.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp))
    }
}

@Composable
private fun NewDesignChooser(onDismiss: () -> Unit, onExample: () -> Unit, onPick: (DocTemplate) -> Unit) {
    BoxWithConstraints {
        if (maxWidth < 600.dp) {
            val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
                Text(tr("New design", "Новый дизайн"), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 24.dp, bottom = 16.dp))
                ChooserContent(onPick, onExample)
                Spacer(Modifier.height(16.dp))
            }
        } else {
            Dialog(onDismissRequest = onDismiss) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.widthIn(max = 480.dp)) {
                    Column(Modifier.padding(vertical = 24.dp)) {
                        Text(tr("New design", "Новый дизайн"), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 24.dp, bottom = 16.dp))
                        ChooserContent(onPick, onExample)
                    }
                }
            }
        }
    }
}
