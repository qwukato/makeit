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

@Composable
fun SettingsScreen(settings: AppSettings, onChange: (AppSettings) -> Unit, onBack: () -> Unit) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    PlatformBackHandler(true, onBack)
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Настройки") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") } },
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Group("Оформление")
                ListItem(
                    headlineContent = { Text("Тема") },
                    leadingContent = { Icon(Icons.Outlined.DarkMode, null) },
                    supportingContent = {
                        SingleChoiceSegmentedButtonRow(Modifier.padding(top = 8.dp).fillMaxWidth()) {
                            val opts = listOf(ThemeMode.SYSTEM to "Системная", ThemeMode.LIGHT to "Светлая", ThemeMode.DARK to "Тёмная")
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
                if (supportsDynamicColor) {
                    SwitchItem(
                        Icons.Outlined.Palette,
                        "Цвета обоев",
                        "Брать цвета интерфейса из обоев (Material You) вместо лавандовой темы",
                        settings.dynamicColor,
                    ) { onChange(settings.copy(dynamicColor = it)) }
                }
                Group("Редактор")
                SwitchItem(Icons.Outlined.GridOn, "Привязка к пикселям", "Координаты и размеры округляются до целых", settings.snapToPixels) {
                    onChange(settings.copy(snapToPixels = it))
                }
                SwitchItem(Icons.Outlined.Straighten, "Умные направляющие", "Подсказывают выравнивание по краям и центрам объектов", settings.smartGuides) {
                    onChange(settings.copy(smartGuides = it))
                }
                SwitchItem(Icons.Outlined.Tag, "Названия фреймов", "Показывать подписи над фреймами на холсте", settings.showFrameNames) {
                    onChange(settings.copy(showFrameNames = it))
                }
                SwitchItem(Icons.Outlined.Lightbulb, "Подсказки", "Короткие советы по жестам и инструментам", settings.showHints) {
                    onChange(settings.copy(showHints = it))
                }
                Group("О приложении")
                ListItem(
                    headlineContent = { Text("Maket 1.0") },
                    supportingContent = { Text("Редактор интерфейсов в стиле Material 3. Одна кодовая база для Android и ПК (Compose Multiplatform).") },
                    leadingContent = { MaketLogo(40.dp) },
                )
                ListItem(
                    headlineContent = { Text("Где хранятся файлы") },
                    supportingContent = { Text("Макеты сохраняются автоматически на устройстве. Экспорт PNG и SVG — в папку «Pictures/Maket» или «Загрузки/Maket».") },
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
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
        modifier = Modifier.clickable { onChange(!checked) },
    )
}

@Suppress("unused")
@Composable
private fun RowSpacer() = Row { Spacer(Modifier.width(8.dp)) }
