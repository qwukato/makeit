package app.maket.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import app.maket.model.Fill
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.newId
import app.maket.ui.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Material 3 Expressive shape set. Star-like shapes are real stars (corner count, depth and both
 * roundings stay editable in Properties → Shape); the rest are vectors that can still be rounded anywhere.
 */
class ExpressiveShape(val key: String, val title: () -> String, val build: (size: Float) -> Node)

private const val FILL = M3.primary

private fun star(name: String, n: Int, inner: Float, outerR: Float, innerR: Float, w: Float = 1f, h: Float = 1f) = { size: Float ->
    Node(
        newId(), NodeType.STAR, name, null, 0f, 0f, size * w, size * h,
        sides = n, innerRatio = inner, cornerRadius = outerR * size, innerCorner = innerR * size,
        fills = listOf(Fill(FILL)),
    )
}

private fun polygon(name: String, n: Int, r: Float, w: Float = 1f, h: Float = 1f, rot: Float = 0f) = { size: Float ->
    Node(
        newId(), NodeType.POLYGON, name, null, 0f, 0f, size * w, size * h,
        sides = n, cornerRadius = r * size, rotation = rot, fills = listOf(Fill(FILL)),
    )
}

/** Vector shape from a path drawn in a 0..1 box. */
private fun vector(name: String, radius: Float = 0f, w: Float = 1f, h: Float = 1f, draw: Path.() -> Unit) = { size: Float ->
    val unit = Path().apply(draw)
    val sx = size * w
    val sy = size * h
    val m = androidx.compose.ui.graphics.Matrix().apply { scale(sx, sy) }
    unit.transform(m)
    val b = unit.getBounds()
    Node(
        newId(), NodeType.PATH, name, null, 0f, 0f, b.width, b.height,
        segs = unit.toSegs(Offset(b.left, b.top)), closed = true, cornerRadius = radius * size,
        fills = listOf(Fill(FILL)),
    )
}

private fun Path.poly(vararg pts: Float) {
    moveTo(pts[0], pts[1])
    var i = 2
    while (i < pts.size) { lineTo(pts[i], pts[i + 1]); i += 2 }
    close()
}

private fun union(a: Path, b: Path) = Path().also { it.op(a, b, PathOperation.Union) }

val ExpressiveShapes: List<ExpressiveShape> = listOf(
    ExpressiveShape("circle", { tr("Circle", "Круг") }) { s -> Node(newId(), NodeType.ELLIPSE, "Circle", null, 0f, 0f, s, s, fills = listOf(Fill(FILL))) },
    ExpressiveShape("square", { tr("Square", "Квадрат") }) { s -> Node(newId(), NodeType.RECT, "Square", null, 0f, 0f, s, s, cornerRadius = s * 0.3f, fills = listOf(Fill(FILL))) },
    ExpressiveShape("slanted", { tr("Slanted", "Наклонный") }, vector("Slanted", 0.16f) { poly(0.12f, 0.06f, 1f, 0.12f, 0.88f, 0.94f, 0f, 0.88f) }),
    ExpressiveShape("arch", { tr("Arch", "Арка") }, vector("Arch", 0.12f) {
        moveTo(0f, 1f); lineTo(0f, 0.5f)
        arcTo(Rect(0f, 0f, 1f, 1f), 180f, 180f, false)
        lineTo(1f, 1f); close()
    }),
    ExpressiveShape("fan", { tr("Fan", "Веер") }, vector("Fan", 0.1f) {
        moveTo(0f, 1f); lineTo(0f, 0f)
        arcTo(Rect(-1f, 0f, 1f, 2f), 270f, 90f, false)
        close()
    }),
    ExpressiveShape("arrow", { tr("Arrow", "Стрелка") }, vector("Arrow", 0.1f) { poly(0.5f, 0.04f, 0.96f, 0.92f, 0.5f, 0.72f, 0.04f, 0.92f) }),
    ExpressiveShape("semicircle", { tr("Semicircle", "Полукруг") }, vector("Semicircle", 0.08f, h = 0.5f) {
        moveTo(0f, 1f); arcTo(Rect(0f, 0f, 1f, 2f), 180f, 180f, false); close()
    }),
    ExpressiveShape("oval", { tr("Oval", "Овал") }) { s -> Node(newId(), NodeType.ELLIPSE, "Oval", null, 0f, 0f, s, s * 0.64f, rotation = -45f, fills = listOf(Fill(FILL))) },
    ExpressiveShape("pill", { tr("Pill", "Пилюля") }) { s -> Node(newId(), NodeType.RECT, "Pill", null, 0f, 0f, s, s * 0.5f, cornerRadius = s * 0.25f, rotation = -45f, fills = listOf(Fill(FILL))) },
    ExpressiveShape("triangle", { tr("Triangle", "Треугольник") }, polygon("Triangle", 3, 0.12f)),
    ExpressiveShape("diamond", { tr("Diamond", "Ромб") }, polygon("Diamond", 4, 0.1f, w = 0.84f)),
    ExpressiveShape("clamshell", { tr("Clam shell", "Ракушка") }, polygon("Clam shell", 6, 0.12f, h = 0.86f, rot = 30f)),
    ExpressiveShape("pentagon", { tr("Pentagon", "Пятиугольник") }, polygon("Pentagon", 5, 0.12f)),
    ExpressiveShape("gem", { tr("Gem", "Кристалл") }, polygon("Gem", 6, 0.1f, w = 0.86f)),
    ExpressiveShape("very-sunny", { tr("Very sunny", "Яркое солнце") }, star("Very sunny", 8, 0.78f, 0.04f, 0.02f)),
    ExpressiveShape("sunny", { tr("Sunny", "Солнце") }, star("Sunny", 8, 0.84f, 0.08f, 0.04f)),
    ExpressiveShape("cookie-4", { tr("4-sided cookie", "Печенье 4") }, star("4-sided cookie", 4, 0.72f, 0.2f, 0.16f)),
    ExpressiveShape("cookie-6", { tr("6-sided cookie", "Печенье 6") }, star("6-sided cookie", 6, 0.8f, 0.14f, 0.12f)),
    ExpressiveShape("cookie-7", { tr("7-sided cookie", "Печенье 7") }, star("7-sided cookie", 7, 0.82f, 0.12f, 0.1f)),
    ExpressiveShape("cookie-9", { tr("9-sided cookie", "Печенье 9") }, star("9-sided cookie", 9, 0.86f, 0.1f, 0.08f)),
    ExpressiveShape("cookie-12", { tr("12-sided cookie", "Печенье 12") }, star("12-sided cookie", 12, 0.88f, 0.07f, 0.06f)),
    ExpressiveShape("ghostish", { tr("Ghost-ish", "Призрак") }, vector("Ghost-ish", 0.04f) {
        moveTo(0f, 0.5f)
        arcTo(Rect(0f, 0f, 1f, 1f), 180f, 180f, false)
        lineTo(1f, 1f)
        quadraticTo(0.833f, 0.86f, 0.667f, 1f)
        quadraticTo(0.5f, 0.86f, 0.333f, 1f)
        quadraticTo(0.167f, 0.86f, 0f, 1f)
        close()
    }),
    ExpressiveShape("clover-4", { tr("4-leaf clover", "Клевер 4") }, star("4-leaf clover", 4, 0.42f, 0.5f, 0.06f)),
    ExpressiveShape("clover-8", { tr("8-leaf clover", "Клевер 8") }, star("8-leaf clover", 8, 0.62f, 0.3f, 0.04f)),
    ExpressiveShape("burst", { tr("Burst", "Взрыв") }, star("Burst", 12, 0.72f, 0.01f, 0.01f)),
    ExpressiveShape("soft-burst", { tr("Soft burst", "Мягкий взрыв") }, star("Soft burst", 10, 0.72f, 0.06f, 0.05f)),
    ExpressiveShape("boom", { tr("Boom", "Бум") }, star("Boom", 15, 0.55f, 0.01f, 0.01f)),
    ExpressiveShape("soft-boom", { tr("Soft boom", "Мягкий бум") }, star("Soft boom", 15, 0.6f, 0.04f, 0.03f)),
    ExpressiveShape("flower", { tr("Flower", "Цветок") }, star("Flower", 8, 0.7f, 0.22f, 0.02f)),
    ExpressiveShape("puffy", { tr("Puffy", "Облачко") }, star("Puffy", 12, 0.88f, 0.2f, 0f, h = 0.82f)),
    ExpressiveShape("puffy-diamond", { tr("Puffy diamond", "Пышный ромб") }, star("Puffy diamond", 4, 0.56f, 0.06f, 0.2f)),
    ExpressiveShape("pixel-circle", { tr("Pixel circle", "Пиксельный круг") }, vector("Pixel circle") {
        val n = 10
        val half = (0 until n).map { i ->
            val yc = (i + 0.5f) / n - 0.5f
            val w = kotlin.math.sqrt((0.25f - yc * yc).coerceAtLeast(0f))
            kotlin.math.ceil(w * n - 0.25f) / n
        }
        moveTo(0.5f - half[0], 0f)
        lineTo(0.5f + half[0], 0f)
        for (i in 0 until n) {
            lineTo(0.5f + half[i], (i + 1f) / n)
            if (i < n - 1) lineTo(0.5f + half[i + 1], (i + 1f) / n)
        }
        lineTo(0.5f - half[n - 1], 1f)
        for (i in n - 1 downTo 0) {
            lineTo(0.5f - half[i], i.toFloat() / n)
            if (i > 0) lineTo(0.5f - half[i - 1], i.toFloat() / n)
        }
        close()
    }),
    ExpressiveShape("pixel-triangle", { tr("Pixel triangle", "Пиксельный треугольник") }, vector("Pixel triangle") {
        val n = 6
        val h = (0 until n).map { (it + 1) * 0.5f / n }
        moveTo(0.5f - h[0], 0f)
        lineTo(0.5f + h[0], 0f)
        for (k in 0 until n) {
            lineTo(0.5f + h[k], (k + 1f) / n)
            if (k < n - 1) lineTo(0.5f + h[k + 1], (k + 1f) / n)
        }
        lineTo(0.5f - h[n - 1], 1f)
        for (k in n - 1 downTo 0) {
            lineTo(0.5f - h[k], k.toFloat() / n)
            if (k > 0) lineTo(0.5f - h[k - 1], k.toFloat() / n)
        }
        close()
    }),
    ExpressiveShape("bun", { tr("Bun", "Булочка") }) { s ->
        val top = Path().apply { addOval(Rect(0f, 0f, 1f, 0.62f)) }
        val bottom = Path().apply { addOval(Rect(0f, 0.38f, 1f, 1f)) }
        vector("Bun") { addPath(union(top, bottom)) }(s)
    },
    ExpressiveShape("heart", { tr("Heart", "Сердце") }, vector("Heart") {
        moveTo(0.5f, 0.96f)
        cubicTo(0.18f, 0.74f, 0f, 0.54f, 0f, 0.32f)
        cubicTo(0f, 0.14f, 0.13f, 0.02f, 0.28f, 0.02f)
        cubicTo(0.38f, 0.02f, 0.46f, 0.07f, 0.5f, 0.15f)
        cubicTo(0.54f, 0.07f, 0.62f, 0.02f, 0.72f, 0.02f)
        cubicTo(0.87f, 0.02f, 1f, 0.14f, 1f, 0.32f)
        cubicTo(1f, 0.54f, 0.82f, 0.74f, 0.5f, 0.96f)
        close()
    }),
)

/** Helper used by previews: unit-size star polygon points (for nothing else). */
@Suppress("unused")
private fun ring(n: Int, r: Float) = (0 until n).map { i -> val a = -PI / 2 + 2 * PI * i / n; Offset((0.5 + r * cos(a)).toFloat(), (0.5 + r * sin(a)).toFloat()) }
