package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ExportCodec
import com.example.model.ExportFps
import com.example.model.ExportResolution
import com.example.model.ExportSettingsState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChipRow
import com.example.ui.components.IosSettingRow
import com.example.ui.components.NeonActionButton
import com.example.ui.theme.AngkorBlue
import com.example.ui.theme.AngkorBlueContainer
import com.example.ui.theme.AngkorEmerald
import com.example.ui.theme.AngkorGlassStroke
import com.example.ui.theme.AngkorGlassSurface
import com.example.ui.theme.AngkorRed
import com.example.ui.theme.AngkorTextSecondary
import com.example.ui.theme.AngkorWhite
import com.example.util.AngkorStrings
import com.example.util.AppLanguage

@Composable
fun ExportScreen(
    strings: AngkorStrings,
    exportState: ExportSettingsState,
    clipCount: Int,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFps: (ExportFps) -> Unit,
    onSelectCodec: (ExportCodec) -> Unit,
    onStartExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.exportSettings,
            style = MaterialTheme.typography.headlineMedium,
            color = AngkorWhite
        )

        GlassCard(borderColor = AngkorBlue.copy(alpha = 0.45f)) {
            Text(strings.resolution, style = MaterialTheme.typography.titleMedium, color = AngkorWhite)
            Spacer(modifier = Modifier.height(8.dp))
            GlassChipRow(
                items = listOf(ExportResolution.P480, ExportResolution.P720, ExportResolution.P1080),
                selectedItem = exportState.resolution,
                labelFor = { it.label },
                onSelect = onSelectResolution,
                testTagPrefix = "res_chip_top"
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlassChipRow(
                items = listOf(ExportResolution.QHD_2K, ExportResolution.UHD_4K),
                selectedItem = exportState.resolution,
                labelFor = { it.label },
                onSelect = onSelectResolution,
                testTagPrefix = "res_chip_ultra"
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(strings.frameRate, style = MaterialTheme.typography.titleMedium, color = AngkorWhite)
            Spacer(modifier = Modifier.height(8.dp))
            GlassChipRow(
                items = ExportFps.entries,
                selectedItem = exportState.fps,
                labelFor = { "${it.value}" },
                onSelect = onSelectFps,
                testTagPrefix = "fps_chip"
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(strings.codec, style = MaterialTheme.typography.titleMedium, color = AngkorWhite)
            Spacer(modifier = Modifier.height(8.dp))
            GlassChipRow(
                items = ExportCodec.entries,
                selectedItem = exportState.codec,
                labelFor = { it.label },
                onSelect = onSelectCodec,
                testTagPrefix = "codec_chip"
            )
        }

        if (exportState.isExporting) {
            GlassCard(borderColor = AngkorRed.copy(alpha = 0.55f)) {
                Text(
                    text = "${strings.exporting} (${exportState.progressPercent}%)",
                    style = MaterialTheme.typography.titleMedium,
                    color = AngkorWhite
                )
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (exportState.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = AngkorRed,
                    trackColor = AngkorGlassStroke,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        exportState.errorMessage?.let { err ->
            GlassCard(borderColor = AngkorRed) {
                Text(text = err, style = MaterialTheme.typography.bodyMedium, color = AngkorRed)
            }
        }

        exportState.lastExportedDisplayPath?.let { fileName ->
            GlassCard(borderColor = AngkorEmerald) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AngkorEmerald)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(strings.exportSuccess, style = MaterialTheme.typography.titleMedium, color = AngkorWhite)
                        Text(fileName, style = MaterialTheme.typography.labelSmall, color = AngkorEmerald)
                    }
                }
            }
        }

        if (exportState.isExporting) {
            Button(
                onClick = {},
                enabled = false,
                colors = ButtonDefaults.buttonColors(containerColor = AngkorBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("${strings.exporting} (${exportState.progressPercent}%)")
            }
        } else {
            NeonActionButton(
                text = "${strings.startExport} ($clipCount clips)",
                onClick = onStartExport,
                testTag = "start_export_button"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun SettingsScreen(
    strings: AngkorStrings,
    currentLanguage: AppLanguage,
    hardwareAccel: Boolean,
    highQualityPreview: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onHardwareAccelChange: (Boolean) -> Unit,
    onHighQualityPreviewChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.settings,
            style = MaterialTheme.typography.headlineMedium,
            color = AngkorWhite
        )

        GlassCard(borderColor = AngkorBlue.copy(alpha = 0.45f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = AngkorBlue)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(strings.language, style = MaterialTheme.typography.titleMedium, color = AngkorWhite)
                    Text(strings.chooseLanguage, style = MaterialTheme.typography.bodySmall, color = AngkorTextSecondary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            AppLanguage.entries.forEach { lang ->
                val selected = lang == currentLanguage
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) AngkorBlueContainer else AngkorGlassSurface,
                    border = BorderStroke(1.dp, if (selected) AngkorBlue else AngkorGlassStroke),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .heightIn(min = 52.dp)
                        .clickable { onSelectLanguage(lang) }
                        .testTag("lang_option_${lang.code}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(lang.nativeLabel, style = MaterialTheme.typography.titleMedium, color = AngkorWhite)
                        RadioButton(
                            selected = selected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = AngkorBlue)
                        )
                    }
                }
            }
        }

        GlassCard {
            IosSettingRow(
                title = strings.hardwareAccel,
                checked = hardwareAccel,
                onCheckedChange = onHardwareAccelChange,
                testTag = "settings_hw_accel_switch"
            )
            Spacer(modifier = Modifier.height(8.dp))
            IosSettingRow(
                title = strings.highQualityPreview,
                checked = highQualityPreview,
                onCheckedChange = onHighQualityPreviewChange,
                testTag = "settings_hq_preview_switch"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
