package app.maket.editor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import app.maket.model.AutoLayout
import app.maket.model.Effect
import app.maket.model.EffectType
import app.maket.model.Fill
import app.maket.model.FontKind
import app.maket.model.LayoutAlign
import app.maket.model.LayoutDirection
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.StrokeStyle
import app.maket.model.TextAlignment
import app.maket.model.newId
import app.maket.model.scaled
import app.maket.ui.tr

/** Material 3 baseline (light) roles used by the component library. */
object M3 {
    const val primary = 0xFF6750A4
    const val onPrimary = 0xFFFFFFFF
    const val primaryContainer = 0xFFEADDFF
    const val onPrimaryContainer = 0xFF4F378B
    const val secondaryContainer = 0xFFE8DEF8
    const val onSecondaryContainer = 0xFF4A4458
    const val tertiaryContainer = 0xFFFFD8E4
    const val onTertiaryContainer = 0xFF633B48
    const val surface = 0xFFFEF7FF
    const val surfaceLow = 0xFFF7F2FA
    const val surfaceContainer = 0xFFF3EDF7
    const val surfaceHigh = 0xFFECE6F0
    const val surfaceHighest = 0xFFE6E0E9
    const val onSurface = 0xFF1D1B20
    const val onSurfaceVariant = 0xFF49454F
    const val outline = 0xFF79747E
    const val outlineVariant = 0xFFCAC4D0
    const val error = 0xFFB3261E
    const val inverseSurface = 0xFF322F35
    const val inverseOnSurface = 0xFFF5EFF7
    const val inversePrimary = 0xFFD0BCFF
}

enum class LibCategory {
    EXPRESSIVE, BUTTONS, FAB, CHIPS, SELECTION, INPUTS, NAVIGATION, CONTAINMENT, COMMUNICATION, PICKERS;

    val title: String
        get() = when (this) {
            EXPRESSIVE -> tr("M3 Expressive", "M3 Expressive")
            PICKERS -> tr("Pickers & menus", "Пикеры и меню")
            BUTTONS -> tr("Buttons", "Кнопки")
            FAB -> tr("FAB", "FAB")
            CHIPS -> tr("Chips", "Чипы")
            SELECTION -> tr("Selection", "Выбор")
            INPUTS -> tr("Text fields", "Поля ввода")
            NAVIGATION -> tr("Navigation", "Навигация")
            CONTAINMENT -> tr("Containers", "Контейнеры")
            COMMUNICATION -> tr("Feedback", "Обратная связь")
        }
}

/** One component of the library: [build] places it with its top-left at the given point. */
class LibItem(val key: String, val category: LibCategory, val title: () -> String, val note: () -> String, val build: (Offset) -> List<Node>) {
    /** Items that are variants of one component (switchable in Properties → Component). */
    val group: String? get() = VariantGroups.entries.firstOrNull { key in it.value }?.key
}

private val VariantGroups = mapOf(
    "button" to listOf("btn-filled", "btn-tonal", "btn-outlined", "btn-elevated", "btn-text", "btn-icon"),
    "fab" to listOf("fab-small", "fab", "fab-large", "fab-extended"),
    "chip" to listOf("chip-assist", "chip-input", "chip-suggestion"),
    "card" to listOf("card-elevated", "card-filled", "card-outlined"),
    "field" to listOf("tf-filled", "tf-outlined", "tf-error"),
    "progress" to listOf("progress-linear", "m3e-wavy-linear", "progress-circular", "m3e-wavy-circular"),
    "topbar" to listOf("topbar", "topbar-large", "m3e-search-app-bar"),
    "navbar" to listOf("navbar", "m3e-navbar", "m3e-docked-toolbar"),
    "rail" to listOf("rail", "m3e-rail-expanded", "drawer"),
    "toolbar" to listOf("m3e-floating-toolbar", "m3e-floating-toolbar-vibrant"),
    "slider" to listOf("slider", "m3e-wavy-slider", "m3e-slider-inset"),
)

fun LibItem.variants(): List<LibItem> {
    val keys = VariantGroups[group ?: return emptyList()] ?: return emptyList()
    return keys.mapNotNull { k -> M3Library.firstOrNull { it.key == k } }
}

private fun elevation(level: Int): List<Effect> = when (level) {
    0 -> emptyList()
    1 -> listOf(Effect(EffectType.DROP_SHADOW, color = 0x26000000, y = 1f, blur = 3f, spread = 1f), Effect(EffectType.DROP_SHADOW, color = 0x4D000000, y = 1f, blur = 2f))
    2 -> listOf(Effect(EffectType.DROP_SHADOW, color = 0x26000000, y = 2f, blur = 6f, spread = 2f), Effect(EffectType.DROP_SHADOW, color = 0x4D000000, y = 1f, blur = 2f))
    else -> listOf(Effect(EffectType.DROP_SHADOW, color = 0x26000000, y = 4f, blur = 8f, spread = 3f), Effect(EffectType.DROP_SHADOW, color = 0x4D000000, y = 1f, blur = 3f))
}

/** Tiny builder DSL: coordinates are relative to the component's origin. */
private class B(val o: Offset) {
    val nodes = mutableListOf<Node>()

    private fun add(n: Node): String { nodes += n; return n.id }

    /** Places a ready node (its own x/y relative to this component) inside [parent]. */
    fun node(n: Node, x: Float, y: Float, parent: String?): String = add(n.copy(x = o.x + x, y = o.y + y, parentId = parent))

    /** Open or closed vector from a path drawn in local coordinates. */
    fun path(name: String, x: Float, y: Float, parent: String?, p: Path, fill: Long? = null, stroke: StrokeStyle? = null, closed: Boolean = fill != null): String {
        val b = p.getBounds()
        return add(Node(
            newId(), NodeType.PATH, name, parent, o.x + x + b.left, o.y + y + b.top, b.width.coerceAtLeast(0.01f), b.height.coerceAtLeast(0.01f),
            segs = p.toSegs(Offset(b.left, b.top)), closed = closed, fills = listOfNotNull(fill?.let { Fill(it) }), strokes = listOfNotNull(stroke),
        ))
    }

    fun frame(
        name: String, x: Float, y: Float, w: Float, h: Float, parent: String? = null,
        fill: Long? = null, radius: Float = 0f, stroke: StrokeStyle? = null, layout: AutoLayout? = null,
        effects: List<Effect> = emptyList(), clip: Boolean = false,
    ) = add(Node(
        newId(), NodeType.FRAME, name, parent, o.x + x, o.y + y, w, h,
        fills = listOfNotNull(fill?.let { Fill(it) }), strokes = listOfNotNull(stroke), cornerRadius = radius,
        layout = layout, effects = effects, clip = clip,
    ))

    fun rect(name: String, x: Float, y: Float, w: Float, h: Float, parent: String?, fill: Long, radius: Float = 0f, stroke: StrokeStyle? = null) =
        add(Node(newId(), NodeType.RECT, name, parent, o.x + x, o.y + y, w, h, fills = listOf(Fill(fill)), strokes = listOfNotNull(stroke), cornerRadius = radius))

    fun ring(name: String, x: Float, y: Float, d: Float, parent: String?, stroke: StrokeStyle, fill: Long? = null) =
        add(Node(newId(), NodeType.ELLIPSE, name, parent, o.x + x, o.y + y, d, d, fills = listOfNotNull(fill?.let { Fill(it) }), strokes = listOf(stroke)))

    fun dot(name: String, x: Float, y: Float, d: Float, parent: String?, fill: Long) =
        add(Node(newId(), NodeType.ELLIPSE, name, parent, o.x + x, o.y + y, d, d, fills = listOf(Fill(fill))))

    fun text(
        name: String, x: Float, y: Float, text: String, parent: String?, size: Float = 14f, weight: Int = 500,
        color: Long = M3.onSurface, width: Float? = null, align: TextAlignment = TextAlignment.LEFT,
    ) = add(Node(
        newId(), NodeType.TEXT, name, parent, o.x + x, o.y + y, width ?: 10f, size * 1.4f,
        text = text, fontSize = size, fontWeight = weight, font = FontKind.ROBOTO, fills = listOf(Fill(color)),
        autoWidth = width == null, textAlign = align, letterSpacing = if (size <= 14f) 0.1f else 0f,
    ))

    fun icon(v: ImageVector, x: Float, y: Float, parent: String?, color: Long, size: Float = 24f): String {
        val path = Path()
        fun walk(g: VectorGroup) {
            g.forEach { c ->
                when (c) {
                    is VectorPath -> path.addPath(androidx.compose.ui.graphics.vector.PathParser().addPathNodes(c.pathData).toPath())
                    is VectorGroup -> walk(c)
                }
            }
        }
        walk(v.root)
        val k = size / v.viewportWidth
        val segs = path.toSegs(Offset.Zero).scaled(k, k)
        return add(Node(
            newId(), NodeType.PATH, "Icon / " + v.name.substringAfterLast('.'), parent, o.x + x, o.y + y, size, size,
            segs = segs, closed = true, fills = listOf(Fill(color)),
        ))
    }
}

private fun hug(dir: LayoutDirection = LayoutDirection.HORIZONTAL, gap: Float = 8f, ph: Float = 24f, pv: Float = 10f) =
    AutoLayout(direction = dir, gap = gap, paddingH = ph, paddingV = pv, align = LayoutAlign.CENTER, hug = true)

private fun item(key: String, cat: LibCategory, en: String, ru: String, noteEn: String, noteRu: String, build: B.() -> Unit) =
    LibItem(key, cat, { tr(en, ru) }, { tr(noteEn, noteRu) }) { o -> B(o).apply(build).nodes }

// ------------------------------------------------------------------ the catalogue

private fun B.button(name: String, label: String, fill: Long?, fg: Long, stroke: StrokeStyle? = null, icon: ImageVector? = null, elevated: Boolean = false, ph: Float = 24f) {
    val f = frame(name, 0f, 0f, 100f, 40f, fill = fill, radius = 20f, stroke = stroke, layout = hug(gap = 8f, ph = if (icon != null) ph - 8f else ph, pv = 10f), effects = if (elevated) elevation(1) else emptyList())
    if (icon != null) icon(icon, 0f, 0f, f, fg, 18f)
    text("Label", 0f, 0f, label, f, 14f, 500, fg)
}

val M3Library: List<LibItem> = listOf(
    // Buttons
    item("btn-filled", LibCategory.BUTTONS, "Filled button", "Заливная кнопка", "Primary action", "Главное действие") {
        button("Filled button", tr("Continue", "Продолжить"), M3.primary, M3.onPrimary)
    },
    item("btn-tonal", LibCategory.BUTTONS, "Tonal button", "Тональная кнопка", "Secondary action", "Второстепенное действие") {
        button("Tonal button", tr("Save draft", "Черновик"), M3.secondaryContainer, M3.onSecondaryContainer)
    },
    item("btn-outlined", LibCategory.BUTTONS, "Outlined button", "Контурная кнопка", "Medium emphasis", "Средний акцент") {
        button("Outlined button", tr("Cancel", "Отмена"), null, M3.onSurfaceVariant, StrokeStyle(M3.outlineVariant, 1f, align = 1))
    },
    item("btn-elevated", LibCategory.BUTTONS, "Elevated button", "Приподнятая кнопка", "On busy backgrounds", "На пёстром фоне") {
        button("Elevated button", tr("Add to cart", "В корзину"), M3.surfaceLow, M3.primary, elevated = true)
    },
    item("btn-text", LibCategory.BUTTONS, "Text button", "Текстовая кнопка", "Lowest emphasis", "Минимальный акцент") {
        button("Text button", tr("Learn more", "Подробнее"), null, M3.primary, ph = 12f)
    },
    item("btn-icon", LibCategory.BUTTONS, "Button with icon", "Кнопка с иконкой", "Icon + label", "Иконка и подпись") {
        button("Icon button", tr("Compose", "Написать"), M3.primary, M3.onPrimary, icon = Icons.Outlined.Edit)
    },
    item("icon-buttons", LibCategory.BUTTONS, "Icon buttons", "Кнопки-иконки", "Standard · filled · tonal · outlined", "Обычная · заливная · тональная · контурная") {
        val row = frame("Icon buttons", 0f, 0f, 10f, 10f, layout = hug(gap = 8f, ph = 0f, pv = 0f))
        val styles = listOf<Pair<Long?, Long>>(null to M3.onSurfaceVariant, M3.primary to M3.onPrimary, M3.secondaryContainer to M3.onSecondaryContainer, null to M3.onSurfaceVariant)
        styles.forEachIndexed { i, (bg, fg) ->
            val f = frame("Icon button", 0f, 0f, 40f, 40f, row, fill = bg, radius = 20f, stroke = if (i == 3) StrokeStyle(M3.outlineVariant, 1f, align = 1) else null, layout = hug(ph = 8f, pv = 8f))
            icon(Icons.Outlined.FavoriteBorder, 0f, 0f, f, fg)
        }
    },
    item("connected", LibCategory.BUTTONS, "Connected button group", "Соединённые кнопки", "M3 Expressive", "M3 Expressive") {
        val row = frame("Button group", 0f, 0f, 10f, 10f, layout = hug(gap = 2f, ph = 0f, pv = 0f))
        val labels = listOf(tr("Day", "День"), tr("Week", "Неделя"), tr("Month", "Месяц"))
        labels.forEachIndexed { i, l ->
            val sel = i == 1
            val f = frame(l, 0f, 0f, 10f, 40f, row, fill = if (sel) M3.primary else M3.surfaceHigh, radius = 20f, layout = hug(gap = 8f, ph = 16f, pv = 10f))
            val node = nodes.last()
            nodes[nodes.lastIndex] = node.copy(cornerRadii = listOf(if (i == 0) 20f else 8f, if (i == labels.lastIndex) 20f else 8f, if (i == labels.lastIndex) 20f else 8f, if (i == 0) 20f else 8f))
            if (sel) icon(Icons.Outlined.Check, 0f, 0f, f, M3.onPrimary, 18f)
            text("Label", 0f, 0f, l, f, 14f, 500, if (sel) M3.onPrimary else M3.onSurfaceVariant)
        }
    },
    item("segmented", LibCategory.BUTTONS, "Segmented button", "Сегментированная кнопка", "Pick one option", "Выбор одного варианта") {
        val row = frame("Segmented button", 0f, 0f, 10f, 10f, radius = 20f, stroke = StrokeStyle(M3.outline, 1f, align = 1), layout = hug(gap = 0f, ph = 0f, pv = 0f))
        listOf(tr("Songs", "Песни"), tr("Albums", "Альбомы"), tr("Artists", "Артисты")).forEachIndexed { i, l ->
            val sel = i == 0
            val f = frame(l, 0f, 0f, 10f, 40f, row, fill = if (sel) M3.secondaryContainer else null, stroke = if (i > 0) StrokeStyle(M3.outline, 1f) else null, layout = hug(gap = 8f, ph = 16f, pv = 10f))
            if (sel) icon(Icons.Outlined.Check, 0f, 0f, f, M3.onSecondaryContainer, 18f)
            text("Label", 0f, 0f, l, f, 14f, 500, if (sel) M3.onSecondaryContainer else M3.onSurface)
        }
    },
    // FAB
    item("fab", LibCategory.FAB, "FAB", "FAB", "Main screen action", "Главное действие экрана") {
        val f = frame("FAB", 0f, 0f, 56f, 56f, fill = M3.primaryContainer, radius = 16f, layout = hug(ph = 16f, pv = 16f), effects = elevation(3))
        icon(Icons.Outlined.Add, 0f, 0f, f, M3.onPrimaryContainer)
    },
    item("fab-small", LibCategory.FAB, "Small FAB", "Малая FAB", "Compact screens", "Для тесных экранов") {
        val f = frame("Small FAB", 0f, 0f, 40f, 40f, fill = M3.secondaryContainer, radius = 12f, layout = hug(ph = 8f, pv = 8f), effects = elevation(3))
        icon(Icons.Outlined.Edit, 0f, 0f, f, M3.onSecondaryContainer)
    },
    item("fab-large", LibCategory.FAB, "Large FAB", "Большая FAB", "Prominent action", "Заметное действие") {
        val f = frame("Large FAB", 0f, 0f, 96f, 96f, fill = M3.primaryContainer, radius = 28f, layout = hug(ph = 30f, pv = 30f), effects = elevation(3))
        icon(Icons.Outlined.Add, 0f, 0f, f, M3.onPrimaryContainer, 36f)
    },
    item("fab-extended", LibCategory.FAB, "Extended FAB", "Расширенная FAB", "Icon with a label", "Иконка с подписью") {
        val f = frame("Extended FAB", 0f, 0f, 10f, 56f, fill = M3.primaryContainer, radius = 16f, layout = hug(gap = 12f, ph = 16f, pv = 16f), effects = elevation(3))
        icon(Icons.Outlined.Edit, 0f, 0f, f, M3.onPrimaryContainer)
        text("Label", 0f, 0f, tr("Compose", "Написать"), f, 16f, 500, M3.onPrimaryContainer)
    },
    // Chips
    item("chip-assist", LibCategory.CHIPS, "Assist chip", "Чип-подсказка", "Smart shortcut", "Быстрое действие") {
        val f = frame("Assist chip", 0f, 0f, 10f, 32f, radius = 8f, stroke = StrokeStyle(M3.outlineVariant, 1f, align = 1), layout = hug(gap = 8f, ph = 8f, pv = 6f))
        icon(Icons.Outlined.Share, 0f, 0f, f, M3.primary, 18f)
        text("Label", 0f, 0f, tr("Share", "Поделиться"), f, 14f, 500, M3.onSurface)
    },
    item("chip-filter", LibCategory.CHIPS, "Filter chips", "Чипы-фильтры", "Selected and not", "Выбранный и обычный") {
        val row = frame("Filter chips", 0f, 0f, 10f, 10f, layout = hug(gap = 8f, ph = 0f, pv = 0f))
        val a = frame("Filter chip · selected", 0f, 0f, 10f, 32f, row, fill = M3.secondaryContainer, radius = 8f, layout = hug(gap = 8f, ph = 8f, pv = 6f))
        icon(Icons.Outlined.Check, 0f, 0f, a, M3.onSecondaryContainer, 18f)
        text("Label", 0f, 0f, tr("Design", "Дизайн"), a, 14f, 500, M3.onSecondaryContainer)
        val b = frame("Filter chip", 0f, 0f, 10f, 32f, row, radius = 8f, stroke = StrokeStyle(M3.outlineVariant, 1f, align = 1), layout = hug(gap = 8f, ph = 16f, pv = 6f))
        text("Label", 0f, 0f, tr("Mobile", "Мобильные"), b, 14f, 500, M3.onSurfaceVariant)
    },
    item("chip-input", LibCategory.CHIPS, "Input chip", "Чип ввода", "Entered value", "Введённое значение") {
        val f = frame("Input chip", 0f, 0f, 10f, 32f, radius = 8f, stroke = StrokeStyle(M3.outlineVariant, 1f, align = 1), layout = hug(gap = 8f, ph = 12f, pv = 6f))
        text("Label", 0f, 0f, "anna@mail.com", f, 14f, 500, M3.onSurfaceVariant)
        icon(Icons.Outlined.Close, 0f, 0f, f, M3.onSurfaceVariant, 18f)
    },
    item("chip-suggestion", LibCategory.CHIPS, "Suggestion chip", "Чип-предложение", "Dynamic suggestion", "Подсказка ответа") {
        val f = frame("Suggestion chip", 0f, 0f, 10f, 32f, radius = 8f, stroke = StrokeStyle(M3.outlineVariant, 1f, align = 1), layout = hug(gap = 8f, ph = 16f, pv = 6f))
        text("Label", 0f, 0f, tr("Sounds good!", "Звучит отлично!"), f, 14f, 500, M3.onSurfaceVariant)
    },
    // Selection
    item("checkbox", LibCategory.SELECTION, "Checkboxes", "Флажки", "Checked and empty", "Отмечен и пуст") {
        val col = frame("Checkboxes", 0f, 0f, 10f, 10f, layout = hug(LayoutDirection.VERTICAL, gap = 4f, ph = 0f, pv = 0f).copy(align = LayoutAlign.START))
        listOf(true to tr("Remember me", "Запомнить меня"), false to tr("Send me news", "Присылать новости")).forEach { (on, l) ->
            val row = frame("Checkbox", 0f, 0f, 10f, 10f, col, layout = hug(gap = 12f, ph = 11f, pv = 11f))
            val box = frame("Box", 0f, 0f, 18f, 18f, row, fill = if (on) M3.primary else null, radius = 2f, stroke = if (on) null else StrokeStyle(M3.onSurfaceVariant, 2f, align = 1), layout = if (on) hug(ph = 0f, pv = 0f) else null)
            if (on) icon(Icons.Outlined.Check, 0f, 0f, box, M3.onPrimary, 18f)
            text("Label", 0f, 0f, l, row, 16f, 400, M3.onSurface)
        }
    },
    item("radio", LibCategory.SELECTION, "Radio buttons", "Переключатели", "One of several", "Один из нескольких") {
        val col = frame("Radio group", 0f, 0f, 10f, 10f, layout = hug(LayoutDirection.VERTICAL, gap = 4f, ph = 0f, pv = 0f).copy(align = LayoutAlign.START))
        listOf(true to tr("Light", "Светлая"), false to tr("Dark", "Тёмная")).forEach { (on, l) ->
            val row = frame("Radio", 0f, 0f, 10f, 10f, col, layout = hug(gap = 12f, ph = 10f, pv = 10f))
            val ring = frame("Ring", 0f, 0f, 20f, 20f, row, radius = 10f, stroke = StrokeStyle(if (on) M3.primary else M3.onSurfaceVariant, 2f, align = 1), layout = if (on) hug(ph = 5f, pv = 5f) else null)
            if (on) dot("Dot", 0f, 0f, 10f, ring, M3.primary)
            text("Label", 0f, 0f, l, row, 16f, 400, M3.onSurface)
        }
    },
    item("switch", LibCategory.SELECTION, "Switches", "Выключатели", "On and off", "Вкл. и выкл.") {
        val row = frame("Switches", 0f, 0f, 10f, 10f, layout = hug(gap = 16f, ph = 0f, pv = 0f))
        val on = frame("Switch · on", 0f, 0f, 52f, 32f, row, fill = M3.primary, radius = 16f)
        dot("Handle", 24f, 4f, 24f, on, M3.onPrimary)
        val offF = frame("Switch · off", 0f, 0f, 52f, 32f, row, fill = M3.surfaceHighest, radius = 16f, stroke = StrokeStyle(M3.outline, 2f, align = 1))
        dot("Handle", 8f, 8f, 16f, offF, M3.outline)
    },
    item("slider", LibCategory.SELECTION, "Slider", "Слайдер", "Pick a value", "Выбор значения") {
        val f = frame("Slider", 0f, 0f, 240f, 44f)
        rect("Active track", 0f, 16f, 112f, 16f, f, M3.primary, 8f)
        rect("Handle", 118f, 2f, 4f, 40f, f, M3.primary, 2f)
        rect("Inactive track", 128f, 16f, 112f, 16f, f, M3.secondaryContainer, 8f)
        dot("Stop", 232f, 22f, 4f, f, M3.primary)
    },
    // Inputs
    item("tf-filled", LibCategory.INPUTS, "Filled text field", "Заполненное поле", "Label, value, indicator", "Подпись, значение, линия") {
        val f = frame("Filled text field", 0f, 0f, 280f, 56f, fill = M3.surfaceHighest)
        nodes[nodes.lastIndex] = nodes.last().copy(cornerRadii = listOf(4f, 4f, 0f, 0f))
        text("Label", 16f, 8f, tr("Email", "Почта"), f, 12f, 400, M3.primary)
        text("Value", 16f, 26f, "anna@mail.com", f, 16f, 400, M3.onSurface)
        rect("Indicator", 0f, 54f, 280f, 2f, f, M3.primary)
    },
    item("tf-outlined", LibCategory.INPUTS, "Outlined text field", "Контурное поле", "With a floating label", "С плавающей подписью") {
        val f = frame("Outlined text field", 0f, 0f, 280f, 64f, clip = false)
        rect("Outline", 0f, 8f, 280f, 56f, f, 0x00FFFFFFL, 4f, StrokeStyle(M3.outline, 1f, align = 1))
        rect("Label background", 12f, 0f, 60f, 16f, f, M3.surface)
        text("Label", 16f, 0f, tr("Name", "Имя"), f, 12f, 400, M3.onSurfaceVariant)
        text("Value", 16f, 26f, tr("Anna Smirnova", "Анна Смирнова"), f, 16f, 400, M3.onSurface)
    },
    item("search", LibCategory.INPUTS, "Search bar", "Строка поиска", "Full-width search", "Поиск во всю ширину") {
        val f = frame("Search bar", 0f, 0f, 320f, 56f, fill = M3.surfaceHigh, radius = 28f)
        icon(Icons.Outlined.Menu, 16f, 16f, f, M3.onSurface)
        text("Hint", 56f, 17f, tr("Search messages", "Поиск сообщений"), f, 16f, 400, M3.onSurfaceVariant)
        icon(Icons.Outlined.Mic, 236f, 16f, f, M3.onSurfaceVariant)
        dot("Avatar", 276f, 12f, 32f, f, M3.primaryContainer)
    },
    // Navigation
    item("topbar", LibCategory.NAVIGATION, "Top app bar", "Верхняя панель", "Title and actions", "Заголовок и действия") {
        val f = frame("Top app bar", 0f, 0f, 412f, 64f, fill = M3.surface)
        icon(Icons.AutoMirrored.Outlined.ArrowBack, 16f, 20f, f, M3.onSurface)
        text("Title", 56f, 18f, tr("Messages", "Сообщения"), f, 22f, 400, M3.onSurface)
        icon(Icons.Outlined.Search, 324f, 20f, f, M3.onSurfaceVariant)
        icon(Icons.Outlined.MoreVert, 372f, 20f, f, M3.onSurfaceVariant)
    },
    item("topbar-large", LibCategory.NAVIGATION, "Large top app bar", "Большая верхняя панель", "Big headline", "Крупный заголовок") {
        val f = frame("Large top app bar", 0f, 0f, 412f, 152f, fill = M3.surface)
        icon(Icons.Outlined.Menu, 16f, 20f, f, M3.onSurface)
        icon(Icons.Outlined.Notifications, 372f, 20f, f, M3.onSurfaceVariant)
        text("Headline", 16f, 100f, tr("Good morning", "Доброе утро"), f, 28f, 400, M3.onSurface)
    },
    item("navbar", LibCategory.NAVIGATION, "Navigation bar", "Панель навигации", "3–5 destinations", "3–5 разделов") {
        val f = frame("Navigation bar", 0f, 0f, 412f, 80f, fill = M3.surfaceContainer)
        val items = listOf(Icons.Outlined.Home to tr("Home", "Главная"), Icons.Outlined.Search to tr("Search", "Поиск"), Icons.Outlined.Notifications to tr("Alerts", "Уведомл."), Icons.Outlined.Person to tr("Profile", "Профиль"))
        val w = 412f / items.size
        items.forEachIndexed { i, (ic, l) ->
            val cx = w * i + w / 2f
            if (i == 0) rect("Active indicator", cx - 32f, 12f, 64f, 32f, f, M3.secondaryContainer, 16f)
            icon(ic, cx - 12f, 16f, f, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
            text("Label", cx - w / 2f, 52f, l, f, 12f, if (i == 0) 700 else 500, if (i == 0) M3.onSurface else M3.onSurfaceVariant, width = w, align = TextAlignment.CENTER)
        }
    },
    item("rail", LibCategory.NAVIGATION, "Navigation rail", "Боковая навигация", "Tablets and desktop", "Планшеты и ПК") {
        val f = frame("Navigation rail", 0f, 0f, 96f, 360f, fill = M3.surface)
        val fab = frame("FAB", 20f, 16f, 56f, 56f, f, fill = M3.primaryContainer, radius = 16f, layout = hug(ph = 16f, pv = 16f))
        icon(Icons.Outlined.Edit, 0f, 0f, fab, M3.onPrimaryContainer)
        val items = listOf(Icons.Outlined.Home to tr("Home", "Главная"), Icons.Outlined.Star to tr("Saved", "Избранное"), Icons.Outlined.Settings to tr("Settings", "Настройки"))
        items.forEachIndexed { i, (ic, l) ->
            val y = 104f + i * 72f
            if (i == 0) rect("Active indicator", 16f, y, 64f, 32f, f, M3.secondaryContainer, 16f)
            icon(ic, 36f, y + 4f, f, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
            text("Label", 0f, y + 38f, l, f, 12f, 500, M3.onSurfaceVariant, width = 96f, align = TextAlignment.CENTER)
        }
    },
    item("tabs", LibCategory.NAVIGATION, "Tabs", "Вкладки", "Primary tabs", "Основные вкладки") {
        val f = frame("Tabs", 0f, 0f, 360f, 48f, fill = M3.surface)
        val labels = listOf(tr("Flights", "Рейсы"), tr("Trips", "Поездки"), tr("Explore", "Обзор"))
        val w = 360f / labels.size
        labels.forEachIndexed { i, l ->
            text("Tab", w * i, 14f, l, f, 14f, 500, if (i == 0) M3.primary else M3.onSurfaceVariant, width = w, align = TextAlignment.CENTER)
        }
        rect("Indicator", w / 2f - 24f, 45f, 48f, 3f, f, M3.primary, 1.5f)
        rect("Divider", 0f, 47f, 360f, 1f, f, M3.surfaceHighest)
    },
    item("bottom-app-bar", LibCategory.NAVIGATION, "Bottom app bar", "Нижняя панель", "Actions and FAB", "Действия и FAB") {
        val f = frame("Bottom app bar", 0f, 0f, 412f, 80f, fill = M3.surfaceContainer)
        listOf(Icons.Outlined.Check, Icons.Outlined.Edit, Icons.Outlined.Mic, Icons.Outlined.Share).forEachIndexed { i, ic ->
            icon(ic, 16f + i * 48f + 8f, 28f, f, M3.onSurfaceVariant)
        }
        val fab = frame("FAB", 340f, 12f, 56f, 56f, f, fill = M3.primaryContainer, radius = 16f, layout = hug(ph = 16f, pv = 16f))
        icon(Icons.Outlined.Add, 0f, 0f, fab, M3.onPrimaryContainer)
    },
    // Containment
    item("card-elevated", LibCategory.CONTAINMENT, "Elevated card", "Приподнятая карточка", "Content with a shadow", "Контент с тенью") {
        val f = frame("Elevated card", 0f, 0f, 280f, 152f, fill = M3.surfaceLow, radius = 12f, effects = elevation(1))
        text("Title", 16f, 16f, tr("Weekend in Kazan", "Выходные в Казани"), f, 22f, 400, M3.onSurface)
        text("Body", 16f, 52f, tr("Two days, three museums and a lot of tea.", "Два дня, три музея и много чая."), f, 14f, 400, M3.onSurfaceVariant, width = 248f)
        val b = frame("Button", 168f, 96f, 10f, 40f, f, fill = M3.primary, radius = 20f, layout = hug(ph = 24f, pv = 10f))
        text("Label", 0f, 0f, tr("Book", "Забронировать"), b, 14f, 500, M3.onPrimary)
    },
    item("card-filled", LibCategory.CONTAINMENT, "Filled card", "Заливная карточка", "Subtle container", "Спокойный контейнер") {
        val f = frame("Filled card", 0f, 0f, 280f, 120f, fill = M3.surfaceHighest, radius = 12f)
        dot("Avatar", 16f, 16f, 40f, f, M3.primaryContainer)
        text("Title", 68f, 16f, tr("Anna Smirnova", "Анна Смирнова"), f, 16f, 500, M3.onSurface)
        text("Subtitle", 68f, 38f, tr("Product designer", "Продуктовый дизайнер"), f, 14f, 400, M3.onSurfaceVariant)
        text("Body", 16f, 76f, tr("Sent you a new mockup.", "Прислала новый макет."), f, 14f, 400, M3.onSurfaceVariant)
    },
    item("card-outlined", LibCategory.CONTAINMENT, "Outlined card", "Контурная карточка", "Separated by a border", "Отделена рамкой") {
        val f = frame("Outlined card", 0f, 0f, 280f, 180f, fill = M3.surface, radius = 12f, stroke = StrokeStyle(M3.outlineVariant, 1f, align = 1))
        rect("Media", 0f, 0f, 280f, 100f, f, M3.tertiaryContainer)
        text("Title", 16f, 112f, tr("Material You", "Material You"), f, 16f, 500, M3.onSurface)
        text("Body", 16f, 136f, tr("Personal, adaptive, expressive.", "Личный, гибкий, выразительный."), f, 14f, 400, M3.onSurfaceVariant)
    },
    item("list", LibCategory.CONTAINMENT, "List items", "Элементы списка", "Leading, text, trailing", "Иконка, текст, действие") {
        val col = frame("List", 0f, 0f, 360f, 10f, fill = M3.surface, layout = AutoLayout(LayoutDirection.VERTICAL, 0f, 0f, 8f, LayoutAlign.START, true))
        listOf(tr("Inbox", "Входящие") to tr("24 new", "24 новых"), tr("Starred", "Избранное") to tr("Pinned chats", "Закреплённые"), tr("Archive", "Архив") to tr("Older than a month", "Старше месяца")).forEach { (t, sub) ->
            val row = frame("List item", 0f, 0f, 360f, 72f, col)
            dot("Avatar", 16f, 16f, 40f, row, M3.primaryContainer)
            text("Headline", 72f, 14f, t, row, 16f, 400, M3.onSurface)
            text("Supporting", 72f, 38f, sub, row, 14f, 400, M3.onSurfaceVariant)
            icon(Icons.Outlined.MoreVert, 320f, 24f, row, M3.onSurfaceVariant)
        }
    },
    item("dialog", LibCategory.CONTAINMENT, "Dialog", "Диалог", "Confirm a decision", "Подтверждение решения") {
        val f = frame("Dialog", 0f, 0f, 312f, 196f, fill = M3.surfaceHigh, radius = 28f, effects = elevation(3))
        text("Headline", 24f, 24f, tr("Delete design?", "Удалить макет?"), f, 24f, 400, M3.onSurface)
        text("Body", 24f, 64f, tr("It will be removed from this device. You can't undo this.", "Он будет удалён с устройства. Это нельзя отменить."), f, 14f, 400, M3.onSurfaceVariant, width = 264f)
        text("Cancel", 136f, 150f, tr("Cancel", "Отмена"), f, 14f, 500, M3.primary)
        text("Confirm", 224f, 150f, tr("Delete", "Удалить"), f, 14f, 500, M3.primary)
    },
    item("sheet", LibCategory.CONTAINMENT, "Bottom sheet", "Нижний лист", "Extra content from below", "Доп. содержимое снизу") {
        val f = frame("Bottom sheet", 0f, 0f, 412f, 220f, fill = M3.surfaceLow, effects = elevation(1))
        nodes[nodes.lastIndex] = nodes.last().copy(cornerRadii = listOf(28f, 28f, 0f, 0f))
        rect("Drag handle", 190f, 22f, 32f, 4f, f, M3.outline, 2f)
        text("Title", 24f, 48f, tr("Share with", "Поделиться"), f, 22f, 400, M3.onSurface)
        listOf(0xFFD0BCFF, 0xFFFFD8E4, 0xFFCCE8E7, 0xFFFFDDB3).forEachIndexed { i, c ->
            dot("Contact", 24f + i * 88f, 100f, 56f, f, c)
            text("Name", 8f + i * 88f, 166f, listOf("Anna", "Ivan", "Olga", "Max")[i], f, 12f, 500, M3.onSurfaceVariant, width = 88f, align = TextAlignment.CENTER)
        }
    },
    item("divider", LibCategory.CONTAINMENT, "Divider", "Разделитель", "Groups content", "Разделяет группы") {
        val f = frame("Divider", 0f, 0f, 320f, 17f)
        rect("Line", 0f, 8f, 320f, 1f, f, M3.outlineVariant)
    },
    // Communication
    item("snackbar", LibCategory.COMMUNICATION, "Snackbar", "Снекбар", "Brief message", "Короткое сообщение") {
        val f = frame("Snackbar", 0f, 0f, 344f, 48f, fill = M3.inverseSurface, radius = 4f, effects = elevation(3))
        text("Message", 16f, 14f, tr("Design archived", "Макет в архиве"), f, 14f, 400, M3.inverseOnSurface)
        text("Action", 272f, 14f, tr("Undo", "Отменить"), f, 14f, 500, M3.inversePrimary)
    },
    item("badges", LibCategory.COMMUNICATION, "Badges", "Значки", "Counts and dots", "Счётчики и точки") {
        val row = frame("Badges", 0f, 0f, 10f, 10f, layout = hug(gap = 24f, ph = 4f, pv = 4f))
        val a = frame("Icon with badge", 0f, 0f, 32f, 28f, row, clip = false)
        icon(Icons.Outlined.Notifications, 0f, 4f, a, M3.onSurfaceVariant)
        val badge = frame("Badge", 12f, 0f, 10f, 16f, a, fill = M3.error, radius = 8f, layout = hug(ph = 4f, pv = 0f))
        text("Count", 0f, 0f, "3", badge, 11f, 500, 0xFFFFFFFF)
        val b = frame("Icon with dot", 0f, 0f, 28f, 28f, row, clip = false)
        icon(Icons.Outlined.Person, 0f, 4f, b, M3.onSurfaceVariant)
        dot("Dot", 18f, 2f, 6f, b, M3.error)
    },
    item("progress-linear", LibCategory.COMMUNICATION, "Linear progress", "Линейный прогресс", "Determinate", "С процентом") {
        val f = frame("Linear progress", 0f, 0f, 240f, 4f)
        rect("Indicator", 0f, 0f, 150f, 4f, f, M3.primary, 2f)
        rect("Track", 154f, 0f, 86f, 4f, f, M3.secondaryContainer, 2f)
    },
    item("progress-circular", LibCategory.COMMUNICATION, "Circular progress", "Круговой прогресс", "Loading indicator", "Индикатор загрузки") {
        val f = frame("Circular progress", 0f, 0f, 48f, 48f)
        ring("Track", 4f, 4f, 40f, f, StrokeStyle(M3.secondaryContainer, 4f))
        val arc = nodes.size
        ring("Indicator", 4f, 4f, 40f, f, StrokeStyle(M3.primary, 4f, dash = 88f, gap = 200f, round = true))
        nodes[arc] = nodes[arc].copy(rotation = -90f)
    },
    item("tooltip", LibCategory.COMMUNICATION, "Tooltips", "Подсказки", "Plain and rich", "Простая и подробная") {
        val col = frame("Tooltips", 0f, 0f, 10f, 10f, layout = hug(LayoutDirection.VERTICAL, gap = 16f, ph = 0f, pv = 0f).copy(align = LayoutAlign.START))
        val p = frame("Plain tooltip", 0f, 0f, 10f, 24f, col, fill = M3.inverseSurface, radius = 4f, layout = hug(ph = 8f, pv = 4f))
        text("Text", 0f, 0f, tr("Save to favorites", "В избранное"), p, 12f, 400, M3.inverseOnSurface)
        val r = frame("Rich tooltip", 0f, 0f, 260f, 112f, col, fill = M3.surfaceContainer, radius = 12f, effects = elevation(2))
        text("Title", 16f, 12f, tr("Auto layout", "Автолэйаут"), r, 14f, 500, M3.onSurfaceVariant)
        text("Body", 16f, 36f, tr("Children stack and resize with the frame.", "Дети выстраиваются и тянутся вместе с фреймом."), r, 14f, 400, M3.onSurfaceVariant, width = 228f)
        text("Action", 16f, 80f, tr("Learn more", "Подробнее"), r, 14f, 500, M3.primary)
    },
    item("banner", LibCategory.COMMUNICATION, "Info banner", "Информационный баннер", "Persistent notice", "Постоянное уведомление") {
        val f = frame("Banner", 0f, 0f, 360f, 72f, fill = M3.secondaryContainer, radius = 16f)
        icon(Icons.Outlined.Info, 16f, 24f, f, M3.onSecondaryContainer)
        text("Text", 56f, 14f, tr("You're offline. Changes will sync later.", "Нет сети. Изменения синхронизируются позже."), f, 14f, 400, M3.onSecondaryContainer, width = 288f)
    },

    // ---------------------------------------------------------------- M3 Expressive
    item("m3e-button-sizes", LibCategory.EXPRESSIVE, "Button sizes", "Размеры кнопок", "XS · S · M · L · XL", "XS · S · M · L · XL") {
        val row = frame("Button sizes", 0f, 0f, 10f, 10f, layout = hug(gap = 12f, ph = 0f, pv = 0f))
        val specs = listOf(Triple(32f, 12f, 14f), Triple(40f, 16f, 14f), Triple(56f, 24f, 16f), Triple(96f, 48f, 24f), Triple(136f, 64f, 32f))
        listOf("XS", "S", "M", "L", "XL").forEachIndexed { i, l ->
            val (h, ph, fs) = specs[i]
            val f = frame("Button $l", 0f, 0f, 10f, h, row, fill = M3.primary, radius = h / 2f, layout = hug(ph = ph, pv = (h - fs * 1.2f) / 2f))
            text("Label", 0f, 0f, tr("Label", "Кнопка"), f, fs, 500, M3.onPrimary)
        }
    },
    item("m3e-square-buttons", LibCategory.EXPRESSIVE, "Square buttons", "Квадратные кнопки", "Shape morph · selected state", "Морфинг формы · выбранное") {
        val row = frame("Square buttons", 0f, 0f, 10f, 10f, layout = hug(gap = 12f, ph = 0f, pv = 0f))
        listOf(Triple(40f, 12f, 14f), Triple(56f, 16f, 16f), Triple(96f, 28f, 24f)).forEachIndexed { i, (h, r, fs) ->
            val f = frame("Square button", 0f, 0f, 10f, h, row, fill = if (i == 1) M3.secondaryContainer else M3.primary, radius = r, layout = hug(ph = h * 0.45f, pv = (h - fs * 1.2f) / 2f))
            text("Label", 0f, 0f, tr("Label", "Кнопка"), f, fs, 500, if (i == 1) M3.onSecondaryContainer else M3.onPrimary)
        }
    },
    item("m3e-toggle-buttons", LibCategory.EXPRESSIVE, "Toggle buttons", "Кнопки-переключатели", "Round when off, square when on", "Круглая — выкл., квадратная — вкл.") {
        val row = frame("Toggle buttons", 0f, 0f, 10f, 10f, layout = hug(gap = 12f, ph = 0f, pv = 0f))
        val on = frame("Toggle · on", 0f, 0f, 10f, 40f, row, fill = M3.primary, radius = 12f, layout = hug(gap = 8f, ph = 16f, pv = 10f))
        icon(Icons.Outlined.Check, 0f, 0f, on, M3.onPrimary, 18f)
        text("Label", 0f, 0f, tr("Following", "Подписка"), on, 14f, 500, M3.onPrimary)
        val off = frame("Toggle · off", 0f, 0f, 10f, 40f, row, fill = M3.surfaceContainer, radius = 20f, layout = hug(gap = 8f, ph = 16f, pv = 10f))
        icon(Icons.Outlined.Add, 0f, 0f, off, M3.onSurfaceVariant, 18f)
        text("Label", 0f, 0f, tr("Follow", "Подписаться"), off, 14f, 500, M3.onSurfaceVariant)
    },
    item("m3e-split", LibCategory.EXPRESSIVE, "Split button", "Разделённая кнопка", "Action + menu", "Действие и меню") {
        val row = frame("Split button", 0f, 0f, 10f, 10f, layout = hug(gap = 2f, ph = 0f, pv = 0f))
        val a = frame("Leading", 0f, 0f, 10f, 40f, row, fill = M3.primary, layout = hug(gap = 8f, ph = 16f, pv = 10f))
        nodes[nodes.lastIndex] = nodes.last().copy(cornerRadii = listOf(20f, 4f, 4f, 20f))
        icon(Icons.Outlined.Edit, 0f, 0f, a, M3.onPrimary, 18f)
        text("Label", 0f, 0f, tr("Edit", "Изменить"), a, 14f, 500, M3.onPrimary)
        val b = frame("Trailing", 0f, 0f, 10f, 40f, row, fill = M3.primary, layout = hug(ph = 12f, pv = 10f))
        nodes[nodes.lastIndex] = nodes.last().copy(cornerRadii = listOf(4f, 20f, 20f, 4f))
        icon(Icons.Outlined.KeyboardArrowDown, 0f, 0f, b, M3.onPrimary, 20f)
    },
    item("m3e-button-group", LibCategory.EXPRESSIVE, "Button group", "Группа кнопок", "Neighbours squeeze when pressed", "Соседи сжимаются при нажатии") {
        val row = frame("Button group", 0f, 0f, 10f, 10f, layout = hug(gap = 8f, ph = 0f, pv = 0f))
        listOf(Icons.Outlined.FormatBold to false, Icons.Outlined.FormatItalic to true, Icons.Outlined.FormatUnderlined to false).forEach { (ic, sel) ->
            val f = frame("Icon button", 0f, 0f, 10f, 48f, row, fill = if (sel) M3.primary else M3.surfaceHigh, radius = if (sel) 14f else 24f, layout = hug(ph = if (sel) 20f else 12f, pv = 12f))
            icon(ic, 0f, 0f, f, if (sel) M3.onPrimary else M3.onSurfaceVariant)
        }
    },
    item("m3e-icon-button-sizes", LibCategory.EXPRESSIVE, "Icon button sizes", "Размеры кнопок-иконок", "Narrow · default · wide", "Узкая · обычная · широкая") {
        val row = frame("Icon buttons", 0f, 0f, 10f, 10f, layout = hug(gap = 12f, ph = 0f, pv = 0f))
        listOf(Triple(32f, 4f, 20f), Triple(40f, 8f, 24f), Triple(56f, 16f, 24f), Triple(96f, 32f, 32f)).forEach { (h, ph, ic) ->
            val f = frame("Icon button", 0f, 0f, 10f, h, row, fill = M3.secondaryContainer, radius = h / 2f, layout = hug(ph = ph + (h - ic) / 4f, pv = (h - ic) / 2f))
            icon(Icons.Outlined.FavoriteBorder, 0f, 0f, f, M3.onSecondaryContainer, ic)
        }
    },
    item("m3e-fab-menu", LibCategory.EXPRESSIVE, "FAB menu", "Меню FAB", "Opens from a FAB", "Раскрывается из FAB") {
        val col = frame("FAB menu", 0f, 0f, 10f, 10f, layout = hug(LayoutDirection.VERTICAL, gap = 4f, ph = 0f, pv = 0f).copy(align = LayoutAlign.END))
        listOf(Icons.Outlined.Edit to tr("Note", "Заметка"), Icons.Outlined.Person to tr("Contact", "Контакт"), Icons.Outlined.Star to tr("Favorite", "Избранное")).forEach { (ic, l) ->
            val f = frame("Menu item", 0f, 0f, 10f, 56f, col, fill = M3.primaryContainer, radius = 28f, layout = hug(gap = 12f, ph = 24f, pv = 16f))
            icon(ic, 0f, 0f, f, M3.onPrimaryContainer)
            text("Label", 0f, 0f, l, f, 16f, 500, M3.onPrimaryContainer)
        }
        val close = frame("Close FAB", 0f, 0f, 56f, 56f, col, fill = M3.primary, radius = 28f, layout = hug(ph = 16f, pv = 16f), effects = elevation(3))
        icon(Icons.Outlined.Close, 0f, 0f, close, M3.onPrimary)
    },
    item("m3e-extended-fab-sizes", LibCategory.EXPRESSIVE, "Extended FAB sizes", "Размеры расширенной FAB", "Small · medium · large", "Малая · средняя · большая") {
        val col = frame("Extended FABs", 0f, 0f, 10f, 10f, layout = hug(LayoutDirection.VERTICAL, gap = 12f, ph = 0f, pv = 0f).copy(align = LayoutAlign.START))
        listOf(Triple(56f, 16f, 16f), Triple(80f, 20f, 22f), Triple(96f, 28f, 24f)).forEach { (h, r, fs) ->
            val f = frame("Extended FAB", 0f, 0f, 10f, h, col, fill = M3.tertiaryContainer, radius = r, layout = hug(gap = 12f, ph = h * 0.3f, pv = (h - 24f) / 2f), effects = elevation(3))
            icon(Icons.Outlined.Edit, 0f, 0f, f, M3.onTertiaryContainer, if (h > 70f) 28f else 24f)
            text("Label", 0f, 0f, tr("Compose", "Написать"), f, fs, 500, M3.onTertiaryContainer)
        }
    },
    item("m3e-floating-toolbar", LibCategory.EXPRESSIVE, "Floating toolbar", "Плавающая панель", "Tools that hover over content", "Инструменты поверх контента") {
        val row = frame("Floating toolbar", 0f, 0f, 10f, 10f, layout = hug(gap = 8f, ph = 0f, pv = 0f))
        val bar = frame("Toolbar", 0f, 0f, 10f, 64f, row, fill = M3.surfaceContainer, radius = 32f, layout = hug(gap = 4f, ph = 8f, pv = 8f), effects = elevation(3))
        listOf(Icons.Outlined.Edit, Icons.Outlined.Mic, Icons.Outlined.Share, Icons.Outlined.MoreVert).forEachIndexed { i, ic ->
            val b = frame("Icon button", 0f, 0f, 48f, 48f, bar, fill = if (i == 0) M3.secondaryContainer else null, radius = 24f, layout = hug(ph = 12f, pv = 12f))
            icon(ic, 0f, 0f, b, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
        }
        val fab = frame("FAB", 0f, 0f, 64f, 64f, row, fill = M3.primaryContainer, radius = 16f, layout = hug(ph = 20f, pv = 20f), effects = elevation(3))
        icon(Icons.Outlined.Add, 0f, 0f, fab, M3.onPrimaryContainer)
    },
    item("m3e-floating-toolbar-vibrant", LibCategory.EXPRESSIVE, "Vibrant toolbar", "Яркая панель", "Floating, in primary colours", "Плавающая, основной цвет") {
        val bar = frame("Vibrant toolbar", 0f, 0f, 10f, 64f, fill = M3.primaryContainer, radius = 32f, layout = hug(gap = 4f, ph = 8f, pv = 8f), effects = elevation(3))
        listOf(Icons.Outlined.FormatBold, Icons.Outlined.FormatItalic, Icons.Outlined.FormatUnderlined, Icons.Outlined.Edit).forEachIndexed { i, ic ->
            val b = frame("Icon button", 0f, 0f, 48f, 48f, bar, fill = if (i == 1) M3.primary else null, radius = 24f, layout = hug(ph = 12f, pv = 12f))
            icon(ic, 0f, 0f, b, if (i == 1) M3.onPrimary else M3.onPrimaryContainer)
        }
    },
    item("m3e-docked-toolbar", LibCategory.EXPRESSIVE, "Docked toolbar", "Закреплённая панель", "Full width at the bottom", "Во всю ширину снизу") {
        val f = frame("Docked toolbar", 0f, 0f, 412f, 64f, fill = M3.surfaceContainer)
        listOf(Icons.Outlined.Home, Icons.Outlined.Search, Icons.Outlined.Add, Icons.Outlined.Notifications, Icons.Outlined.Person).forEachIndexed { i, ic ->
            val cx = 412f / 5f * (i + 0.5f)
            if (i == 2) {
                val b = frame("FAB", cx - 28f, 4f, 56f, 56f, f, fill = M3.primaryContainer, radius = 16f, layout = hug(ph = 16f, pv = 16f))
                icon(ic, 0f, 0f, b, M3.onPrimaryContainer)
            } else icon(ic, cx - 12f, 20f, f, M3.onSurfaceVariant)
        }
    },
    item("m3e-navbar", LibCategory.EXPRESSIVE, "Flexible navigation bar", "Гибкая панель навигации", "Short bar, label beside icon", "Короткая, подпись рядом") {
        val f = frame("Navigation bar", 0f, 0f, 600f, 64f, fill = M3.surfaceContainer)
        val items = listOf(Icons.Outlined.Home to tr("Home", "Главная"), Icons.Outlined.Search to tr("Search", "Поиск"), Icons.Outlined.Star to tr("Saved", "Избранное"), Icons.Outlined.Person to tr("Profile", "Профиль"))
        val w = 600f / items.size
        items.forEachIndexed { i, (ic, l) ->
            val pill = frame("Item", w * i + 12f, 12f, w - 24f, 40f, f, fill = if (i == 0) M3.secondaryContainer else null, radius = 20f, layout = hug(gap = 4f, ph = 16f, pv = 8f))
            icon(ic, 0f, 0f, pill, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
            text("Label", 0f, 0f, l, pill, 12f, 500, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
        }
    },
    item("m3e-rail-expanded", LibCategory.EXPRESSIVE, "Expanded navigation rail", "Раскрытая боковая навигация", "Replaces the drawer", "Вместо выдвижного меню") {
        val f = frame("Navigation rail", 0f, 0f, 220f, 360f, fill = M3.surface)
        icon(Icons.Outlined.Menu, 28f, 24f, f, M3.onSurfaceVariant)
        val fab = frame("Extended FAB", 20f, 64f, 10f, 56f, f, fill = M3.primaryContainer, radius = 16f, layout = hug(gap = 8f, ph = 16f, pv = 16f))
        icon(Icons.Outlined.Edit, 0f, 0f, fab, M3.onPrimaryContainer)
        text("Label", 0f, 0f, tr("Compose", "Написать"), fab, 16f, 500, M3.onPrimaryContainer)
        listOf(Icons.Outlined.Home to tr("Home", "Главная"), Icons.Outlined.Star to tr("Saved", "Избранное"), Icons.Outlined.Settings to tr("Settings", "Настройки")).forEachIndexed { i, (ic, l) ->
            val row = frame("Item", 20f, 144f + i * 60f, 180f, 56f, f, fill = if (i == 0) M3.secondaryContainer else null, radius = 28f)
            icon(ic, 16f, 16f, row, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
            text("Label", 52f, 18f, l, row, 14f, 500, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
        }
    },
    item("m3e-loading", LibCategory.EXPRESSIVE, "Loading indicator", "Индикатор загрузки", "Morphing shape in a container", "Меняющаяся фигура в контейнере") {
        val row = frame("Loading indicators", 0f, 0f, 10f, 10f, layout = hug(gap = 16f, ph = 0f, pv = 0f))
        val c = frame("Contained", 0f, 0f, 48f, 48f, row, fill = M3.primaryContainer, radius = 24f, layout = hug(ph = 8f, pv = 8f))
        node(Node(newId(), NodeType.STAR, "Shape", null, 0f, 0f, 32f, 32f, sides = 10, innerRatio = 0.72f, cornerRadius = 2f, innerCorner = 1.5f, fills = listOf(Fill(M3.onPrimaryContainer))), 0f, 0f, c)
        node(Node(newId(), NodeType.STAR, "Shape", null, 0f, 0f, 38f, 38f, sides = 8, innerRatio = 0.74f, cornerRadius = 5f, innerCorner = 4f, fills = listOf(Fill(M3.primary))), 0f, 0f, row)
    },
    item("m3e-wavy-linear", LibCategory.EXPRESSIVE, "Wavy progress", "Волнистый прогресс", "Linear, with a wave", "Линейный, волной") {
        val f = frame("Wavy progress", 0f, 0f, 280f, 12f)
        val wave = Path()
        val len = 170f
        wave.moveTo(2f, 6f)
        var x = 2f
        while (x < len) {
            wave.quadraticTo(x + 5f, 1f, x + 10f, 6f)
            wave.quadraticTo(x + 15f, 11f, x + 20f, 6f)
            x += 20f
        }
        path("Active", 0f, 0f, f, wave, stroke = StrokeStyle(M3.primary, 4f, round = true))
        rect("Track", len + 8f, 4f, 280f - len - 14f, 4f, f, M3.secondaryContainer, 2f)
        dot("Stop", 274f, 4f, 4f, f, M3.primary)
    },
    item("m3e-wavy-circular", LibCategory.EXPRESSIVE, "Wavy circular progress", "Волнистый круговой", "Circular, with a wave", "Круговой, волной") {
        val f = frame("Wavy circular progress", 0f, 0f, 48f, 48f)
        val p = Path()
        val c = 24f
        val steps = 180
        for (k in 0..steps) {
            val t = k / steps.toFloat()
            val a = -kotlin.math.PI / 2 + t * 2 * kotlin.math.PI * 0.72
            val r = 19f + 1.6f * kotlin.math.sin(t * 2 * kotlin.math.PI * 7.2).toFloat()
            val px = c + r * kotlin.math.cos(a).toFloat()
            val py = c + r * kotlin.math.sin(a).toFloat()
            if (k == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        path("Active", 0f, 0f, f, p, stroke = StrokeStyle(M3.primary, 4f, round = true))
        val arc = nodes.size
        ring("Track", 5f, 5f, 38f, f, StrokeStyle(M3.secondaryContainer, 4f, dash = 26f, gap = 200f, round = true))
        nodes[arc] = nodes[arc].copy(rotation = 172f)
    },
    item("m3e-wavy-slider", LibCategory.EXPRESSIVE, "Wavy slider", "Волнистый слайдер", "Expressive active track", "Выразительный активный трек") {
        val f = frame("Wavy slider", 0f, 0f, 280f, 44f)
        val wave = Path()
        wave.moveTo(4f, 22f)
        var x = 4f
        while (x < 128f) {
            wave.quadraticTo(x + 6f, 14f, x + 12f, 22f)
            wave.quadraticTo(x + 18f, 30f, x + 24f, 22f)
            x += 24f
        }
        path("Active track", 0f, 0f, f, wave, stroke = StrokeStyle(M3.primary, 6f, round = true))
        rect("Handle", 140f, 2f, 4f, 40f, f, M3.primary, 2f)
        rect("Inactive track", 152f, 14f, 128f, 16f, f, M3.secondaryContainer, 8f)
        dot("Stop", 268f, 20f, 4f, f, M3.primary)
    },
    item("m3e-slider-inset", LibCategory.EXPRESSIVE, "Slider with icon", "Слайдер с иконкой", "Large track, inset icon", "Крупный трек, иконка внутри") {
        val f = frame("Slider", 0f, 0f, 300f, 56f)
        rect("Active track", 0f, 0f, 170f, 56f, f, M3.primary, 16f)
        nodes[nodes.lastIndex] = nodes.last().copy(cornerRadii = listOf(16f, 4f, 4f, 16f))
        icon(Icons.Outlined.Notifications, 16f, 16f, f, M3.onPrimary)
        rect("Handle", 176f, 0f, 4f, 56f, f, M3.primary, 2f)
        rect("Inactive track", 186f, 0f, 114f, 56f, f, M3.secondaryContainer, 16f)
        nodes[nodes.lastIndex] = nodes.last().copy(cornerRadii = listOf(4f, 16f, 16f, 4f))
    },
    item("m3e-carousel", LibCategory.EXPRESSIVE, "Carousel", "Карусель", "Multi-browse layout", "Несколько карточек") {
        val row = frame("Carousel", 0f, 0f, 10f, 10f, layout = hug(gap = 8f, ph = 16f, pv = 8f))
        listOf(186f to 0xFFD0BCFF, 120f to 0xFFFFD8E4, 56f to 0xFFCCE8E7).forEach { (w, c) ->
            val card = frame("Item", 0f, 0f, w, 200f, row, fill = c, radius = 28f, clip = true)
            if (w > 150f) text("Label", 16f, 164f, tr("Mountains", "Горы"), card, 16f, 500, M3.onSurface)
        }
    },
    item("m3e-segmented-list", LibCategory.EXPRESSIVE, "Segmented list", "Сегментированный список", "Grouped rows with gaps", "Группа строк с зазорами") {
        val col = frame("Segmented list", 0f, 0f, 360f, 10f, layout = AutoLayout(LayoutDirection.VERTICAL, 2f, 0f, 0f, LayoutAlign.START, true))
        val rows = listOf(Icons.Outlined.Notifications to tr("Notifications", "Уведомления"), Icons.Outlined.Lock to tr("Privacy", "Конфиденциальность"), Icons.Outlined.Info to tr("About", "О приложении"))
        rows.forEachIndexed { i, (ic, l) ->
            val r = frame(l, 0f, 0f, 360f, 72f, col, fill = M3.surfaceContainer)
            nodes[nodes.lastIndex] = nodes.last().copy(cornerRadii = listOf(if (i == 0) 24f else 6f, if (i == 0) 24f else 6f, if (i == rows.lastIndex) 24f else 6f, if (i == rows.lastIndex) 24f else 6f))
            val circle = frame("Icon", 16f, 16f, 40f, 40f, r, fill = M3.secondaryContainer, radius = 20f, layout = hug(ph = 8f, pv = 8f))
            icon(ic, 0f, 0f, circle, M3.onSecondaryContainer)
            text("Title", 72f, 24f, l, r, 16f, 500, M3.onSurface)
            icon(Icons.Outlined.KeyboardArrowDown, 320f, 24f, r, M3.onSurfaceVariant)
        }
    },
    item("m3e-search-app-bar", LibCategory.EXPRESSIVE, "Search app bar", "Панель с поиском", "Search front and centre", "Поиск в центре") {
        val f = frame("Search app bar", 0f, 0f, 412f, 72f, fill = M3.surface)
        icon(Icons.Outlined.Menu, 16f, 24f, f, M3.onSurface)
        val bar = frame("Search", 56f, 12f, 300f, 48f, f, fill = M3.surfaceHigh, radius = 24f)
        icon(Icons.Outlined.Search, 16f, 12f, bar, M3.onSurfaceVariant)
        text("Hint", 52f, 13f, tr("Search", "Поиск"), bar, 16f, 400, M3.onSurfaceVariant)
        dot("Avatar", 364f, 20f, 32f, f, M3.tertiaryContainer)
    },
    // ---------------------------------------------------------------- Pickers & menus
    item("menu", LibCategory.PICKERS, "Menu", "Меню", "List of actions", "Список действий") {
        val f = frame("Menu", 0f, 0f, 200f, 10f, fill = M3.surfaceContainer, radius = 16f, effects = elevation(2), layout = AutoLayout(LayoutDirection.VERTICAL, 0f, 0f, 8f, LayoutAlign.START, true))
        listOf(Icons.Outlined.Edit to tr("Edit", "Изменить"), Icons.Outlined.Share to tr("Share", "Поделиться"), Icons.Outlined.Close to tr("Remove", "Убрать")).forEachIndexed { i, (ic, l) ->
            val r = frame("Item", 0f, 0f, 200f, 48f, f, fill = if (i == 0) M3.secondaryContainer else null)
            icon(ic, 12f, 12f, r, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
            text("Label", 48f, 14f, l, r, 14f, 500, if (i == 0) M3.onSecondaryContainer else M3.onSurface)
        }
    },
    item("date-picker", LibCategory.PICKERS, "Date picker", "Выбор даты", "Month grid", "Сетка месяца") {
        val f = frame("Date picker", 0f, 0f, 328f, 360f, fill = M3.surfaceHigh, radius = 28f, effects = elevation(3))
        text("Label", 24f, 16f, tr("Select date", "Выберите дату"), f, 12f, 500, M3.onSurfaceVariant)
        text("Headline", 24f, 36f, tr("Mon, Aug 17", "Пн, 17 авг."), f, 28f, 400, M3.onSurface)
        rect("Divider", 0f, 84f, 328f, 1f, f, M3.outlineVariant)
        text("Month", 24f, 98f, tr("August 2026", "Август 2026"), f, 14f, 500, M3.onSurfaceVariant)
        val days = if (app.maket.ui.I18n.language == app.maket.ui.AppLanguage.RU) listOf("П", "В", "С", "Ч", "П", "С", "В") else listOf("S", "M", "T", "W", "T", "F", "S")
        days.forEachIndexed { i, d -> text("Day", 12f + i * 44f, 132f, d, f, 13f, 400, M3.onSurface, width = 40f, align = TextAlignment.CENTER) }
        for (k in 0 until 31) {
            val col = (k + 5) % 7
            val row = (k + 5) / 7
            val x = 12f + col * 44f
            val y = 160f + row * 36f
            if (k == 16) dot("Selected", x, y - 4f, 40f, f, M3.primary)
            if (k == 3) ring("Today", x, y - 4f, 40f, f, StrokeStyle(M3.primary, 1f, align = 1))
            text("Date", x, y + 6f, "${k + 1}", f, 13f, if (k == 16) 500 else 400, if (k == 16) M3.onPrimary else if (k == 3) M3.primary else M3.onSurface, width = 40f, align = TextAlignment.CENTER)
        }
    },
    item("time-picker", LibCategory.PICKERS, "Time picker", "Выбор времени", "Dial", "Циферблат") {
        val f = frame("Time picker", 0f, 0f, 328f, 420f, fill = M3.surfaceHigh, radius = 28f, effects = elevation(3))
        text("Label", 24f, 20f, tr("Select time", "Выберите время"), f, 12f, 500, M3.onSurfaceVariant)
        val h = frame("Hours", 24f, 52f, 96f, 80f, f, fill = M3.primaryContainer, radius = 8f)
        text("Value", 0f, 14f, "07", h, 48f, 400, M3.onPrimaryContainer, width = 96f, align = TextAlignment.CENTER)
        text("Colon", 124f, 64f, ":", f, 48f, 400, M3.onSurface, width = 24f, align = TextAlignment.CENTER)
        val m = frame("Minutes", 152f, 52f, 96f, 80f, f, fill = M3.surfaceHighest, radius = 8f)
        text("Value", 0f, 14f, "30", m, 48f, 400, M3.onSurface, width = 96f, align = TextAlignment.CENTER)
        val dial = frame("Dial", 40f, 156f, 248f, 248f, f, fill = M3.surfaceHighest, radius = 124f)
        for (k in 1..12) {
            val a = -kotlin.math.PI / 2 + k * kotlin.math.PI / 6
            val cx = 124f + 96f * kotlin.math.cos(a).toFloat()
            val cy = 124f + 96f * kotlin.math.sin(a).toFloat()
            if (k == 7) dot("Selector", cx - 24f, cy - 24f, 48f, dial, M3.primary)
            text("Hour", cx - 20f, cy - 10f, "$k", dial, 16f, 400, if (k == 7) M3.onPrimary else M3.onSurface, width = 40f, align = TextAlignment.CENTER)
        }
        dot("Centre", 120f, 120f, 8f, dial, M3.primary)
        val hand = Path().apply { moveTo(124f, 124f); lineTo(124f + 72f * kotlin.math.cos(-kotlin.math.PI / 2 + 7 * kotlin.math.PI / 6).toFloat(), 124f + 72f * kotlin.math.sin(-kotlin.math.PI / 2 + 7 * kotlin.math.PI / 6).toFloat()) }
        path("Hand", 0f, 0f, dial, hand, stroke = StrokeStyle(M3.primary, 2f))
    },
    item("drawer", LibCategory.PICKERS, "Navigation drawer", "Навигационное меню", "Side panel with destinations", "Боковая панель разделов") {
        val f = frame("Navigation drawer", 0f, 0f, 300f, 360f, fill = M3.surfaceLow, effects = elevation(1))
        nodes[nodes.lastIndex] = nodes.last().copy(cornerRadii = listOf(0f, 16f, 16f, 0f))
        text("Title", 28f, 24f, "Makeit", f, 14f, 500, M3.onSurfaceVariant)
        listOf(Icons.Outlined.Home to tr("Home", "Главная"), Icons.Outlined.Star to tr("Starred", "Избранное"), Icons.Outlined.Notifications to tr("Updates", "Обновления"), Icons.Outlined.Settings to tr("Settings", "Настройки")).forEachIndexed { i, (ic, l) ->
            val r = frame("Item", 12f, 60f + i * 56f, 276f, 56f, f, fill = if (i == 0) M3.secondaryContainer else null, radius = 28f)
            icon(ic, 16f, 16f, r, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
            text("Label", 56f, 18f, l, r, 14f, 500, if (i == 0) M3.onSecondaryContainer else M3.onSurfaceVariant)
        }
    },
    item("side-sheet", LibCategory.PICKERS, "Side sheet", "Боковой лист", "Extra content at the side", "Доп. содержимое сбоку") {
        val f = frame("Side sheet", 0f, 0f, 320f, 360f, fill = M3.surfaceLow, effects = elevation(1))
        nodes[nodes.lastIndex] = nodes.last().copy(cornerRadii = listOf(16f, 0f, 0f, 16f))
        text("Title", 24f, 24f, tr("Filters", "Фильтры"), f, 22f, 400, M3.onSurfaceVariant)
        icon(Icons.Outlined.Close, 280f, 26f, f, M3.onSurfaceVariant)
        listOf(tr("Price", "Цена"), tr("Rating", "Рейтинг"), tr("Distance", "Расстояние")).forEachIndexed { i, l ->
            text("Option", 24f, 84f + i * 48f, l, f, 16f, 400, M3.onSurface)
            val sw = frame("Switch", 252f, 80f + i * 48f, 52f, 32f, f, fill = if (i == 0) M3.primary else M3.surfaceHighest, radius = 16f, stroke = if (i == 0) null else StrokeStyle(M3.outline, 2f, align = 1))
            dot("Handle", if (i == 0) 24f else 8f, if (i == 0) 4f else 8f, if (i == 0) 24f else 16f, sw, if (i == 0) M3.onPrimary else M3.outline)
        }
        val b = frame("Button", 24f, 296f, 10f, 40f, f, fill = M3.primary, radius = 20f, layout = hug(ph = 24f, pv = 10f))
        text("Label", 0f, 0f, tr("Apply", "Применить"), b, 14f, 500, M3.onPrimary)
    },
    item("tf-error", LibCategory.INPUTS, "Text field with error", "Поле с ошибкой", "Supporting text in red", "Подсказка красным") {
        val f = frame("Text field · error", 0f, 0f, 280f, 84f)
        rect("Outline", 0f, 8f, 280f, 56f, f, 0x00FFFFFFL, 4f, StrokeStyle(M3.error, 2f, align = 1))
        rect("Label background", 12f, 0f, 76f, 16f, f, M3.surface)
        text("Label", 16f, 0f, tr("Password", "Пароль"), f, 12f, 400, M3.error)
        text("Value", 16f, 26f, "••••••", f, 16f, 400, M3.onSurface)
        icon(Icons.Outlined.Info, 244f, 24f, f, M3.error)
        text("Supporting", 16f, 68f, tr("At least 8 characters", "Минимум 8 символов"), f, 12f, 400, M3.error)
    },
)
