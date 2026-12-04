package app.maket.editor

import androidx.compose.ui.geometry.Offset
import app.maket.model.FillType
import app.maket.model.Node
import app.maket.model.Pt
import app.maket.model.center
import app.maket.model.rotatePoint

/** The gradient fill being edited on the canvas: selected layer + fill index (only while its Fill section is open). */
fun EditorState.gradientTarget(): Pair<Node, Int>? {
    if (!dockOpen || dockSection != Section.FILL || editingPathId != null) return null
    val n = selectedNodes.singleOrNull() ?: return null
    val i = n.fills.indexOfFirst { it.visible && it.type != FillType.SOLID }
    return if (i >= 0) n to i else null
}

/** Gradient handle positions on screen (start/centre, end/edge). */
fun EditorState.gradientHandlesOnScreen(): List<Offset>? {
    val (n, i) = gradientTarget() ?: return null
    val (a, b) = n.fills[i].handles(n)
    val c = n.center()
    return listOf(toScreen(rotatePoint(a, c, n.rotation)), toScreen(rotatePoint(b, c, n.rotation)))
}

fun EditorState.gradientHandleAt(screen: Offset): Int? {
    val hs = gradientHandlesOnScreen() ?: return null
    val r = 22f * density
    return hs.indices.minByOrNull { (hs[it] - screen).getDistance() }?.takeIf { (hs[it] - screen).getDistance() < r }
}

fun EditorState.moveGradientHandle(which: Int, world: Offset) {
    val (n, i) = gradientTarget() ?: return
    val f = n.fills[i]
    val (a, b) = f.handles(n)
    var l = rotatePoint(world, n.center(), -n.rotation)
    fun norm(p: Offset) = Pt(if (n.w > 0f) (p.x - n.x) / n.w else 0f, if (n.h > 0f) (p.y - n.y) / n.h else 0f)
    var snapped = false
    if (settings.smartGuides) {
        // Magnet: edges, centre lines and corners of the layer…
        val th = 10f * density / scale
        val xs = listOf(n.x, n.x + n.w / 2f, n.x + n.w)
        val ys = listOf(n.y, n.y + n.h / 2f, n.y + n.h)
        xs.minByOrNull { kotlin.math.abs(it - l.x) }?.let { if (kotlin.math.abs(it - l.x) < th) { l = Offset(it, l.y); snapped = true } }
        ys.minByOrNull { kotlin.math.abs(it - l.y) }?.let { if (kotlin.math.abs(it - l.y) < th) { l = Offset(l.x, it); snapped = true } }
        // …and 45° steps around the other handle
        if (!snapped) {
            val other = if (which == 0) b else a
            val d = l - other
            val len = d.getDistance()
            if (len > th) {
                val ang = kotlin.math.atan2(d.y, d.x) * 180f / kotlin.math.PI.toFloat()
                val step = kotlin.math.round(ang / 45f) * 45f
                if (kotlin.math.abs(ang - step) < 4f) {
                    val rad = step * kotlin.math.PI.toFloat() / 180f
                    l = other + Offset(kotlin.math.cos(rad) * len, kotlin.math.sin(rad) * len)
                    snapped = true
                }
            }
        }
    }
    if (snapped != gradientSnapped) {
        gradientSnapped = snapped
        if (snapped) app.maket.ui.Haptics.play(app.maket.ui.Haptic.TICK)
    }
    val from = if (which == 0) norm(l) else norm(a)
    val to = if (which == 1) norm(l) else norm(b)
    val nf = f.copy(from = from, to = to)
    setNodes(nodes.map { if (it.id == n.id) it.copy(fills = it.fills.mapIndexed { j, ff -> if (j == i) nf else ff }) else it })
}

private var gradientSnapped = false
