package app.maket.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.maket.ui.components.ColorSwatch
import app.maket.ui.components.NumberField
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class Hsv(val h: Float, val s: Float, val v: Float, val a: Float)

fun Color.toHsv(): Hsv {
    val r = red
    val g = green
    val b = blue
    val mx = max(r, max(g, b))
    val mn = min(r, min(g, b))
    val d = mx - mn
    var h = when {
        d == 0f -> 0f
        mx == r -> 60f * (((g - b) / d) % 6f)
        mx == g -> 60f * (((b - r) / d) + 2f)
        else -> 60f * (((r - g) / d) + 4f)
    }
    if (h < 0f) h += 360f
    val s = if (mx == 0f) 0f else d / mx
    return Hsv(h, s, mx, alpha)
}

fun Hsv.toColor(): Color = Color.hsv(h.coerceIn(0f, 359.99f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f), a.coerceIn(0f, 1f))

fun Color.toHex(): String {
    val l = toArgbLong()
    return listOf((l shr 16) and 0xFF, (l shr 8) and 0xFF, l and 0xFF).joinToString("") { it.toString(16).padStart(2, '0') }.uppercase()
}

fun parseHex(text: String, alpha: Float): Color? {
    var t = text.trim().removePrefix("#")
    if (t.length == 3) t = t.map { "$it$it" }.joinToString("")
    if (t.length != 6) return null
    val v = t.toLongOrNull(16) ?: return null
    return Color(((v shr 16) and 0xFF).toInt(), ((v shr 8) and 0xFF).toInt(), (v and 0xFF).toInt(), (alpha * 255).roundToInt())
}

val PaletteColors = listOf(
    0xFF000000, 0xFF1D1B20, 0xFF49454F, 0xFF79747E, 0xFFCAC4D0, 0xFFE6E0E9, 0xFFF5F5F5, 0xFFFFFFFF,
    0xFF6750A4, 0xFFD0BCFF, 0xFFEADDFF, 0xFF7D5260, 0xFFFFD8E4, 0xFF625B71, 0xFFE8DEF8, 0xFFB3261E,
    0xFFF44336, 0xFFFF9800, 0xFFFFC107, 0xFF4CAF50, 0xFF009688, 0xFF03A9F4, 0xFF3F51B5, 0xFFE91E63,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerContent(
    initial: Color,
    onChange: (Color) -> Unit,
    documentColors: List<Long>,
    modifier: Modifier = Modifier,
) {
    var hsv by remember { mutableStateOf(initial.toHsv()) }
    val onChangeLatest by rememberUpdatedState(onChange)
    fun update(n: Hsv) {
        hsv = n
        onChangeLatest(n.toColor())
    }
    val colors = MaterialTheme.colorScheme
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Saturation / value area
        val hueColor = Color.hsv(hsv.h.coerceIn(0f, 359.99f), 1f, 1f)
        val currentHsv by rememberUpdatedState(hsv)
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.6f)
                .clip(MaterialTheme.shapes.medium)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun setAt(p: Offset) {
                            val s = (p.x / size.width).coerceIn(0f, 1f)
                            val v = 1f - (p.y / size.height).coerceIn(0f, 1f)
                            update(currentHsv.copy(s = s, v = v))
                        }
                        setAt(down.position)
                        down.consume()
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            setAt(ch.position)
                            ch.consume()
                        }
                    }
                }
        ) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val p = Offset(hsv.s * size.width, (1f - hsv.v) * size.height)
            drawCircle(Color.White, 9.dp.toPx(), p, style = Stroke(3.dp.toPx()))
            drawCircle(Color.Black.copy(alpha = 0.3f), 10.5f.dp.toPx(), p, style = Stroke(1.dp.toPx()))
        }
        // Hue
        GradientSlider(
            value = hsv.h / 360f,
            onValue = { update(currentHsv.copy(h = it * 360f)) },
            brush = Brush.horizontalGradient(listOf(0f, 60f, 120f, 180f, 240f, 300f, 359.9f).map { Color.hsv(it, 1f, 1f) }),
            checker = false,
        )
        // Alpha
        val opaque = hsv.copy(a = 1f).toColor()
        GradientSlider(
            value = hsv.a,
            onValue = { update(currentHsv.copy(a = it)) },
            brush = Brush.horizontalGradient(listOf(opaque.copy(alpha = 0f), opaque)),
            checker = true,
        )
        // Hex + alpha
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ColorSwatch(hsv.toColor(), size = 40.dp)
            var hex by remember { mutableStateOf(hsv.toColor().toHex()) }
            LaunchedEffect(hsv) {
                val cur = hsv.toColor().toHex()
                if (parseHex(hex, 1f)?.toHex() != cur) hex = cur
            }
            Surface(
                color = colors.surfaceContainerHighest,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f).height(40.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text("#", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    BasicTextField(
                        value = hex,
                        onValueChange = { t ->
                            hex = t.take(7)
                            parseHex(t, currentHsv.a)?.let { c -> update(c.toHsv().copy(a = currentHsv.a)) }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {}),
                        modifier = Modifier.padding(start = 4.dp).fillMaxWidth(),
                    )
                }
            }
            NumberField(
                label = "A",
                value = (hsv.a * 100f).roundToInt().toFloat(),
                onValue = { update(currentHsv.copy(a = it / 100f)) },
                min = 0f, max = 100f, suffix = "%",
                modifier = Modifier.width(96.dp),
            )
        }
        // Swatches
        if (documentColors.isNotEmpty()) {
            Text(app.maket.ui.tr("In this file", "В документе"), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                documentColors.take(16).forEach { c ->
                    ColorSwatch(c.toColor(), size = 28.dp) { update(c.toColor().toHsv()) }
                }
            }
        }
        Text(app.maket.ui.tr("Palette", "Палитра"), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaletteColors.forEach { c ->
                ColorSwatch(c.toColor(), size = 28.dp) { update(c.toColor().toHsv().copy(a = currentHsv.a)) }
            }
        }
    }
}

@Composable
private fun GradientSlider(value: Float, onValue: (Float) -> Unit, brush: Brush, checker: Boolean) {
    val onValueLatest by rememberUpdatedState(onValue)
    var widthPx by remember { mutableFloatStateOf(1f) }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    onValueLatest((down.position.x / size.width).coerceIn(0f, 1f))
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        onValueLatest((ch.position.x / size.width).coerceIn(0f, 1f))
                        ch.consume()
                    }
                }
            }
    ) {
        widthPx = size.width
        val r = size.height / 2f
        if (checker) {
            val cell = size.height / 2f
            var x = 0f
            var i = 0
            while (x < size.width) {
                drawRect(if (i % 2 == 0) Color(0xFFFFFFFF) else Color(0xFFDDDDDD), Offset(x, 0f), Size(cell, cell))
                drawRect(if (i % 2 == 1) Color(0xFFFFFFFF) else Color(0xFFDDDDDD), Offset(x, cell), Size(cell, cell))
                x += cell
                i++
            }
        }
        drawRoundRect(brush, cornerRadius = CornerRadius(r, r))
        val cx = (value.coerceIn(0f, 1f) * (size.width - 2 * r)) + r
        drawCircle(Color.White, r - 1.dp.toPx(), Offset(cx, r))
        drawCircle(Color.Black.copy(alpha = 0.25f), r - 1.dp.toPx(), Offset(cx, r), style = Stroke(1.dp.toPx()))
    }
}

/** Shows the picker as a bottom sheet on phones and as a dialog on large screens. */
@Composable
fun ColorPickerHost(
    title: String,
    initial: Color,
    compact: Boolean,
    documentColors: List<Long>,
    onChange: (Color) -> Unit,
    onDismiss: () -> Unit,
) {
    if (compact) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp))
            ColorPickerContent(initial, onChange, documentColors, Modifier.padding(bottom = 16.dp))
        }
    } else {
        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.widthIn(max = 380.dp),
            ) {
                Column {
                    Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 24.dp, top = 24.dp, end = 24.dp))
                    ColorPickerContent(initial, onChange, documentColors, Modifier.padding(horizontal = 8.dp))
                    Row(Modifier.fillMaxWidth().padding(end = 16.dp, bottom = 12.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text(app.maket.ui.tr("Done", "Готово")) }
                    }
                }
            }
        }
    }
}
