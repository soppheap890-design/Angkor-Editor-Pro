package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CropAspect
import com.example.model.EditorProject
import com.example.model.VideoClipItem
import com.example.ui.components.EditorVideoPreview
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChipRow
import com.example.ui.components.MultiTrackTimeline
import com.example.ui.components.formatTimecode
import com.example.ui.theme.AngkorBlue
import com.example.ui.theme.AngkorRed
import com.example.ui.theme.AngkorTextSecondary
import com.example.ui.theme.AngkorWhite
import com.example.util.AngkorStrings

@Composable
fun VideoEditorScreen(
    strings: AngkorStrings,
    project: EditorProject,
    selectedClipIndex: Int,
    selectedTextId: String?,
    selectedImageId: String?,
    playheadMs: Long,
    isPlaying: Boolean,
    onImportMoreVideos: (List<Uri>) -> Unit,
    onSelectClip: (Int) -> Unit,
    onPlayPauseToggle: () -> Unit,
    onPlayheadUpdate: (Long) -> Unit,
    onUpdateSelectedClip: ((VideoClipItem) -> VideoClipItem) -> Unit,
    onSplitClip: () -> Unit,
    onMoveClip: (Int) -> Unit,
    onDeleteClip: () -> Unit,
    onSelectText: (String) -> Unit,
    onMoveText: (String, Float, Float, Float?) -> Unit,
    onSelectImage: (String) -> Unit,
    onMoveImage: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) onImportMoreVideos(uris)
    }

    val activeClip = project.clips.getOrNull(selectedClipIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EditorVideoPreview(
            project = project,
            selectedClipIndex = selectedClipIndex,
            playheadMs = playheadMs,
            isPlaying = isPlaying,
            emptyLabel = strings.importToStart,
            selectedTextId = selectedTextId,
            selectedImageId = selectedImageId,
            onPlayPauseToggle = onPlayPauseToggle,
            onPlayheadUpdate = onPlayheadUpdate,
            onSelectText = onSelectText,
            onMoveText = onMoveText,
            onSelectImage = onSelectImage,
            onMoveImage = onMoveImage
        )

        // Add Clip + Timeline
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.timeline,
                style = MaterialTheme.typography.titleMedium,
                color = AngkorWhite
            )
            Button(
                onClick = {
                    videoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AngkorBlue),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("editor_add_clip_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.addClip)
            }
        }

        MultiTrackTimeline(
            project = project,
            selectedClipIndex = selectedClipIndex,
            playheadMs = playheadMs,
            onSelectClip = onSelectClip,
            onScrubPlayhead = onPlayheadUpdate
        )

        if (activeClip != null) {
            // Trim & Split & Reorder
            GlassCard {
                Text(
                    text = "${strings.trim} • ${activeClip.displayName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = AngkorWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${formatTimecode(activeClip.trimStartMs)} — ${formatTimecode(activeClip.trimEndMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AngkorBlue
                )
                val maxDur = activeClip.durationMs.coerceAtLeast(1000L).toFloat()
                RangeSlider(
                    value = activeClip.trimStartMs.toFloat()..activeClip.trimEndMs.toFloat(),
                    onValueChange = { range ->
                        val s = range.start.toLong().coerceAtLeast(0L)
                        val e = range.endInclusive.toLong().coerceAtLeast(s + 300L)
                        onUpdateSelectedClip { it.copy(trimStartMs = s, trimEndMs = e) }
                    },
                    valueRange = 0f..maxDur,
                    modifier = Modifier.testTag("clip_trim_slider")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSplitClip,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("split_clip_button")
                    ) {
                        Icon(Icons.Outlined.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.split)
                    }
                    IconButton(
                        onClick = { onMoveClip(-1) },
                        enabled = selectedClipIndex > 0,
                        modifier = Modifier.testTag("move_clip_left_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.merge)
                    }
                    IconButton(
                        onClick = { onMoveClip(1) },
                        enabled = selectedClipIndex < project.clips.lastIndex,
                        modifier = Modifier.testTag("move_clip_right_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = strings.merge)
                    }
                    IconButton(
                        onClick = onDeleteClip,
                        modifier = Modifier.testTag("delete_clip_button")
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = strings.deleteClip,
                            tint = AngkorRed
                        )
                    }
                }
            }

            // Speed, Volume & Mute, Rotate & Crop
            GlassCard {
                Text(
                    text = "${strings.speed}: ${String.format("%.2fx", activeClip.speed)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = AngkorWhite
                )
                Slider(
                    value = activeClip.speed,
                    onValueChange = { spd -> onUpdateSelectedClip { it.copy(speed = spd) } },
                    valueRange = 0.25f..3.0f,
                    modifier = Modifier.testTag("clip_speed_slider")
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${strings.volume}: ${(activeClip.volume * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = AngkorWhite
                    )
                    OutlinedButton(
                        onClick = { onUpdateSelectedClip { it.copy(muted = !it.muted) } },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clip_mute_button")
                    ) {
                        Icon(
                            imageVector = if (activeClip.muted) {
                                Icons.AutoMirrored.Outlined.VolumeOff
                            } else {
                                Icons.AutoMirrored.Outlined.VolumeUp
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (activeClip.muted) strings.unmute else strings.mute)
                    }
                }
                Slider(
                    value = activeClip.volume,
                    onValueChange = { vol -> onUpdateSelectedClip { it.copy(volume = vol) } },
                    valueRange = 0f..1.5f,
                    modifier = Modifier.testTag("clip_volume_slider")
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.cropRotate,
                        style = MaterialTheme.typography.titleMedium,
                        color = AngkorWhite
                    )
                    OutlinedButton(
                        onClick = {
                            onUpdateSelectedClip {
                                it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360)
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clip_rotate_button")
                    ) {
                        Icon(Icons.Outlined.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${strings.rotate90} (${activeClip.rotationDegrees}°)")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                GlassChipRow(
                    items = CropAspect.entries,
                    selectedItem = activeClip.cropAspect,
                    labelFor = { it.label },
                    onSelect = { ratio -> onUpdateSelectedClip { it.copy(cropAspect = ratio) } },
                    testTagPrefix = "crop_ratio_chip"
                )
            }
        } else {
            GlassCard {
                Text(
                    text = strings.noProjectsHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AngkorTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
