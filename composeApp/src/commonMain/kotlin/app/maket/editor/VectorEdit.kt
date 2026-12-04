package app.maket.editor

import androidx.compose.ui.geometry.Offset
import app.maket.model.Fill
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.Pt
import app.maket.model.StrokeStyle
import app.maket.model.center
import app.maket.model.newId
import app.maket.model.normalizedPath
import app.maket.model.removeWithDescendants
import app.maket.model.rotatePoint
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import app.maket.ui.tr

/** What is under the finger while editing vector points. */
sealed interface VHit {
    data class Point(val i: Int) : VHit
    data class Handle(val i: Int, val out: Boolean) : VHit
    data class Mid(val after: Int) : VHit
}

fun Node.worldPoints(): List<Offset> {
    val c = center()
    return points.map { rotatePoint(Offset(x + it.x, y + it.y), c, rotation) }
}

fun Node.worldHandle(i: Int, out: Boolean): Offset {
    val p = points[i]
    val c = center()
    val l = if (out) Offset(x + p.x + p.ox, y + p.y + p.oy) else Offset(x + p.x + p.ix, y + p.y + p.iy)
    return rotatePoint(l, c, rotation)
}

/** World → local coordinates of the node's own (unrotated) box. */
fun Node.toLocal(world: Offset): Offset {
    val l = rotatePoint(world, center(), -rotation)
    return Offset(l.x - x, l.y - y)
}

/** Replaces the points (local to the old box) and re-fits the box without visually moving anything. */
private fun Node.withPoints(pts: List<Pt>): Node {
    if (pts.isEmpty()) return copy(points = pts)
    val intended = rotatePoint(Offset(x + pts[0].x, y + pts[0].y), center(), rotation)
    var nn = copy(points = pts).normalizedPath()
    if (rotation != 0f) {
        val actual = rotatePoint(Offset(nn.x + nn.points[0].x, nn.y + nn.points[0].y), nn.center(), nn.rotation)
        nn = nn.copy(x = nn.x + intended.x - actual.x, y = nn.y + intended.y - actual.y)
    }
    return nn
}

fun Node.isPointEditable() = (type == NodeType.PATH || type == NodeType.LINE) && segs.isEmpty() && points.isNotEmpty()

fun EditorState.startPointEditing(id: String) {
    val n = nodeMap[id] ?: return
    if (!n.isPointEditable()) {
        toast(tr("Only pen, pencil and line layers have editable points", "Точки можно менять у пера, карандаша и линий"))
        return
    }
    // Legacy auto-smooth paths get real handles, so every point can be tuned
    if (n.smooth && n.points.none { it.hasHandles }) {
        val pts = n.points.indices.map { autoHandles(n.points, n.closed, it).copy(m = 1) }
        commit(nodes.map { if (it.id == id) it.copy(points = pts, smooth = false) else it })
    }
    selection = setOf(id)
    dockOpen = false
    editingPathId = id
    editingPoint = null
    Haptics.play(Haptic.CLICK)
}

private fun EditorState.editPath(record: Boolean, f: (Node) -> List<Pt>) {
    val id = editingPathId ?: return
    val n = nodeMap[id] ?: return
    val nn = n.withPoints(f(n))
    val list = nodes.map { if (it.id == id) nn else it }
    if (record) commit(list) else setNodes(list)
}

/** Moves point [index] (with its handles) to [world]. */
fun EditorState.movePathPoint(index: Int, world: Offset, record: Boolean) {
    val n = editingPathId?.let { nodeMap[it] } ?: return
    if (index !in n.points.indices) return
    val l = n.toLocal(world)
    editPath(record) { it.points.mapIndexed { i, p -> if (i == index) p.copy(x = l.x, y = l.y) else p } }
}

/** Drags one handle; mirrored points keep the opposite handle symmetric. */
fun EditorState.movePathHandle(index: Int, out: Boolean, world: Offset, record: Boolean) {
    val n = editingPathId?.let { nodeMap[it] } ?: return
    val p = n.points.getOrNull(index) ?: return
    val l = n.toLocal(world)
    val dx = l.x - p.x
    val dy = l.y - p.y
    val mode = if (p.m == 0) 1 else p.m
    val np = when {
        out && mode == 1 -> p.copy(ox = dx, oy = dy, ix = -dx, iy = -dy, m = mode)
        out -> p.copy(ox = dx, oy = dy, m = mode)
        mode == 1 -> p.copy(ix = dx, iy = dy, ox = -dx, oy = -dy, m = mode)
        else -> p.copy(ix = dx, iy = dy, m = mode)
    }
    editPath(record) { it.points.mapIndexed { i, q -> if (i == index) np else q } }
}

fun EditorState.insertPathPoint(afterIndex: Int, world: Offset) {
    val n = editingPathId?.let { nodeMap[it] } ?: return
    val l = n.toLocal(world)
    editPath(true) { it.points.toMutableList().apply { add(afterIndex + 1, Pt(l.x, l.y)) } }
    editingPoint = afterIndex + 1
    Haptics.play(Haptic.TICK)
}

fun EditorState.deletePathPoint(index: Int) {
    val n = editingPathId?.let { nodeMap[it] } ?: return
    if (n.points.size <= 2) {
        Haptics.play(Haptic.REJECT)
        return
    }
    editPath(true) { it.points.toMutableList().apply { removeAt(index) } }
    if (n.points.size - 1 < 3 && n.closed) commit(nodes.map { if (it.id == n.id) it.copy(closed = false) else it }, record = false)
    editingPoint = null
    Haptics.play(Haptic.CONFIRM)
}

/** Corner ↔ smooth (auto handles). */
fun EditorState.setPointMode(index: Int, mode: Int) {
    val n = editingPathId?.let { nodeMap[it] } ?: return
    val p = n.points.getOrNull(index) ?: return
    val np = when (mode) {
        0 -> p.copy(ix = 0f, iy = 0f, ox = 0f, oy = 0f, m = 0)
        else -> (if (p.hasHandles) p else autoHandles(n.points, n.closed, index)).copy(m = mode)
    }
    editPath(true) { it.points.mapIndexed { i, q -> if (i == index) np else q } }
    Haptics.play(Haptic.TICK)
}

fun EditorState.setPointRadius(index: Int, r: Float, key: String?) {
    val id = editingPathId ?: return
    val upd: (Node) -> Node = { n -> n.copy(points = n.points.mapIndexed { i, q -> if (i == index) q.copy(r = r.coerceAtLeast(0f)) else q }) }
    val list = nodes.map { if (it.id == id) upd(it) else it }
    if (key != null) commitCoalesced(key, list) else commit(list)
}

fun EditorState.closeEditedPath() {
    val n = editingPathId?.let { nodeMap[it] } ?: return
    if (n.points.size < 3 || n.closed) return
    commit(nodes.map { if (it.id == n.id) it.copy(closed = true, fills = it.fills.ifEmpty { listOf(Fill(0xFFD9D9D9)) }) else it })
    tool = Tool.SELECT
    editingPoint = null
    Haptics.play(Haptic.CONFIRM)
    toast(tr("Shape closed — keep editing points or tap Done", "Контур замкнут — продолжайте править точки или нажмите «Готово»"))
}

/** Pen: adds a point at the end of the edited path, starting a new path when needed. Returns its index. */
fun EditorState.penAddPoint(world: Offset): Int {
    val p = snapPoint(world, null)
    guides = emptyList()
    val cur = editingPathId?.let { nodeMap[it] }?.takeIf { !it.closed && it.isPointEditable() }
    if (cur == null) {
        val parent = frameAt(p, emptySet())
        val node = Node(
            id = newId(),
            type = NodeType.PATH,
            name = tr("Vector", "Вектор") + " ${countOf(NodeType.PATH) + 1}",
            parentId = parent?.id,
            x = p.x, y = p.y, w = 0f, h = 0f,
            points = listOf(Pt(0f, 0f)),
            strokes = listOf(StrokeStyle(0xFF1D1B20, 2f)),
        )
        commit(nodes + node)
        selection = setOf(node.id)
        editingPathId = node.id
        editingPoint = 0
        return 0
    }
    val l = cur.toLocal(p)
    editPath(true) { it.points + Pt(l.x, l.y) }
    selection = setOf(cur.id)
    editingPoint = cur.points.size
    Haptics.play(Haptic.TICK)
    return cur.points.size
}

/** Leaves point editing / pen drawing; a path with a single point is discarded. */
fun EditorState.finishPen() {
    val n = editingPathId?.let { nodeMap[it] }
    if (n != null && n.points.size < 2) {
        setNodes(nodes.removeWithDescendants(listOf(n.id)))
        selection = emptySet()
    }
    editingPathId = null
    editingPoint = null
    penHover = null
    if (tool == Tool.PEN) tool = Tool.SELECT
}

/** Hit test for points, handles of the selected point and segment midpoints (screen coordinates). */
fun EditorState.vectorHitAt(screen: Offset): VHit? {
    val n = editingPathId?.let { nodeMap[it] } ?: return null
    val r = 20f * density
    editingPoint?.takeIf { it in n.points.indices }?.let { i ->
        val p = n.points[i]
        if (p.ox != 0f || p.oy != 0f) if ((toScreen(n.worldHandle(i, true)) - screen).getDistance() < r) return VHit.Handle(i, true)
        if (p.ix != 0f || p.iy != 0f) if ((toScreen(n.worldHandle(i, false)) - screen).getDistance() < r) return VHit.Handle(i, false)
    }
    val wp = n.worldPoints().map { toScreen(it) }
    wp.indices.minByOrNull { (wp[it] - screen).getDistance() }?.let { if ((wp[it] - screen).getDistance() < r) return VHit.Point(it) }
    if (tool != Tool.PEN) {
        val segCount = if (n.closed) wp.size else wp.size - 1
        for (i in 0 until segCount) {
            val a = wp[i]
            val b = wp[(i + 1) % wp.size]
            val m = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
            if ((m - screen).getDistance() < r * 0.8f && (b - a).getDistance() > 40f * density) return VHit.Mid(i)
        }
    }
    return null
}
