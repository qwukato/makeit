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
    val l = rotatePoint(world, n.center(), -n.rotation)
    fun norm(p: Offset) = Pt(if (n.w > 0f) (p.x - n.x) / n.w else 0f, if (n.h > 0f) (p.y - n.y) / n.h else 0f)
    val from = if (which == 0) norm(l) else norm(a)
    val to = if (which == 1) norm(l) else norm(b)
    val nf = f.copy(from = from, to = to)
    setNodes(nodes.map { if (it.id == n.id) it.copy(fills = it.fills.mapIndexed { j, ff -> if (j == i) nf else ff }) else it })
}
