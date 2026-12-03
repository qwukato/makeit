package app.maket.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.maket.data.AppLifecycle
import app.maket.data.AppSettings
import app.maket.model.Document
import app.maket.model.FramePresets
import app.maket.model.NodeType
import app.maket.model.ZOrder
import app.maket.platform.PlatformBackHandler
import app.maket.platform.isDesktopPlatform
import app.maket.platform.pickImageBytes
import app.maket.ui.components.RenameDialog
import app.maket.ui.components.TipIconButton
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class Sheet { LAYERS, DESIGN }

@OptIn(FlowPreview::class)
@Composable
fun EditorScreen(
    initial: Document,
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onSave: (Document) -> Unit,
    onExit: (Document) -> Unit,
) {
    val state = remember(initial.id) { EditorState(initial) }
    state.settings = settings
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val rootFocus = remember { FocusRequester() }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var renamingDoc by remember { mutableStateOf(false) }
    var showShortcuts by remember { mutableStateOf(false) }
    var showLayersPanel by remember { mutableStateOf(true) }

    LaunchedEffect(state) {
        snapshotFlow { state.document }.drop(1).collect { AppLifecycle.pending = it }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.document }.drop(1).debounce(700).collect {
            onSave(it)
            if (AppLifecycle.pending === it) AppLifecycle.pending = null
        }
    }
    LaunchedEffect(state) {
        state.messages.collect { msg ->
            snackbar.currentSnackbarData?.dismiss()
            launch { snackbar.showSnackbar(msg) }
        }
    }
    LaunchedEffect(Unit) {
        try {
            rootFocus.requestFocus()
        } catch (_: Exception) {
        }
    }

    fun exit() {
        state.finishTextEditing()
        onExit(state.document)
    }

    fun insertImage() {
        scope.launch {
            val bytes = pickImageBytes()
            if (bytes != null) state.insertImage(bytes)
        }
    }

    PlatformBackHandler(enabled = !state.presenting) {
        when {
            state.editingTextId != null -> state.finishTextEditing()
            state.contextMenuAt != null -> state.contextMenuAt = null
            state.penPoints.isNotEmpty() -> state.finishPen(close = false)
            state.tool != Tool.SELECT -> state.tool = Tool.SELECT
            state.selection.isNotEmpty() -> state.clearSelection()
            else -> exit()
        }
    }

    if (state.presenting) {
        PresentScreen(state) { state.presenting = false }
        return
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .focusRequester(rootFocus)
            .focusable()
            .onKeyEvent { handleShortcut(state, it, ::insertImage) }
    ) {
        val expanded = maxWidth >= 840.dp
        val onCanvasFocus = {
            focusManager.clearFocus()
            try {
                rootFocus.requestFocus()
            } catch (_: Exception) {
            }
            Unit
        }
        val menu: @Composable (Offset) -> Unit = { pos ->
            Box(Modifier.offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }) {
                DropdownMenu(expanded = true, onDismissRequest = { state.contextMenuAt = null }) {
                    EditorMenuItems(state, onDismiss = { state.contextMenuAt = null }, onInsertImage = ::insertImage)
                }
            }
        }

        Column(Modifier.fillMaxSize().imePadding()) {
            EditorTopBar(
                state = state,
                expanded = expanded,
                settings = settings,
                onSettingsChange = onSettingsChange,
                onBack = ::exit,
                onRename = { renamingDoc = true },
                onLayers = { if (expanded) showLayersPanel = !showLayersPanel else sheet = Sheet.LAYERS },
                onShortcuts = { showShortcuts = true },
                onInsertImage = ::insertImage,
            )
            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (expanded && showLayersPanel) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.width(264.dp).fillMaxHeight()) {
                        LayersPanel(state, Modifier.fillMaxSize())
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    EditorCanvas(state, Modifier.fillMaxSize(), onCanvasFocus = onCanvasFocus, contextMenu = menu)

                    // Hints & tool tips at the top
                    Column(
                        Modifier.align(Alignment.TopCenter).padding(top = 12.dp, start = 12.dp, end = 12.dp).widthIn(max = 520.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnimatedVisibility(settings.showHints, enter = fadeIn(), exit = fadeOut()) {
                            HintCard(expanded) { onSettingsChange(settings.copy(showHints = false)) }
                        }
                        AnimatedVisibility(state.tool != Tool.SELECT, enter = fadeIn(), exit = fadeOut()) {
                            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.inverseSurface) {
                                Text(
                                    state.tool.hint(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    if (state.nodes.isEmpty() && state.tool == Tool.SELECT) {
                        EmptyCanvas(state, Modifier.align(Alignment.Center))
                    }

                    // Bottom controls
                    Column(
                        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp, start = 8.dp, end = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SnackbarHost(snackbar)
                        AnimatedVisibility(
                            state.penPoints.isNotEmpty(),
                            enter = fadeIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + slideOutVertically { it / 2 },
                        ) { PenBar(state) }
                        if (!expanded) {
                            AnimatedVisibility(
                                state.selection.isNotEmpty() && state.editingTextId == null && state.penPoints.isEmpty(),
                                enter = fadeIn() + slideInVertically { it / 2 },
                                exit = fadeOut() + slideOutVertically { it / 2 },
                            ) {
                                var more by remember { mutableStateOf(false) }
                                Box {
                                    SelectionBar(
                                        state,
                                        onProperties = { sheet = Sheet.DESIGN },
                                        onLayers = { sheet = Sheet.LAYERS },
                                        onMore = { more = true },
                                    )
                                    DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                                        EditorMenuItems(state, onDismiss = { more = false }, onInsertImage = ::insertImage)
                                    }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FloatingToolbar(state, expanded, onInsertImage = ::insertImage)
                        }
                        if (!expanded && state.tool == Tool.SELECT && state.editingTextId == null) {
                            MultiSelectChip(state)
                        }
                    }
                    if (expanded) {
                        ZoomChip(state, Modifier.align(Alignment.BottomEnd).padding(16.dp))
                    }
                }
                if (expanded) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.width(304.dp).fillMaxHeight()) {
                        DesignPanel(state, compact = false, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }

        if (!expanded && sheet != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
            ModalBottomSheet(onDismissRequest = { sheet = null }, sheetState = sheetState) {
                Box(Modifier.fillMaxWidth().fillMaxHeight(0.8f)) {
                    when (sheet) {
                        Sheet.LAYERS -> LayersPanel(state, Modifier.fillMaxSize())
                        Sheet.DESIGN -> DesignPanel(state, compact = true, modifier = Modifier.fillMaxSize())
                        null -> {}
                    }
                }
            }
        }
    }

    if (renamingDoc) {
        RenameDialog("Название файла", state.document.name, onConfirm = { state.renameDocument(it); renamingDoc = false }, onDismiss = { renamingDoc = false })
    }
    if (showShortcuts) ShortcutsDialog { showShortcuts = false }
}

@Composable
private fun EditorTopBar(
    state: EditorState,
    expanded: Boolean,
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onLayers: () -> Unit,
    onShortcuts: () -> Unit,
    onInsertImage: () -> Unit,
) {
    var more by remember { mutableStateOf(false) }
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        navigationIcon = { TipIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "К файлам", onBack) },
        title = {
            Column(Modifier.clickable(onClick = onRename)) {
                Text(state.document.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(state.page.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        },
        actions = {
            TipIconButton(Icons.AutoMirrored.Outlined.Undo, "Отменить" + if (isDesktopPlatform) " (Ctrl+Z)" else "", { state.undo() }, enabled = state.canUndo)
            TipIconButton(Icons.AutoMirrored.Outlined.Redo, "Повторить" + if (isDesktopPlatform) " (Ctrl+Shift+Z)" else "", { state.redo() }, enabled = state.canRedo)
            TipIconButton(Icons.Outlined.Layers, if (expanded) "Показать/скрыть слои" else "Слои и страницы", onLayers)
            if (expanded) TipIconButton(Icons.Outlined.PlayArrow, "Презентация", { state.finishTextEditing(); state.presenting = true })
            Box {
                TipIconButton(Icons.Outlined.MoreVert, "Ещё", { more = true })
                DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                    if (!expanded) {
                        DropdownMenuItem(text = { Text("Презентация") }, leadingIcon = { Icon(Icons.Outlined.PlayArrow, null) }, onClick = { more = false; state.finishTextEditing(); state.presenting = true })
                    }
                    DropdownMenuItem(text = { Text("Переименовать файл") }, onClick = { more = false; onRename() })
                    DropdownMenuItem(text = { Text("Вставить изображение") }, onClick = { more = false; onInsertImage() })
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Показать всё") }, trailingIcon = { Shortcut("Shift+1") }, onClick = { more = false; state.zoomToFit() })
                    DropdownMenuItem(text = { Text("К выделенному") }, trailingIcon = { Shortcut("Shift+2") }, onClick = { more = false; state.zoomToSelection() })
                    DropdownMenuItem(text = { Text("Масштаб 100%") }, trailingIcon = { Shortcut("Shift+0") }, onClick = { more = false; state.zoomTo100() })
                    HorizontalDivider()
                    CheckItem("Привязка к пикселям", settings.snapToPixels) { onSettingsChange(settings.copy(snapToPixels = it)) }
                    CheckItem("Умные направляющие", settings.smartGuides) { onSettingsChange(settings.copy(smartGuides = it)) }
                    CheckItem("Названия фреймов", settings.showFrameNames) { onSettingsChange(settings.copy(showFrameNames = it)) }
                    CheckItem("Подсказки", settings.showHints) { onSettingsChange(settings.copy(showHints = it)) }
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Горячие клавиши") }, onClick = { more = false; onShortcuts() })
                }
            }
        },
    )
}

@Composable
private fun CheckItem(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { if (checked) Icon(Icons.Outlined.Check, null) else Spacer(Modifier.size(24.dp)) },
        onClick = { onChange(!checked) },
    )
}

@Composable
private fun Shortcut(text: String) {
    if (isDesktopPlatform) Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun MenuItem(label: String, shortcut: String = "", enabled: Boolean = true, onDismiss: () -> Unit, action: () -> Unit) {
    val trailing: (@Composable () -> Unit)? = if (shortcut.isNotEmpty() && isDesktopPlatform) {
        { Shortcut(shortcut) }
    } else null
    DropdownMenuItem(
        text = { Text(label) },
        trailingIcon = trailing,
        enabled = enabled,
        onClick = { onDismiss(); action() },
    )
}

@Composable
fun EditorMenuItems(state: EditorState, onDismiss: () -> Unit, onInsertImage: () -> Unit) {
    val hasSel = state.selection.isNotEmpty()
    val d = onDismiss
    if (hasSel) {
        MenuItem("Копировать", "Ctrl+C", onDismiss = d) { state.copy() }
        MenuItem("Вырезать", "Ctrl+X", onDismiss = d) { state.cut() }
    }
    MenuItem("Вставить", "Ctrl+V", enabled = Clipboard.nodes.isNotEmpty(), onDismiss = d) { state.paste() }
    if (hasSel) {
        MenuItem("Дублировать", "Ctrl+D", onDismiss = d) { state.duplicate() }
        MenuItem("Удалить", "Del", onDismiss = d) { state.deleteSelection() }
        HorizontalDivider()
        MenuItem("Сгруппировать", "Ctrl+G", onDismiss = d) { state.group() }
        val canUngroup = state.selectedNodes.any { it.type == NodeType.GROUP || (it.type == NodeType.FRAME && state.nodes.any { c -> c.parentId == it.id }) }
        if (canUngroup) MenuItem("Разгруппировать", "Ctrl+Shift+G", onDismiss = d) { state.ungroup() }
        MenuItem("Обернуть во фрейм", "Ctrl+Alt+G", onDismiss = d) { state.wrapInFrame() }
        MenuItem("Добавить автолэйаут", "Shift+A", onDismiss = d) { state.addAutoLayout() }
        HorizontalDivider()
        MenuItem("На передний план", "Ctrl+Shift+]", onDismiss = d) { state.reorder(ZOrder.FRONT) }
        MenuItem("Переместить вперёд", "Ctrl+]", onDismiss = d) { state.reorder(ZOrder.FORWARD) }
        MenuItem("Переместить назад", "Ctrl+[", onDismiss = d) { state.reorder(ZOrder.BACKWARD) }
        MenuItem("На задний план", "Ctrl+Shift+[", onDismiss = d) { state.reorder(ZOrder.BACK) }
        HorizontalDivider()
        MenuItem("Отразить по горизонтали", "Shift+H", onDismiss = d) { state.flip(true) }
        MenuItem("Отразить по вертикали", "Shift+V", onDismiss = d) { state.flip(false) }
        MenuItem(if (state.selectedNodes.all { !it.visible }) "Показать" else "Скрыть", "Ctrl+Shift+H", onDismiss = d) { state.toggleVisible() }
        MenuItem(if (state.selectedNodes.all { it.locked }) "Разблокировать" else "Заблокировать", "Ctrl+Shift+L", onDismiss = d) { state.toggleLocked() }
        MenuItem("Показать выделенное", "Shift+2", onDismiss = d) { state.zoomToSelection() }
    } else {
        MenuItem("Выделить всё", "Ctrl+A", onDismiss = d) { state.selectAll() }
        MenuItem("Вставить изображение", "Ctrl+I", onDismiss = d) { onInsertImage() }
        MenuItem("Показать всё", "Shift+1", onDismiss = d) { state.zoomToFit() }
    }
}

@Composable
private fun HintCard(expanded: Boolean, onDismiss: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp, end = 4.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Lightbulb, null, Modifier.padding(top = 2.dp).size(20.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (isDesktopPlatform && expanded)
                        "Колесо — прокрутка, Ctrl + колесо — масштаб, пробел или средняя кнопка — перемещение холста. Правая кнопка — меню. Клавиши: V, F, R, O, L, T, P."
                    else
                        "Двумя пальцами — двигать и масштабировать холст. Долгое нажатие — меню. Двойное нажатие на текст — редактирование.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Понятно") }
            }
        }
    }
}

@Composable
private fun EmptyCanvas(state: EditorState, modifier: Modifier) {
    Surface(modifier = modifier.padding(24.dp).widthIn(max = 420.dp), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.Tag, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text("Начните с фрейма", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "Фрейм — это экран будущего интерфейса. Добавьте готовый размер или нарисуйте свой инструментом «Фрейм».",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { val p = FramePresets[0]; state.insertPresetFrame(p.w, p.h, p.name) }) { Text("Телефон") }
                OutlinedButton(onClick = { val p = FramePresets[6]; state.insertPresetFrame(p.w, p.h, p.name) }) { Text("Компьютер") }
            }
        }
    }
}

@Composable
private fun ZoomChip(state: EditorState, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Surface(onClick = { open = true }, shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 2.dp) {
            Text("${(state.scale * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Увеличить") }, trailingIcon = { Shortcut("+") }, onClick = { state.zoomBy(1.25f) })
            DropdownMenuItem(text = { Text("Уменьшить") }, trailingIcon = { Shortcut("−") }, onClick = { state.zoomBy(0.8f) })
            HorizontalDivider()
            DropdownMenuItem(text = { Text("Показать всё") }, trailingIcon = { Shortcut("Shift+1") }, onClick = { open = false; state.zoomToFit() })
            DropdownMenuItem(text = { Text("К выделенному") }, trailingIcon = { Shortcut("Shift+2") }, onClick = { open = false; state.zoomToSelection() })
            listOf(50, 100, 200).forEach { z ->
                DropdownMenuItem(text = { Text("$z%") }, onClick = { open = false; state.zoomAt(z / 100f, state.canvasCenter()) })
            }
        }
    }
}

@Composable
private fun ShortcutsDialog(onDismiss: () -> Unit) {
    val rows = listOf(
        "V" to "Выделение", "H" to "Рука", "F / A" to "Фрейм", "R" to "Прямоугольник", "O" to "Эллипс",
        "L" to "Линия", "Shift+L" to "Стрелка", "T" to "Текст", "P" to "Перо", "Shift+P" to "Карандаш",
        "Ctrl+Z / Ctrl+Shift+Z" to "Отменить / повторить", "Ctrl+C / X / V" to "Копировать / вырезать / вставить",
        "Ctrl+D" to "Дублировать", "Ctrl+G / Ctrl+Shift+G" to "Группировать / разгруппировать",
        "Ctrl+Alt+G" to "Обернуть во фрейм", "Shift+A" to "Автолэйаут", "Ctrl+[ / ]" to "Назад / вперёд по слоям",
        "Стрелки (+Shift)" to "Сдвинуть на 1 (10) px", "Delete" to "Удалить", "Enter / Shift+Enter" to "Внутрь / к родителю",
        "Shift+1 / 2 / 0" to "Всё / выделенное / 100%", "Ctrl+колесо, + / −" to "Масштаб", "Пробел + мышь" to "Двигать холст",
        "Shift при перетаскивании" to "Пропорции / ось", "Alt при изменении размера" to "От центра", "Ctrl+клик" to "Выбрать внутри группы",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Горячие клавиши") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                rows.forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(v, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(k, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}

private fun handleShortcut(state: EditorState, e: KeyEvent, insertImage: () -> Unit): Boolean {
    if (state.editingTextId != null) return false
    if (e.key == Key.Spacebar) {
        state.spaceDown = e.type == KeyEventType.KeyDown
        return true
    }
    if (e.type != KeyEventType.KeyDown) return false
    val ctrl = e.isCtrlPressed || e.isMetaPressed
    val shift = e.isShiftPressed
    val alt = e.isAltPressed
    val step = if (shift) 10f else 1f
    if (ctrl) {
        when (e.key) {
            Key.Z -> if (shift) state.redo() else state.undo()
            Key.Y -> state.redo()
            Key.C -> state.copy()
            Key.X -> state.cut()
            Key.V -> state.paste()
            Key.D -> state.duplicate()
            Key.A -> state.selectAll()
            Key.G -> when {
                alt -> state.wrapInFrame()
                shift -> state.ungroup()
                else -> state.group()
            }
            Key.H -> if (shift) state.toggleVisible() else return false
            Key.L -> if (shift) state.toggleLocked() else return false
            Key.RightBracket -> state.reorder(if (shift) ZOrder.FRONT else ZOrder.FORWARD)
            Key.LeftBracket -> state.reorder(if (shift) ZOrder.BACK else ZOrder.BACKWARD)
            Key.Equals, Key.Plus, Key.NumPadAdd -> state.zoomBy(1.25f)
            Key.Minus, Key.NumPadSubtract -> state.zoomBy(0.8f)
            Key.Zero -> state.zoomTo100()
            Key.I -> insertImage()
            else -> return false
        }
        return true
    }
    when (e.key) {
        Key.Delete, Key.Backspace -> state.deleteSelection()
        Key.Escape -> when {
            state.contextMenuAt != null -> state.contextMenuAt = null
            state.penPoints.isNotEmpty() -> state.finishPen(close = false)
            state.tool != Tool.SELECT -> state.tool = Tool.SELECT
            else -> state.clearSelection()
        }
        Key.Enter, Key.NumPadEnter -> when {
            state.penPoints.isNotEmpty() -> state.finishPen(close = false)
            shift -> state.selectParent()
            state.selectedNodes.singleOrNull()?.type == NodeType.TEXT -> state.startTextEditing(state.selectedNodes.single().id)
            else -> state.selectChildren()
        }
        Key.DirectionLeft -> state.nudge(-step, 0f)
        Key.DirectionRight -> state.nudge(step, 0f)
        Key.DirectionUp -> state.nudge(0f, -step)
        Key.DirectionDown -> state.nudge(0f, step)
        Key.V -> if (shift) state.flip(false) else state.tool = Tool.SELECT
        Key.H -> if (shift) state.flip(true) else state.tool = Tool.HAND
        Key.F -> state.tool = Tool.FRAME
        Key.A -> if (shift) state.addAutoLayout() else state.tool = Tool.FRAME
        Key.R -> { state.tool = Tool.RECT; state.lastShapeTool = Tool.RECT }
        Key.O -> { state.tool = Tool.ELLIPSE; state.lastShapeTool = Tool.ELLIPSE }
        Key.L -> { val t = if (shift) Tool.ARROW else Tool.LINE; state.tool = t; state.lastShapeTool = t }
        Key.T -> state.tool = Tool.TEXT
        Key.P -> { val t = if (shift) Tool.PENCIL else Tool.PEN; state.tool = t; state.lastDrawTool = t }
        Key.One -> if (shift) state.zoomToFit() else return false
        Key.Two -> if (shift) state.zoomToSelection() else return false
        Key.Zero -> if (shift) state.zoomTo100() else return false
        Key.Equals, Key.Plus, Key.NumPadAdd -> state.zoomBy(1.25f)
        Key.Minus, Key.NumPadSubtract -> state.zoomBy(0.8f)
        else -> return false
    }
    return true
}
