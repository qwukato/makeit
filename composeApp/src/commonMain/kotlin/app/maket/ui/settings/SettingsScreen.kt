package app.maket.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import app.maket.data.AppSettings
import app.maket.platform.PlatformBackHandler
import app.maket.platform.supportsDynamicColor
import app.maket.ui.theme.MaketLogo
import app.maket.ui.theme.ThemeMode
import app.maket.ui.AppLanguage
import app.maket.ui.tr
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.FormatSize
import kotlin.math.roundToInt
import androidx.compose.material.icons.outlined.Vibration

@Composable
fun SettingsScreen(settings: AppSettings, onChange: (AppSettings) -> Unit, onBack: () -> Unit) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    PlatformBackHandler(true, onBack)
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            androidx.compose.material3.TopAppBar(
                expandedHeight = 76.dp,
                colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
                title = { Text(tr("Settings", "Настройки"), style = MaterialTheme.typography.headlineSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Back", "Назад")) } },
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Group(tr("Appearance", "Оформление"))
                ListItem(
                    headlineContent = { Text(tr("Theme", "Тема")) },
                    leadingContent = { Icon(Icons.Outlined.DarkMode, null) },
                    supportingContent = {
                        SingleChoiceSegmentedButtonRow(Modifier.padding(top = 8.dp).fillMaxWidth()) {
                            val opts = listOf(ThemeMode.SYSTEM to tr("System", "Системная"), ThemeMode.LIGHT to tr("Light", "Светлая"), ThemeMode.DARK to tr("Dark", "Тёмная"))
                            opts.forEachIndexed { i, (m, label) ->
                                SegmentedButton(
                                    selected = settings.theme == m,
                                    onClick = { onChange(settings.copy(theme = m)) },
                                    shape = SegmentedButtonDefaults.itemShape(i, opts.size),
                                ) { Text(label, maxLines = 1) }
                            }
                        }
                    },
                )
                ListItem(
                    headlineContent = { Text(tr("Language", "Язык")) },
                    leadingContent = { Icon(Icons.Outlined.Language, null) },
                    supportingContent = {
                        SingleChoiceSegmentedButtonRow(Modifier.padding(top = 8.dp).fillMaxWidth()) {
                            val opts = listOf(AppLanguage.EN to "English", AppLanguage.RU to "Русский")
                            opts.forEachIndexed { i, (l, label) ->
                                SegmentedButton(
                                    selected = settings.language == l,
                                    onClick = { onChange(settings.copy(language = l)) },
                                    shape = SegmentedButtonDefaults.itemShape(i, opts.size),
                                ) { Text(label, maxLines = 1) }
                            }
                        }
                    },
                )
                ListItem(
                    headlineContent = { Text(tr("Interface size", "Размер интерфейса")) },
                    leadingContent = { Icon(Icons.Outlined.FormatSize, null) },
                    supportingContent = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("Compact", "Компактно"), style = MaterialTheme.typography.labelMedium)
                                androidx.compose.material3.Slider(
                                    value = settings.uiScale,
                                    onValueChange = { onChange(settings.copy(uiScale = (it * 20).roundToInt() / 20f)) },
                                    valueRange = 0.8f..1.2f,
                                    steps = 7,
                                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                                )
                                Text(tr("Large", "Крупно"), style = MaterialTheme.typography.labelMedium)
                            }
                            Text("${(settings.uiScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    },
                )
                if (supportsDynamicColor) {
                    SwitchItem(
                        Icons.Outlined.Palette,
                        tr("Wallpaper colors", "Цвета обоев"),
                        tr("Use Material You colors from your wallpaper instead of lavender", "Брать цвета из обоев (Material You) вместо лавандовой темы"),
                        settings.dynamicColor,
                    ) { onChange(settings.copy(dynamicColor = it)) }
                }
                Group(tr("Editor", "Редактор"))
                SwitchItem(Icons.Outlined.GridOn, tr("Snap to pixels", "Привязка к пикселям"), tr("Positions and sizes snap to whole pixels", "Координаты и размеры округляются до целых"), settings.snapToPixels) {
                    onChange(settings.copy(snapToPixels = it))
                }
                SwitchItem(Icons.Outlined.Straighten, tr("Magnet", "Магнит"), tr("Snap to edges, centers, points, 45° angles and square sizes. Off — nothing snaps at all", "Привязка к краям, центрам, точкам, углам 45° и квадрату. Выкл. — ничего не прилипает"), settings.smartGuides) {
                    onChange(settings.copy(smartGuides = it))
                }
                SwitchItem(Icons.Outlined.Tag, tr("Frame names", "Названия фреймов"), tr("Show labels above frames on the canvas", "Подписи над фреймами на холсте"), settings.showFrameNames) {
                    onChange(settings.copy(showFrameNames = it))
                }
                SwitchItem(Icons.Outlined.Lightbulb, tr("Tips", "Подсказки"), tr("Short hints about gestures and tools", "Короткие советы по жестам и инструментам"), settings.showHints) {
                    onChange(settings.copy(showHints = it))
                }
                Group(tr("Feedback", "Отклик"))
                SwitchItem(Icons.Outlined.Vibration, tr("Haptic feedback", "Виброотклик"), tr("Gentle vibration when you select, snap and create", "Лёгкая вибрация при выборе, привязке и создании"), settings.haptics) {
                    onChange(settings.copy(haptics = it))
                }
                Group(tr("About", "О приложении"))
                ListItem(
                    headlineContent = { Text("Makeit 1.2") },
                    supportingContent = { Text(tr("Interface design in Material 3. One codebase for Android and desktop.", "Дизайн интерфейсов в стиле Material 3. Одна кодовая база для Android и ПК.")) },
                    leadingContent = { MaketLogo(40.dp) },
                )
                ListItem(
                    headlineContent = { Text(tr("Where files are stored", "Где хранятся файлы")) },
                    supportingContent = { Text(tr("Designs save automatically on this device. PNG and SVG exports go to Pictures/Makeit or Downloads/Makeit.", "Макеты сохраняются автоматически на устройстве. Экспорт PNG и SVG — в «Pictures/Makeit» или «Загрузки/Makeit».")) },
                    leadingContent = { Icon(Icons.Outlined.Info, null) },
                )
                Spacer(Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
private fun Group(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
private fun SwitchItem(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, null) },
        trailingContent = { Switch(checked = checked, onCheckedChange = { app.maket.ui.Haptics.play(app.maket.ui.Haptic.TICK); onChange(it) }) },
        modifier = Modifier.clickable { onChange(!checked) },
    )
}

@Suppress("unused")
@Composable
private fun RowSpacer() = Row { Spacer(Modifier.width(8.dp)) }
