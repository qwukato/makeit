package app.maket

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import app.maket.data.AppSettings
import app.maket.data.Repository
import app.maket.editor.DesignPanel
import app.maket.editor.EditorScreen
import app.maket.editor.EditorState
import app.maket.editor.LayersPanel
import app.maket.editor.withFittedTexts
import app.maket.model.Document
import app.maket.model.DocumentMeta
import app.maket.model.Example
import app.maket.ui.AppLanguage
import app.maket.ui.I18n
import app.maket.ui.home.HomeScreen
import app.maket.ui.settings.SettingsScreen
import app.maket.ui.theme.MaketTheme
import app.maket.ui.theme.ThemeMode
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/** Renders key screens headlessly into build/screenshots so the UI can be reviewed from CI. */
class ScreenshotTest {
    private val out = File("build/screenshots").apply { mkdirs() }

    private fun shot(name: String, width: Int, height: Int, density: Float, ru: Boolean = false, actions: (ImageComposeScene) -> Unit = {}, content: @Composable () -> Unit) {
        I18n.language = if (ru) AppLanguage.RU else AppLanguage.EN
        val scene = ImageComposeScene(width, height, Density(density)) { content() }
        try {
            var t = 0L
            fun frame() { scene.render(t); t += 16_000_000L }
            repeat(5) { frame() }
            Thread.sleep(300)
            repeat(5) { frame() }
            actions(scene)
            repeat(60) { frame() }
            Thread.sleep(300)
            repeat(60) { frame() }
            val data = scene.render(t).encodeToData(EncodedImageFormat.PNG) ?: return
            File(out, "$name.png").writeBytes(data.bytes)
        } finally {
            scene.close()
            I18n.language = AppLanguage.EN
        }
    }

    @Composable
    private fun Themed(dark: Boolean = false, content: @Composable () -> Unit) {
        MaketTheme(mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) { content() }
        }
    }

    private val example: Document by lazy {
        val l = I18n.language
        I18n.language = AppLanguage.EN
        Example.document(1L).also { I18n.language = l }
    }
    private fun idOf(name: String) = example.pages.first().nodes.first { it.name == name }.id

    @Composable
    private fun fitted(): Document {
        val m = rememberTextMeasurer()
        return remember { example.withFittedTexts(m) }
    }

    @Test
    fun editorDesktopLight() = shot("editor_desktop_light", 1440, 900, 1f) {
        Themed { EditorScreen(fitted(), AppSettings(showHints = false), {}, {}, {}, initialSelection = setOf(idOf("Hero card"))) }
    }

    @Test
    fun editorDesktopDark() = shot("editor_desktop_dark", 1440, 900, 1f) {
        Themed(dark = true) { EditorScreen(fitted(), AppSettings(showHints = true), {}, {}, {}) }
    }

    @Test
    fun editorPhone() = shot("editor_phone", 412 * 2, 900 * 2, 2f) {
        Themed { EditorScreen(fitted(), AppSettings(showHints = true), {}, {}, {}) }
    }

    @Test
    fun editorPhoneDock() = shot("editor_phone_dock", 412 * 2, 900 * 2, 2f) {
        Themed { EditorScreen(fitted(), AppSettings(showHints = false), {}, {}, {}, initialSelection = setOf(idOf("Hero card")), initialDockOpen = true) }
    }

    @Test
    fun editorPhoneDockTextDark() = shot("editor_phone_dock_text_dark", 412 * 2, 900 * 2, 2f) {
        Themed(dark = true) { EditorScreen(fitted(), AppSettings(showHints = false), {}, {}, {}, initialSelection = setOf(idOf("Title"))) }
    }

    @Test
    fun editorPhoneShapes() = shot("editor_phone_shapes_ru", 412 * 2, 900 * 2, 2f, ru = true, actions = {
        // tap the Shapes button of the toolbar (4th tool)
        it.sendPointerEvent(PointerEventType.Press, Offset(412f * 2 / 2 - 30f, 900f * 2 - 120f))
        it.sendPointerEvent(PointerEventType.Release, Offset(412f * 2 / 2 - 30f, 900f * 2 - 120f))
    }) {
        Themed { EditorScreen(fitted(), AppSettings(showHints = false), {}, {}, {}) }
    }

    @Test
    fun arrangePanel() = shot("panel_desktop", 340 * 2, 1600 * 2, 2f) {
        Themed {
            val doc = fitted()
            val st = remember { EditorState(doc).apply { selection = setOf(idOf("Hero card")) } }
            DesignPanel(st, compact = false, modifier = Modifier.fillMaxSize())
        }
    }

    @Test
    fun layersPanelDark() = shot("layers_panel_dark", 360 * 2, 900 * 2, 2f) {
        Themed(dark = true) {
            val doc = fitted()
            val st = remember { EditorState(doc).apply { selection = setOf(idOf("Search bar")) } }
            LayersPanel(st, Modifier.fillMaxSize())
        }
    }

    @Test
    fun homePhone() {
        runBlocking { Repository.save(example.copy(id = "shot-example", updatedAt = System.currentTimeMillis() - 120_000)) }
        shot("home_phone", 412 * 2, 1100 * 2, 2f) {
            Themed {
                HomeScreen(
                    docs = listOf(DocumentMeta("shot-example", example.name, System.currentTimeMillis() - 120_000), DocumentMeta("missing", "Landing page", System.currentTimeMillis() - 7_200_000)),
                    loaded = true, onOpen = {}, onCreate = {}, onOpenExample = {}, onRename = { _, _ -> }, onDuplicate = {}, onDelete = {}, onSettings = {},
                )
            }
        }
    }

    @Test
    fun homeEmptyDarkRu() = shot("home_empty_dark_ru", 412 * 2, 900 * 2, 2f, ru = true) {
        Themed(dark = true) {
            HomeScreen(docs = emptyList(), loaded = true, onOpen = {}, onCreate = {}, onOpenExample = {}, onRename = { _, _ -> }, onDuplicate = {}, onDelete = {}, onSettings = {})
        }
    }

    @Test
    fun settingsPhone() = shot("settings_phone", 412 * 2, 1300 * 2, 2f) {
        Themed { SettingsScreen(AppSettings(), {}, {}) }
    }
}
