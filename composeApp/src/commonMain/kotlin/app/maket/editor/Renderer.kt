package app.maket.editor

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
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
            p.addContours(listOf(polylineContour(polygonPoints(l, t), closed = true))) { radiusAt(it) }
        }
        NodeType.PATH, NodeType.LINE -> if (segs.isNotEmpty()) {
            val rounded = cornerRadius > 0f || cornerRadii.any { it > 0f }
            if (rounded) {
                p.addContours(segContours(l, t)) { radiusAt(it) }
            } else for (s in segs) {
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
        } else if (points.size >= 2) {
            val autoSmooth = smooth && points.none { it.hasHandles }
            p.addContours(listOf(pointContour(l, t))) { i ->
                val pt = points.getOrNull(i)
                when {
                    pt == null || autoSmooth || pt.m != 0 -> 0f
                    pt.r >= 0f -> pt.r
                    else -> cornerRadius
                }
            }
        }
        NodeType.RECT, NodeType.FRAME, NodeType.IMAGE -> {
            val lim = min(w, h) / 2f
            fun cr(i: Int) = radiusAt(i).coerceIn(0f, lim).let { CornerRadius(it, it) }
            p.addRoundRect(RoundRect(Rect(l, t, l + w, t + h), cr(0), cr(1), cr(2), cr(3)))
        }
        else -> {
            val r = min(cornerRadius, min(w, h) / 2f).coerceAtLeast(0f)
            p.addRoundRect(RoundRect(l, t, l + w, t + h, CornerRadius(r, r)))
        }
    }
    return p
}

/** Polyline / polygon with every corner rounded by [radius] (clamped to half of the adjacent edges). */
fun Path.addRoundedPolyline(pts: List<Offset>, radius: Float, closed: Boolean) {
    val n = pts.size
    if (n < 2) return
    if (radius <= 0f || n < 3) {
        moveTo(pts[0].x, pts[0].y)
        for (i in 1 until n) lineTo(pts[i].x, pts[i].y)
        if (closed) close()
        return
    }
    fun corner(i: Int): Pair<Offset, Offset> {
        val cur = pts[i]
        val prev = pts[(i - 1 + n) % n]
        val next = pts[(i + 1) % n]
        val d1 = (prev - cur).getDistance()
        val d2 = (next - cur).getDistance()
        if (d1 < 0.001f || d2 < 0.001f) return cur to cur
        val r = min(radius, min(d1, d2) / 2f)
        return (cur + (prev - cur) / d1 * r) to (cur + (next - cur) / d2 * r)
    }
    if (closed) {
        val last = corner(n - 1)
        moveTo(last.second.x, last.second.y)
        for (i in 0 until n) {
            val (a, b) = corner(i)
            lineTo(a.x, a.y)
            quadraticTo(pts[i].x, pts[i].y, b.x, b.y)
        }
        close()
    } else {
        moveTo(pts[0].x, pts[0].y)
        for (i in 1 until n - 1) {
            val (a, b) = corner(i)
            lineTo(a.x, a.y)
            quadraticTo(pts[i].x, pts[i].y, b.x, b.y)
        }
        lineTo(pts[n - 1].x, pts[n - 1].y)
    }
}

/** Gradient handles in world coordinates (unrotated): start/center and end/edge. */
fun app.maket.model.Fill.handles(node: Node): Pair<Offset, Offset> {
    val f = from
    val tt = to
    if (f != null && tt != null) return Offset(node.x + f.x * node.w, node.y + f.y * node.h) to Offset(node.x + tt.x * node.w, node.y + tt.y * node.h)
    val c = node.center()
    if (type == app.maket.model.FillType.RADIAL) return c to Offset(c.x + max(node.w, node.h) / 2f, c.y)
    val a = angle * PI.toFloat() / 180f
    val dx = cos(a)
    val dy = sin(a)
    val ext = kotlin.math.abs(node.w / 2f * dx) + kotlin.math.abs(node.h / 2f * dy)
    return Offset(c.x - dx * ext, c.y - dy * ext) to Offset(c.x + dx * ext, c.y + dy * ext)
}

/** Brush for a gradient fill, laid out over the node's (unrotated) box. */
fun app.maket.model.Fill.brush(node: Node): Brush? {
    if (type == app.maket.model.FillType.SOLID) return null
    val raw = if (stops.size >= 2) stops else listOf(app.maket.model.GradientStop(0f, color), app.maket.model.GradientStop(1f, color and 0x00FFFFFF))
    val stopsList = raw.sortedBy { it.pos }.map { it.pos.coerceIn(0f, 1f) to it.color.toColor() }.toTypedArray()
    val (a, b) = handles(node)
    return when (type) {
        app.maket.model.FillType.RADIAL -> Brush.radialGradient(*stopsList, center = a, radius = max(1f, (b - a).getDistance()), tileMode = TileMode.Clamp)
        else -> {
            val end = if ((b - a).getDistance() < 0.5f) a + Offset(0f, 1f) else b
            Brush.linearGradient(*stopsList, start = a, end = end, tileMode = TileMode.Clamp)
        }
    }
}

fun DrawScope.drawFill(path: Path, f: app.maket.model.Fill, node: Node, alpha: Float) {
    val b = f.brush(node)
    if (b != null) drawPath(path, b, alpha = alpha) else drawPath(path, f.color.toColor(), alpha = alpha)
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
        node.fills.forEach { f -> if (f.visible) drawFill(path, f, node, alpha) }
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
            val iw = bmp.width.toFloat()
            val ih = bmp.height.toFloat()
            fun drawInto(l: Float, t: Float, w: Float, h: Float) = drawImage(
                image = bmp,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(bmp.width, bmp.height),
                dstOffset = IntOffset(l.roundToInt(), t.roundToInt()),
                dstSize = IntSize(max(1, w.roundToInt()), max(1, h.roundToInt())),
                alpha = alpha,
            )
            when (node.imageScale) {
                app.maket.model.ImageScale.STRETCH -> drawInto(node.x, node.y, node.w, node.h)
                app.maket.model.ImageScale.FIT -> {
                    val k = min(node.w / iw, node.h / ih)
                    drawInto(node.x + (node.w - iw * k) / 2f, node.y + (node.h - ih * k) / 2f, iw * k, ih * k)
                }
                app.maket.model.ImageScale.CROP -> {
                    if (node.imgW > 0f && node.imgH > 0f) drawInto(node.x + node.imgX, node.y + node.imgY, node.imgW, node.imgH)
                    else {
                        val k = max(node.w / iw, node.h / ih)
                        drawInto(node.x + (node.w - iw * k) / 2f, node.y + (node.h - ih * k) / 2f, iw * k, ih * k)
                    }
                }
                app.maket.model.ImageScale.FILL -> {
                    val k = max(node.w / iw, node.h / ih)
                    drawInto(node.x + (node.w - iw * k) / 2f, node.y + (node.h - ih * k) / 2f, iw * k, ih * k)
                }
            }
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
                node.fills.forEach { f -> if (f.visible) drawFill(path, f, node, alpha) }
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
                val tl = Offset(node.x, node.y)
                val sh = node.shadow?.takeIf { it.visible }?.let {
                    androidx.compose.ui.graphics.Shadow(it.color.toColor(), Offset(it.x, it.y), it.blur)
                }
                val fills = node.fills.filter { it.visible }
                fills.forEachIndexed { i, f ->
                    val b = f.brush(node.copy(x = 0f, y = 0f)) // text brushes live in the layout's own coordinates
                    if (b != null) drawText(layout, brush = b, topLeft = tl, alpha = alpha, shadow = if (i == 0) sh else null)
                    else drawText(layout, color = f.color.toColor(), topLeft = tl, alpha = alpha, shadow = if (i == 0) sh else null)
                }
                node.strokes.forEach { s ->
                    if (s.visible && s.width > 0f) {
                        drawText(layout, color = s.color.toColor(), topLeft = tl, alpha = alpha, drawStyle = Stroke(width = s.width, join = StrokeJoin.Round))
                    }
                }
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
