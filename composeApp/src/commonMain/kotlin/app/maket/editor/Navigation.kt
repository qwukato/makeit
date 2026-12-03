package app.maket.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.maket.model.FramePreset
import app.maket.model.FramePresets
import app.maket.model.bounds
import app.maket.ui.Haptic
import app.maket.ui.Haptics
import app.maket.ui.Motion
import app.maket.ui.icons.MaketIcons
import app.maket.ui.pressScale
import app.maket.ui.tr
import kotlin.math.min

/**
 * Floating navigation strip on top of the canvas: current zoom, and one chip per frame.
 * Tap a frame to fly to it, long press to select it.
 */
@Composable
fun NavigatorStrip(state: EditorState) {
    val frames = state.topFrames()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        ZoomChip(state, Modifier)
        if (frames.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f, fill = false)) {
                items(frames, key = { it.id }) { f ->
                    val selected = f.id in state.selection
                    val colors = MaterialTheme.colorScheme
                    val bg by animateColorAsState(if (selected) colors.secondaryContainer else colors.surfaceContainerHigh, Motion.effects(), label = "chip")
                    val interaction = remember { MutableInteractionSource() }
                    Surface(shape = CircleShape, color = bg, shadowElevation = 2.dp, modifier = Modifier.pressScale(interaction, 0.94f)) {
                        Row(
                            Modifier
                                .combinedClickable(
                                    interactionSource = interaction,
                                    indication = ripple(),
                                    onClick = {
                                        Haptics.play(Haptic.TICK)
                                        state.zoomToRect(f.bounds(), maxScale = 4f)
                                    },
                                    onLongClick = {
                                        Haptics.play(Haptic.LONG_PRESS)
                                        state.selection = setOf(f.id)
                                    },
                                )
                                .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(MaketIcons.Frame, null, Modifier.size(16.dp), tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant)
                            Spacer(Modifier.width(8.dp))
                            Text(f.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (selected) colors.onSecondaryContainer else colors.onSurface)
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ insert panel

@Composable
private fun InsertTile(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(interaction, 0.92f)
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(interactionSource = interaction, indication = ripple(), onClick = { Haptics.play(Haptic.CLICK); onClick() })
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp, 48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun PresetCard(p: FramePreset, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .width(112.dp)
            .pressScale(interaction, 0.95f)
            .clip(MaterialTheme.shapes.large)
            .background(colors.surfaceContainerHigh)
            .combinedClickable(interactionSource = interaction, indication = ripple(), onClick = { Haptics.play(Haptic.CLICK); onClick() })
            .padding(12.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
            val k = min(56f / p.w, 64f / p.h)
            Box(
                Modifier
                    .size((p.w * k).dp, (p.h * k).dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(colors.surfaceContainerLowest)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(p.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${fmt(p.w)} × ${fmt(p.h)}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

/** Insert panel behind the toolbar FAB: frames by device, elements, image and pages — all one tap. */
@Composable
fun InsertSheet(state: EditorState, onInsertImage: () -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun center() = state.toWorld(state.canvasCenter())
    fun done(action: () -> Unit) {
        onDismiss()
        action()
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Text(tr("Insert", "Добавить"), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 24.dp, bottom = 8.dp))
        Text(
            tr("Frames", "Фреймы"),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 8.dp),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(FramePresets) { p ->
                PresetCard(p) { done { state.insertPresetFrame(p.w, p.h, p.name) } }
            }
        }
        Text(
            tr("Elements", "Элементы"),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 4.dp),
        )
        val tools = listOf(Tool.RECT, Tool.ELLIPSE, Tool.LINE, Tool.ARROW, Tool.POLYGON, Tool.STAR)
        val entries: List<Triple<ImageVector, String, () -> Unit>> = tools.map { t -> Triple(t.icon(), t.label) { done { state.createAt(center(), t) } } } +
            listOf(
                Triple(MaketIcons.Text, tr("Text", "Текст")) { done { state.createText(center()) } },
                Triple(MaketIcons.Image, tr("Image", "Изображение")) { done { onInsertImage() } },
            )
        entries.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                row.forEach { (icon, label, action) -> InsertTile(icon, label, Modifier.weight(1f), action) }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text(
            tr("Page", "Страница"),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 4.dp),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            InsertTile(MaketIcons.Layers, tr("New page", "Новая страница"), Modifier.weight(1f)) { done { state.addPage() } }
            InsertTile(MaketIcons.Size, tr("Fit all", "Показать всё"), Modifier.weight(1f)) { done { state.zoomToFit() } }
            Spacer(Modifier.weight(2f))
        }
        Spacer(Modifier.height(24.dp))
    }
}
