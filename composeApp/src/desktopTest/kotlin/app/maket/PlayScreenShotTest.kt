package app.maket

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import app.maket.editor.EditorState
import app.maket.editor.PlayScreen
import app.maket.editor.withFittedTexts
import app.maket.model.Example
import app.maket.ui.AppLanguage
import app.maket.ui.I18n
import app.maket.ui.theme.MaketTheme
import app.maket.ui.theme.ThemeMode
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/** Play mode itself on a phone, a narrow phone and a desktop window: the frame must sit above the toolbar. */
class PlayScreenShotTest {
    private val out = File("build/screenshots").apply { mkdirs() }

    private fun shot(name: String, w: Int, h: Int, density: Float, ru: Boolean) {
        I18n.language = if (ru) AppLanguage.RU else AppLanguage.EN
        val doc = Example.document(1L)
        val scene = ImageComposeScene(w, h, Density(density)) {
            MaketTheme(mode = ThemeMode.LIGHT) {
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
                    val m = rememberTextMeasurer()
                    val state = remember { EditorState(doc.withFittedTexts(m)) }
                    PlayScreen(state) {}
                }
            }
        }
        try {
            var t = 0L
            repeat(30) { scene.render(t); t += 16_000_000L }
            Thread.sleep(200)
            repeat(30) { scene.render(t); t += 16_000_000L }
            val data = scene.render(t).encodeToData(EncodedImageFormat.PNG) ?: return
            File(out, "$name.png").writeBytes(data.bytes)
        } finally {
            scene.close()
            I18n.language = AppLanguage.EN
        }
    }

    @Test fun playPhone() = shot("playscreen_phone", 412 * 2, 900 * 2, 2f, ru = true)
    @Test fun playNarrow() = shot("playscreen_narrow", 360 * 2, 740 * 2, 2f, ru = true)
    @Test fun playDesktop() = shot("playscreen_desktop", 1440, 900, 1f, ru = false)
}
