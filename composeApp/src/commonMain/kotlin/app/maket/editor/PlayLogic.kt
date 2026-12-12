package app.maket.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import app.maket.model.Fill
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.StrokeStyle
import app.maket.model.bounds
import app.maket.model.descendantIds
import app.maket.model.hitSelf
import app.maket.model.normalized
import app.maket.model.resizeComponent
import app.maket.model.rotateSubtree
import app.maket.model.center
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// ------------------------------------------------------------------------------------------------
// What every Material 3 component does when it's pressed in Play mode. Pure functions over the
// node list (no UI), so each behaviour is tested by pressing every library component headlessly.
//
// Words used here:
//  - root: the component as placed from the library (has libKey);
//  - unit: the part under the finger that reacts on its own — a navigation item, a tab, a menu row,
//    a radio row, a segment — or the whole component when it has no parts;
//  - container: the shape the state layer, ripple and press morph follow (a button's pill, a chip,
//    a navigation item's indicator…). Null when the unit has no shape (text button, list row).

class PlayHit(
    val root: Node?,
    val unit: Node,
    val container: Node?,
    /** The unit's siblings of the same kind (itself included), in order; empty when it stands alone. */
    val items: List<Node>,
) {
    val index: Int get() = items.indexOfFirst { it.id == unit.id }
}

/** What a tap leads to beyond changing the nodes. */
class TapOutcome(
    val nodes: List<Node>,
    val back: Boolean = false,
    /** A text layer (or a text field component) to type into. */
    val edit: String? = null,
    /** Whether the component took the tap for itself (then a reaction on it doesn't run). */
    val consumed: Boolean = false,
)

private fun Node.box(): Rect = bounds()

/** The deepest visible layer under [w] inside [frameId], and its chain of parents up to the frame. */
fun hitChain(nodes: List<Node>, frameId: String, w: Offset): List<Node> {
    val tree = buildTree(nodes)
    fun visit(list: List<Node>): Node? {
        for (n in list.asReversed()) {
            if (!n.visible || n.opacity <= 0.01f) continue
            val kids = tree[n.id].orEmpty()
            if (kids.isNotEmpty() && !(n.type == NodeType.FRAME && n.clip && !n.hitSelf(w, 0f))) visit(kids)?.let { return it }
            if (n.hitSelf(w, 3f)) return n
        }
        return null
    }
    val map = nodes.associateBy { it.id }
    val out = ArrayList<Node>()
    var hit = visit(tree[frameId].orEmpty())
    while (hit != null && hit.id != frameId) { out += hit; hit = hit.parentId?.let { map[it] } }
    return out
}

/** Siblings that look like one kind of thing: same type, about the same size across the row. */
private fun sameKind(a: Node, b: Node): Boolean {
    if (a.type != b.type) return false
    val dh = abs(a.h - b.h)
    val dw = abs(a.w - b.w)
    return (dh <= 2f && (a.type != NodeType.TEXT || dw <= max(a.w, b.w))) || (dw <= 2f && dh <= max(a.h, b.h) * 0.5f)
}

private fun itemsAround(n: Node, tree: Map<String?, List<Node>>): List<Node> {
    val sibs = tree[n.parentId].orEmpty().filter { it.visible && sameKind(it, n) }
    return if (sibs.size >= 2) sibs else emptyList()
}

private fun Node.hasShape() = fills.any { it.visible } || strokes.any { it.visible && it.width > 0f }

/** A switch's look: a pill about 52×32 with a round thumb inside. */
fun Node.isSwitchLike(tree: Map<String?, List<Node>>): Boolean =
    type == NodeType.FRAME && w in 40f..64f && h in 24f..40f && cornerRadius >= h / 2f - 1f &&
        tree[id].orEmpty().any { it.type == NodeType.ELLIPSE || (it.w == it.h && it.cornerRadius >= it.w / 2f - 0.5f) }

/** Finds what reacts under [w]: a layer with an interaction, else the part of a library component. */
fun playHit(nodes: List<Node>, frameId: String, w: Offset): PlayHit? {
    val chain = hitChain(nodes, frameId, w)
    if (chain.isEmpty()) return null
    val tree = buildTree(nodes)
    val root = chain.lastOrNull { it.libKey != null }
    val reactive = chain.firstOrNull { it.reaction != null }
    // A switch anywhere (a side sheet's filters, say) is its own unit
    chain.firstOrNull { it.isSwitchLike(tree) }?.let { sw -> return PlayHit(root, sw, sw, emptyList()) }
    if (reactive != null && (root == null || chain.indexOf(reactive) >= chain.indexOf(root))) {
        return PlayHit(root, reactive, if (reactive.hasShape()) reactive else null, emptyList())
    }
    if (root == null) return reactive?.let { PlayHit(null, it, if (it.hasShape()) it else null, emptyList()) }
    // The outermost repeated part below the root: a nav item, a tab, a row, a segment, a day…
    val below = chain.takeWhile { it.id != root.id }
    var unit: Node = root
    var items: List<Node> = emptyList()
    for (n in below.asReversed()) {
        val its = itemsAround(n, tree)
        if (its.isNotEmpty() && (n.type == NodeType.FRAME || n.type == NodeType.GROUP || n.type == NodeType.TEXT ||
                (n.type == NodeType.PATH && n.name.startsWith("Icon")))
        ) { unit = n; items = its; break }
    }
    if (reactive != null && unit.id != reactive.id && chain.indexOf(reactive) > chain.indexOf(unit)) {
        return PlayHit(root, reactive, if (reactive.hasShape()) reactive else null, emptyList())
    }
    val container = when {
        unit.hasShape() && unit.type != NodeType.TEXT && !(unit.type == NodeType.PATH) -> unit
        // An item whose shape is a child (a navigation item's indicator pill)
        else -> tree[unit.id].orEmpty().firstOrNull { it.type == NodeType.FRAME && it.hasShape() && it.w >= unit.w * 0.5f }
    }
    return PlayHit(root, unit, container, items)
}

// ------------------------------------------------------------------ press look

/** How strongly the unit shrinks while pressed (Material 3 Expressive "squish"). */
fun pressScaleFor(hit: PlayHit): Float = when {
    hit.root?.libKey in setOf("p-card", "card-elevated", "card-filled", "card-outlined", "dialog", "sheet", "side-sheet", "m3e-carousel") && hit.unit.id == hit.root?.id -> 0.985f
    hit.unit.w > 240f || hit.unit.h > 160f -> 0.98f
    else -> 0.94f
}

/**
 * The pressed look at [p] (0 = resting, 1 = fully pressed): round containers morph toward a squarer
 * shape (M3 Expressive buttons), a switch's thumb grows, a slider's handle narrows.
 */
fun pressedLook(nodes: List<Node>, hit: PlayHit, p: Float): List<Node> {
    if (p <= 0.001f) return nodes
    val c = hit.container
    val tree by lazy { buildTree(nodes) }
    val thumbId = if (c != null && c.isSwitchLike(tree)) tree[c.id].orEmpty().firstOrNull { it.w == it.h }?.id else null
    val handleId = if (hit.root?.libKey == "p-slider") nodes.firstOrNull { it.parentId == hit.root.id && it.name == "Handle" }?.id else null
    return nodes.map { n ->
        when {
            n.id == thumbId -> {
                val d = n.w + (28f - n.w) * p
                n.copy(x = n.x + (n.w - d) / 2f, y = n.y + (n.h - d) / 2f, w = d, h = d, cornerRadius = d / 2f)
            }
            n.id == handleId -> { val nw = n.w - 2f * p; n.copy(x = n.x + (n.w - nw) / 2f, w = nw) }
            c != null && n.id == c.id && thumbId == null && n.type != NodeType.ELLIPSE -> {
                val full = min(n.w, n.h) / 2f
                val r = n.cornerRadius
                // Pill / circle → rounded square; squarer shapes soften a little less
                val target = if (r >= full - 1f) max(min(n.w, n.h) * 0.26f, 8f) else r * 0.75f
                n.copy(cornerRadius = r + (target - r) * p, cornerRadii = if (n.cornerRadii.size == 4) n.cornerRadii.map { it + (target - it) * p } else n.cornerRadii)
            }
            else -> n
        }
    }
}

/** The state-layer shape for [hit] in [nodes] (after the press look): an outline to clip to. */
fun stateLayerRect(nodes: List<Node>, hit: PlayHit): Pair<Rect, Float> {
    val byId = nodes.associateBy { it.id }
    val c = hit.container?.let { byId[it.id] }
    if (c != null) {
        // Small toggles (checkbox box, radio dot, switch thumb) get the round 40 dp target around them
        val tree = buildTree(nodes)
        if (c.isSwitchLike(tree)) {
            val th = tree[c.id].orEmpty().firstOrNull { it.w == it.h } ?: c
            val cc = th.box().center
            return Rect(cc.x - 20f, cc.y - 20f, cc.x + 20f, cc.y + 20f) to 20f
        }
        if (c.w <= 26f && c.h <= 26f) {
            val cc = c.box().center
            return Rect(cc.x - 20f, cc.y - 20f, cc.x + 20f, cc.y + 20f) to 20f
        }
        val r = if (c.cornerRadii.size == 4) c.cornerRadii.average().toFloat() else c.cornerRadius
        return c.box() to r
    }
    val u = byId[hit.unit.id] ?: hit.unit
    // Radio / checkbox rows: the target circle around the control at the start of the row
    val tree = buildTree(nodes)
    tree[u.id].orEmpty().firstOrNull { it.w in 16f..26f && it.h in 16f..26f && it.type != NodeType.TEXT }?.let { ctl ->
        val cc = ctl.box().center
        return Rect(cc.x - 20f, cc.y - 20f, cc.x + 20f, cc.y + 20f) to 20f
    }
    if (u.type == NodeType.PATH || (u.w <= 48f && u.h <= 48f)) {
        val cc = u.box().center
        val r = max(20f, max(u.w, u.h) / 2f + 8f)
        return Rect(cc.x - r, cc.y - r, cc.x + r, cc.y + r) to r
    }
    if (u.type == NodeType.TEXT) {
        val b = u.box()
        val r = min(20f, (b.height + 16f) / 2f)
        return Rect(b.left - 12f, b.top - 8f, b.right + 12f, b.bottom + 8f) to r
    }
    return u.box() to min(16f, u.cornerRadius.takeIf { it > 0f } ?: 12f)
}

// ------------------------------------------------------------------ taps

/** M3 role colours, in the current scheme (wallpaper / accent / lavender). */
private fun role(c: Long): Long = DesignColors.roles[c] ?: c

private fun toggleSwitch(nodes: List<Node>, sw: Node): List<Node> {
    val tree = buildTree(nodes)
    val thumb = tree[sw.id].orEmpty().firstOrNull { it.w == it.h } ?: return nodes
    val on = thumb.box().center.x > sw.x + sw.w / 2f
    val icon = tree[sw.id].orEmpty().firstOrNull { it.type == NodeType.PATH }
    val d = if (!on || icon != null) 24f else 16f
    val nx = if (!on) sw.x + sw.w - 4f - d else sw.x + if (icon != null) 4f else 8f
    return nodes.map { n ->
        when (n.id) {
            sw.id -> n.copy(
                fills = listOf(Fill(role(if (!on) M3.primary else M3.surfaceHighest))),
                strokes = if (!on) emptyList() else listOf(StrokeStyle(role(M3.outline), 2f, align = 1)),
            )
            thumb.id -> n.copy(x = nx, y = sw.y + (sw.h - d) / 2f, w = d, h = d, cornerRadius = d / 2f, fills = listOf(Fill(role(if (!on) M3.onPrimary else M3.outline))))
            icon?.id -> n.copy(x = nx + (d - n.w) / 2f, fills = listOf(Fill(role(if (!on) M3.onPrimaryContainer else M3.surfaceHighest))))
            else -> n
        }
    }
}

/** The look of a subtree, layer by layer in order (what makes one item "selected"). */
private fun styleOf(list: List<Node>): List<String> = list.map { n ->
    "${n.type}|" + n.fills.filter { it.visible }.joinToString { it.color.toString() } + "|" + n.strokes.filter { it.visible }.joinToString { it.color.toString() + ":" + it.width } + "|" + n.fontWeight
}

private fun subtree(nodes: List<Node>, root: Node): List<Node> {
    val ids = nodes.descendantIds(root.id)
    return listOf(root) + nodes.filter { it.id in ids }
}

/**
 * Moves "selected" from one item to another in a group whose items are built alike (tabs, segments,
 * radio rows, rail / drawer / menu items, days): the tapped item takes the selected item's colours
 * and weights, the old one takes the plain look; parts only the selected item has (a check, an
 * indicator) move over to the new one, keeping their identity so they glide.
 */
fun moveSelection(nodes: List<Node>, items: List<Node>, tapped: Node): List<Node> {
    if (items.size < 2) return nodes
    val subs = items.map { subtree(nodes, it) }
    val looks = subs.map { styleOf(it) }
    val counts = looks.groupingBy { it }.eachCount()
    val plainLook = counts.maxByOrNull { it.value }?.key ?: return nodes
    val selIdx = looks.indexOfFirst { it != plainLook }
    val tapIdx = items.indexOfFirst { it.id == tapped.id }
    if (selIdx < 0 || tapIdx < 0 || selIdx == tapIdx) return nodes
    val sel = subs[selIdx]
    val tap = subs[tapIdx]
    val plain = subs[looks.indexOf(plainLook)]
    val byName = { list: List<Node>, root: Node ->
        val m = HashMap<String, Node>()
        val tree = buildTree(list)
        fun walk(n: Node, path: String) {
            m[path] = n
            val seen = HashMap<String, Int>()
            tree[n.id].orEmpty().forEach { c -> val i = seen.getOrElse(c.name) { 0 }; seen[c.name] = i + 1; walk(c, "$path/${c.name}#$i") }
        }
        walk(root, "")
        m
    }
    val selMap = byName(sel, items[selIdx])
    val tapMap = byName(tap, tapped)
    val plainMap = byName(plain, items[looks.indexOf(plainLook)])
    val changes = HashMap<String, Node>()
    // Same parts: swap their looks
    for ((path, s) in selMap) {
        val t = tapMap[path] ?: continue
        val pl = plainMap[path] ?: t
        changes[t.id] = t.copy(fills = s.fills, strokes = s.strokes, fontWeight = s.fontWeight, effects = s.effects)
        changes[s.id] = s.copy(fills = pl.fills, strokes = pl.strokes, fontWeight = pl.fontWeight, effects = pl.effects)
    }
    // Parts only the selected item has move to the tapped one (same place inside it)
    val dx = tapped.x - items[selIdx].x
    val dy = tapped.y - items[selIdx].y
    val extraIds = HashSet<String>()
    for ((path, s) in selMap) {
        if (path.isEmpty() || tapMap.containsKey(path)) continue
        val parentPath = path.substringBeforeLast('/')
        if (selMap[parentPath]?.id in extraIds) continue
        val newParent = tapMap[parentPath] ?: continue
        val moving = listOf(s) + subtree(nodes, s).drop(1)
        moving.forEach { m -> extraIds += m.id; changes[m.id] = (changes[m.id] ?: m).let { c -> c.copy(x = c.x + dx, y = c.y + dy, parentId = if (m.id == s.id) newParent.id else c.parentId) } }
    }
    // Indicators beside the items (a tab's underline, a rail's pill) follow too
    val itemIds = items.map { it.id }.toSet()
    val sb = items[selIdx].box()
    nodes.filter { it.parentId == items[selIdx].parentId && it.id !in itemIds && it.visible }.forEach { o ->
        val ob = o.box()
        val under = ob.height <= 6f && ob.left >= sb.left - 8f && ob.right <= sb.right + 8f && ob.top >= sb.top - 2f
        val behind = ob.left >= sb.left - 12f && ob.right <= sb.right + 12f && ob.top >= sb.top - 12f && ob.bottom <= sb.bottom + 12f && o.hasShape()
        if (under || behind) {
            (listOf(o) + subtree(nodes, o).drop(1)).forEach { m -> changes[m.id] = m.copy(x = m.x + dx, y = m.y + dy) }
        }
    }
    if (changes.isEmpty()) return nodes
    // Order: moved parts go to the end of their new parent's children (drawn on top)
    val out = nodes.map { changes[it.id] ?: it }
    return out.normalized()
}

/** A multi-select chip set (filter chips): the tapped chip flips between the two looks. */
private fun toggleLook(nodes: List<Node>, items: List<Node>, tapped: Node): List<Node> {
    val subs = items.map { subtree(nodes, it) }
    val looks = subs.map { styleOf(it) }
    val distinct = looks.distinct()
    if (distinct.size < 2) return nodes
    val ti = items.indexOfFirst { it.id == tapped.id }
    val other = looks.indexOfFirst { it != looks[ti] }
    if (other < 0) return nodes
    return moveSelectionPair(nodes, items[other], tapped, items)
}

/** Gives [to] the look of [from]; a check icon only [from] has is copied in, one only [to] has goes. */
private fun moveSelectionPair(nodes: List<Node>, from: Node, to: Node, items: List<Node>): List<Node> {
    val a = subtree(nodes, from)
    val b = subtree(nodes, to)
    val changes = HashMap<String, Node>()
    val bByName = b.groupBy { it.name }
    for (n in a) {
        val t = bByName[n.name]?.firstOrNull() ?: continue
        changes[t.id] = t.copy(fills = n.fills, strokes = n.strokes, fontWeight = n.fontWeight)
    }
    val out = nodes.map { changes[it.id] ?: it }.toMutableList()
    val check = a.firstOrNull { it.type == NodeType.PATH && it.parentId == from.id && b.none { x -> x.name == it.name } }
    val drop = b.firstOrNull { it.type == NodeType.PATH && it.parentId == to.id && a.none { x -> x.name == it.name } }
    if (check != null) {
        // Right after the chip itself: first among its children, so auto layout puts it before the label
        val i = out.indexOfFirst { it.id == to.id }
        out.add(i + 1, check.copy(id = check.id + "-" + to.id, parentId = to.id, x = to.x + (check.x - from.x), y = to.y + (check.y - from.y)))
    } else if (drop != null) out.removeAll { it.id == drop.id }
    return out.normalized()
}

/**
 * Taps on a library component without its own settings, or parts of any component: selection in
 * groups, switches, chevrons that flip, snackbars and dialogs that go away.
 */
fun tapStatic(nodes: List<Node>, hit: PlayHit): TapOutcome {
    val tree = buildTree(nodes)
    val root = hit.root
    val key = root?.libKey
    val unit = hit.unit
    if (unit.isSwitchLike(tree)) return TapOutcome(toggleSwitch(nodes, unit), consumed = true)
    when (key) {
        "chip-filter" -> if (hit.items.size >= 2) return TapOutcome(toggleLook(nodes, hit.items, unit), consumed = true)
        "segmented", "tabs", "radio", "rail", "m3e-rail-expanded", "drawer", "date-picker", "menu", "icon-buttons-group" ->
            if (hit.items.size >= 2) return TapOutcome(moveSelection(nodes, hit.items, unit), consumed = true)
        "m3e-split", "m3e-segmented-list" -> {
            // The chevron of the tapped part flips (opens / closes)
            val chevron = (listOf(unit) + subtree(nodes, unit)).lastOrNull { it.type == NodeType.PATH && (it.name.contains("Expand") || it.name.contains("Arrow") || it.name.contains("Keyboard")) }
            if (chevron != null) return TapOutcome(nodes.map { if (it.id == chevron.id) it.copy(rotation = if (it.rotation == 0f) 180f else 0f) else it }, consumed = true)
        }
        "snackbar", "dialog", "banner", "tooltip" -> if (root != null && (unit.id != root.id || key == "snackbar" || key == "banner")) {
            // Its action dismisses it
            return TapOutcome(nodes.map { if (it.id == root.id) it.copy(visible = false) else it }, consumed = true)
        }
        "search", "m3e-search-app-bar", "tf-error", "tf-filled", "tf-outlined" -> {
            val textNode = subtree(nodes, root!!).filter { it.type == NodeType.TEXT }.maxByOrNull { it.fontSize * 1000 + it.w }
            if (textNode != null) return TapOutcome(nodes, edit = textNode.id, consumed = true)
        }
        "topbar", "topbar-large" -> if (root != null && unit.type == NodeType.PATH && unit.x - root.x < 64f && unit.name.contains("Arrow")) return TapOutcome(nodes, back = true, consumed = true)
    }
    // Any group of alike items that shows one as selected (tabs, segments, menus built by hand…)
    if (hit.items.size >= 2) {
        val looks = hit.items.map { styleOf(subtree(nodes, it)) }
        val unique = looks.filter { l -> looks.count { it == l } == 1 }
        if (looks.distinct().size == 2 && unique.size == 1) {
            return TapOutcome(moveSelection(nodes, hit.items, unit), consumed = true)
        }
    }
    return TapOutcome(nodes)
}

// ------------------------------------------------------------------ configurable components

/**
 * Rebuilds a configurable component with new settings, keeping the identity of every part that still
 * exists (matched by its place and name), so the change can glide instead of jumping.
 */
fun List<Node>.withComponentProps(rootId: String, props: Map<String, String>, fit: (List<Node>) -> List<Node>): List<Node> {
    val root = firstOrNull { it.id == rootId } ?: return this
    val comp = componentFor(root.libKey) ?: return this
    val ids = setOf(rootId) + descendantIds(rootId)
    val old = filter { it.id in ids }
    val built = comp.build(Offset(root.x, root.y), props.filterKeys { !it.startsWith("_") }).themed()
    val rootNew = built.first { r -> built.none { it.id == r.parentId } }
    var adjusted = built.map {
        if (it.id == rootNew.id) it.copy(
            id = rootId, parentId = root.parentId, libKey = comp.id, libProps = props,
            rotation = 0f, opacity = root.opacity, name = root.name, visible = root.visible, reaction = root.reaction,
        ) else if (it.parentId == rootNew.id) it.copy(parentId = rootId) else it
    }
    val fw = props["_w"]?.toFloatOrNull()
    val fh = props["_h"]?.toFloatOrNull()
    if (fw != null && fh != null) {
        val r0 = fit(adjusted).normalized().first { it.id == rootId }
        adjusted = fit(adjusted).normalized().resizeComponent(rootId, Rect(r0.x, r0.y, r0.x + fw, r0.y + fh))
    }
    var prepared = fit(adjusted).normalized()
    if (root.rotation != 0f) prepared = prepared.rotateSubtree(prepared.map { it.id }.toSet(), prepared.first { it.id == rootId }.center(), root.rotation)
    // Same part, same id
    val anchor: (Node) -> String? = { n -> if (n.id == rootId) "root" else null }
    val oldKeys = playKeys(old, anchor)
    val newKeys = playKeys(prepared, anchor)
    val oldByKey = old.associateBy { oldKeys[it.id] }
    val remap = HashMap<String, String>()
    for (n in prepared) {
        val o = oldByKey[newKeys[n.id]] ?: continue
        if (o.type == n.type && o.id != n.id) remap[n.id] = o.id
    }
    if (remap.isNotEmpty()) prepared = prepared.map { n -> n.copy(id = remap[n.id] ?: n.id, parentId = n.parentId?.let { remap[it] ?: it }) }
    val idx = indexOfFirst { it.id == rootId }
    val rest = filter { it.id !in ids }.toMutableList()
    rest.addAll(take(idx).count { it.id !in ids }, prepared)
    return rest
}


/** Keys by place and name (the n-th "Handle" in the same parent); [anchor] fixes some keys. */
fun playKeys(list: List<Node>, anchor: (Node) -> String?): Map<String, String> {
    val byId = list.associateBy { it.id }
    val byParent = list.groupBy { it.parentId }
    val keys = HashMap<String, String>()
    fun keyOf(n: Node): String {
        keys[n.id]?.let { return it }
        val k = anchor(n) ?: run {
            val p = n.parentId?.let { byId[it] }
            val prefix = if (p == null) "" else keyOf(p)
            val same = byParent[n.parentId].orEmpty().filter { it.name == n.name }
            "$prefix/${n.name}#${same.indexOf(n)}"
        }
        keys[n.id] = k
        return k
    }
    list.forEach { keyOf(it) }
    return keys
}

/** A tap on [hit]: configurable components change their settings, the rest go through [tapStatic]. */
fun tapComponent(nodes: List<Node>, hit: PlayHit, w: Offset, fit: (List<Node>) -> List<Node>): TapOutcome {
    val tree = buildTree(nodes)
    if (hit.unit.isSwitchLike(tree) && hit.root?.libKey != "p-switch") return tapStatic(nodes, hit)
    val root = hit.root ?: return TapOutcome(nodes)
    val comp = componentFor(root.libKey) ?: return tapStatic(nodes, hit)
    val p = comp.defaults + root.libProps
    fun set(vararg kv: Pair<String, String>) = TapOutcome(nodes.withComponentProps(root.id, p + kv, fit), consumed = true)
    fun flip(k: String) = (p[k] != "true").toString()
    return when (root.libKey) {
        "p-switch" -> if (p["disabled"] == "true") TapOutcome(nodes, consumed = true) else set("checked" to flip("checked"))
        "p-checkbox" -> set("state" to if (p["state"] == "off") "checked" else "off")
        "p-chip" -> when (p["type"]) {
            "filter" -> set("selected" to flip("selected"))
            // An input chip's ✕ removes it
            "input" -> if (w.x > root.x + root.w - 36f) TapOutcome(nodes.map { if (it.id == root.id) it.copy(visible = false) else it }, consumed = true) else set("selected" to flip("selected"))
            else -> TapOutcome(nodes)
        }
        "p-button", "p-icon-button" -> if (p["toggle"] == "true") set("selected" to flip("selected")) else TapOutcome(nodes)
        "p-navbar" -> {
            val n = (p["count"]?.toFloatOrNull() ?: 4f).toInt().coerceAtLeast(1)
            val i = ((w.x - root.x) / (root.w / n)).toInt().coerceIn(0, n - 1)
            set("selected" to (i + 1).toString())
        }
        "p-toolbar", "p-button-group" -> {
            val i = hit.index
            if (i >= 0 && hit.items.size >= 2) set("selected" to (i + 1).toString()) else TapOutcome(nodes)
        }
        "p-fab-menu" -> {
            // The close button folds the menu away (and back): items fade, the ✕ turns into +
            val kids = tree[root.id].orEmpty()
            val fab = kids.lastOrNull() ?: return TapOutcome(nodes)
            val inFab = w.x >= fab.x && w.y >= fab.y && w.x <= fab.x + fab.w && w.y <= fab.y + fab.h
            if (!inFab) return TapOutcome(nodes)
            val open = kids.dropLast(1).any { it.visible }
            val icon = tree[fab.id].orEmpty().firstOrNull { it.type == NodeType.PATH }
            TapOutcome(nodes.map { n ->
                when {
                    n.parentId == root.id && n.id != fab.id -> n.copy(visible = !open)
                    n.id == icon?.id -> n.copy(rotation = if (open) 45f else 0f)
                    n.id == fab.id -> n.copy(cornerRadius = if (open) 16f else fab.h / 2f)
                    else -> n
                }
            }, consumed = true)
        }
        "p-top-bar" -> if ((p["nav"] ?: "back") == "back" && w.x - root.x < 56f) TapOutcome(nodes, back = true, consumed = true) else TapOutcome(nodes)
        "p-text-field" -> TapOutcome(nodes, edit = root.id, consumed = true)
        "p-slider" -> TapOutcome(nodes, consumed = true)
        else -> tapStatic(nodes, hit)
    }
}
