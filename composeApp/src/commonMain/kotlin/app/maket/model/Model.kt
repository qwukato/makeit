package app.maket.model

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
enum class FontKind { SANS, SERIF, MONO, CURSIVE }

/** ARGB color packed into a Long so it serializes cleanly. */
@Serializable
data class Fill(
    val color: Long = 0xFFD9D9D9,
    val visible: Boolean = true,
)

@Serializable
data class StrokeStyle(
    val color: Long = 0xFF1D1B20,
    val width: Float = 1f,
    val visible: Boolean = true,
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
data class Pt(val x: Float, val y: Float)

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
    val opacity: Float = 1f,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val fills: List<Fill> = emptyList(),
    val strokes: List<StrokeStyle> = emptyList(),
    val cornerRadius: Float = 0f,
    val clip: Boolean = true,
    // Text
    val text: String = "",
    val fontSize: Float = 16f,
    val fontWeight: Int = 400,
    val italic: Boolean = false,
    val font: FontKind = FontKind.SANS,
    val textAlign: TextAlignment = TextAlignment.LEFT,
    val letterSpacing: Float = 0f,
    val lineHeight: Float = 0f, // 0 = auto
    val autoWidth: Boolean = true,
    // Vector
    val points: List<Pt> = emptyList(), // local coordinates (0..w, 0..h)
    val closed: Boolean = false,
    val smooth: Boolean = false,
    val arrowEnd: Boolean = false,
    // Polygon / star
    val sides: Int = 5,
    val innerRatio: Float = 0.45f,
    // Image
    val imageId: String? = null,
    // Effects
    val shadow: Shadow? = null,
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
    NodeType.FRAME -> "Фрейм"
    NodeType.GROUP -> "Группа"
    NodeType.RECT -> "Прямоугольник"
    NodeType.ELLIPSE -> "Эллипс"
    NodeType.POLYGON -> "Многоугольник"
    NodeType.STAR -> "Звезда"
    NodeType.LINE -> "Линия"
    NodeType.TEXT -> "Текст"
    NodeType.PATH -> "Вектор"
    NodeType.IMAGE -> "Изображение"
}

data class FramePreset(val name: String, val w: Float, val h: Float, val group: String)

val FramePresets = listOf(
    FramePreset("Android Compact", 412f, 917f, "Телефон"),
    FramePreset("Android Small", 360f, 800f, "Телефон"),
    FramePreset("iPhone 16", 393f, 852f, "Телефон"),
    FramePreset("iPhone 16 Pro Max", 440f, 956f, "Телефон"),
    FramePreset("Android Tablet", 800f, 1280f, "Планшет"),
    FramePreset("iPad Pro 11", 834f, 1194f, "Планшет"),
    FramePreset("Desktop", 1440f, 1024f, "Компьютер"),
    FramePreset("MacBook Air", 1280f, 832f, "Компьютер"),
    FramePreset("Презентация 16:9", 1920f, 1080f, "Другое"),
    FramePreset("Пост 1:1", 1080f, 1080f, "Другое"),
    FramePreset("Сторис 9:16", 1080f, 1920f, "Другое"),
    FramePreset("A4", 595f, 842f, "Другое"),
)

/** Templates offered when a new design is created. */
data class DocTemplate(val title: String, val subtitle: String, val preset: FramePreset?)

val DocTemplates = listOf(
    DocTemplate("Пустой холст", "Без фрейма", null),
    DocTemplate("Телефон", "412 × 917", FramePresets[0]),
    DocTemplate("Планшет", "800 × 1280", FramePresets[4]),
    DocTemplate("Компьютер", "1440 × 1024", FramePresets[6]),
    DocTemplate("Презентация", "1920 × 1080", FramePresets[8]),
    DocTemplate("Пост", "1080 × 1080", FramePresets[9]),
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
        pages = listOf(Page(id = newId(), name = "Страница 1", nodes = nodes)),
        createdAt = now,
        updatedAt = now,
    )
}
