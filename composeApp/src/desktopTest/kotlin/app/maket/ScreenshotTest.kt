package app.maket

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.maket.data.AppSettings
import app.maket.editor.EditorScreen
import app.maket.model.DocumentMeta
import app.maket.ui.home.HomeScreen
import app.maket.ui.settings.SettingsScreen
import app.maket.ui.theme.MaketTheme
import app.maket.ui.theme.ThemeMode
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/**
 * Renders key screens headlessly and writes PNGs to build/screenshots so the UI can be reviewed from CI.
 */
class ScreenshotTest {
    private val out = File("build/screenshots").apply { mkdirs() }

    private fun shot(
        name: String,
        width: Int,
        height: Int,
        density: Float,
        actions: (ImageComposeScene) -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        val scene = ImageComposeScene(width, height, Density(density)) { content() }
        try {
            var t = 0L
            fun frame() {
                scene.render(t)
                t += 16_000_000L
            }
            repeat(5) { frame() }
            Thread.sleep(300)
            repeat(5) { frame() }
            actions(scene)
            repeat(30) { frame() }
            Thread.sleep(200)
            repeat(10) { frame() }
            val img = scene.render(t)
            val data = img.encodeToData(EncodedImageFormat.PNG) ?: return
            File(out, "$name.png").writeBytes(data.bytes)
        } finally {
            scene.close()
        }
    }

    private fun tap(scene: ImageComposeScene, x: Float, y: Float) {
        scene.sendPointerEvent(PointerEventType.Press, Offset(x, y))
        scene.sendPointerEvent(PointerEventType.Release, Offset(x, y))
    }

    @Composable
    private fun Themed(dark: Boolean = false, content: @Composable () -> Unit) {
        MaketTheme(mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) { content() }
        }
    }

    @Composable
    private fun Editor(settings: AppSettings = AppSettings(showHints = false)) {
        EditorScreen(Samples.doc(), settings, {}, {}, {})
    }

    @Test
    fun editorDesktopLight() = shot("editor_desktop_light", 1440, 900, 1f, actions = { tap(it, 264f + 1f + 200f, 64f + 200f) }) {
        Themed { Editor() }
    }

    @Test
    fun editorDesktopDark() = shot("editor_desktop_dark", 1440, 900, 1f) {
        Themed(dark = true) { Editor(AppSettings(showHints = true)) }
    }

    @Test
    fun editorPhone() = shot("editor_phone", 412 * 2, 900 * 2, 2f) {
        Themed { Editor(AppSettings(showHints = true)) }
    }

    @Test
    fun editorPhoneSelection() = shot("editor_phone_selection", 412 * 2, 900 * 2, 2f, actions = { tap(it, 230f, 760f) }) {
        Themed { Editor() }
    }

    @Test
    fun designPanelPhone() = shot("design_panel_phone", 412 * 2, 1400 * 2, 2f) {
        Themed {
            val st = androidx.compose.runtime.remember { app.maket.editor.EditorState(Samples.doc()).apply { selection = setOf("card") } }
            app.maket.editor.DesignPanel(st, compact = true, modifier = Modifier.fillMaxSize())
        }
    }

    @Test
    fun layersPanelPhoneDark() = shot("layers_panel_dark", 412 * 2, 900 * 2, 2f) {
        Themed(dark = true) {
            val st = androidx.compose.runtime.remember { app.maket.editor.EditorState(Samples.doc()).apply { selection = setOf("row1") } }
            app.maket.editor.LayersPanel(st, Modifier.fillMaxSize())
        }
    }

    @Test
    fun homePhone() = shot("home_phone", 412 * 2, 900 * 2, 2f) {
        Themed {
            HomeScreen(
                docs = listOf(DocumentMeta("a", "Мобильное приложение", System.currentTimeMillis() - 120_000), DocumentMeta("b", "Лендинг", System.currentTimeMillis() - 7_200_000)),
                loaded = true, onOpen = {}, onCreate = {}, onRename = { _, _ -> }, onDuplicate = {}, onDelete = {}, onSettings = {},
            )
        }
    }

    @Test
    fun homeEmptyDark() = shot("home_empty_dark", 412 * 2, 900 * 2, 2f) {
        Themed(dark = true) {
            HomeScreen(docs = emptyList(), loaded = true, onOpen = {}, onCreate = {}, onRename = { _, _ -> }, onDuplicate = {}, onDelete = {}, onSettings = {})
        }
    }

    @Test
    fun settingsPhone() = shot("settings_phone", 412 * 2, 900 * 2, 2f) {
        Themed { SettingsScreen(AppSettings(), {}, {}) }
    }
}
