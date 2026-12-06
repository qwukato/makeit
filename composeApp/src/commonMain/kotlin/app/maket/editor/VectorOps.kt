package app.maket.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.center
import app.maket.model.descendantIds
import app.maket.model.newId
import app.maket.model.removeWithDescendants
import app.maket.model.topLevelOf
import app.maket.platform.strokeOutline
import app.maket.platform.textRunPath
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import app.maket.ui.tr

/** Rotation and mirroring of a layer, as a matrix around its centre (identity when it has neither). */
private fun Node.ownTransform(): Matrix? {
    if (rotation == 0f && !flipX && !flipY) return null
    val c = center()
    return Matrix().apply {
        translate(c.x, c.y)
        if (rotation != 0f) rotateZ(rotation)
        if (flipX || flipY) scale(if (flipX) -1f else 1f, if (flipY) -1f else 1f)
        translate(-c.x, -c.y)
    }
}

/** Real glyph outlines of a text layer, laid out exactly like on the canvas (lines, alignment, case, spacing). */
fun EditorState.textOutline(n: Node): Path? {
    val m = measurer ?: return null
    val layout = m.layoutNode(n)
    val text = n.displayText()
    val family = FontRegistry.family(n.fontFamily) ?: n.font.family()
    val out = Path()
    var any = false
    for (i in 0 until layout.lineCount) {
        val s = layout.getLineStart(i)
        val e = layout.getLineEnd(i, visibleEnd = true).coerceAtMost(text.length)
        if (e <= s) continue
        val line = text.substring(s, e)
        if (line.isBlank()) continue
        val run = textRunPath(line, family, n.fontWeight, n.italic, n.fontSize, n.letterSpacing) ?: return null
        out.addPath(run, Offset(n.x + layout.getLineLeft(i), n.y + layout.getLineBaseline(i)))
        any = true
    }
    if (!any) return null
    n.ownTransform()?.let { out.transform(it) }
    return out
}

/** World-space outline of one layer's own shape (text → glyphs). Null for things with no shape (images, empty containers). */
private fun EditorState.shapeOf(n: Node): Path? = when (n.type) {
    NodeType.TEXT -> textOutline(n)
    NodeType.IMAGE, NodeType.GROUP -> null
    else -> n.outline().also { p -> n.ownTransform()?.let { p.transform(it) } }
}

private fun vectorNode(path: Path, like: Node, name: String, parentId: String?, closed: Boolean = true): Node? {
    val b = path.getBounds()
    if (b.isEmpty && b.width <= 0f && b.height <= 0f) return null
    val segs = path.toSegs(Offset(b.left, b.top))
    if (segs.size < 2) return null
    return Node(
        id = newId(), type = NodeType.PATH, name = name, parentId = parentId,
        x = b.left, y = b.top, w = b.width.coerceAtLeast(0.01f), h = b.height.coerceAtLeast(0.01f),
        segs = segs, closed = closed,
        fills = like.fills, strokes = like.strokes, effects = like.effects, shadow = like.shadow,
        opacity = like.opacity, blend = like.blend, visible = like.visible,
    )
}

/** Turns the selected texts into vectors with the same look (Figma "Outline text"). */
fun EditorState.textToVector() {
    val texts = selectedNodes.filter { it.type == NodeType.TEXT }
    if (texts.isEmpty()) return
    var list = nodes
    val made = mutableListOf<String>()
    var failed = false
    for (t in texts) {
        val p = textOutline(t)
        val v = p?.let { vectorNode(it, t, t.name, t.parentId) }
        if (v == null) { failed = true; continue }
        val idx = list.indexOfFirst { it.id == t.id }
        list = list.toMutableList().also { it[idx] = v }
        made += v.id
    }
    if (made.isEmpty()) {
        toast(tr("Couldn’t outline this font", "Не удалось получить контуры этого шрифта"))
        Haptics.play(Haptic.REJECT)
        return
    }
    commit(list)
    selection = made.toSet()
    Haptics.play(Haptic.CONFIRM)
    toast(if (failed) tr("Some texts couldn’t be outlined", "Часть текстов не удалось перевести") else tr("Text is now a vector", "Текст переведён в вектор"))
}

/**
 * Figma's Flatten: every shape in the selection (texts, frames and groups included) becomes one vector layer
 * that keeps the paths as they are — no boolean merge — with the look of the top-most shape.
 */
fun EditorState.flatten() {
    val map = nodeMap
    val roots = map.topLevelOf(selection).mapNotNull { map[it] }
    if (roots.isEmpty()) return
    // Leaves in paint order (bottom to top), looking through containers
    val rootIds = roots.map { it.id }.toSet()
    val inside = mutableSetOf<String>()
    roots.forEach { inside += it.id; inside += nodes.descendantIds(it.id) }
    val leaves = nodes.filter { it.id in inside && it.visible && it.type != NodeType.GROUP }
    val combined = Path()
    var look: Node? = null
    var allClosed = true
    for (n in leaves) {
        // A frame counts only when it paints something itself
        if (n.type == NodeType.FRAME && n.fills.none { it.visible } && n.strokes.none { it.visible }) continue
        val p = shapeOf(n) ?: continue
        combined.addPath(p)
        if (n.fills.any { it.visible } || n.strokes.any { it.visible }) look = n
        if ((n.type == NodeType.LINE) || (n.type == NodeType.PATH && !n.closed && n.segs.isEmpty())) allClosed = false
    }
    val first = roots.first()
    val style = look ?: first
    val v = vectorNode(combined, style, if (roots.size == 1) first.name else tr("Vector", "Вектор"), first.parentId, closed = allClosed)
    if (v == null) {
        toast(tr("Nothing to flatten", "Нечего объединять в вектор"))
        Haptics.play(Haptic.REJECT)
        return
    }
    // Take the place of the top-most selected layer in the stack
    val top = nodes.indexOfLast { it.id in rootIds }
    val before = nodes.take(top + 1).count { it.id in inside }
    var list = nodes.removeWithDescendants(rootIds)
    val at = (top + 1 - before).coerceIn(0, list.size)
    list = list.toMutableList().also { it.add(at, v) }
    commit(list)
    selection = setOf(v.id)
    Haptics.play(Haptic.CONFIRM)
    toast(tr("Flattened into one vector", "Объединено в один вектор"))
}

/**
 * Figma's "Outline stroke": the stroke becomes a filled vector of its own (keeping inside / outside alignment).
 * A layer with a fill keeps it, and both land in a group.
 */
fun EditorState.outlineStroke() {
    val targets = selectedNodes.filter { n -> n.strokes.any { it.visible && it.width > 0f } && n.type != NodeType.GROUP }
    if (targets.isEmpty()) {
        toast(tr("Select a layer with a stroke", "Выберите слой с обводкой"))
        Haptics.play(Haptic.REJECT)
        return
    }
    var list = nodes
    val result = mutableSetOf<String>()
    for (n in targets) {
        val s = n.strokes.last { it.visible && it.width > 0f }
        val open = n.type == NodeType.LINE || (n.type == NodeType.PATH && !n.closed && n.segs.isEmpty())
        val shape = shapeOf(n) ?: continue
        val inOut = !open && s.align != 0
        val ring = strokeOutline(shape, if (inOut) s.width * 2f else s.width, s.effectiveCap(open), s.effectiveJoin(open)) ?: continue
        val outline = when {
            !open && s.align == 1 -> Path().also { it.op(ring, shape, PathOperation.Intersect) }
            !open && s.align == 2 -> Path().also { it.op(ring, shape, PathOperation.Difference) }
            // Union cleans up the overlaps a stroke makes at sharp turns
            else -> Path().also { it.op(ring, Path(), PathOperation.Union) }
        }
        val paint = s.paint?.takeIf { it.type != app.maket.model.FillType.SOLID } ?: app.maket.model.Fill(s.color)
        val strokeNode = vectorNode(outline, n.copy(fills = listOf(paint), strokes = emptyList(), effects = emptyList()), tr("Stroke", "Обводка"), n.parentId) ?: continue
        val keepsFill = !open && n.fills.any { it.visible }
        val idx = list.indexOfFirst { it.id == n.id }
        val mutable = list.toMutableList()
        if (keepsFill) {
            val gid = newId()
            val g = Node(id = gid, type = NodeType.GROUP, name = n.name, parentId = n.parentId, x = n.x, y = n.y, w = n.w, h = n.h, effects = n.effects, opacity = n.opacity)
            mutable[idx] = n.copy(parentId = gid, strokes = n.strokes - s, effects = emptyList(), opacity = 1f)
            mutable.add(idx, g)
            mutable.add(idx + 2, strokeNode.copy(parentId = gid))
            result += gid
        } else {
            mutable[idx] = strokeNode.copy(name = n.name, effects = n.effects, opacity = n.opacity)
            result += strokeNode.id
        }
        list = mutable
    }
    if (result.isEmpty()) {
        toast(tr("Couldn’t outline this stroke", "Не удалось перевести обводку"))
        return
    }
    commit(list)
    selection = result
    Haptics.play(Haptic.CONFIRM)
    toast(tr("Stroke is now a shape", "Обводка стала фигурой"))
}
