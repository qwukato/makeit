package app.maket.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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
import app.maket.ui.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

/** Library components that work for real in Play mode. */
private val LiveKeys = setOf("p-switch", "p-checkbox", "p-slider", "p-text-field", "p-chip", "p-button")

/** Whether [n] does something when played: its own reaction, or a live component. */
private fun Node.isHotspot() = reaction != null || (libKey in LiveKeys && libKey != "p-button") ||
    (libKey == "p-button" && libProps["toggle"] == "true")

/**
 * Rebuilds a configurable component with new settings inside a plain list of nodes (Play mode works on its
 * own copy of the page, so nothing here touches the document or the undo history).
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
    rest.addAll(nodesBefore(idx, ids), prepared)
    return rest
}

private fun List<Node>.nodesBefore(idx: Int, ids: Set<String>) = take(idx).count { it.id !in ids }

/**
 * Play mode: the page's frames as a working app. Tapping a layer runs its reaction (open a frame with an
 * animation, go back, show / hide a layer, open a link); switches, checkboxes, chips, sliders and text
 * fields from the library work for real. Nothing changes in the document.
 */
@Composable
fun PlayScreen(state: EditorState, onClose: () -> Unit) {
    val measurer = rememberTextMeasurer(cacheSize = 128)
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var nodes by remember { mutableStateOf(state.nodes) }
    val tree = remember(nodes) { buildTree(nodes) }
    val frames = remember(state.pageId) { state.topFrames().sortedWith(compareBy({ it.y }, { it.x })) }
    // Start where the user is: the selected frame (or the one holding the selection), else the first one
    val start = remember {
        val map = state.nodeMap
        val sel = state.selectedNodes.firstOrNull()
        var top = sel
        while (top?.parentId != null) top = map[top.parentId]
        (top?.takeIf { it.type == NodeType.FRAME } ?: frames.firstOrNull())?.id
    }
    val stack = remember { mutableStateListOf<String>().apply { start?.let { add(it) } } }
    var lastAnim by remember { mutableStateOf(ProtoAnim.SLIDE_LEFT to 300) }
    var forward by remember { mutableStateOf(true) }
    var pressed by remember { mutableStateOf<String?>(null) }
    var flash by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var caretOn by remember { mutableStateOf(true) }
    var typed by remember { mutableStateOf("") }
    val nodesNow = androidx.compose.runtime.rememberUpdatedState(nodes)
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    PlatformBackHandler(true) { if (stack.size > 1) { forward = false; stack.removeAt(stack.lastIndex) } else onClose() }

    fun fit(list: List<Node>) = fitTextNodes(list, measurer)
    fun setProps(id: String, change: (Map<String, String>) -> Map<String, String>) {
        val n = nodes.firstOrNull { it.id == id } ?: return
        val comp = componentFor(n.libKey) ?: return
        nodes = nodes.withComponentProps(id, change(comp.defaults + n.libProps), ::fit)
    }
    fun go(r: Reaction) {
        when (r.action) {
            ProtoAction.NAVIGATE -> r.target?.takeIf { t -> nodes.any { it.id == t } }?.let { t ->
                lastAnim = r.anim to r.duration; forward = true; stack.add(t)
            }
            ProtoAction.BACK -> if (stack.size > 1) { lastAnim = r.anim to r.duration; forward = false; stack.removeAt(stack.lastIndex) }
            ProtoAction.TOGGLE_LAYER -> r.target?.let { t -> nodes = nodes.map { if (it.id == t) it.copy(visible = !it.visible) else it } }
            ProtoAction.OPEN_URL -> r.url.takeIf { it.isNotBlank() }?.let { u ->
                runCatching { uri.openUri(if ("://" in u) u else "https://$u") }
            }
        }
    }

    // Caret for the field being typed into
    LaunchedEffect(editing) {
        caretOn = true
        while (editing != null) { delay(530); caretOn = !caretOn }
    }
    val editingId = editing
    // The typed text with a blinking caret, drawn by the component itself
    LaunchedEffect(editingId, caretOn, typed) {
        if (editingId == null) return@LaunchedEffect
        setProps(editingId) { p -> p + ("value" to typed + if (caretOn) "|" else "") }
    }
    fun stopEditing() {
        val id = editing ?: return
        setProps(id) { it + ("state" to "default") + ("value" to typed) }
        editing = null
    }

    Box(
        Modifier.fillMaxSize().background(Color(0xFF0F0D13)).focusRequester(fr).focusable()
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown || editing != null) return@onKeyEvent false
                when (e.key) {
                    Key.Escape -> { onClose(); true }
                    Key.Backspace, Key.DirectionLeft -> {
                        if (stack.size > 1) { forward = false; stack.removeAt(stack.lastIndex) }
                        else frames.indexOfFirst { it.id == stack.lastOrNull() }.takeIf { it > 0 }?.let { stack[stack.lastIndex] = frames[it - 1].id }
                        true
                    }
                    Key.DirectionRight -> {
                        // Without interactions, arrows still step through the frames like a presentation
                        val i = frames.indexOfFirst { it.id == stack.lastOrNull() }
                        if (i >= 0 && i < frames.size - 1) { forward = true; lastAnim = ProtoAnim.SLIDE_LEFT to 300; stack.add(frames[i + 1].id) }
                        true
                    }
                    else -> false
                }
            },
    ) {
        val current = stack.lastOrNull()
        if (current == null) {
            Text(tr("No frames to play", "Нет фреймов для запуска"), Modifier.align(Alignment.Center), color = Color.White, style = MaterialTheme.typography.titleLarge)
        } else {
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    val (anim, ms) = lastAnim
                    val t = tween<IntOffset>(ms, easing = FastOutSlowInEasing)
                    val tf = tween<Float>(ms, easing = FastOutSlowInEasing)
                    val dir = if (forward) 1 else -1
                    when (anim) {
                        ProtoAnim.INSTANT -> fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        ProtoAnim.DISSOLVE -> fadeIn(tf) togetherWith fadeOut(tf)
                        ProtoAnim.SLIDE_LEFT -> slideInHorizontally(t) { it * dir } togetherWith fadeOut(tf)
                        ProtoAnim.SLIDE_UP -> slideInVertically(t) { it * dir } togetherWith fadeOut(tf)
                        ProtoAnim.PUSH -> slideInHorizontally(t) { it * dir } togetherWith slideOutHorizontally(t) { -it * dir }
                        ProtoAnim.SCALE -> (scaleIn(tf, initialScale = if (forward) 0.86f else 1.1f) + fadeIn(tf)) togetherWith
                            (scaleOut(tf, targetScale = if (forward) 1.06f else 0.9f) + fadeOut(tf))
                    }
                },
                modifier = Modifier.fillMaxSize(),
                label = "play",
            ) { frameId ->
                val f = nodes.firstOrNull { it.id == frameId } ?: return@AnimatedContent
                BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(top = 56.dp)) {
                    val density = LocalDensity.current
                    val wPx = constraints.maxWidth.toFloat()
                    val hPx = constraints.maxHeight.toFloat()
                    val pad = with(density) { 16.dp.toPx() }
                    val s = min((wPx - pad * 2) / f.w, (hPx - pad * 2) / f.h)
                    val ox = (wPx - f.w * s) / 2f
                    val oy = (hPx - f.h * s) / 2f
                    fun toWorld(p: Offset) = Offset((p.x - ox) / s + f.x, (p.y - oy) / s + f.y)
                    /** The deepest layer under [w] inside this frame, then up to the first one that does something. */
                    fun hotspotAt(w: Offset): Node? {
                        fun visit(list: List<Node>, tree: Map<String?, List<Node>>): Node? {
                            for (n in list.asReversed()) {
                                if (!n.visible) continue
                                val kids = tree[n.id].orEmpty()
                                if (kids.isNotEmpty() && !(n.type == NodeType.FRAME && n.clip && !n.hitSelf(w, 0f))) visit(kids, tree)?.let { return it }
                                if (n.hitSelf(w, 2f)) return n
                            }
                            return null
                        }
                        val all = nodesNow.value
                        val tree = buildTree(all)
                        var hit = visit(tree[f.id].orEmpty(), tree)
                        val map = all.associateBy { it.id }
                        while (hit != null && !hit.isHotspot()) hit = hit.parentId?.let { map[it] }?.takeIf { it.id != f.id }
                        return hit
                    }
                    Canvas(
                        Modifier.fillMaxSize()
                            .pointerHoverIcon(PointerIcon.Hand)
                            .pointerInput(f.id) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    val w0 = toWorld(down.position)
                                    val hot = hotspotAt(w0)
                                    if (hot == null) {
                                        // Like Figma: a tap on nothing flashes what can be tapped
                                        stopEditing()
                                        scope.launch { flash = true; delay(500); flash = false }
                                        return@awaitEachGesture
                                    }
                                    pressed = hot.id
                                    val slider = hot.libKey == "p-slider"
                                    fun sliderTo(p: Offset) {
                                        val l = (toWorld(p).x - hot.x) / hot.w.coerceAtLeast(1f)
                                        setProps(hot.id) { it + ("value" to (l * 100f).coerceIn(0f, 100f).toInt().toString()) }
                                    }
                                    if (slider) sliderTo(down.position)
                                    val longAt = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
                                    var long = false
                                    var moved = false
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (slider && ch.pressed) { sliderTo(ch.position); ch.consume() }
                                        if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                                        if (!long && ch.uptimeMillis >= longAt && !moved) {
                                            long = true
                                            if (hot.reaction?.trigger == ProtoTrigger.LONG_PRESS) { Haptics.play(Haptic.LONG_PRESS); go(hot.reaction) }
                                        }
                                        if (!ch.pressed) break
                                    }
                                    pressed = null
                                    if (long || (moved && !slider)) return@awaitEachGesture
                                    Haptics.play(Haptic.CLICK)
                                    when (hot.libKey) {
                                        "p-switch" -> setProps(hot.id) { it + ("checked" to (it["checked"] != "true").toString()) }
                                        "p-checkbox" -> setProps(hot.id) { it + ("state" to if (it["state"] == "checked") "off" else "checked") }
                                        "p-chip" -> setProps(hot.id) { it + ("selected" to (it["selected"] != "true").toString()) }
                                        "p-button" -> if (hot.libProps["toggle"] == "true") setProps(hot.id) { it + ("selected" to (it["selected"] != "true").toString()) }
                                        "p-text-field" -> if (editing != hot.id) {
                                            stopEditing()
                                            typed = hot.libProps["value"].orEmpty()
                                            editing = hot.id
                                            setProps(hot.id) { it + ("state" to "focused") }
                                        }
                                    }
                                    if (hot.libKey != "p-text-field") stopEditing()
                                    hot.reaction?.takeIf { it.trigger == ProtoTrigger.TAP }?.let { go(it) }
                                }
                            }
                    ) {
                        val env = RenderEnv(measurer, state.document.images, state.imageCache, pixelScale = s)
                        withTransform({
                            translate(ox, oy)
                            scale(s, s, Offset.Zero)
                            translate(-f.x, -f.y)
                        }) {
                            drawNode(f.copy(rotation = 0f), tree, env)
                            // Material state layer on the layer being pressed
                            pressed?.let { id -> nodes.firstOrNull { it.id == id } }?.let { p ->
                                drawPath(p.outlineCached(), Color.Black.copy(alpha = 0.10f))
                            }
                            if (flash) {
                                val ids = setOf(f.id) + nodes.descendantIds(f.id)
                                nodes.filter { it.id in ids && it.visible && it.isHotspot() }.forEach { h ->
                                    drawPath(h.outlineCached(), Color(0xFF6750A4).copy(alpha = 0.16f))
                                    drawPath(h.outlineCached(), Color(0xFF6750A4), style = Stroke(2f / s))
                                }
                            }
                        }
                    }
                }
            }
        }
        // Typing into a text field: an invisible field takes the keys, the component shows the text
        editingId?.let { id ->
            val n = nodes.firstOrNull { it.id == id }
            if (n != null) {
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
                                stopEditing()
                                runCatching { fr.requestFocus() }
                                true
                            } else false
                        },
                )
            }
        }
        // Top bar: close · where you are · back · restart
        Row(
            Modifier.fillMaxWidth().safeDrawingPadding().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledTonalIconButton(onClick = onClose) { Icon(Icons.Outlined.Close, tr("Stop", "Остановить")) }
            AnimatedVisibility(stack.size > 1) {
                FilledTonalIconButton(onClick = { forward = false; stack.removeAt(stack.lastIndex) }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Back", "Назад"))
                }
            }
            val name = nodes.firstOrNull { it.id == stack.lastOrNull() }?.name.orEmpty()
            if (name.isNotEmpty()) Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text(name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            }
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            FilledTonalIconButton(onClick = {
                nodes = state.nodes; editing = null; forward = false
                stack.clear(); start?.let { stack.add(it) }
            }) { Icon(Icons.Outlined.Replay, tr("Restart", "Заново")) }
        }
        // First-time hint when nothing on the page is interactive yet
        if (remember(nodes) { nodes.none { it.isHotspot() } }) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(16.dp),
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text(tr("Nothing to tap yet", "Пока нечего нажимать"), style = MaterialTheme.typography.titleSmall)
                    Text(
                        tr("Select a layer and add an action in Prototype. Switches, sliders, checkboxes and text fields from Components work on their own. Arrows step through frames.",
                            "Выделите слой и добавьте действие в разделе «Прототип». Переключатели, слайдеры, флажки и поля ввода из компонентов работают сами. Стрелки листают фреймы."),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
