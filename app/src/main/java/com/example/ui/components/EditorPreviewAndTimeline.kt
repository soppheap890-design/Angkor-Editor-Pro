package com.example.ui.components

import android.graphics.Typeface
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.model.ColorFilterPreset
import com.example.model.EditorProject
import com.example.model.ImageLayerItem
import com.example.model.TextAlignOption
import com.example.model.TextEntranceAnim
import com.example.model.TextFontOption
import com.example.model.TextLayerItem
import com.example.model.TextLoopAnim
import com.example.ui.theme.AngkorBlack
import com.example.ui.theme.AngkorBlue
import com.example.ui.theme.AngkorGlassElevated
import com.example.ui.theme.AngkorGlassStroke
import com.example.ui.theme.AngkorRed
import com.example.ui.theme.AngkorTextSecondary
import com.example.ui.theme.AngkorWhite
import com.example.ui.theme.BebasNeueFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KantumruyProFamily
import com.example.ui.theme.NotoSansKhmerFamily
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.PacificoFamily
import com.example.ui.theme.PlayfairFamily
import com.example.ui.theme.PlusJakartaFamily
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EditorVideoPreview(
    project: EditorProject,
    selectedClipIndex: Int,
    playheadMs: Long,
    isPlaying: Boolean,
    emptyLabel: String,
    selectedTextId: String?,
    selectedImageId: String?,
    onPlayPauseToggle: () -> Unit,
    onPlayheadUpdate: (Long) -> Unit,
    onSelectText: (String) -> Unit,
    onMoveText: (String, Float, Float, Float?) -> Unit,
    onSelectImage: (String) -> Unit,
    onMoveImage: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
        }
    }

    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    val activeClip = project.clips.getOrNull(selectedClipIndex) ?: project.clips.firstOrNull()

    LaunchedEffect(
        activeClip?.uriString,
        activeClip?.trimStartMs,
        activeClip?.trimEndMs
    ) {
        if (activeClip == null) {
            player.clearMediaItems()
        } else {
            val item = MediaItem.Builder()
                .setUri(Uri.parse(activeClip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(activeClip.trimStartMs)
                        .setEndPositionMs(activeClip.trimEndMs.coerceAtLeast(activeClip.trimStartMs + 300L))
                        .build()
                )
                .build()
            player.setMediaItem(item)
            player.prepare()
        }
    }

    LaunchedEffect(activeClip?.speed, activeClip?.muted, activeClip?.volume, project.audioConfig.videoVolume) {
        if (activeClip != null) {
            player.setPlaybackSpeed(activeClip.speed.coerceIn(0.25f, 4f))
            player.volume = if (activeClip.muted) 0f else (activeClip.volume * project.audioConfig.videoVolume).coerceIn(0f, 1f)
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying && activeClip != null) player.play() else player.pause()
    }

    LaunchedEffect(isPlaying, activeClip?.id) {
        while (isPlaying && activeClip != null) {
            onPlayheadUpdate(player.currentPosition.coerceAtLeast(0L))
            delay(100L)
        }
    }

    val filterTint: Color = when (project.filterPreset) {
        ColorFilterPreset.NORMAL -> Color.Transparent
        ColorFilterPreset.VIVID -> Color(0x18287BFF)
        ColorFilterPreset.NOIR -> Color(0x4508090D)
        ColorFilterPreset.WARM_ANGKOR -> Color(0x28FF7A30)
        ColorFilterPreset.CYBER_NEON -> Color(0x26FF304F)
        ColorFilterPreset.CINEMA_COOL -> Color(0x2412A6FF)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "overlay_loop")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse"
    )
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "float"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(22.dp))
                .background(AngkorBlack)
                .border(1.dp, AngkorGlassStroke, RoundedCornerShape(22.dp))
        ) {
            val boxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val boxHeightPx = with(LocalDensity.current) { maxHeight.toPx() }

            if (activeClip == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = AngkorBlue,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = emptyLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AngkorTextSecondary
                    )
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            this.player = player
                        }
                    },
                    update = { view -> view.player = player },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = activeClip.rotationDegrees.toFloat()
                        }
                )
            }

            if (filterTint != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(filterTint)
                )
            }

            // Image & Sticker Layers
            project.imageLayers.forEach { layer ->
                if (playheadMs in layer.startMs..layer.endMs || !isPlaying) {
                    val isSelected = layer.id == selectedImageId
                    val animShiftY = if (layer.loopAnim == TextLoopAnim.FLOATING) floatOffset else 0f
                    val animScale = if (layer.loopAnim == TextLoopAnim.PULSE) pulseScale else 1f
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    ((layer.xFraction * boxWidthPx) - 36f).roundToInt(),
                                    ((layer.yFraction * boxHeightPx) - 36f + animShiftY).roundToInt()
                                )
                            }
                            .graphicsLayer {
                                scaleX = layer.scale * animScale
                                scaleY = layer.scale * animScale
                                rotationZ = layer.rotationDegrees
                                alpha = layer.opacity
                            }
                            .then(
                                if (isSelected) Modifier.border(1.5.dp, AngkorBlue, RoundedCornerShape(10.dp))
                                else Modifier
                            )
                            .pointerInput(layer.id) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    onSelectImage(layer.id)
                                    val nx = (layer.xFraction + dragAmount.x / boxWidthPx).coerceIn(0.05f, 0.95f)
                                    val ny = (layer.yFraction + dragAmount.y / boxHeightPx).coerceIn(0.05f, 0.95f)
                                    onMoveImage(layer.id, nx, ny)
                                }
                            }
                            .padding(4.dp)
                    ) {
                        if (!layer.stickerEmoji.isNullOrBlank()) {
                            Text(text = layer.stickerEmoji, fontSize = 36.sp)
                        } else if (!layer.uriString.isNullOrBlank()) {
                            AsyncImage(
                                model = Uri.parse(layer.uriString),
                                contentDescription = "Image layer",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(
                                        if (layer.hasBorder) Modifier.border(2.dp, AngkorWhite, RoundedCornerShape(10.dp))
                                        else Modifier
                                    )
                            )
                        }
                    }
                }
            }

            // Text Layers (draggable + pinch-to-resize)
            project.textLayers.forEach { layer ->
                if (playheadMs in layer.startMs..layer.endMs || !isPlaying) {
                    OverlayTextNode(
                        layer = layer,
                        isSelected = layer.id == selectedTextId,
                        playheadMs = playheadMs,
                        pulseScale = pulseScale,
                        floatOffset = floatOffset,
                        boxWidthPx = boxWidthPx,
                        boxHeightPx = boxHeightPx,
                        onSelect = { onSelectText(layer.id) },
                        onTransform = { nx, ny, newSize ->
                            onMoveText(layer.id, nx, ny, newSize)
                        }
                    )
                }
            }

            // Play / Pause pill overlay bottom-left
            IconButton(
                onClick = onPlayPauseToggle,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .testTag("preview_play_pause_button")
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AngkorBlack.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, AngkorGlassStroke)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = AngkorWhite,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(22.dp)
                    )
                }
            }

            Text(
                text = formatTimecode(playheadMs) + " / " + formatTimecode(project.totalDurationMs),
                style = MaterialTheme.typography.labelSmall,
                color = AngkorWhite,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AngkorBlack.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun OverlayTextNode(
    layer: TextLayerItem,
    isSelected: Boolean,
    playheadMs: Long,
    pulseScale: Float,
    floatOffset: Float,
    boxWidthPx: Float,
    boxHeightPx: Float,
    onSelect: () -> Unit,
    onTransform: (Float, Float, Float?) -> Unit
) {
    val fontFamily = remember(layer.fontOption, layer.customFontPath) {
        val custom = layer.customFontPath?.let { path ->
            val f = File(path)
            if (f.exists()) runCatching { FontFamily(Typeface.createFromFile(f)) }.getOrNull() else null
        }
        custom ?: when (layer.fontOption) {
            TextFontOption.KANTUMRUY -> KantumruyProFamily
            TextFontOption.NOTO_KHMER -> NotoSansKhmerFamily
            TextFontOption.OUTFIT -> OutfitFamily
            TextFontOption.PLUS_JAKARTA -> PlusJakartaFamily
            TextFontOption.BEBAS -> BebasNeueFamily
            TextFontOption.PACIFICO -> PacificoFamily
            TextFontOption.PLAYFAIR -> PlayfairFamily
            TextFontOption.MONO -> JetBrainsMonoFamily
        }
    }

    val visibleText = if (layer.entranceAnim == TextEntranceAnim.TYPEWRITER) {
        val elapsed = (playheadMs - layer.startMs - layer.animDelayMs).coerceAtLeast(0L)
        val frac = (elapsed.toFloat() / layer.animDurationMs.coerceAtLeast(100L)).coerceIn(0f, 1f)
        val count = (layer.text.length * frac).roundToInt().coerceIn(1, layer.text.length.coerceAtLeast(1))
        layer.text.take(count)
    } else {
        layer.text
    }

    val loopScale = if (layer.loopAnim == TextLoopAnim.PULSE) pulseScale else 1f
    val loopShiftY = if (layer.loopAnim == TextLoopAnim.FLOATING) floatOffset else 0f

    val textColor = Color(layer.colorLong)
    val style = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight(layer.fontWeight.weightValue),
        fontStyle = if (layer.fontWeight.italic) FontStyle.Italic else FontStyle.Normal,
        fontSize = layer.fontSizeSp.coerceIn(8f, 200f).sp,
        letterSpacing = layer.letterSpacingSp.sp,
        lineHeight = (layer.fontSizeSp * layer.lineHeightMultiplier).sp,
        brush = if (layer.useGradient) {
            Brush.horizontalGradient(listOf(textColor, Color(layer.gradientEndLong)))
        } else {
            null
        },
        shadow = if (layer.shadowEnabled) {
            Shadow(color = Color(layer.strokeLong), offset = Offset(3f, 3f), blurRadius = 6f)
        } else {
            null
        }
    )

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    ((layer.xFraction * boxWidthPx) - 90f).roundToInt(),
                    ((layer.yFraction * boxHeightPx) - 24f + loopShiftY).roundToInt()
                )
            }
            .graphicsLayer {
                scaleX = loopScale
                scaleY = loopScale
                rotationZ = layer.rotationDegrees
            }
            .alpha(layer.opacity)
            .then(
                if (Color(layer.backgroundLong).alpha > 0f) {
                    Modifier.background(Color(layer.backgroundLong), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .then(
                if (isSelected) Modifier.border(1.5.dp, AngkorRed, RoundedCornerShape(8.dp))
                else Modifier
            )
            .pointerInput(layer.id) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onSelect()
                    val nx = (layer.xFraction + pan.x / boxWidthPx).coerceIn(0.05f, 0.95f)
                    val ny = (layer.yFraction + pan.y / boxHeightPx).coerceIn(0.05f, 0.95f)
                    val newSize = if (zoom != 1f) (layer.fontSizeSp * zoom).coerceIn(8f, 200f) else null
                    onTransform(nx, ny, newSize)
                }
            }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = visibleText,
            style = if (layer.useGradient) style else style.copy(color = textColor),
            textAlign = when (layer.alignment) {
                TextAlignOption.START -> TextAlign.Start
                TextAlignOption.CENTER -> TextAlign.Center
                TextAlignOption.END -> TextAlign.End
            }
        )
    }
}

@Composable
fun MultiTrackTimeline(
    project: EditorProject,
    selectedClipIndex: Int,
    playheadMs: Long,
    onSelectClip: (Int) -> Unit,
    onScrubPlayhead: (Long) -> Unit
) {
    val totalMs = project.totalDurationMs.coerceAtLeast(1000L)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AngkorGlassElevated.copy(alpha = 0.72f))
            .border(1.dp, AngkorGlassStroke, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Scrubber
        Slider(
            value = playheadMs.coerceIn(0L, totalMs).toFloat(),
            onValueChange = { onScrubPlayhead(it.toLong()) },
            valueRange = 0f..totalMs.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = AngkorRed,
                activeTrackColor = AngkorRed,
                inactiveTrackColor = AngkorGlassStroke
            ),
            modifier = Modifier.testTag("timeline_scrubber")
        )

        // Video clips track
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(project.clips, key = { _, c -> c.id }) { idx, clip ->
                val selected = idx == selectedClipIndex
                Box(
                    modifier = Modifier
                        .width((clip.effectiveDurationMs / 100L).coerceIn(84L, 180L).toInt().dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    if (selected) AngkorRed.copy(alpha = 0.55f) else AngkorBlue.copy(alpha = 0.35f),
                                    AngkorBlack
                                )
                            )
                        )
                        .border(
                            1.5.dp,
                            if (selected) AngkorRed else AngkorGlassStroke,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectClip(idx) }
                        .padding(horizontal = 8.dp)
                        .testTag("timeline_clip_$idx"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(
                            text = clip.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = AngkorWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatTimecode(clip.effectiveDurationMs)} • ${clip.speed}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = AngkorTextSecondary
                        )
                    }
                }
            }
        }

        // Visual ruler / audio & text track indicator
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val step = (size.width / 12f).coerceAtLeast(8f)
            var x = 0f
            while (x <= size.width) {
                drawLine(
                    color = AngkorTextSecondary.copy(alpha = 0.35f),
                    start = Offset(x, 4f),
                    end = Offset(x, size.height),
                    strokeWidth = 2f
                )
                x += step
            }
            val headX = ((playheadMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)) * size.width
            drawLine(
                color = AngkorRed,
                start = Offset(headX, 0f),
                end = Offset(headX, size.height),
                strokeWidth = 4f
            )
        }
    }
}

fun formatTimecode(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
