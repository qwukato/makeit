package app.maket.editor

import androidx.compose.ui.geometry.Offset
import app.maket.model.LayoutDirection
import app.maket.model.Node

import app.maket.model.SavedComponent

import app.maket.model.descendantIds
import app.maket.model.newId
import app.maket.model.normalized
import app.maket.model.topLevelOf
import app.maket.model.unionBounds
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import app.maket.ui.tr
import kotlin.math.roundToInt

/** Fresh ids for a copied subtree, keeping parent links inside it. */
fun List<Node>.withFreshIds(newParent: String?): List<Node> {
    val ids = associate { it.id to newId() }
    return map { n -> n.copy(id = ids.getValue(n.id), parentId = n.parentId?.let { ids[it] } ?: newParent) }
}

/** Places ready-made nodes (top-left at 0,0) at the centre of the view, inside the frame under it if any. */
fun EditorState.insertNodes(raw: List<Node>, name: String? = null) {
    if (raw.isEmpty()) return
    val prepared = fitTexts(raw).normalized()
    val roots = prepared.filter { r -> prepared.none { it.id == r.parentId } }
    val b = unionBounds(roots) ?: return
    val center = toWorld(canvasCenter())
    val frame = frameAt(center, emptySet())?.takeIf { it.layout == null || it.layout.direction == LayoutDirection.NONE }
    var dx = center.x - b.center.x
    var dy = center.y - b.center.y
    if (frame != null) {
        // Keep it inside the frame when it fits
        if (b.width <= frame.w) dx = dx.coerceIn(frame.x - b.left, frame.x + frame.w - b.right)
        if (b.height <= frame.h) dy = dy.coerceIn(frame.y - b.top, frame.y + frame.h - b.bottom)
    }
    dx = dx.roundToInt().toFloat()
    dy = dy.roundToInt().toFloat()
    val placed = prepared.withFreshIds(frame?.id).map { it.copy(x = it.x + dx, y = it.y + dy) }
    val rootIds = placed.filter { r -> placed.none { it.id == r.parentId } }.map { it.id }
    val named = if (name != null && rootIds.size == 1) placed.map { if (it.id == rootIds[0]) it.copy(name = name) else it } else placed
    commit(nodes + named)
    selection = rootIds.toSet()
    tool = Tool.SELECT
    dockOpen = false
    Haptics.play(Haptic.CONFIRM)
}

fun EditorState.insertLibraryItem(item: LibItem) {
    insertNodes(item.build(Offset.Zero))
    toast(tr("${item.title()} added", "Добавлено: ${item.title()}"))
}

/** Saves the selection to this file's component library. */
fun EditorState.saveSelectionAsComponent() {
    val map = nodeMap
    val tops = map.topLevelOf(selection).mapNotNull { map[it] }
    if (tops.isEmpty()) {
        toast(tr("Select something to make a component", "Выделите что-нибудь, чтобы создать компонент"))
        return
    }
    val all = tops.flatMap { t -> listOf(t) + nodes.filter { it.id in nodes.descendantIds(t.id) } }
    val b = unionBounds(tops) ?: return
    val local = all.map { n ->
        val p = if (tops.any { it.id == n.id }) null else n.parentId
        n.copy(x = n.x - b.left, y = n.y - b.top, parentId = p)
    }
    val name = tops.singleOrNull()?.name ?: tr("Component", "Компонент") + " ${document.components.size + 1}"
    val comp = SavedComponent(newId(), name, local, b.width, b.height)
    checkpoint()
    document = document.copy(components = document.components + comp)
    Haptics.play(Haptic.CONFIRM)
    toast(tr("“$name” saved to Components", "«$name» сохранён в компоненты"))
}

fun EditorState.insertSavedComponent(c: SavedComponent) {
    insertNodes(c.nodes, c.name)
}

fun EditorState.deleteSavedComponent(id: String) {
    checkpoint()
    document = document.copy(components = document.components.filterNot { it.id == id })
    Haptics.play(Haptic.CONFIRM)
}

fun EditorState.renameSavedComponent(id: String, name: String) {
    if (name.isBlank()) return
    checkpoint()
    document = document.copy(components = document.components.map { if (it.id == id) it.copy(name = name.trim()) else it })
}

