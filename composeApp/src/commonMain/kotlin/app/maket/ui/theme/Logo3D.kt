package app.maket.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * The noderaft mark as a solid 3D object: every tile is extruded, lit and drawn back to front.
 * Drag to turn it, flick to spin it, tap to make it twirl; it settles back with a gentle sway,
 * among twinkling sparkles.
 */

private class V3(val x: Float, val y: Float, val z: Float)

private class Face(val pts: List<V3>, val normal: V3, val color: Color, val side: Boolean)

private const val DEPTH = 52f

/** Outline of a rounded rectangle with per-corner radii, as points (clockwise on screen). */
private fun outline(p: Piece): List<Offset> {
    val out = ArrayList<Offset>()
    fun arc(cx: Float, cy: Float, r: Float, from: Double) {
        if (r <= 0f) { out += Offset(cx, cy); return }
        val n = 7
        for (i in 0..n) {
            val a = from + (PI / 2) * i / n
            out += Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat())
        }
    }
    val l = p.l; val t = p.t; val r = p.l + p.w; val b = p.t + p.h
    arc(if (p.tl > 0) l + p.tl else l, if (p.tl > 0) t + p.tl else t, p.tl, PI)          // top-left
    arc(if (p.tr > 0) r - p.tr else r, if (p.tr > 0) t + p.tr else t, p.tr, -PI / 2)     // top-right
    arc(if (p.br > 0) r - p.br else r, if (p.br > 0) b - p.br else b, p.br, 0.0)         // bottom-right
    arc(if (p.bl > 0) l + p.bl else l, if (p.bl > 0) b - p.bl else b, p.bl, PI / 2)      // bottom-left
    return out
}

/** The mark's faces in model space, centred on the origin (built once). */
private val MODEL: List<Face> by lazy {
    val faces = ArrayList<Face>()
    PIECES.forEachIndexed { i, p ->
        val base = Color(p.color)
        // Later tiles sit a little in front, so overlaps resolve like the flat logo
        val zf = -DEPTH / 2f - i * 2.5f
        val zb = DEPTH / 2f
        val o = outline(p).map { Offset(it.x - MW / 2f, it.y - MH / 2f) }
        faces += Face(o.map { V3(it.x, it.y, zf) }, V3(0f, 0f, -1f), base, false)
        faces += Face(o.reversed().map { V3(it.x, it.y, zb) }, V3(0f, 0f, 1f), base, false)
        val sideColor = lerp(base, Color(0xFF21005D), 0.35f)
        for (k in o.indices) {
            val a = o[k]
            val b = o[(k + 1) % o.size]
            val ex = b.x - a.x
            val ey = b.y - a.y
            val len = sqrt(ex * ex + ey * ey)
            if (len < 0.01f) continue
            // Outward normal of a clockwise outline (y down)
            faces += Face(
                listOf(V3(a.x, a.y, zf), V3(b.x, b.y, zf), V3(b.x, b.y, zb), V3(a.x, a.y, zb)),
                V3(ey / len, -ex / len, 0f), sideColor, true,
            )
        }
    }
    faces
}

private class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val size: Float, val phase: Float, val burst: Boolean, val color: Color)

/** Interactive 3D logo; [height] tall, as wide as its parent. */
@Composable
fun MaketLogo3D(height: Dp = 220.dp, modifier: Modifier = Modifier) {
    var yaw by remember { mutableFloatStateOf(-18f) }
    var pitch by remember { mutableFloatStateOf(8f) }
    var vYaw by remember { mutableFloatStateOf(0f) }
    var vPitch by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableFloatStateOf(0f) }
    var time by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableLongStateOf(0L) }
    val sparks = remember {
        val palette = listOf(Color(0xFFD0BCFF), Color(0xFFB69DF8), Color(0xFF9A82DB), Color(0xFFEADDFF))
        MutableList(34) {
            Spark(
                Random.nextFloat(), Random.nextFloat(), (Random.nextFloat() - 0.5f) * 0.0006f, -0.0004f - Random.nextFloat() * 0.0006f,
                1f, 2f + Random.nextFloat() * 5f, Random.nextFloat() * 6.28f, false, palette.random(),
            )
        }
    }

    // Physics: inertia while free, then a soft spring back to a slow idle sway
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 1f / 60f else ((now - last) / 1e9f).coerceIn(0.001f, 0.05f)
                last = now
                time += dt
                if (dragging == 0f) {
                    yaw += vYaw * dt
                    pitch += vPitch * dt
                    vYaw *= 0.965f.pow(dt * 60f)
                    vPitch *= 0.9f.pow(dt * 60f)
                    if (abs(vYaw) < 120f) {
                        val home = (yaw / 360f).roundToInt() * 360f
                        val targetYaw = home - 18f + 14f * sin(time * 0.8f)
                        val targetPitch = 8f + 6f * sin(time * 0.55f)
                        vYaw += ((targetYaw - yaw) * 9f - vYaw * 3.2f) * dt
                        vPitch += ((targetPitch - pitch) * 9f - vPitch * 3.2f) * dt
                    }
                }
                pitch = pitch.coerceIn(-70f, 70f)
                // Sparkles drift up and twinkle; burst ones fly out and fade
                val it = sparks.iterator()
                while (it.hasNext()) {
                    val s = it.next()
                    s.x += s.vx * dt * 60f
                    s.y += s.vy * dt * 60f
                    if (s.burst) {
                        s.vx *= 0.96f; s.vy = s.vy * 0.96f + 0.00005f
                        s.life -= dt * 0.9f
                        if (s.life <= 0f) it.remove()
                    } else if (s.y < -0.05f) { s.y = 1.05f; s.x = Random.nextFloat() }
                }
                frame++
            }
        }
    }

    Canvas(
        modifier.fillMaxWidth().height(height).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                var moved = false
                var lastT = down.uptimeMillis
                dragging = 1f
                vYaw = 0f; vPitch = 0f
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!c.pressed) break
                    val d = c.positionChange()
                    if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                    if (moved) {
                        val dt = ((c.uptimeMillis - lastT).coerceAtLeast(1L)) / 1000f
                        val dYaw = d.x * 0.55f
                        val dPitch = -d.y * 0.45f
                        yaw += dYaw
                        pitch += dPitch
                        vYaw = vYaw * 0.6f + (dYaw / dt) * 0.4f
                        vPitch = vPitch * 0.6f + (dPitch / dt) * 0.4f
                        c.consume()
                    }
                    lastT = c.uptimeMillis
                }
                dragging = 0f
                if (moved) {
                    if (abs(vYaw) > 400f) Haptics.play(Haptic.TICK)
                } else {
                    // Tap: a twirl and a puff of sparkles
                    Haptics.play(Haptic.CONFIRM)
                    vYaw += if (yaw % 360f > 0) 1100f else -1100f
                    val palette = listOf(Color(0xFFD0BCFF), Color(0xFFB69DF8), Color(0xFFEADDFF), Color.White)
                    repeat(26) {
                        val a = Random.nextFloat() * 6.28f
                        val sp = 0.004f + Random.nextFloat() * 0.01f
                        sparks += Spark(0.5f, 0.5f, cos(a) * sp, sin(a) * sp * 1.6f, 1f, 3f + Random.nextFloat() * 5f, Random.nextFloat() * 6.28f, true, palette.random())
                    }
                }
            }
        },
    ) {
        frame // redraw every frame
        drawSparks(sparks, time, back = true)
        drawMark3D(yaw, pitch)
        drawSparks(sparks, time, back = false)
    }
}

private fun DrawScope.drawSparks(sparks: List<Spark>, time: Float, back: Boolean) {
    for (s in sparks) {
        if (s.burst == back) continue
        val tw = if (s.burst) s.life else (0.35f + 0.65f * (0.5f + 0.5f * sin(time * 2.2f + s.phase)))
        val c = Offset(s.x * size.width, s.y * size.height)
        val r = s.size * density * 0.5f * (0.6f + 0.4f * tw)
        val col = s.color.copy(alpha = (0.85f * tw).coerceIn(0f, 1f))
        // A four-point star
        val p = Path().apply {
            moveTo(c.x, c.y - r * 2f)
            quadraticTo(c.x, c.y, c.x + r * 2f, c.y)
            quadraticTo(c.x, c.y, c.x, c.y + r * 2f)
            quadraticTo(c.x, c.y, c.x - r * 2f, c.y)
            quadraticTo(c.x, c.y, c.x, c.y - r * 2f)
            close()
        }
        drawPath(p, col)
    }
}

private fun DrawScope.drawMark3D(yawDeg: Float, pitchDeg: Float) {
    val yw = yawDeg * PI.toFloat() / 180f
    val pt = pitchDeg * PI.toFloat() / 180f
    val cy = cos(yw); val sy = sin(yw)
    val cp = cos(pt); val sp = sin(pt)
    fun rot(v: V3): V3 {
        // Yaw around Y, then pitch around X
        val x1 = v.x * cy + v.z * sy
        val z1 = -v.x * sy + v.z * cy
        val y2 = v.y * cp - z1 * sp
        val z2 = v.y * sp + z1 * cp
        return V3(x1, y2, z2)
    }
    val scale = size.height * 0.78f / MH
    val camera = 1100f
    val center = Offset(size.width / 2f, size.height / 2f)
    fun project(v: V3): Offset {
        val k = camera / (camera + v.z)
        return Offset(center.x + v.x * k * scale, center.y + v.y * k * scale)
    }
    // Light from the upper left, in front
    val lx = -0.45f; val ly = -0.6f; val lz = -0.66f
    val hx = lx; val hy = ly; val hz = lz - 1f
    val hl = sqrt(hx * hx + hy * hy + hz * hz)

    class Drawn(val path: Path, val depth: Float, val color: Color, val side: Boolean)
    val drawn = ArrayList<Drawn>(MODEL.size)
    for (f in MODEL) {
        val n = rot(f.normal)
        // Faces turned away from the viewer are skipped
        if (n.z > 0.02f) continue
        val pts = f.pts.map { rot(it) }
        val depth = pts.sumOf { it.z.toDouble() }.toFloat() / pts.size
        val diffuse = max(0f, -(n.x * lx + n.y * ly + n.z * lz))
        val spec = max(0f, -(n.x * hx + n.y * hy + n.z * hz) / hl).pow(28f)
        val shade = 0.58f + 0.42f * diffuse
        var col = Color(f.color.red * shade, f.color.green * shade, f.color.blue * shade, 1f)
        col = lerp(col, Color.White, spec * (if (f.side) 0.25f else 0.45f))
        val path = Path().apply {
            pts.forEachIndexed { i, v -> val o = project(v); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
            close()
        }
        drawn += Drawn(path, depth, col, f.side)
    }
    drawn.sortByDescending { it.depth }
    for (d in drawn) {
        drawPath(d.path, d.color)
        // A hairline of the same colour closes the seams between side strips
        if (d.side) drawPath(d.path, d.color, style = Stroke(width = 1.2f))
    }
}
