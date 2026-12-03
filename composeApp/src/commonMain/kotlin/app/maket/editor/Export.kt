package app.maket.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import app.maket.model.Document
import app.maket.model.FontKind
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.TextAlignment
import app.maket.model.center
import app.maket.model.unionBounds
import app.maket.platform.encodePng
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class ExportFormat(val ext: String, val mime: String, val label: String) {
    PNG("png", "image/png", "PNG"),
    SVG("svg", "image/svg+xml", "SVG"),
}

private fun Node.effectMargin(): Float {
    val s = shadow?.takeIf { it.visible }
    val shadowM = if (s != null) s.blur * 1.5f + max(abs(s.x), abs(s.y)) else 0f
    val strokeM = strokes.filter { it.visible }.maxOfOrNull { it.width } ?: 0f
    return shadowM + strokeM
}

fun exportBounds(targets: List<Node>, all: List<Node>): Rect? {
    val b = unionBounds(targets) ?: return null
    // frames clip their content, everything else may spill shadows/strokes
    val margin = all.maxOfOrNull { it.effectMargin() } ?: 0f
    val frameOnly = targets.all { it.type == NodeType.FRAME && it.clip && it.shadow == null && it.strokes.none { s -> s.visible } }
    return if (frameOnly) b else b.inflate(margin)
}

/** Renders [targets] (with their subtrees) to a PNG. */
fun renderPng(targets: List<Node>, doc: Document, pageNodes: List<Node>, measurer: TextMeasurer, cache: ImageCache, scale: Float): ByteArray? {
    val b = exportBounds(targets, pageNodes) ?: return null
    val w = ceil(b.width * scale).toInt().coerceIn(1, 8192)
    val h = ceil(b.height * scale).toInt().coerceIn(1, 8192)
    val bitmap = ImageBitmap(w, h)
    val canvas = Canvas(bitmap)
    val tree = buildTree(pageNodes)
    val env = RenderEnv(measurer, doc.images, cache)
    CanvasDrawScope().draw(UnitDensity, LayoutDirection.Ltr, canvas, Size(w.toFloat(), h.toFloat())) {
        withTransform({
            scale(scale, scale, Offset.Zero)
            translate(-b.left, -b.top)
        }) {
            targets.forEach { drawNode(it, tree, env) }
        }
    }
    return encodePng(bitmap)
}

// ------------------------------------------------------------------ SVG

private fun Long.svgColor(): String {
    val r = (this shr 16) and 0xFF
    val g = (this shr 8) and 0xFF
    val b = this and 0xFF
    return "#" + listOf(r, g, b).joinToString("") { it.toString(16).padStart(2, '0') }
}

private fun Long.svgAlpha(): Float = ((this shr 24) and 0xFF) / 255f

private fun Float.s(): String = fmt(this)

private fun esc(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

private fun pathData(n: Node): String {
    val sb = StringBuilder()
    if (n.segs.isNotEmpty()) {
        n.segs.forEach { s ->
            val q = s.p.mapIndexed { i, v -> (if (i % 2 == 0) n.x + v else n.y + v).s() }
            when (s.k) {
                0 -> sb.append("M${q[0]} ${q[1]} ")
                1 -> sb.append("L${q[0]} ${q[1]} ")
                2 -> sb.append("Q${q[0]} ${q[1]} ${q[2]} ${q[3]} ")
                3 -> sb.append("C${q[0]} ${q[1]} ${q[2]} ${q[3]} ${q[4]} ${q[5]} ")
                else -> sb.append("Z ")
            }
        }
        return sb.toString().trim()
    }
    when (n.type) {
        NodeType.POLYGON, NodeType.STAR -> {
            val count = if (n.type == NodeType.STAR) n.sides.coerceIn(3, 60) * 2 else n.sides.coerceIn(3, 60)
            for (i in 0 until count) {
                val ang = -PI / 2 + 2 * PI * i / count
                val k = if (n.type == NodeType.STAR && i % 2 == 1) n.innerRatio else 1f
                val px = n.x + n.w / 2f + (n.w / 2f) * k * cos(ang).toFloat()
                val py = n.y + n.h / 2f + (n.h / 2f) * k * sin(ang).toFloat()
                sb.append(if (i == 0) "M" else "L").append(px.s()).append(' ').append(py.s()).append(' ')
            }
            sb.append("Z")
        }
        else -> {
            val pts = n.points.map { Offset(n.x + it.x, n.y + it.y) }
            if (pts.isEmpty()) return ""
            sb.append("M").append(pts[0].x.s()).append(' ').append(pts[0].y.s()).append(' ')
            if (n.smooth && pts.size > 2) {
                for (i in 1 until pts.size - 1) {
                    val mx = (pts[i].x + pts[i + 1].x) / 2f
                    val my = (pts[i].y + pts[i + 1].y) / 2f
                    sb.append("Q").append(pts[i].x.s()).append(' ').append(pts[i].y.s()).append(' ').append(mx.s()).append(' ').append(my.s()).append(' ')
                }
                sb.append("L").append(pts.last().x.s()).append(' ').append(pts.last().y.s())
            } else {
                pts.drop(1).forEach { sb.append("L").append(it.x.s()).append(' ').append(it.y.s()).append(' ') }
            }
            if (n.closed) sb.append(" Z")
        }
    }
    return sb.toString().trim()
}

private fun paintAttrs(n: Node, open: Boolean): String {
    val fill = if (open) null else n.fills.lastOrNull { it.visible }
    val stroke = n.strokes.lastOrNull { it.visible && it.width > 0f }
    val sb = StringBuilder()
    if (fill != null) {
        sb.append(" fill=\"${fill.color.svgColor()}\"")
        if (fill.color.svgAlpha() < 1f) sb.append(" fill-opacity=\"${fill.color.svgAlpha().s()}\"")
    } else sb.append(" fill=\"none\"")
    if (stroke != null) {
        sb.append(" stroke=\"${stroke.color.svgColor()}\" stroke-width=\"${stroke.width.s()}\"")
        if (stroke.color.svgAlpha() < 1f) sb.append(" stroke-opacity=\"${stroke.color.svgAlpha().s()}\"")
        if (open) sb.append(" stroke-linecap=\"round\" stroke-linejoin=\"round\"")
    }
    if (n.opacity < 1f) sb.append(" opacity=\"${n.opacity.s()}\"")
    if (n.shadow?.visible == true) sb.append(" filter=\"url(#sh-${n.id})\"")
    return sb.toString()
}

private fun transformAttr(n: Node): String {
    if (n.rotation == 0f) return ""
    val c = n.center()
    return " transform=\"rotate(${n.rotation.s()} ${c.x.s()} ${c.y.s()})\""
}

private fun StringBuilder.svgNode(n: Node, tree: Map<String?, List<Node>>, doc: Document, defs: StringBuilder) {
    if (!n.visible) return
    n.shadow?.takeIf { it.visible }?.let { s ->
        defs.append("<filter id=\"sh-${n.id}\" x=\"-50%\" y=\"-50%\" width=\"200%\" height=\"200%\"><feDropShadow dx=\"${s.x.s()}\" dy=\"${s.y.s()}\" stdDeviation=\"${(s.blur / 2f).s()}\" flood-color=\"${s.color.svgColor()}\" flood-opacity=\"${s.color.svgAlpha().s()}\"/></filter>")
    }
    val t = transformAttr(n)
    when (n.type) {
        NodeType.GROUP -> {
            append("<g id=\"${esc(n.name)}\"${if (n.opacity < 1f) " opacity=\"${n.opacity.s()}\"" else ""}>")
            tree[n.id]?.forEach { svgNode(it, tree, doc, defs) }
            append("</g>")
        }
        NodeType.FRAME -> {
            append("<g id=\"${esc(n.name)}\"${if (n.opacity < 1f) " opacity=\"${n.opacity.s()}\"" else ""}>")
            append("<rect x=\"${n.x.s()}\" y=\"${n.y.s()}\" width=\"${n.w.s()}\" height=\"${n.h.s()}\" rx=\"${n.cornerRadius.s()}\"$t${paintAttrs(n.copy(opacity = 1f), false)}/>")
            if (n.clip) {
                defs.append("<clipPath id=\"clip-${n.id}\"><rect x=\"${n.x.s()}\" y=\"${n.y.s()}\" width=\"${n.w.s()}\" height=\"${n.h.s()}\" rx=\"${n.cornerRadius.s()}\"$t/></clipPath>")
                append("<g clip-path=\"url(#clip-${n.id})\">")
            } else append("<g>")
            tree[n.id]?.forEach { svgNode(it, tree, doc, defs) }
            append("</g></g>")
        }
        NodeType.RECT -> append("<rect x=\"${n.x.s()}\" y=\"${n.y.s()}\" width=\"${n.w.s()}\" height=\"${n.h.s()}\" rx=\"${min(n.cornerRadius, min(n.w, n.h) / 2f).s()}\"$t${paintAttrs(n, false)}/>")
        NodeType.ELLIPSE -> append("<ellipse cx=\"${(n.x + n.w / 2).s()}\" cy=\"${(n.y + n.h / 2).s()}\" rx=\"${(n.w / 2).s()}\" ry=\"${(n.h / 2).s()}\"$t${paintAttrs(n, false)}/>")
        NodeType.POLYGON, NodeType.STAR -> append("<path d=\"${pathData(n)}\"$t${paintAttrs(n, false)}/>")
        NodeType.LINE, NodeType.PATH -> {
            val open = n.type == NodeType.LINE || !n.closed
            append("<path d=\"${pathData(n)}\"${if (n.evenOdd) " fill-rule=\"evenodd\"" else ""}$t${paintAttrs(n, open)}/>")
            if (n.type == NodeType.LINE && n.arrowEnd && n.points.size >= 2) {
                val a = n.points[n.points.size - 2]
                val b = n.points.last()
                val st = n.strokes.firstOrNull { it.visible }
                if (st != null) {
                    val ang = atan2(b.y - a.y, b.x - a.x)
                    val len = max(8f, st.width * 4f)
                    val tx = n.x + b.x
                    val ty = n.y + b.y
                    val p1x = tx - len * cos(ang - 0.5f)
                    val p1y = ty - len * sin(ang - 0.5f)
                    val p2x = tx - len * cos(ang + 0.5f)
                    val p2y = ty - len * sin(ang + 0.5f)
                    append("<path d=\"M${p1x.s()} ${p1y.s()} L${tx.s()} ${ty.s()} L${p2x.s()} ${p2y.s()}\" fill=\"none\" stroke=\"${st.color.svgColor()}\" stroke-width=\"${st.width.s()}\" stroke-linecap=\"round\" stroke-linejoin=\"round\"$t/>")
                }
            }
        }
        NodeType.TEXT -> {
            val fill = n.fills.firstOrNull { it.visible }?.color ?: 0xFF000000
            val family = when (n.font) {
                FontKind.SANS -> "Google Sans, Roboto, Arial, sans-serif"
                FontKind.ROBOTO -> "Roboto, Arial, sans-serif"
                FontKind.SERIF -> "Georgia, serif"
                FontKind.MONO -> "Roboto Mono, monospace"
                FontKind.CURSIVE -> "cursive"
            }
            val anchor = when (n.textAlign) {
                TextAlignment.LEFT -> "start"
                TextAlignment.CENTER -> "middle"
                TextAlignment.RIGHT -> "end"
            }
            val ax = when (n.textAlign) {
                TextAlignment.LEFT -> n.x
                TextAlignment.CENTER -> n.x + n.w / 2
                TextAlignment.RIGHT -> n.x + n.w
            }
            val lh = if (n.lineHeight > 0f) n.lineHeight else n.fontSize * 1.17f
            append("<text font-family=\"$family\" font-size=\"${n.fontSize.s()}\" font-weight=\"${n.fontWeight}\"")
            if (n.italic) append(" font-style=\"italic\"")
            if (n.letterSpacing != 0f) append(" letter-spacing=\"${n.letterSpacing.s()}\"")
            append(" text-anchor=\"$anchor\" fill=\"${fill.svgColor()}\"")
            if (fill.svgAlpha() < 1f) append(" fill-opacity=\"${fill.svgAlpha().s()}\"")
            if (n.opacity < 1f) append(" opacity=\"${n.opacity.s()}\"")
            append("$t>")
            n.text.split('\n').forEachIndexed { i, line ->
                val y = n.y + n.fontSize * 0.93f + lh * i
                append("<tspan x=\"${ax.s()}\" y=\"${y.s()}\">${esc(line)}</tspan>")
            }
            append("</text>")
        }
        NodeType.IMAGE -> {
            val data = n.imageId?.let { doc.images[it] }
            if (data != null) {
                val mime = if (data.startsWith("/9j")) "image/jpeg" else "image/png"
                append("<image x=\"${n.x.s()}\" y=\"${n.y.s()}\" width=\"${n.w.s()}\" height=\"${n.h.s()}\" preserveAspectRatio=\"xMidYMid slice\" href=\"data:$mime;base64,$data\"$t${if (n.opacity < 1f) " opacity=\"${n.opacity.s()}\"" else ""}/>")
            }
        }
    }
}

fun renderSvg(targets: List<Node>, doc: Document, pageNodes: List<Node>): ByteArray? {
    val b = exportBounds(targets, pageNodes) ?: return null
    val tree = buildTree(pageNodes)
    val body = StringBuilder()
    val defs = StringBuilder()
    targets.forEach { body.svgNode(it, tree, doc, defs) }
    val svg = buildString {
        append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${b.width.s()}\" height=\"${b.height.s()}\" viewBox=\"${b.left.s()} ${b.top.s()} ${b.width.s()} ${b.height.s()}\">")
        if (defs.isNotEmpty()) append("<defs>").append(defs).append("</defs>")
        append(body)
        append("</svg>")
    }
    return svg.encodeToByteArray()
}
