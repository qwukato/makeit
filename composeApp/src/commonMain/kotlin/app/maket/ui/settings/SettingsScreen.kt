package app.maket.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.LightMode
import app.maket.ui.components.ConnectedToggle
import app.maket.ui.components.SegmentedGroup
import app.maket.ui.components.SegmentedItem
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
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Spacer(Modifier.height(0.dp))
                SegmentedGroup(title = tr("Appearance", "Оформление")) {
                    item {
                        SegmentedItem(tr("Theme", "Тема"), icon = Icons.Outlined.DarkMode, below = {
                            val opts = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                            ConnectedToggle(
                                listOf(tr("System", "Системная"), tr("Light", "Светлая"), tr("Dark", "Тёмная")),
                                opts.indexOf(settings.theme),
                                { onChange(settings.copy(theme = opts[it])) },
                                icons = listOf(Icons.Outlined.BrightnessAuto, Icons.Outlined.LightMode, Icons.Outlined.DarkMode),
                            )
                        })
                    }
                    item {
                        SegmentedItem(tr("Language", "Язык"), icon = Icons.Outlined.Language, below = {
                            val opts = listOf(AppLanguage.EN, AppLanguage.RU)
                            ConnectedToggle(listOf("English", "Русский"), opts.indexOf(settings.language), { onChange(settings.copy(language = opts[it])) })
                        })
                    }
                    item {
                        SegmentedItem(
                            tr("Interface size", "Размер интерфейса"),
                            supporting = tr("Make buttons and text smaller or larger", "Кнопки и текст меньше или крупнее"),
                            icon = Icons.Outlined.FormatSize,
                            trailing = {
                                Text("${(settings.uiScale * 100).roundToInt()}%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            },
                            below = {
                                val steps = listOf(0.8f, 0.85f, 0.92f, 1f, 1.1f, 1.2f)
                                val labels = listOf("80", "85", "92", "100", "110", "120")
                                val idx = steps.indices.minByOrNull { kotlin.math.abs(steps[it] - settings.uiScale) } ?: 2
                                ConnectedToggle(labels, idx, { onChange(settings.copy(uiScale = steps[it])) }, height = 40.dp)
                            },
                        )
                    }
                    if (supportsDynamicColor) {
                        item {
                            SwitchRowItem(
                                Icons.Outlined.Palette,
                                tr("Wallpaper colors", "Цвета обоев"),
                                tr("Use Material You colors from your wallpaper instead of lavender", "Брать цвета из обоев (Material You) вместо лавандовой темы"),
                                settings.dynamicColor,
                            ) { onChange(settings.copy(dynamicColor = it)) }
                        }
                    }
                }
                SegmentedGroup(title = tr("Editor", "Редактор")) {
                    item {
                        SwitchRowItem(Icons.Outlined.Straighten, tr("Magnet", "Магнит"), tr("Snap to edges, centers, points, 45° angles and square sizes", "Привязка к краям, центрам, точкам, углам 45° и квадрату"), settings.smartGuides) {
                            onChange(settings.copy(smartGuides = it))
                        }
                    }
                    item {
                        SwitchRowItem(Icons.Outlined.GridOn, tr("Snap to pixels", "Привязка к пикселям"), tr("Positions and sizes snap to whole pixels", "Координаты и размеры округляются до целых"), settings.snapToPixels) {
                            onChange(settings.copy(snapToPixels = it))
                        }
                    }
                    item {
                        SwitchRowItem(Icons.Outlined.Tag, tr("Frame names", "Названия фреймов"), tr("Show labels above frames on the canvas", "Подписи над фреймами на холсте"), settings.showFrameNames) {
                            onChange(settings.copy(showFrameNames = it))
                        }
                    }
                    item {
                        SwitchRowItem(Icons.Outlined.Lightbulb, tr("Tips", "Подсказки"), tr("Short hints about gestures and tools", "Короткие советы по жестам и инструментам"), settings.showHints) {
                            onChange(settings.copy(showHints = it))
                        }
                    }
                    item {
                        SwitchRowItem(Icons.Outlined.Vibration, tr("Haptic feedback", "Виброотклик"), tr("Gentle vibration when you select, snap and create", "Лёгкая вибрация при выборе, привязке и создании"), settings.haptics) {
                            onChange(settings.copy(haptics = it))
                        }
                    }
                }
                SegmentedGroup(title = tr("About", "О приложении")) {
                    item {
                        SegmentedItem(
                            "Makeit 1.3",
                            supporting = tr("Interface design in Material 3. One codebase for Android and desktop.", "Дизайн интерфейсов в стиле Material 3. Одна кодовая база для Android и ПК."),
                            leading = { MaketLogo(40.dp) },
                        )
                    }
                    item {
                        SegmentedItem(
                            tr("Where files are stored", "Где хранятся файлы"),
                            supporting = tr("Designs save automatically on this device. PNG and SVG exports go to Pictures/Makeit or Downloads/Makeit.", "Макеты сохраняются автоматически на устройстве. Экспорт PNG и SVG — в «Pictures/Makeit» или «Загрузки/Makeit»."),
                            icon = Icons.Outlined.Info,
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SwitchRowItem(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SegmentedItem(
        title, supporting = subtitle, icon = icon,
        onClick = { onChange(!checked) },
        trailing = { Switch(checked = checked, onCheckedChange = { app.maket.ui.Haptics.play(app.maket.ui.Haptic.TICK); onChange(it) }) },
    )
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
