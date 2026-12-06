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
import app.maket.model.allEffects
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
    val frameOnly = targets.all { it.type == NodeType.FRAME && it.clip && it.allEffects().none { e -> e.visible } && it.strokes.none { s -> s.visible } }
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
    val env = RenderEnv(measurer, doc.images, cache, pixelScale = scale)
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
    val it = n.outline().iterator(androidx.compose.ui.graphics.PathIterator.ConicEvaluation.AsQuadratics, 0.25f)
    while (it.hasNext()) {
        val seg = it.next()
        val q = seg.points
        when (seg.type) {
            androidx.compose.ui.graphics.PathSegment.Type.Move -> sb.append("M${q[0].s()} ${q[1].s()} ")
            androidx.compose.ui.graphics.PathSegment.Type.Line -> sb.append("L${q[2].s()} ${q[3].s()} ")
            androidx.compose.ui.graphics.PathSegment.Type.Quadratic -> sb.append("Q${q[2].s()} ${q[3].s()} ${q[4].s()} ${q[5].s()} ")
            androidx.compose.ui.graphics.PathSegment.Type.Cubic -> sb.append("C${q[2].s()} ${q[3].s()} ${q[4].s()} ${q[5].s()} ${q[6].s()} ${q[7].s()} ")
            androidx.compose.ui.graphics.PathSegment.Type.Close -> sb.append("Z ")
            else -> {}
        }
    }
    return sb.toString().trim()
}

private var gradientDefs: StringBuilder? = null

private fun gradientRef(n: Node, f: app.maket.model.Fill): String? {
    if (f.type == app.maket.model.FillType.SOLID) return null
    val defs = gradientDefs ?: return null
    val id = "g-${n.id}-${defs.length}"
    val (a, b) = f.handles(n)
    val stops = (if (f.stops.size >= 2) f.stops else listOf(app.maket.model.GradientStop(0f, f.color), app.maket.model.GradientStop(1f, f.color))).sortedBy { it.pos }
        .joinToString("") { "<stop offset=\"${it.pos.s()}\" stop-color=\"${it.color.svgColor()}\" stop-opacity=\"${it.color.svgAlpha().s()}\"/>" }
    if (f.type == app.maket.model.FillType.RADIAL) {
        defs.append("<radialGradient id=\"$id\" gradientUnits=\"userSpaceOnUse\" cx=\"${a.x.s()}\" cy=\"${a.y.s()}\" r=\"${(b - a).getDistance().s()}\">$stops</radialGradient>")
    } else {
        defs.append("<linearGradient id=\"$id\" gradientUnits=\"userSpaceOnUse\" x1=\"${a.x.s()}\" y1=\"${a.y.s()}\" x2=\"${b.x.s()}\" y2=\"${b.y.s()}\">$stops</linearGradient>")
    }
    return "url(#$id)"
}

private fun paintAttrs(n: Node, open: Boolean): String {
    val fill = if (open) null else n.fills.lastOrNull { it.visible }
    val stroke = n.strokes.lastOrNull { it.visible && it.width > 0f }
    val sb = StringBuilder()
    val grad = fill?.let { gradientRef(n, it) }
    if (grad != null) {
        sb.append(" fill=\"$grad\"")
    } else if (fill != null) {
        sb.append(" fill=\"${fill.color.svgColor()}\"")
        if (fill.color.svgAlpha() < 1f) sb.append(" fill-opacity=\"${fill.color.svgAlpha().s()}\"")
    } else sb.append(" fill=\"none\"")
    if (stroke != null) {
        val sg = stroke.paint?.let { gradientRef(n, it) }
        if (sg != null) sb.append(" stroke=\"$sg\" stroke-width=\"${stroke.width.s()}\"")
        else {
            sb.append(" stroke=\"${stroke.color.svgColor()}\" stroke-width=\"${stroke.width.s()}\"")
            if (stroke.color.svgAlpha() < 1f) sb.append(" stroke-opacity=\"${stroke.color.svgAlpha().s()}\"")
        }
        val cap = stroke.effectiveCap(open)
        val join = stroke.effectiveJoin(open)
        if (cap != 0) sb.append(" stroke-linecap=\"${if (cap == 1) "round" else "square"}\"")
        if (join != 0) sb.append(" stroke-linejoin=\"${if (join == 1) "round" else "bevel"}\"")
        if (stroke.dash > 0f) sb.append(" stroke-dasharray=\"${stroke.dash.s()} ${(if (stroke.gap > 0f) stroke.gap else stroke.dash).s()}\"")
    }
    if (n.opacity < 1f) sb.append(" opacity=\"${n.opacity.s()}\"")
    if (n.allEffects().any { it.visible && it.type == app.maket.model.EffectType.DROP_SHADOW }) sb.append(" filter=\"url(#sh-${n.id})\"")
    return sb.toString()
}

private fun transformAttr(n: Node): String {
    if (n.rotation == 0f && !n.flipX && !n.flipY) return ""
    val c = n.center()
    val mirror = if (n.flipX || n.flipY) " translate(${c.x.s()} ${c.y.s()}) scale(${if (n.flipX) "-1" else "1"} ${if (n.flipY) "-1" else "1"}) translate(${(-c.x).s()} ${(-c.y).s()})" else ""
    return " transform=\"rotate(${n.rotation.s()} ${c.x.s()} ${c.y.s()})$mirror\""
}

private fun StringBuilder.svgNode(n: Node, tree: Map<String?, List<Node>>, doc: Document, defs: StringBuilder) {
    if (!n.visible) return
    n.allEffects().firstOrNull { it.visible && it.type == app.maket.model.EffectType.DROP_SHADOW }?.let { s ->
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
        NodeType.RECT -> if (n.cornerRadii.any { it >= 0f }) append("<path d=\"${pathData(n)}\"$t${paintAttrs(n, false)}/>") else append("<rect x=\"${n.x.s()}\" y=\"${n.y.s()}\" width=\"${n.w.s()}\" height=\"${n.h.s()}\" rx=\"${min(n.cornerRadius, min(n.w, n.h) / 2f).s()}\"$t${paintAttrs(n, false)}/>")
        NodeType.ELLIPSE -> if (n.arcSweep < 359.99f || n.arcRatio > 0f) append("<path d=\"${pathData(n)}\" fill-rule=\"evenodd\"$t${paintAttrs(n, false)}/>") else append("<ellipse cx=\"${(n.x + n.w / 2).s()}\" cy=\"${(n.y + n.h / 2).s()}\" rx=\"${(n.w / 2).s()}\" ry=\"${(n.h / 2).s()}\"$t${paintAttrs(n, false)}/>")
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
    gradientDefs = defs
    targets.forEach { body.svgNode(it, tree, doc, defs) }
    gradientDefs = null
    val svg = buildString {
        append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${b.width.s()}\" height=\"${b.height.s()}\" viewBox=\"${b.left.s()} ${b.top.s()} ${b.width.s()} ${b.height.s()}\">")
        if (defs.isNotEmpty()) append("<defs>").append(defs).append("</defs>")
        append(body)
        append("</svg>")
    }
    return svg.encodeToByteArray()
}
