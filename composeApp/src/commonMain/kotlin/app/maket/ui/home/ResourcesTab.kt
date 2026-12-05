package app.maket.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.maket.editor.FontRegistry
import app.maket.editor.PaletteStore
import app.maket.editor.PopularGoogleFonts
import app.maket.editor.toColor
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import app.maket.ui.components.FloatingSheet
import app.maket.ui.components.PixelTopBar
import app.maket.ui.components.RenameDialog
import app.maket.ui.components.SegmentedGroup
import app.maket.ui.components.SegmentedItem
import app.maket.ui.tr
import kotlinx.coroutines.launch

/**
 * Things every file shares: your fonts and your colour palettes, in one place.
 */
@Composable
fun ResourcesTab(bottom: Dp) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var googleOpen by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { FontRegistry.ensure(); PaletteStore.ensure() }
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = colors.surfaceContainer,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
        topBar = { PixelTopBar(tr("Resources", "Ресурсы"), null, scroll) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(
                tr("Fonts and palettes here are available in every file.", "Шрифты и палитры отсюда доступны во всех файлах."),
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 16.dp),
            )
            // ---- Fonts
            SegmentedGroup(title = tr("Fonts", "Шрифты"), color = colors.surfaceBright) {
                item {
                    SegmentedItem(
                        tr("Download from Google Fonts", "Скачать из Google Fonts"),
                        supporting = tr("Thousands of free families", "Тысячи бесплатных шрифтов"),
                        icon = Icons.Outlined.CloudDownload,
                        onClick = { Haptics.play(Haptic.CLICK); googleOpen = true },
                    )
                }
                item {
                    SegmentedItem(
                        tr("Import a font file", "Импортировать файл"),
                        supporting = tr(".ttf, .otf or a .zip with fonts", ".ttf, .otf или .zip со шрифтами"),
                        icon = Icons.Outlined.FileOpen,
                        onClick = {
                            scope.launch {
                                val f = app.maket.platform.pickAnyFile(listOf("font/ttf", "font/otf", "application/zip", "application/octet-stream")) ?: return@launch
                                val added = FontRegistry.import(f.first, f.second)
                                message = if (added.isEmpty()) tr("No fonts found in this file", "В файле нет шрифтов")
                                else tr("Added: ${added.joinToString()}", "Добавлено: ${added.joinToString()}")
                            }
                        },
                    )
                }
                FontRegistry.names.forEach { name ->
                    item {
                        val fam = FontRegistry.family(name)
                        val n = FontRegistry.weights(name)?.size ?: 1
                        SegmentedItem(
                            name,
                            supporting = tr("$n styles", "Начертаний: $n"),
                            leading = {
                                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(colors.secondaryContainer), contentAlignment = Alignment.Center) {
                                    Text("Aa", fontFamily = fam ?: FontFamily.Default, style = MaterialTheme.typography.titleMedium, color = colors.onSecondaryContainer)
                                }
                            },
                            trailing = {
                                IconButton(onClick = { Haptics.play(Haptic.CLICK); FontRegistry.remove(name) }) {
                                    Icon(Icons.Outlined.Delete, tr("Remove", "Удалить"), tint = colors.onSurfaceVariant)
                                }
                            },
                        )
                    }
                }
            }
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.primary, modifier = Modifier.padding(start = 8.dp, top = 8.dp))
            }
            Spacer(Modifier.height(24.dp))
            // ---- Palettes
            SegmentedGroup(title = tr("Palettes", "Палитры"), color = colors.surfaceBright) {
                item {
                    SegmentedItem(
                        tr("New palette", "Новая палитра"),
                        supporting = tr("Add colours to it from the colour picker", "Цвета добавляются из выбора цвета"),
                        icon = Icons.Outlined.Add,
                        onClick = { Haptics.play(Haptic.CLICK); PaletteStore.create("") },
                    )
                }
                PaletteStore.palettes.forEachIndexed { i, p ->
                    item {
                        SegmentedItem(
                            p.name,
                            supporting = if (p.colors.isEmpty()) tr("Empty", "Пустая") else null,
                            onClick = { renaming = i },
                            leading = {
                                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Palette, null, tint = colors.onSurfaceVariant)
                                }
                            },
                            trailing = {
                                IconButton(onClick = { Haptics.play(Haptic.CLICK); PaletteStore.delete(i) }) {
                                    Icon(Icons.Outlined.Delete, tr("Delete", "Удалить"), tint = colors.onSurfaceVariant)
                                }
                            },
                            below = if (p.colors.isEmpty()) null else ({
                                Row(Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(12.dp)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    p.colors.take(12).forEach { c -> Box(Modifier.weight(1f).fillMaxSize().background(c.toColor())) }
                                }
                            }),
                        )
                    }
                }
            }
            Spacer(Modifier.height(bottom + 24.dp))
        }
    }
    renaming?.let { i ->
        val p = PaletteStore.palettes.getOrNull(i)
        if (p == null) renaming = null
        else RenameDialog(tr("Rename palette", "Переименовать палитру"), p.name, onConfirm = { PaletteStore.rename(i, it); renaming = null }, onDismiss = { renaming = null })
    }
    if (googleOpen) GoogleFontsSheet { googleOpen = false }
}

/** Search Google Fonts, see each family in its own face, download with one tap. */
@Composable
private fun GoogleFontsSheet(onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val status = remember { mutableStateMapOf<String, Int>() } // 1 = downloading, 2 = done, 3 = failed
    FloatingSheet(onDismissRequest = onDismiss) {
        Text("Google Fonts", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 24.dp, bottom = 12.dp))
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(colors.surfaceContainerHighest).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, null, tint = colors.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text(tr("Family name, e.g. Inter", "Название, например Inter"), color = colors.onSurfaceVariant)
                BasicTextField(query, { query = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface), cursorBrush = SolidColor(colors.primary), modifier = Modifier.fillMaxWidth())
            }
        }
        val q = query.trim()
        val list = buildList {
            if (q.isNotEmpty() && PopularGoogleFonts.none { it.equals(q, true) }) add(q)
            addAll(PopularGoogleFonts.filter { q.isEmpty() || it.contains(q, true) })
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(list.size, key = { list[it] }) { i ->
                val name = list[i]
                var fam by remember(name) { mutableStateOf(FontRegistry.previewCached(name)) }
                LaunchedEffect(name) { if (fam == null) { kotlinx.coroutines.delay(120); fam = FontRegistry.preview(name) } }
                val st = status[name] ?: if (name in FontRegistry.names) 2 else 0
                val first = i == 0
                val last = i == list.lastIndex
                Row(
                    Modifier.fillMaxWidth().height(60.dp)
                        .clip(RoundedCornerShape(topStart = if (first) 20.dp else 6.dp, topEnd = if (first) 20.dp else 6.dp, bottomStart = if (last) 20.dp else 6.dp, bottomEnd = if (last) 20.dp else 6.dp))
                        .background(colors.surfaceContainer)
                        .clickable(enabled = st == 0 || st == 3) {
                            Haptics.play(Haptic.CLICK)
                            status[name] = 1
                            scope.launch { status[name] = if (FontRegistry.downloadGoogleFont(name)) 2 else 3 }
                        }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, fontFamily = fam ?: FontFamily.Default, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    when (st) {
                        1 -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        2 -> Icon(Icons.Outlined.CheckCircle, tr("Installed", "Установлен"), tint = colors.primary)
                        3 -> Text(tr("Not found", "Не найден"), style = MaterialTheme.typography.labelMedium, color = colors.error)
                        else -> Icon(Icons.Outlined.CloudDownload, tr("Download", "Скачать"), tint = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
