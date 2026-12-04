package app.maket.editor

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import app.maket.editor.toArgbLong
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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

/** A named colour palette the user keeps across files. */
@kotlinx.serialization.Serializable
data class UserPalette(val name: String, val colors: List<Long>)

/** Persistent user palettes (app-wide, saved next to the settings). */
object PaletteStore {
    private val path get() = app.maket.platform.appDataDir() + "/palettes.json"
    private val ser = kotlinx.serialization.builtins.ListSerializer(UserPalette.serializer())
    private var loaded = false
    val palettes = androidx.compose.runtime.mutableStateListOf<UserPalette>()

    fun ensure() {
        if (loaded) return
        loaded = true
        val text = app.maket.platform.readTextFile(path)
        val list = text?.let { runCatching { app.maket.data.Repository.json.decodeFromString(ser, it) }.getOrNull() }
        palettes.clear()
        palettes.addAll(list ?: listOf(UserPalette(app.maket.ui.tr("My colors", "Мои цвета"), emptyList())))
    }

    private fun save() {
        runCatching { app.maket.platform.writeTextFile(path, app.maket.data.Repository.json.encodeToString(ser, palettes.toList())) }
    }

    fun add(index: Int, color: Long) {
        ensure()
        val p = palettes.getOrNull(index) ?: return
        if (color in p.colors) return
        palettes[index] = p.copy(colors = p.colors + color)
        save()
    }

    fun removeColor(index: Int, color: Long) {
        val p = palettes.getOrNull(index) ?: return
        palettes[index] = p.copy(colors = p.colors - color)
        save()
    }

    fun create(name: String) {
        ensure()
        palettes += UserPalette(name.ifBlank { app.maket.ui.tr("Palette", "Палитра") + " ${palettes.size + 1}" }, emptyList())
        save()
    }

    fun rename(index: Int, name: String) {
        val p = palettes.getOrNull(index) ?: return
        if (name.isBlank()) return
        palettes[index] = p.copy(name = name.trim())
        save()
    }

    fun delete(index: Int) {
        if (index in palettes.indices) palettes.removeAt(index)
        save()
    }
}

/** Ten tones of one hue, from deep to pale — like an M3 tonal palette. */
private fun tonesOf(c: Color): List<Long> {
    val hsv = c.toHsv()
    return listOf(0.15f, 0.25f, 0.35f, 0.45f, 0.55f, 0.65f, 0.75f, 0.85f, 0.92f, 0.97f).map { l ->
        // Walk lightness while keeping the hue; saturation eases off towards the light end
        val sat = (hsv.s * (1.1f - l * 0.6f)).coerceIn(0f, 1f)
        val v = if (l < 0.5f) l * 2f * 0.95f else 0.95f + (l - 0.5f) * 0.1f
        val s2 = if (l < 0.5f) sat else sat * (1f - (l - 0.5f) * 1.6f).coerceAtLeast(0.08f)
        Color.hsv(hsv.h.coerceIn(0f, 359.99f), s2.coerceIn(0f, 1f), v.coerceIn(0f, 1f)).toArgbLong()
    }
}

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
    LaunchedEffect(Unit) { PaletteStore.ensure() }
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Saturation / value area
        val hueColor = Color.hsv(hsv.h.coerceIn(0f, 359.99f), 1f, 1f)
        val currentHsv by rememberUpdatedState(hsv)
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.6f)
                .clip(MaterialTheme.shapes.large)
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
            drawCircle(hsv.copy(a = 1f).toColor(), 8.dp.toPx(), p)
            drawCircle(Color.White, 10.dp.toPx(), p, style = Stroke(3.dp.toPx()))
            drawCircle(Color.Black.copy(alpha = 0.25f), 11.5f.dp.toPx(), p, style = Stroke(1.dp.toPx()))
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
        // Value entry: HEX / RGB / HSB
        var mode by remember { mutableStateOf(0) }
        app.maket.ui.components.ConnectedToggle(listOf("HEX", "RGB", "HSB"), mode, { mode = it }, height = 40.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ColorSwatch(hsv.toColor(), size = 44.dp)
            when (mode) {
                0 -> {
                    var hex by remember { mutableStateOf(hsv.toColor().toHex()) }
                    LaunchedEffect(hsv) {
                        val cur = hsv.toColor().toHex()
                        if (parseHex(hex, 1f)?.toHex() != cur) hex = cur
                    }
                    Surface(
                        color = colors.surfaceContainerHighest,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f).height(44.dp),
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
                }
                1 -> {
                    val c = hsv.toColor()
                    fun set(r: Float = c.red * 255f, g: Float = c.green * 255f, b: Float = c.blue * 255f) {
                        update(Color(r.roundToInt().coerceIn(0, 255), g.roundToInt().coerceIn(0, 255), b.roundToInt().coerceIn(0, 255)).toHsv().copy(a = currentHsv.a))
                    }
                    NumberField("R", (c.red * 255f).roundToInt().toFloat(), { set(r = it) }, Modifier.weight(1f), min = 0f, max = 255f)
                    NumberField("G", (c.green * 255f).roundToInt().toFloat(), { set(g = it) }, Modifier.weight(1f), min = 0f, max = 255f)
                    NumberField("B", (c.blue * 255f).roundToInt().toFloat(), { set(b = it) }, Modifier.weight(1f), min = 0f, max = 255f)
                }
                else -> {
                    NumberField("H", hsv.h.roundToInt().toFloat(), { update(currentHsv.copy(h = it.coerceIn(0f, 359.99f))) }, Modifier.weight(1f), min = 0f, max = 360f)
                    NumberField("S", (hsv.s * 100f).roundToInt().toFloat(), { update(currentHsv.copy(s = it / 100f)) }, Modifier.weight(1f), min = 0f, max = 100f)
                    NumberField("B", (hsv.v * 100f).roundToInt().toFloat(), { update(currentHsv.copy(v = it / 100f)) }, Modifier.weight(1f), min = 0f, max = 100f)
                }
            }
            NumberField(
                label = "A",
                value = (hsv.a * 100f).roundToInt().toFloat(),
                onValue = { update(currentHsv.copy(a = it / 100f)) },
                min = 0f, max = 100f, suffix = "%",
                modifier = Modifier.width(if (mode == 0) 96.dp else 76.dp),
            )
        }
        // Tones of the current colour
        SwatchSection(app.maket.ui.tr("Tones", "Тона")) {
            tonesOf(hsv.copy(a = 1f).toColor()).forEach { c ->
                ColorSwatch(c.toColor(), size = 30.dp) { update(c.toColor().toHsv().copy(a = currentHsv.a)) }
            }
        }
        // Wallpaper (Material You)
        val wallpaper = app.maket.platform.dynamicColorScheme(false)?.let { l ->
            val d = app.maket.platform.dynamicColorScheme(true)
            listOfNotNull(l.primary, l.secondary, l.tertiary, l.primaryContainer, l.secondaryContainer, l.tertiaryContainer, l.surfaceContainerHigh, d?.primary, d?.secondary, d?.tertiary, d?.primaryContainer, d?.surfaceContainerHigh)
                .map { it.toArgbLong() }.distinct()
        }.orEmpty()
        if (wallpaper.isNotEmpty()) {
            SwatchSection(app.maket.ui.tr("From your wallpaper", "Цвета обоев")) {
                wallpaper.forEach { c -> ColorSwatch(c.toColor(), size = 30.dp) { update(c.toColor().toHsv().copy(a = currentHsv.a)) } }
            }
        }
        if (documentColors.isNotEmpty()) {
            SwatchSection(app.maket.ui.tr("In this file", "В документе")) {
                documentColors.take(24).forEach { c -> ColorSwatch(c.toColor(), size = 30.dp) { update(c.toColor().toHsv()) } }
            }
        }
        // User palettes
        var renaming by remember { mutableStateOf<Int?>(null) }
        var creating by remember { mutableStateOf(false) }
        PaletteStore.palettes.forEachIndexed { pi, pal ->
            var menu by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pal.name, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                    androidx.compose.foundation.layout.Box {
                        androidx.compose.material3.IconButton(onClick = { menu = true }, modifier = Modifier.size(32.dp)) {
                            androidx.compose.material3.Icon(Icons.Outlined.MoreVert, app.maket.ui.tr("Palette menu", "Меню палитры"), Modifier.size(18.dp))
                        }
                        androidx.compose.material3.DropdownMenu(menu, { menu = false }, shape = MaterialTheme.shapes.large) {
                            androidx.compose.material3.DropdownMenuItem(text = { Text(app.maket.ui.tr("Rename", "Переименовать")) }, onClick = { menu = false; renaming = pi })
                            androidx.compose.material3.DropdownMenuItem(text = { Text(app.maket.ui.tr("Delete palette", "Удалить палитру")) }, onClick = { menu = false; PaletteStore.delete(pi) })
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pal.colors.forEach { c ->
                        ColorSwatch(
                            c.toColor(), size = 30.dp,
                            modifier = Modifier.pointerInput(c) {
                                detectTapGestures(
                                    onLongPress = { app.maket.ui.Haptics.play(app.maket.ui.Haptic.LONG_PRESS); PaletteStore.removeColor(pi, c) },
                                    onTap = { update(c.toColor().toHsv()) },
                                )
                            },
                        )
                    }
                    // Add the current colour
                    androidx.compose.foundation.layout.Box(
                        Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .background(colors.surfaceContainerHighest)
                            .clickable { app.maket.ui.Haptics.play(app.maket.ui.Haptic.TICK); PaletteStore.add(pi, hsv.toColor().toArgbLong()) },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(Icons.Outlined.Add, app.maket.ui.tr("Add current color", "Добавить текущий цвет"), Modifier.size(18.dp))
                    }
                }
                if (pal.colors.isEmpty() && app.maket.ui.Tips.enabled) {
                    Text(app.maket.ui.tr("Tap + to keep the current colour here. Long press a colour to remove it.", "Нажмите +, чтобы сохранить текущий цвет. Долгое нажатие — убрать цвет."), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
        }
        TextButton(onClick = { creating = true }) {
            androidx.compose.material3.Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
            Text(app.maket.ui.tr("New palette", "Новая палитра"))
        }
        SwatchSection(app.maket.ui.tr("Basic", "Базовые")) {
            PaletteColors.forEach { c -> ColorSwatch(c.toColor(), size = 30.dp) { update(c.toColor().toHsv().copy(a = currentHsv.a)) } }
        }
        renaming?.let { i ->
            app.maket.ui.components.RenameDialog(
                app.maket.ui.tr("Rename palette", "Переименовать палитру"), PaletteStore.palettes.getOrNull(i)?.name ?: "",
                onConfirm = { PaletteStore.rename(i, it); renaming = null }, onDismiss = { renaming = null },
            )
        }
        if (creating) {
            app.maket.ui.components.RenameDialog(
                app.maket.ui.tr("New palette", "Новая палитра"), "",
                onConfirm = { PaletteStore.create(it); creating = false }, onDismiss = { creating = false },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwatchSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
internal fun GradientSlider(value: Float, onValue: (Float) -> Unit, brush: Brush, checker: Boolean) {
    val onValueLatest by rememberUpdatedState(onValue)
    var widthPx by remember { mutableFloatStateOf(1f) }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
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
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, modifier = Modifier.statusBarsPadding()) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp))
            ColorPickerContent(initial, onChange, documentColors, Modifier.padding(bottom = 16.dp).androidx_verticalScroll())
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
                    ColorPickerContent(initial, onChange, documentColors, Modifier.padding(horizontal = 8.dp).heightIn(max = 560.dp).androidx_verticalScroll())
                    Row(Modifier.fillMaxWidth().padding(end = 16.dp, bottom = 12.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text(app.maket.ui.tr("Done", "Готово")) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.androidx_verticalScroll(): Modifier = this.verticalScroll(androidx.compose.foundation.rememberScrollState())


/**
 * Compact picker that lives right inside the Fill / Stroke section: saturation-brightness pad and hue,
 * so the colour can be tuned while the canvas stays in view.
 */
@Composable
fun InlineColorPicker(color: Long, onColor: (Long, String) -> Unit, keyPrefix: String) {
    val ext = color.toColor()
    var hsv by remember { mutableStateOf(ext.toHsv()) }
    // Follow outside changes (hex field, swatches, undo) without losing the hue of greys
    LaunchedEffect(color) { if (hsv.toColor().toArgbLong() != color) hsv = ext.toHsv().let { if (it.s < 0.01f || it.v < 0.01f) it.copy(h = hsv.h) else it } }
    val cur by rememberUpdatedState(hsv)
    val emit by rememberUpdatedState(onColor)
    fun update(n: Hsv, key: String) { hsv = n; emit(n.toColor().toArgbLong(), "$keyPrefix-$key") }
    val hueColor = Color.hsv(hsv.h.coerceIn(0f, 359.99f), 1f, 1f)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(
            Modifier.fillMaxWidth().height(128.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun setAt(p: Offset) = update(cur.copy(s = (p.x / size.width).coerceIn(0f, 1f), v = 1f - (p.y / size.height).coerceIn(0f, 1f)), "sv")
                        setAt(down.position); down.consume()
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            setAt(ch.position); ch.consume()
                        }
                    }
                }
        ) {
            // Gradients are clipped to the rounded pad; the knob is not, so it never gets cut at the edges
            val r = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx())
            drawRoundRect(Brush.horizontalGradient(listOf(Color.White, hueColor)), cornerRadius = r)
            drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)), cornerRadius = r)
            val p = Offset(hsv.s * size.width, (1f - hsv.v) * size.height)
            drawCircle(hsv.copy(a = 1f).toColor(), 9.dp.toPx(), p)
            drawCircle(Color.White, 11.dp.toPx(), p, style = Stroke(3.dp.toPx()))
            drawCircle(Color.Black.copy(alpha = 0.2f), 12.5f.dp.toPx(), p, style = Stroke(1.dp.toPx()))
        }
        GradientSlider(
            value = hsv.h / 360f,
            onValue = { update(cur.copy(h = it * 360f), "hue") },
            brush = Brush.horizontalGradient(listOf(0f, 60f, 120f, 180f, 240f, 300f, 359.9f).map { Color.hsv(it, 1f, 1f) }),
            checker = false,
        )
        val opaque = hsv.copy(a = 1f).toColor()
        GradientSlider(
            value = hsv.a,
            onValue = { update(cur.copy(a = it), "alpha") },
            brush = Brush.horizontalGradient(listOf(opaque.copy(alpha = 0f), opaque)),
            checker = true,
        )
    }
}
