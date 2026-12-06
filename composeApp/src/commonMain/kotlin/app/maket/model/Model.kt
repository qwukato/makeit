package app.maket.model

import app.maket.ui.tr
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
enum class NodeType { FRAME, GROUP, RECT, ELLIPSE, POLYGON, STAR, LINE, TEXT, PATH, IMAGE }

@Serializable
enum class LayoutDirection { NONE, HORIZONTAL, VERTICAL }

@Serializable
enum class LayoutAlign { START, CENTER, END }

@Serializable
enum class TextAlignment { LEFT, CENTER, RIGHT }

@Serializable
enum class FontKind { SANS, SERIF, MONO, CURSIVE, ROBOTO }

@Serializable
enum class FillType { SOLID, LINEAR, RADIAL, ANGULAR }

@Serializable
data class GradientStop(val pos: Float, val color: Long)

/** ARGB color packed into a Long so it serializes cleanly. Gradients use [stops] and [angle] (degrees, 90 = top → bottom). */
@Serializable
data class Fill(
    val color: Long = 0xFFD9D9D9,
    val visible: Boolean = true,
    val type: FillType = FillType.SOLID,
    val stops: List<GradientStop> = emptyList(),
    val angle: Float = 90f,
    /** Gradient handles in the layer's box, normalised 0..1 (start/center and end/edge). Null = derived from [angle]. */
    val from: Pt? = null,
    val to: Pt? = null,
)

@Serializable
enum class ImageScale { FILL, FIT, STRETCH, CROP }

@Serializable
data class StrokeStyle(
    val color: Long = 0xFF1D1B20,
    val width: Float = 1f,
    val visible: Boolean = true,
    /** 0 = center, 1 = inside, 2 = outside. */
    val align: Int = 0,
    /** Dash and gap lengths; 0 = solid line. */
    val dash: Float = 0f,
    val gap: Float = 0f,
    /** Round ends and joins (legacy; [join] / [cap] win when set). */
    val round: Boolean = false,
    /** Gradient paint for the stroke; null or SOLID = [color]. */
    val paint: Fill? = null,
    /** -1 = from [round]; 0 miter, 1 round, 2 bevel. */
    val join: Int = -1,
    /** -1 = from [round]; 0 none, 1 round, 2 square. */
    val cap: Int = -1,
)

@Serializable
enum class EffectType { DROP_SHADOW, INNER_SHADOW, LAYER_BLUR, BACKGROUND_BLUR, NOISE }

/** One entry of a layer's effect stack (Figma-style). Blur-only types use [blur] as the radius. */
@Serializable
data class Effect(
    val type: EffectType = EffectType.DROP_SHADOW,
    val visible: Boolean = true,
    val color: Long = 0x40000000,
    val x: Float = 0f,
    val y: Float = 4f,
    val blur: Float = 12f,
    val spread: Float = 0f,
    /** Noise: grain size in px and how much of the area is covered (0..1). */
    val size: Float = 1f,
    val density: Float = 0.5f,
    /** Which ready-made look added this effect, so looks can be stacked and taken off one by one. */
    val preset: String? = null,
)

@Serializable
enum class LayerBlend {
    NORMAL, DARKEN, MULTIPLY, COLOR_BURN, LIGHTEN, SCREEN, COLOR_DODGE, OVERLAY,
    SOFT_LIGHT, HARD_LIGHT, DIFFERENCE, EXCLUSION, HUE, SATURATION, COLOR, LUMINOSITY,
}

/** A selection saved to the file's own component library (coordinates relative to its top-left). */
@Serializable
data class SavedComponent(
    val id: String,
    val name: String,
    val nodes: List<Node>,
    val w: Float,
    val h: Float,
)

@Serializable
data class Shadow(
    val color: Long = 0x40000000,
    val x: Float = 0f,
    val y: Float = 4f,
    val blur: Float = 12f,
    val visible: Boolean = true,
)

@Serializable
data class AutoLayout(
    val direction: LayoutDirection = LayoutDirection.VERTICAL,
    val gap: Float = 8f,
    val paddingH: Float = 16f,
    val paddingV: Float = 16f,
    val align: LayoutAlign = LayoutAlign.START,
    val hug: Boolean = true,
)

@Serializable
data class Pt(
    val x: Float,
    val y: Float,
    /** Bezier handles, relative to the point: incoming (ix, iy) and outgoing (ox, oy). */
    val ix: Float = 0f,
    val iy: Float = 0f,
    val ox: Float = 0f,
    val oy: Float = 0f,
    /** 0 = corner, 1 = mirrored smooth, 2 = independent handles. */
    val m: Int = 0,
    /** Corner radius for this point; negative = use the layer's radius. */
    val r: Float = -1f,
) {
    val hasHandles: Boolean get() = ix != 0f || iy != 0f || ox != 0f || oy != 0f
    fun scaled(sx: Float, sy: Float) = copy(x = x * sx, y = y * sy, ix = ix * sx, iy = iy * sy, ox = ox * sx, oy = oy * sy)
    fun moved(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
}

/** Vector path segment in local coordinates. k: 0 move, 1 line, 2 quad (c, end), 3 cubic (c1, c2, end), 4 close. */
@Serializable
data class Seg(val k: Int, val p: List<Float> = emptyList())

enum class BoolOp { UNION, SUBTRACT, INTERSECT, EXCLUDE }

@Serializable
data class Node(
    val id: String,
    val type: NodeType,
    val name: String,
    val parentId: String? = null,
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 100f,
    val h: Float = 100f,
    val rotation: Float = 0f,
    /** Mirrored content for layers whose geometry can't be mirrored in data (text, images). */
    val flipX: Boolean = false,
    val flipY: Boolean = false,
    val opacity: Float = 1f,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val fills: List<Fill> = emptyList(),
    val strokes: List<StrokeStyle> = emptyList(),
    val cornerRadius: Float = 0f,
    /** Per-corner radii (rectangles: TL, TR, BR, BL; other shapes: by vertex). Negative / missing = [cornerRadius]. */
    val cornerRadii: List<Float> = emptyList(),
    /** Stars: radius of the inner (valley) corners; negative = same as [cornerRadius]. */
    val innerCorner: Float = -1f,
    /** Library component this frame was made from (enables Properties → Component). */
    val libKey: String? = null,
    /** Settings of a configurable library component. */
    val libProps: Map<String, String> = emptyMap(),
    /** Masks the layers above it in the same parent (Figma "Use as mask"). */
    val isMask: Boolean = false,
    val clip: Boolean = true,
    // Text
    val text: String = "",
    val fontSize: Float = 16f,
    val fontWeight: Int = 400,
    val italic: Boolean = false,
    val font: FontKind = FontKind.SANS,
    /** A family added by the user (file or Google Fonts); overrides [font] when available. */
    val fontFamily: String? = null,
    val textAlign: TextAlignment = TextAlignment.LEFT,
    val letterSpacing: Float = 0f,
    /** Bit flags: 1 = underline, 2 = strikethrough. */
    val textDecoration: Int = 0,
    /** 0 = as typed, 1 = UPPERCASE, 2 = lowercase, 3 = Title Case. */
    val textCase: Int = 0,
    val lineHeight: Float = 0f, // 0 = auto
    val autoWidth: Boolean = true,
    // Vector
    val points: List<Pt> = emptyList(), // local coordinates (0..w, 0..h)
    val closed: Boolean = false,
    val smooth: Boolean = false,
    val arrowEnd: Boolean = false,
    val arrowStart: Boolean = false,
    val segs: List<Seg> = emptyList(), // boolean results / complex vectors
    val evenOdd: Boolean = false,
    // Polygon / star
    val sides: Int = 5,
    val innerRatio: Float = 0.45f,
    // Image
    val imageId: String? = null,
    val imageScale: ImageScale = ImageScale.FILL,
    // CROP mode: image rectangle in local coordinates; resizing the layer only changes the visible window
    val imgX: Float = 0f,
    val imgY: Float = 0f,
    val imgW: Float = 0f,
    val imgH: Float = 0f,
    // Image adjustments, -100..100
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    // Effects
    val shadow: Shadow? = null, // legacy single shadow, see allEffects()
    val effects: List<Effect> = emptyList(),
    val blend: LayerBlend = LayerBlend.NORMAL,
    // Auto layout (frames)
    val layout: AutoLayout? = null,
) {
    val isContainer: Boolean get() = type == NodeType.FRAME || type == NodeType.GROUP
}

@Serializable
data class Page(
    val id: String,
    val name: String,
    val nodes: List<Node> = emptyList(),
    val background: Long = 0L, // 0 = automatic (follows app theme)
)

@Serializable
data class Document(
    val id: String,
    val name: String,
    val pages: List<Page>,
    val images: Map<String, String> = emptyMap(), // id -> base64 encoded image
    val components: List<SavedComponent> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val version: Int = 1,
)

@Serializable
data class DocumentMeta(
    val id: String,
    val name: String,
    val updatedAt: Long,
)

fun newId(): String {
    val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
    return buildString { repeat(12) { append(chars[Random.nextInt(chars.length)]) } }
}

fun NodeType.displayName(): String = when (this) {
    NodeType.FRAME -> tr("Frame", "Фрейм")
    NodeType.GROUP -> tr("Group", "Группа")
    NodeType.RECT -> tr("Rectangle", "Прямоугольник")
    NodeType.ELLIPSE -> tr("Ellipse", "Эллипс")
    NodeType.POLYGON -> tr("Polygon", "Многоугольник")
    NodeType.STAR -> tr("Star", "Звезда")
    NodeType.LINE -> tr("Line", "Линия")
    NodeType.TEXT -> tr("Text", "Текст")
    NodeType.PATH -> tr("Vector", "Вектор")
    NodeType.IMAGE -> tr("Image", "Изображение")
}

enum class PresetGroup { PHONE, TABLET, DESKTOP, OTHER }

fun PresetGroup.title(): String = when (this) {
    PresetGroup.PHONE -> tr("Phone", "Телефон")
    PresetGroup.TABLET -> tr("Tablet", "Планшет")
    PresetGroup.DESKTOP -> tr("Desktop", "Компьютер")
    PresetGroup.OTHER -> tr("Other", "Другое")
}

data class FramePreset(val name: String, val w: Float, val h: Float, val group: PresetGroup)

val FramePresets = listOf(
    FramePreset("Android Compact", 412f, 917f, PresetGroup.PHONE),
    FramePreset("Android Small", 360f, 800f, PresetGroup.PHONE),
    FramePreset("iPhone 16", 393f, 852f, PresetGroup.PHONE),
    FramePreset("iPhone 16 Pro Max", 440f, 956f, PresetGroup.PHONE),
    FramePreset("Android Tablet", 800f, 1280f, PresetGroup.TABLET),
    FramePreset("iPad Pro 11\"", 834f, 1194f, PresetGroup.TABLET),
    FramePreset("Desktop", 1440f, 1024f, PresetGroup.DESKTOP),
    FramePreset("MacBook Air", 1280f, 832f, PresetGroup.DESKTOP),
    FramePreset("Slide 16:9", 1920f, 1080f, PresetGroup.OTHER),
    FramePreset("Post 1:1", 1080f, 1080f, PresetGroup.OTHER),
    FramePreset("Story 9:16", 1080f, 1920f, PresetGroup.OTHER),
    FramePreset("A4", 595f, 842f, PresetGroup.OTHER),
)

enum class TemplateKind { BLANK, PHONE, TABLET, DESKTOP, SLIDES, POST }

/** Templates offered when a new design is created. */
data class DocTemplate(val kind: TemplateKind, val preset: FramePreset?) {
    val title: String
        get() = when (kind) {
            TemplateKind.BLANK -> tr("Blank canvas", "Пустой холст")
            TemplateKind.PHONE -> tr("Phone", "Телефон")
            TemplateKind.TABLET -> tr("Tablet", "Планшет")
            TemplateKind.DESKTOP -> tr("Desktop", "Компьютер")
            TemplateKind.SLIDES -> tr("Presentation", "Презентация")
            TemplateKind.POST -> tr("Social post", "Пост")
        }
    val subtitle: String
        get() = preset?.let { "${it.w.toInt()} × ${it.h.toInt()}" } ?: tr("Infinite", "Бесконечный")
}

val DocTemplates = listOf(
    DocTemplate(TemplateKind.BLANK, null),
    DocTemplate(TemplateKind.PHONE, FramePresets[0]),
    DocTemplate(TemplateKind.TABLET, FramePresets[4]),
    DocTemplate(TemplateKind.DESKTOP, FramePresets[6]),
    DocTemplate(TemplateKind.SLIDES, FramePresets[8]),
    DocTemplate(TemplateKind.POST, FramePresets[9]),
)

fun createDocument(name: String, template: DocTemplate?, now: Long): Document {
    val nodes = mutableListOf<Node>()
    val preset = template?.preset
    if (preset != null) {
        nodes += Node(
            id = newId(),
            type = NodeType.FRAME,
            name = preset.name,
            x = 0f, y = 0f, w = preset.w, h = preset.h,
            fills = listOf(Fill(0xFFFFFFFF)),
        )
    }
    return Document(
        id = newId(),
        name = name,
        pages = listOf(Page(id = newId(), name = tr("Page 1", "Страница 1"), nodes = nodes)),
        createdAt = now,
        updatedAt = now,
    )
}


/** The effect stack, including a shadow saved by older versions. */
fun Node.allEffects(): List<Effect> {
    val s = shadow
    return if (s != null && effects.isEmpty()) listOf(Effect(EffectType.DROP_SHADOW, s.visible, s.color, s.x, s.y, s.blur)) else effects
}
