package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.AudioTrackConfig
import com.example.ui.components.GlassCard
import com.example.ui.components.IosSettingRow
import com.example.ui.theme.AngkorBlue
import com.example.ui.theme.AngkorEmerald
import com.example.ui.theme.AngkorRed
import com.example.ui.theme.AngkorTextSecondary
import com.example.ui.theme.AngkorWhite
import com.example.util.AngkorStrings

@Composable
fun AudioScreen(
    strings: AngkorStrings,
    audioConfig: AudioTrackConfig,
    isRecordingVoice: Boolean,
    onPickBgm: (Uri) -> Unit,
    onClearBgm: () -> Unit,
    onToggleVoiceRecording: () -> Unit,
    onUpdateAudioConfig: ((AudioTrackConfig) -> AudioTrackConfig) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickBgm(uri)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleVoiceRecording()
        } else {
            onShowMessage(strings.micPermissionNeeded)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.audio,
            style = MaterialTheme.typography.headlineMedium,
            color = AngkorWhite
        )

        // Background Music
        GlassCard(borderColor = AngkorBlue.copy(alpha = 0.45f)) {
            Text(
                text = strings.backgroundMusic,
                style = MaterialTheme.typography.titleMedium,
                color = AngkorWhite
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = audioConfig.bgmName.ifBlank { "—" },
                style = MaterialTheme.typography.bodySmall,
                color = AngkorTextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = AngkorBlue),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pick_bgm_button")
                ) {
                    Icon(Icons.Outlined.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.pickAudio)
                }
                if (!audioConfig.bgmUriString.isNullOrBlank()) {
                    IconButton(
                        onClick = onClearBgm,
                        modifier = Modifier.testTag("clear_bgm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = strings.clearAudio,
                            tint = AngkorRed
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "${strings.videoVolumeLabel}: ${(audioConfig.videoVolume * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = AngkorWhite
            )
            Slider(
                value = audioConfig.videoVolume,
                onValueChange = { v -> onUpdateAudioConfig { it.copy(videoVolume = v) } },
                valueRange = 0f..1.5f,
                modifier = Modifier.testTag("audio_video_volume_slider")
            )

            Text(
                text = "${strings.bgmVolumeLabel}: ${(audioConfig.bgmVolume * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = AngkorWhite
            )
            Slider(
                value = audioConfig.bgmVolume,
                onValueChange = { v -> onUpdateAudioConfig { it.copy(bgmVolume = v) } },
                valueRange = 0f..1.5f,
                modifier = Modifier.testTag("audio_bgm_volume_slider")
            )
        }

        // Voiceover Recorder (real MediaRecorder + RECORD_AUDIO permission)
        GlassCard(borderColor = AngkorRed.copy(alpha = 0.45f)) {
            Text(
                text = strings.voiceover,
                style = MaterialTheme.typography.titleMedium,
                color = AngkorWhite
            )
            if (!audioConfig.voiceoverPath.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = audioConfig.voiceoverPath.substringAfterLast('/'),
                    style = MaterialTheme.typography.labelSmall,
                    color = AngkorEmerald
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted || isRecordingVoice) {
                        onToggleVoiceRecording()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecordingVoice) AngkorRed else AngkorBlue
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("voiceover_record_button")
            ) {
                Icon(
                    imageVector = if (isRecordingVoice) Icons.Outlined.Stop else Icons.Outlined.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isRecordingVoice) strings.stopRecording else strings.startRecording)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${strings.voiceVolumeLabel}: ${(audioConfig.voiceoverVolume * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = AngkorWhite
            )
            Slider(
                value = audioConfig.voiceoverVolume,
                onValueChange = { v -> onUpdateAudioConfig { it.copy(voiceoverVolume = v) } },
                valueRange = 0f..1.5f,
                modifier = Modifier.testTag("audio_voice_volume_slider")
            )
        }

        // Extract Audio Only
        GlassCard {
            IosSettingRow(
                title = strings.extractAudio,
                checked = audioConfig.extractAudioOnly,
                onCheckedChange = { checked ->
                    onUpdateAudioConfig { it.copy(extractAudioOnly = checked) }
                },
                testTag = "extract_audio_switch"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
