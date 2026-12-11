package app.maket.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.maket.model.Fill
import app.maket.model.FillType
import app.maket.model.Node
import app.maket.model.NodeType
import app.maket.model.ProtoAction
import app.maket.model.ProtoAnim
import app.maket.model.ProtoTrigger
import app.maket.model.Reaction
import app.maket.model.center
import app.maket.model.descendantIds
import app.maket.model.hitSelf
import app.maket.model.normalized
import app.maket.model.resizeComponent
import app.maket.model.rotateSubtree
import app.maket.platform.PlatformBackHandler
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import app.maket.ui.components.DropdownMenu
import app.maket.ui.components.Tip
import app.maket.ui.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

// ------------------------------------------------------------------------------------------------
// Play mode: the page's frames run as an app. Reactions open frames with transitions (including a
// Smart animate that morphs layers of the same name), every Material 3 component from the library
// works, presses ripple, hovers glow — and nothing in the document changes.

/** M3 emphasized easing: what Material uses for screen transitions. */
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Whether [n] reacts in Play mode: its own interaction, or any component from the library. */
private fun Node.isHotspot() = reaction != null || libKey != null

/**
 * Rebuilds a configurable component with new settings inside a plain list of nodes (Play mode works on
 * its own copy of the page: no document change, no undo step).
 */
private fun List<Node>.withComponentProps(rootId: String, props: Map<String, String>, fit: (List<Node>) -> List<Node>): List<Node> {
    val root = firstOrNull { it.id == rootId } ?: return this
    val comp = componentFor(root.libKey) ?: return this
    val ids = setOf(rootId) + descendantIds(rootId)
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
        adjusted = fit(adjusted).normalized().resizeComponent(rootId, androidx.compose.ui.geometry.Rect(r0.x, r0.y, r0.x + fw, r0.y + fh))
    }
    var prepared = fit(adjusted).normalized()
    if (root.rotation != 0f) prepared = prepared.rotateSubtree(prepared.map { it.id }.toSet(), prepared.first { it.id == rootId }.center(), root.rotation)
    val idx = indexOfFirst { it.id == rootId }
    val rest = filter { it.id !in ids }.toMutableList()
    rest.addAll(take(idx).count { it.id !in ids }, prepared)
    return rest
}

// ------------------------------------------------------------------ smart animate

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

private fun lerpColor(a: Long, b: Long, t: Float): Long {
    fun ch(c: Long, s: Int) = ((c shr s) and 0xFF).toFloat()
    fun mix(s: Int) = lerp(ch(a, s), ch(b, s), t).toLong().coerceIn(0, 255) shl s
    return mix(24) or mix(16) or mix(8) or mix(0)
}

private fun lerpFills(a: List<Fill>, b: List<Fill>, t: Float): List<Fill> =
    if (a.size != b.size) b else b.mapIndexed { i, f ->
        val o = a[i]
        if (o.type == FillType.SOLID && f.type == FillType.SOLID) f.copy(color = lerpColor(o.color, f.color, t)) else f
    }

/**
 * Keys that survive a rebuild: layers are matched by their place in the tree and their name
 * (the n-th "Handle" inside the same parent), the way Figma's Smart animate matches layers.
 * [anchor] gives fixed keys to some layers (a component's root, the frame itself).
 */
private fun keysOf(list: List<Node>, anchor: (Node) -> String?): Map<String, String> {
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

/**
 * The list [to] on its way from [from] (0 → 1): matched layers glide and change colour, new ones fade
 * in, gone ones fade out. [shift] moves [from]'s layers into [to]'s space (frame-to-frame Smart animate).
 */
private fun blend(
    from: List<Node>, to: List<Node>, t: Float,
    fromKeys: Map<String, String>, toKeys: Map<String, String>,
    shift: Offset = Offset.Zero,
): List<Node> {
    if (t >= 1f) return to
    val fromByKey = HashMap<String, Node>()
    from.forEach { n -> fromByKey[fromKeys[n.id] ?: n.id] = n }
    val toKeySet = HashSet<String>()
    val toIdByKey = HashMap<String, String>()
    val out = ArrayList<Node>(to.size + 8)
    for (n in to) {
        val k = toKeys[n.id] ?: n.id
        toKeySet += k
        toIdByKey[k] = n.id
        val o = fromByKey[k]
        out += if (o == null) n.copy(opacity = n.opacity * t) else n.copy(
            x = lerp(o.x + shift.x, n.x, t), y = lerp(o.y + shift.y, n.y, t),
            w = lerp(o.w, n.w, t), h = lerp(o.h, n.h, t),
            rotation = lerp(o.rotation, n.rotation, t), opacity = lerp(o.opacity, n.opacity, t),
            cornerRadius = lerp(o.cornerRadius, n.cornerRadius, t),
            fills = lerpFills(o.fills, n.fills, t),
            strokes = if (o.strokes.size == n.strokes.size) n.strokes.mapIndexed { i, s ->
                s.copy(color = lerpColor(o.strokes[i].color, s.color, t), width = lerp(o.strokes[i].width, s.width, t))
            } else n.strokes,
        )
    }
    // Layers that are going away fade out where they were (inside the parent that matches theirs)
    for (o in from) {
        val k = fromKeys[o.id] ?: o.id
        if (k in toKeySet) continue
        val pk = o.parentId?.let { fromKeys[it] ?: it } ?: continue
        val parent = toIdByKey[pk] ?: continue
        out += o.copy(id = o.id + "~out", parentId = parent, x = o.x + shift.x, y = o.y + shift.y, opacity = o.opacity * (1f - t))
    }
    return out
}

// ------------------------------------------------------------------ overlay

/** Play mode as a layer over the editor that grows in and fades out (instead of an abrupt cut). */
@Composable
fun PlayOverlay(state: EditorState) {
    val ts = remember { MutableTransitionState(false) }
    ts.targetState = state.presenting
    if (!state.presenting && !ts.currentState && ts.isIdle) return
    val host = app.maket.ui.components.LocalSheetHost.current
    val body: @Composable () -> Unit = {
        AnimatedVisibility(
            ts,
            enter = fadeIn(tween(220)) + scaleIn(spring(dampingRatio = 0.86f, stiffness = 380f), initialScale = 0.92f),
            exit = fadeOut(tween(200)) + scaleOut(tween(220, easing = Emphasized), targetScale = 0.94f),
        ) {
            PlayScreen(state) { state.presenting = false }
        }
    }
    if (host != null) {
        val entry = remember { app.maket.ui.components.SheetEntry().also { it.content = body } }
        SideEffect { entry.content = body }
        DisposableEffect(host) {
            host.entries += entry
            onDispose { host.entries -= entry }
        }
    } else body()
}

private class Trans(val from: String, val to: String, val anim: ProtoAnim, val forward: Boolean)

private class Placement(val s: Float, val ox: Float, val oy: Float)

private enum class Nav { PUSH, REPLACE, POP }

@Composable
fun PlayScreen(state: EditorState, onClose: () -> Unit) {
    val measurer = rememberTextMeasurer(cacheSize = 256)
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    // --- the play copy of the page
    var nodes by remember { mutableStateOf(state.nodes) }
    val nodesNow = rememberUpdatedState(nodes)
    val frames = remember(state.pageId) { state.topFrames().sortedWith(compareBy({ it.y }, { it.x })) }
    val start = remember {
        val map = state.nodeMap
        var top = state.selectedNodes.firstOrNull()
        while (top?.parentId != null) top = map[top.parentId]
        (top?.takeIf { it.type == NodeType.FRAME } ?: frames.firstOrNull())?.id
    }
    val stack = remember { mutableStateListOf<String>().apply { start?.let { add(it) } } }
    val current = stack.lastOrNull()

    // --- screen transitions
    var trans by remember { mutableStateOf<Trans?>(null) }
    val tProg = remember { Animatable(1f) }
    // --- component state changes (switch flips, chip selects…)
    var compFrom by remember { mutableStateOf<List<Node>?>(null) }
    val cProg = remember { Animatable(1f) }
    // --- touch feedback
    var pressedId by remember { mutableStateOf<String?>(null) }
    var rippleAt by remember { mutableStateOf<Pair<String, Offset>?>(null) }
    val rippleGrow = remember { Animatable(0f) }
    val rippleAlpha = remember { Animatable(0f) }
    var hoverId by remember { mutableStateOf<String?>(null) }
    var showHotspots by remember { mutableStateOf(false) }
    val flash = remember { Animatable(0f) }
    // --- typing
    var editing by remember { mutableStateOf<String?>(null) }
    var typed by remember { mutableStateOf("") }
    var caretOn by remember { mutableStateOf(true) }
    // --- running clock for loading indicators
    var clock by remember { mutableFloatStateOf(0f) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var framesMenu by remember { mutableStateOf(false) }

    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }

    fun fit(list: List<Node>) = fitTextNodes(list, measurer)
    val componentAnchor: (Node) -> String? = { n -> if (n.libKey != null) n.id else null }

    /** What is on screen right now: the play copy, mid-way through a component animation if one runs. */
    fun displayed(): List<Node> {
        val from = compFrom ?: return nodes
        return blend(from, nodes, cProg.value, keysOf(from, componentAnchor), keysOf(nodes, componentAnchor))
    }

    fun animateComponents(before: List<Node>, spec: Int = 0, after: () -> Unit = {}) {
        compFrom = before
        scope.launch {
            cProg.snapTo(0f)
            if (spec > 0) cProg.animateTo(1f, tween(spec, easing = Emphasized))
            else cProg.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 520f))
            compFrom = null
            after()
        }
    }

    fun setProps(id: String, animate: Boolean = true, change: (Map<String, String>) -> Map<String, String>) {
        val n = nodes.firstOrNull { it.id == id } ?: return
        val comp = componentFor(n.libKey) ?: return
        val before = displayed()
        nodes = nodes.withComponentProps(id, change(comp.defaults + n.libProps), ::fit)
        if (animate) animateComponents(before) else compFrom = null
    }

    fun navigate(to: String, anim: ProtoAnim, duration: Int, forward: Boolean, mode: Nav = Nav.PUSH) {
        val from = stack.lastOrNull() ?: return
        if (from == to) return
        when (mode) {
            Nav.PUSH -> stack.add(to)
            Nav.REPLACE -> stack[stack.lastIndex] = to
            Nav.POP -> if (stack.size > 1) stack.removeAt(stack.lastIndex) else stack[stack.lastIndex] = to
        }
        if (anim == ProtoAnim.INSTANT) { trans = null; return }
        trans = Trans(from, to, anim, forward)
        scope.launch {
            tProg.snapTo(0f)
            if (anim == ProtoAnim.SMART) tProg.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = when { duration <= 200 -> 700f; duration >= 450 -> 220f; else -> 380f }))
            else tProg.animateTo(1f, tween(duration, easing = Emphasized))
            trans = null
        }
    }
    fun back(anim: ProtoAnim = ProtoAnim.SLIDE_LEFT, duration: Int = 300) {
        if (stack.size < 2) return
        navigate(stack[stack.lastIndex - 1], anim, duration, forward = false, mode = Nav.POP)
    }
    fun step(dir: Int) {
        val i = frames.indexOfFirst { it.id == stack.lastOrNull() }
        val j = i + dir
        if (i < 0 || j !in frames.indices) return
        navigate(frames[j].id, ProtoAnim.PUSH, 320, forward = dir > 0, mode = if (dir > 0) Nav.PUSH else Nav.REPLACE)
    }
    fun stopEditing() {
        val id = editing ?: return
        editing = null
        setProps(id) { it + ("state" to "default") + ("value" to typed) }
    }
    fun perform(r: Reaction) {
        when (r.action) {
            ProtoAction.NAVIGATE -> r.target?.takeIf { t -> nodes.any { it.id == t } }?.let { navigate(it, r.anim, r.duration, forward = true) }
            ProtoAction.BACK -> back(r.anim, r.duration)
            ProtoAction.TOGGLE_LAYER -> {
                val t = r.target ?: return
                val n = nodes.firstOrNull { it.id == t } ?: return
                val before = displayed()
                if (!n.visible) {
                    // Fades in
                    nodes = nodes.map { if (it.id == t) it.copy(visible = true) else it }
                    animateComponents(before.map { if (it.id == t) it.copy(visible = true, opacity = 0f) else it }, spec = 240)
                } else {
                    // Fades out, then is hidden
                    nodes = nodes.map { if (it.id == t) it.copy(opacity = 0f) else it }
                    animateComponents(before, spec = 220) {
                        nodes = nodes.map { if (it.id == t) it.copy(visible = false, opacity = n.opacity) else it }
                    }
                }
            }
            ProtoAction.OPEN_URL -> r.url.takeIf { it.isNotBlank() }?.let { u -> runCatching { uri.openUri(if ("://" in u) u else "https://$u") } }
        }
    }
    fun restart() {
        stopEditing()
        nodes = state.nodes
        compFrom = null
        val first = start ?: return
        if (stack.lastOrNull() != first) navigate(first, ProtoAnim.DISSOLVE, 260, forward = false, mode = Nav.REPLACE)
        stack.clear(); stack.add(first)
    }

    PlatformBackHandler(true) { if (editing != null) stopEditing() else if (stack.size > 1) back() else onClose() }

    // Caret blink for the field being typed into
    LaunchedEffect(editing) {
        caretOn = true
        while (editing != null) { delay(530); caretOn = !caretOn }
    }
    LaunchedEffect(editing, caretOn, typed) {
        val id = editing ?: return@LaunchedEffect
        setProps(id, animate = false) { p -> p + ("value" to typed + if (caretOn) "|" else "") }
    }
    // Clock for loading indicators (runs only while one is on the page)
    val hasLoading = remember(nodes) { nodes.any { it.libKey == "p-loading" && it.visible } }
    LaunchedEffect(hasLoading) {
        if (!hasLoading) return@LaunchedEffect
        val t0 = withFrameNanos { it }
        while (true) withFrameNanos { clock = (it - t0) / 1e9f }
    }

    fun placement(f: Node, size: Size): Placement {
        val k = (size.minDimension / 900f).coerceIn(0.8f, 2.5f)
        val pad = 24f * k
        val top = 76f * k
        val vw = size.width - pad * 2
        val vh = size.height - top - pad * 2
        val s = min(vw / f.w.coerceAtLeast(1f), vh / f.h.coerceAtLeast(1f)).coerceAtMost(4f)
        return Placement(s, (size.width - f.w * s) / 2f, top + pad + (vh - f.h * s) / 2f)
    }

    /** The deepest layer under [w] in [f], then up to what reacts: a reaction wins, else the outermost component. */
    fun hotspotAt(f: Node, w: Offset): Node? {
        val all = nodesNow.value
        val tree = buildTree(all)
        fun visit(list: List<Node>): Node? {
            for (n in list.asReversed()) {
                if (!n.visible) continue
                val kids = tree[n.id].orEmpty()
                if (kids.isNotEmpty() && !(n.type == NodeType.FRAME && n.clip && !n.hitSelf(w, 0f))) visit(kids)?.let { return it }
                if (n.hitSelf(w, 2f)) return n
            }
            return null
        }
        val map = all.associateBy { it.id }
        var hit = visit(tree[f.id].orEmpty())
        var best: Node? = null
        while (hit != null && hit.id != f.id) {
            if (hit.reaction != null) return hit
            if (hit.libKey != null) best = hit
            hit = hit.parentId?.let { map[it] }
        }
        return best
    }

    /** Index (0-based) of the item of a bar / group that [w] falls on, or -1. */
    fun itemIndex(root: Node, w: Offset, count: Int): Int {
        if (root.libKey == "p-navbar") return ((w.x - root.x) / (root.w / count)).toInt().coerceIn(0, count - 1)
        val tree = buildTree(nodesNow.value)
        fun inside(n: Node): Boolean = n.hitSelf(w, 2f) || tree[n.id].orEmpty().any { inside(it) }
        fun find(n: Node): Int? {
            val kids = tree[n.id].orEmpty().filter { it.visible }
            if (kids.size == count) kids.forEachIndexed { i, k -> if (inside(k)) return i }
            kids.forEach { k -> find(k)?.let { return it } }
            return null
        }
        return find(root) ?: -1
    }

    /** What a tap does to a library component itself. True when it also took the tap's meaning (no reaction). */
    fun pressComponent(hot: Node, w: Offset): Boolean {
        val p = hot.libProps
        when (hot.libKey) {
            "p-switch" -> setProps(hot.id) { it + ("checked" to (it["checked"] != "true").toString()) }
            "p-checkbox" -> setProps(hot.id) { it + ("state" to if (it["state"] == "checked") "off" else "checked") }
            "p-chip" -> setProps(hot.id) { it + ("selected" to (it["selected"] != "true").toString()) }
            "p-button", "p-icon-button" -> if (p["toggle"] == "true") setProps(hot.id) { it + ("selected" to (it["selected"] != "true").toString()) }
            "p-navbar", "p-toolbar", "p-button-group" -> {
                val count = (p["count"] ?: componentFor(hot.libKey)?.defaults?.get("count"))?.toFloatOrNull()?.toInt() ?: 3
                val i = itemIndex(hot, w, count)
                if (i >= 0) setProps(hot.id) { m ->
                    // A selected button in a group, tapped again, lets go (like a segmented button)
                    m + ("selected" to if (hot.libKey == "p-button-group" && m["selected"] == (i + 1).toString()) "0" else (i + 1).toString())
                }
            }
            "p-top-bar" -> if ((p["nav"] ?: "back") == "back" && w.x - hot.x < 56f) { back(); return true }
            "p-text-field" -> if (editing != hot.id) {
                stopEditing()
                typed = p["value"].orEmpty()
                editing = hot.id
                setProps(hot.id) { it + ("state" to "focused") }
            }
        }
        return false
    }

    Box(
        Modifier.fillMaxSize().background(Color(0xFF121016)).focusRequester(fr).focusable()
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown || editing != null) return@onKeyEvent false
                when (e.key) {
                    Key.Escape -> { onClose(); true }
                    Key.Backspace -> { back(); true }
                    Key.DirectionLeft -> { if (stack.size > 1) back() else step(-1); true }
                    Key.DirectionRight -> { step(1); true }
                    Key.R -> { restart(); true }
                    Key.H -> { showHotspots = !showHotspots; true }
                    else -> false
                }
            },
    ) {
        if (current == null) {
            Text(tr("No frames to play", "Нет фреймов для запуска"), Modifier.align(Alignment.Center), color = Color.White, style = MaterialTheme.typography.titleLarge)
        } else {
            Canvas(
                Modifier.fillMaxSize()
                    .onSizeChanged { canvasSize = Size(it.width.toFloat(), it.height.toFloat()) }
                    .pointerHoverIcon(if (hoverId != null) PointerIcon.Hand else PointerIcon.Default)
                    // Hover (desktop): M3 hover state on what can be pressed
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val e = awaitPointerEvent()
                                if (e.type != PointerEventType.Move && e.type != PointerEventType.Exit && e.type != PointerEventType.Enter) continue
                                val id = stack.lastOrNull()
                                val f = id?.let { i -> nodesNow.value.firstOrNull { it.id == i } }
                                hoverId = if (e.type == PointerEventType.Exit || f == null || trans != null) null else {
                                    val pl = placement(f, canvasSize)
                                    val p = e.changes.first().position
                                    hotspotAt(f, Offset((p.x - pl.ox) / pl.s + f.x, (p.y - pl.oy) / pl.s + f.y))?.id
                                }
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            if (trans != null) return@awaitEachGesture
                            val id = stack.lastOrNull() ?: return@awaitEachGesture
                            val f = nodesNow.value.firstOrNull { it.id == id } ?: return@awaitEachGesture
                            val pl = placement(f, canvasSize)
                            fun toWorld(p: Offset) = Offset((p.x - pl.ox) / pl.s + f.x, (p.y - pl.oy) / pl.s + f.y)
                            val w0 = toWorld(down.position)
                            val hot = hotspotAt(f, w0)
                            if (hot == null) {
                                // Like Figma: a tap on nothing shows what can be tapped
                                stopEditing()
                                scope.launch { flash.snapTo(1f); delay(350); flash.animateTo(0f, tween(450)) }
                                return@awaitEachGesture
                            }
                            pressedId = hot.id
                            rippleAt = hot.id to w0
                            scope.launch { rippleAlpha.snapTo(1f); rippleGrow.snapTo(0f); rippleGrow.animateTo(1f, tween(420, easing = Emphasized)) }
                            val slider = hot.libKey == "p-slider"
                            fun sliderTo(p: Offset, animate: Boolean) {
                                val l = (toWorld(p).x - hot.x) / hot.w.coerceAtLeast(1f)
                                setProps(hot.id, animate) { it + ("value" to (l * 100f).coerceIn(0f, 100f).toInt().toString()) }
                            }
                            if (slider) sliderTo(down.position, animate = true)
                            val longAt = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
                            var long = false
                            var moved = false
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                                if (slider && ch.pressed && moved) { sliderTo(ch.position, animate = false); ch.consume() }
                                if (!long && !moved && ch.uptimeMillis >= longAt) {
                                    long = true
                                    hot.reaction?.takeIf { it.trigger == ProtoTrigger.LONG_PRESS }?.let { Haptics.play(Haptic.LONG_PRESS); perform(it) }
                                }
                                if (!ch.pressed) break
                            }
                            pressedId = null
                            scope.launch { rippleAlpha.animateTo(0f, tween(280)) }
                            if (long || (moved && !slider)) return@awaitEachGesture
                            Haptics.play(Haptic.CLICK)
                            val handled = pressComponent(hot, w0)
                            if (hot.libKey != "p-text-field") stopEditing()
                            if (!handled) hot.reaction?.takeIf { it.trigger == ProtoTrigger.TAP }?.let { perform(it) }
                        }
                    },
            ) {
                val base = displayed().let { list ->
                    if (!hasLoading) list else {
                        // Loading indicators spin, like M3 Expressive's indicator
                        val spinning = list.filter { it.libKey == "p-loading" }.map { it.id }.toSet()
                        list.map { n -> if (n.parentId in spinning && n.name == "Shape") n.copy(rotation = n.rotation + clock * 240f) else n }
                    }
                }
                val tree = buildTree(base)
                val env = RenderEnv(measurer, state.document.images, state.imageCache)
                val tr0 = trans
                if (tr0 == null) {
                    val f = base.firstOrNull { it.id == current } ?: return@Canvas
                    val pl = placement(f, size)
                    drawFrame(f, tree, env, pl)
                    // Feedback on the current frame: hover glow, press ripple, hotspot flash
                    withTransform({ translate(pl.ox, pl.oy); scale(pl.s, pl.s, Offset.Zero); translate(-f.x, -f.y) }) {
                        val byId = base.associateBy { it.id }
                        if (pressedId == null) hoverId?.let { byId[it] }?.let { h -> drawPath(h.outlineCached(), stateColor(h).copy(alpha = 0.08f)) }
                        rippleAt?.let { (id, at) ->
                            val h = byId[id] ?: return@let
                            val a = rippleAlpha.value
                            if (a > 0.01f) {
                                val outline = h.outlineCached()
                                clipPath(outline) {
                                    drawPath(outline, stateColor(h).copy(alpha = 0.08f * a))
                                    drawCircle(stateColor(h).copy(alpha = 0.12f * a), radius = max(h.w, h.h) * 1.3f * rippleGrow.value, center = at)
                                }
                            }
                        }
                        val fl = max(flash.value, if (showHotspots) 1f else 0f)
                        if (fl > 0.01f) {
                            val ids = base.descendantIds(f.id)
                            base.filter { it.id in ids && it.visible && it.isHotspot() && it.parentId?.let { p -> byId[p]?.libKey } == null }.forEach { h ->
                                val o = h.outlineCached()
                                drawPath(o, Color(0xFF6750A4).copy(alpha = 0.14f * fl))
                                drawPath(o, Color(0xFF6750A4).copy(alpha = fl), style = Stroke(2f / pl.s))
                            }
                        }
                    }
                } else {
                    val t = tProg.value
                    val from = base.firstOrNull { it.id == tr0.from } ?: return@Canvas
                    val to = base.firstOrNull { it.id == tr0.to } ?: return@Canvas
                    val dir = if (tr0.forward) 1f else -1f
                    val pf = placement(from, size)
                    val pt = placement(to, size)
                    when (tr0.anim) {
                        ProtoAnim.SMART -> {
                            // Layers with the same name glide from where they were to where they are
                            val fromIds = setOf(from.id) + base.descendantIds(from.id)
                            val toIds = setOf(to.id) + base.descendantIds(to.id)
                            val fromList = base.filter { it.id in fromIds }.map { if (it.id == from.id) it.copy(id = to.id) else if (it.parentId == from.id) it.copy(parentId = to.id) else it }
                            val toList = base.filter { it.id in toIds }
                            val anchor: (Node) -> String? = { n -> if (n.id == to.id) "frame" else null }
                            val mid = blend(fromList, toList, t, keysOf(fromList, anchor), keysOf(toList, anchor), shift = Offset(to.x - from.x, to.y - from.y))
                            val midFrame = to.copy(fills = lerpFills(from.fills, to.fills, t), w = lerp(from.w, to.w, t), h = lerp(from.h, to.h, t))
                            val list = mid.map { if (it.id == to.id) midFrame else it }
                            drawFrame(midFrame, buildTree(list), env, Placement(lerp(pf.s, pt.s, t), lerp(pf.ox, pt.ox, t), lerp(pf.oy, pt.oy, t)))
                        }
                        ProtoAnim.DISSOLVE -> {
                            drawFrame(from, tree, env, pf, alpha = 1f - t)
                            drawFrame(to, tree, env, pt, alpha = t)
                        }
                        ProtoAnim.SLIDE_LEFT -> {
                            drawFrame(from, tree, env, pf, dx = -size.width * 0.15f * t * dir, alpha = 1f - 0.4f * t)
                            drawFrame(to, tree, env, pt, dx = size.width * (1f - t) * dir)
                        }
                        ProtoAnim.PUSH -> {
                            drawFrame(from, tree, env, pf, dx = -size.width * t * dir)
                            drawFrame(to, tree, env, pt, dx = size.width * (1f - t) * dir)
                        }
                        ProtoAnim.SLIDE_UP -> {
                            drawFrame(from, tree, env, pf, alpha = 1f - 0.4f * t)
                            drawFrame(to, tree, env, pt, dy = size.height * (1f - t) * dir)
                        }
                        ProtoAnim.SCALE -> {
                            drawFrame(from, tree, env, pf, scale = 1f + (if (tr0.forward) 0.08f else -0.08f) * t, alpha = 1f - t)
                            drawFrame(to, tree, env, pt, scale = (if (tr0.forward) 0.9f else 1.1f) + (if (tr0.forward) 0.1f else -0.1f) * t, alpha = t)
                        }
                        ProtoAnim.INSTANT -> drawFrame(to, tree, env, pt)
                    }
                }
            }
        }

        // Typing into a text field: an invisible field takes the keys, the component shows them
        editing?.let { id ->
            val focus = remember(id) { FocusRequester() }
            LaunchedEffect(id) { runCatching { focus.requestFocus() } }
            BasicTextField(
                value = typed,
                onValueChange = { v -> typed = v; caretOn = true },
                singleLine = true,
                textStyle = TextStyle(color = Color.Transparent),
                cursorBrush = SolidColor(Color.Transparent),
                modifier = Modifier.size(1.dp).offset((-100).dp, (-100).dp).focusRequester(focus)
                    .onKeyEvent { e ->
                        if (e.type == KeyEventType.KeyDown && (e.key == Key.Enter || e.key == Key.Escape)) {
                            stopEditing(); runCatching { fr.requestFocus() }; true
                        } else false
                    },
            )
        }

        // ---- Floating controls: stop · back · frame picker · next · hotspots · restart
        Surface(
            shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerHigh, tonalElevation = 3.dp, shadowElevation = 6.dp,
            modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 12.dp),
        ) {
            Row(Modifier.height(52.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Tip(tr("Stop · Esc", "Остановить · Esc")) {
                    IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, tr("Stop", "Остановить")) }
                }
                AnimatedVisibility(stack.size > 1, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
                    Tip(tr("Back · Backspace", "Назад · Backspace")) {
                        IconButton(onClick = { back() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Back", "Назад")) }
                    }
                }
                Box {
                    val name = nodes.firstOrNull { it.id == current }?.name.orEmpty()
                    val idx = frames.indexOfFirst { it.id == current }
                    Row(
                        Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(20.dp)).background(colors.secondaryContainer)
                            .clickable { framesMenu = true }.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(name.ifEmpty { "—" }, style = MaterialTheme.typography.labelLarge, color = colors.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (frames.size > 1 && idx >= 0) Text("  ${idx + 1}/${frames.size}", style = MaterialTheme.typography.labelMedium, color = colors.onSecondaryContainer.copy(alpha = 0.7f))
                        Icon(Icons.Outlined.ExpandMore, null, Modifier.size(20.dp), tint = colors.onSecondaryContainer)
                    }
                    DropdownMenu(framesMenu, { framesMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = colors.surfaceContainerHigh) {
                        frames.forEach { item ->
                            val on = item.id == current
                            Row(
                                Modifier.widthIn(min = 220.dp).padding(horizontal = 6.dp).clip(RoundedCornerShape(14.dp))
                                    .background(if (on) colors.secondaryContainer else Color.Transparent)
                                    .clickable {
                                        framesMenu = false
                                        if (!on) navigate(item.id, ProtoAnim.DISSOLVE, 240, forward = true)
                                    }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(item.name, style = MaterialTheme.typography.bodyMedium, color = if (on) colors.onSecondaryContainer else colors.onSurface, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
                Tip(tr("Next frame · →", "Следующий фрейм · →")) {
                    IconButton(onClick = { step(1) }, enabled = frames.indexOfFirst { it.id == current } < frames.size - 1) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, tr("Next", "Дальше"))
                    }
                }
                Tip(tr("Show what can be pressed · H", "Показать, что можно нажать · H")) {
                    IconButton(onClick = { showHotspots = !showHotspots }) {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(if (showHotspots) colors.primary else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.TouchApp, null, tint = if (showHotspots) colors.onPrimary else colors.onSurfaceVariant) }
                    }
                }
                Tip(tr("Restart · R", "Заново · R")) {
                    IconButton(onClick = { restart() }) { Icon(Icons.Outlined.Replay, tr("Restart", "Заново")) }
                }
            }
        }
    }
}

/** Ripple / hover colour: white on dark fills, black on light ones (M3 state layers). */
private fun stateColor(n: Node): Color {
    val c = n.fills.firstOrNull { it.visible }?.color ?: return Color.Black
    val r = ((c shr 16) and 0xFF) / 255f
    val g = ((c shr 8) and 0xFF) / 255f
    val b = (c and 0xFF) / 255f
    return if (0.299f * r + 0.587f * g + 0.114f * b < 0.5f) Color.White else Color.Black
}

/** One frame at its place on screen, optionally moved / scaled / faded for a transition. */
private fun DrawScope.drawFrame(
    f: Node, tree: Map<String?, List<Node>>, env: RenderEnv, pl: Placement,
    dx: Float = 0f, dy: Float = 0f, scale: Float = 1f, alpha: Float = 1f,
) {
    if (alpha <= 0.001f) return
    val c = Offset(size.width / 2f, size.height / 2f)
    withTransform({
        translate(dx, dy)
        if (scale != 1f) scale(scale, scale, c)
        translate(pl.ox, pl.oy)
        scale(pl.s, pl.s, Offset.Zero)
        translate(-f.x, -f.y)
    }) {
        drawNode(f.copy(rotation = 0f), tree, env, parentAlpha = alpha)
    }
}
