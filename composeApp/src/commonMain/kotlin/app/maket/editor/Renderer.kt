package app.maket.editor

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import app.maket.model.FontKind
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.TextAlignment
import app.maket.model.center
import app.maket.model.normalized
import app.maket.platform.appFontFamily
import app.maket.platform.applyBlur
import app.maket.platform.drawNativeShadow
import kotlin.io.encoding.Base64
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

fun Long.toColor(): Color = Color(this.toInt())

fun Color.toArgbLong(): Long {
    val a = (alpha * 255).roundToInt()
    val r = (red * 255).roundToInt()
    val g = (green * 255).roundToInt()
    val b = (blue * 255).roundToInt()
    return ((a.toLong() and 0xFF) shl 24) or ((r.toLong() and 0xFF) shl 16) or ((g.toLong() and 0xFF) shl 8) or (b.toLong() and 0xFF)
}

val UnitDensity = Density(1f, 1f)

fun FontKind.family(): FontFamily = when (this) {
    FontKind.SANS -> appFontFamily()
    FontKind.SERIF -> FontFamily.Serif
    FontKind.MONO -> FontFamily.Monospace
    FontKind.CURSIVE -> FontFamily.Cursive
    FontKind.ROBOTO -> FontFamily.SansSerif
}

fun Node.textColor(): Color = fills.firstOrNull { it.visible }?.color?.toColor() ?: Color.Transparent

fun Node.textStyle(scale: Float = 1f): TextStyle = TextStyle(
    color = textColor(),
    fontSize = (fontSize * scale).sp,
    fontWeight = FontWeight(fontWeight.coerceIn(100, 900)),
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    fontFamily = font.family(),
    letterSpacing = (letterSpacing * scale).sp,
    lineHeight = if (lineHeight > 0f) (lineHeight * scale).sp else TextUnit.Unspecified,
    textAlign = when (textAlign) {
        TextAlignment.LEFT -> TextAlign.Left
        TextAlignment.CENTER -> TextAlign.Center
        TextAlignment.RIGHT -> TextAlign.Right
    },
)

fun TextMeasurer.layoutNode(node: Node, maxWidthOverride: Float? = null): TextLayoutResult {
    // Fixed width boxes must lay out at exactly that width, otherwise centre/right alignment is lost
    val constraints = if (node.autoWidth && maxWidthOverride == null) Constraints()
    else Constraints.fixedWidth(max(1, ceil(maxWidthOverride ?: node.w).toInt()))
    return measure(
        text = node.text.ifEmpty { " " },
        style = node.textStyle(),
        constraints = constraints,
        density = UnitDensity,
    )
}

/** Image cache keyed by image id. Decoding happens once per document image. */
class ImageCache {
    private val cache = HashMap<String, ImageBitmap?>()
    fun get(id: String?, images: Map<String, String>): ImageBitmap? {
        if (id == null) return null
        if (cache.containsKey(id)) return cache[id]
        val data = images[id] ?: return null
        val bmp = try {
            app.maket.platform.decodeImage(Base64.Default.decode(data))
        } catch (e: Throwable) {
            null
        }
        cache[id] = bmp
        return bmp
    }
}

class RenderEnv(
    val measurer: TextMeasurer,
    val images: Map<String, String>,
    val imageCache: ImageCache,
    val hiddenTextId: String? = null,
)

/** Outline path of a node in world coordinates (rotation not applied). */
fun Node.outline(dx: Float = 0f, dy: Float = 0f): Path {
    val p = Path()
    val l = x + dx
    val t = y + dy
    when (type) {
        NodeType.ELLIPSE -> p.addOval(Rect(l, t, l + w, t + h))
        NodeType.POLYGON, NodeType.STAR -> {
            val n = sides.coerceIn(3, 60)
            val cx = l + w / 2f
            val cy = t + h / 2f
            val count = if (type == NodeType.STAR) n * 2 else n
            for (i in 0 until count) {
                val ang = -PI / 2 + 2 * PI * i / count
                val k = if (type == NodeType.STAR && i % 2 == 1) innerRatio.coerceIn(0.05f, 1f) else 1f
                val px = cx + (w / 2f) * k * cos(ang).toFloat()
                val py = cy + (h / 2f) * k * sin(ang).toFloat()
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            p.close()
        }
        NodeType.PATH, NodeType.LINE -> if (segs.isNotEmpty()) {
            for (s in segs) {
                val q = s.p
                when (s.k) {
                    0 -> p.moveTo(l + q[0], t + q[1])
                    1 -> p.lineTo(l + q[0], t + q[1])
                    2 -> p.quadraticTo(l + q[0], t + q[1], l + q[2], t + q[3])
                    3 -> p.cubicTo(l + q[0], t + q[1], l + q[2], t + q[3], l + q[4], t + q[5])
                    else -> p.close()
                }
            }
            if (evenOdd) p.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
        } else {
            if (points.isNotEmpty()) {
                val pts = points.map { Offset(l + it.x, t + it.y) }
                p.moveTo(pts[0].x, pts[0].y)
                if (smooth && pts.size > 2) {
                    for (i in 1 until pts.size - 1) {
                        val mid = Offset((pts[i].x + pts[i + 1].x) / 2f, (pts[i].y + pts[i + 1].y) / 2f)
                        p.quadraticTo(pts[i].x, pts[i].y, mid.x, mid.y)
                    }
                    p.lineTo(pts.last().x, pts.last().y)
                } else {
                    for (i in 1 until pts.size) p.lineTo(pts[i].x, pts[i].y)
                }
                if (closed) p.close()
            }
        }
        else -> {
            val r = min(cornerRadius, min(w, h) / 2f).coerceAtLeast(0f)
            p.addRoundRect(RoundRect(l, t, l + w, t + h, CornerRadius(r, r)))
        }
    }
    return p
}

fun DrawScope.drawShadow(node: Node, alpha: Float) {
    val s = node.shadow ?: return
    if (!s.visible) return
    val color = s.color.toColor()
    var blurred = false
    drawIntoCanvas { canvas ->
        blurred = drawNativeShadow(canvas, node.outline(), color.copy(alpha = color.alpha * alpha), s.blur, s.x, s.y)
    }
    if (blurred) return
    val path = node.outline(s.x, s.y)
    drawIntoCanvas { canvas ->
        val paint = Paint()
        paint.color = color
        paint.alpha = paint.alpha * alpha
        blurred = applyBlur(paint, s.blur)
        if (blurred) canvas.drawPath(path, paint)
    }
    if (!blurred) {
        // Older Android: gaussian-weighted stacked strokes for a smooth, band-free fall-off.
        val steps = 24
        val base = color.alpha * alpha
        val sigma = steps / 2.6f
        var total = 0f
        val weights = FloatArray(steps) { i -> kotlin.math.exp(-(i * i) / (2f * sigma * sigma)).also { total += it } }
        drawPath(path, color.copy(alpha = base * 0.55f))
        for (i in steps - 1 downTo 0) {
            val w = s.blur * 2f * (i + 1) / steps
            drawPath(path, color.copy(alpha = (base * weights[i] / total).coerceIn(0f, 1f)), style = Stroke(width = w, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawFillsAndStrokes(node: Node, path: Path, alpha: Float) {
    val isOpenPath = (node.type == NodeType.LINE) || (node.type == NodeType.PATH && !node.closed)
    if (!isOpenPath) {
        node.fills.forEach { f -> if (f.visible) drawPath(path, f.color.toColor(), alpha = alpha) }
    }
    node.strokes.forEach { s ->
        if (s.visible && s.width > 0f) {
            drawPath(
                path, s.color.toColor(), alpha = alpha,
                style = Stroke(width = s.width, cap = if (isOpenPath) StrokeCap.Round else StrokeCap.Butt, join = StrokeJoin.Round),
            )
        }
    }
    if (node.type == NodeType.LINE && node.arrowEnd && node.points.size >= 2) {
        val a = node.points[node.points.size - 2]
        val b = node.points.last()
        val stroke = node.strokes.firstOrNull { it.visible } ?: return
        val ang = atan2(b.y - a.y, b.x - a.x)
        val len = max(8f, stroke.width * 4f)
        val tip = Offset(node.x + b.x, node.y + b.y)
        val spread = 0.5f
        val p1 = Offset(tip.x - len * cos(ang - spread), tip.y - len * sin(ang - spread))
        val p2 = Offset(tip.x - len * cos(ang + spread), tip.y - len * sin(ang + spread))
        val head = Path().apply { moveTo(p1.x, p1.y); lineTo(tip.x, tip.y); lineTo(p2.x, p2.y) }
        drawPath(head, stroke.color.toColor(), alpha = alpha, style = Stroke(stroke.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

fun DrawScope.drawImageNode(node: Node, env: RenderEnv, alpha: Float) {
    val bmp = env.imageCache.get(node.imageId, env.images)
    val path = node.outline()
    clipPath(path) {
        if (bmp == null) {
            drawRect(Color(0xFFE6E0E9), Offset(node.x, node.y), Size(node.w, node.h), alpha = alpha)
        } else {
            // "Fill" scale mode: cover the box and crop
            val iw = bmp.width.toFloat()
            val ih = bmp.height.toFloat()
            val s = max(node.w / iw, node.h / ih)
            val sw = node.w / s
            val sh = node.h / s
            val sx = (iw - sw) / 2f
            val sy = (ih - sh) / 2f
            drawImage(
                image = bmp,
                srcOffset = IntOffset(sx.roundToInt().coerceAtLeast(0), sy.roundToInt().coerceAtLeast(0)),
                srcSize = IntSize(sw.roundToInt().coerceIn(1, bmp.width), sh.roundToInt().coerceIn(1, bmp.height)),
                dstOffset = IntOffset(node.x.roundToInt(), node.y.roundToInt()),
                dstSize = IntSize(max(1, node.w.roundToInt()), max(1, node.h.roundToInt())),
                alpha = alpha,
            )
        }
    }
    node.strokes.forEach { s ->
        if (s.visible && s.width > 0f) drawPath(path, s.color.toColor(), alpha = alpha, style = Stroke(s.width))
    }
}

/** Draws [node] and its subtree. [tree] maps parent id to ordered children. */
fun DrawScope.drawNode(node: Node, tree: Map<String?, List<Node>>, env: RenderEnv, parentAlpha: Float = 1f) {
    if (!node.visible) return
    val alpha = (parentAlpha * node.opacity).coerceIn(0f, 1f)
    if (alpha <= 0.001f) return
    val c = node.center()
    when (node.type) {
        NodeType.GROUP -> {
            tree[node.id]?.forEach { drawNode(it, tree, env, alpha) }
        }
        NodeType.FRAME -> {
            val path = node.outline()
            rotate(node.rotation, c) {
                drawShadow(node, alpha)
                node.fills.forEach { f -> if (f.visible) drawPath(path, f.color.toColor(), alpha = alpha) }
            }
            val kids = tree[node.id].orEmpty()
            if (kids.isNotEmpty()) {
                if (node.clip) {
                    withTransform({
                        rotate(node.rotation, c)
                        clipPath(path)
                        rotate(-node.rotation, c)
                    }) {
                        kids.forEach { drawNode(it, tree, env, alpha) }
                    }
                } else {
                    kids.forEach { drawNode(it, tree, env, alpha) }
                }
            }
            rotate(node.rotation, c) {
                node.strokes.forEach { s ->
                    if (s.visible && s.width > 0f) drawPath(path, s.color.toColor(), alpha = alpha, style = Stroke(s.width))
                }
            }
        }
        NodeType.TEXT -> {
            if (node.id == env.hiddenTextId) return
            rotate(node.rotation, c) {
                val layout = env.measurer.layoutNode(node)
                drawText(layout, topLeft = Offset(node.x, node.y), alpha = alpha)
            }
        }
        NodeType.IMAGE -> rotate(node.rotation, c) {
            drawShadow(node, alpha)
            drawImageNode(node, env, alpha)
        }
        else -> rotate(node.rotation, c) {
            drawShadow(node, alpha)
            drawFillsAndStrokes(node, node.outline(), alpha)
        }
    }
}

fun buildTree(nodes: List<Node>): Map<String?, List<Node>> = nodes.groupBy { it.parentId }

/** Sets every text layer's box to its measured size (auto width) or measured height (fixed width). */
fun fitTextNodes(list: List<Node>, m: TextMeasurer): List<Node> = list.map { n ->
    if (n.type != NodeType.TEXT) n
    else {
        val r = m.layoutNode(n)
        val nw = if (n.autoWidth) r.size.width.toFloat() else n.w
        val nh = r.size.height.toFloat()
        if (nw != n.w || nh != n.h) n.copy(w = nw, h = nh) else n
    }
}

fun app.maket.model.Document.withFittedTexts(m: TextMeasurer): app.maket.model.Document =
    copy(pages = pages.map { p -> p.copy(nodes = fitTextNodes(p.nodes, m).normalized()) })
