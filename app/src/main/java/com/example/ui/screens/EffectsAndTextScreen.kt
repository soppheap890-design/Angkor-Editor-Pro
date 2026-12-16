package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColorAdjustments
import com.example.model.ColorFilterPreset
import com.example.model.EditorProject
import com.example.model.FontWeightOption
import com.example.model.ImageLayerItem
import com.example.model.ImportedFont
import com.example.model.TextAlignOption
import com.example.model.TextEntranceAnim
import com.example.model.TextExitAnim
import com.example.model.TextFontOption
import com.example.model.TextLayerItem
import com.example.model.TextLoopAnim
import com.example.model.TransitionPreset
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChipRow
import com.example.ui.components.IosSettingRow
import com.example.ui.theme.AngkorBlue
import com.example.ui.theme.AngkorGlassStroke
import com.example.ui.theme.AngkorRed
import com.example.ui.theme.AngkorWhite
import com.example.util.AngkorStrings
import com.example.util.AppLanguage
import kotlin.math.roundToInt

private val textSwatches = listOf(
    0xFFFFFFFFL, 0xFFFF304FL, 0xFF287BFFL, 0xFFFFC83DL, 0xFF10B981L, 0xFF08090DL
)
private val stickers = listOf("🇰🇭", "🔥", "✨", "🎬", "❤️", "⚡", "👑", "🎵")

@Composable
fun EffectsAndTextScreen(
    strings: AngkorStrings,
    language: AppLanguage,
    project: EditorProject,
    selectedTextId: String?,
    selectedImageId: String?,
    importedFonts: List<ImportedFont>,
    onSelectFilter: (ColorFilterPreset) -> Unit,
    onSelectTransition: (TransitionPreset) -> Unit,
    onUpdateAdjustments: ((ColorAdjustments) -> ColorAdjustments) -> Unit,
    onAddTextLayer: () -> Unit,
    onSelectTextLayer: (String) -> Unit,
    onUpdateTextLayer: (String, (TextLayerItem) -> TextLayerItem) -> Unit,
    onDeleteTextLayer: (String) -> Unit,
    onImportFont: (Uri) -> Unit,
    onAddSticker: (String) -> Unit,
    onImportImages: (List<Uri>) -> Unit,
    onSelectImageLayer: (String) -> Unit,
    onUpdateImageLayer: (String, (ImageLayerItem) -> ImageLayerItem) -> Unit,
    onDeleteImageLayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportFont(uri)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris ->
        if (uris.isNotEmpty()) onImportImages(uris)
    }

    val activeText = project.textLayers.firstOrNull { it.id == selectedTextId }
        ?: project.textLayers.firstOrNull()
    val activeImage = project.imageLayers.firstOrNull { it.id == selectedImageId }
        ?: project.imageLayers.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.effects,
            style = MaterialTheme.typography.headlineMedium,
            color = AngkorWhite
        )

        // Video Filters & Transitions
        GlassCard {
            Text(
                text = strings.filters,
                style = MaterialTheme.typography.titleMedium,
                color = AngkorWhite
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ColorFilterPreset.entries) { preset ->
                    val label = if (language == AppLanguage.KM) preset.labelKm else preset.labelEn
                    FilterChip(
                        selected = project.filterPreset == preset,
                        onClick = { onSelectFilter(preset) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("filter_chip_${preset.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.transitions,
                style = MaterialTheme.typography.titleMedium,
                color = AngkorWhite
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlassChipRow(
                items = TransitionPreset.entries,
                selectedItem = project.transitionPreset,
                labelFor = { if (language == AppLanguage.KM) it.labelKm else it.labelEn },
                onSelect = onSelectTransition,
                testTagPrefix = "transition_chip"
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.colorAdjustments,
                style = MaterialTheme.typography.titleMedium,
                color = AngkorWhite
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text("${strings.brightness}: ${(project.colorAdjustments.brightness * 100).roundToInt()}%", color = AngkorWhite)
            Slider(
                value = project.colorAdjustments.brightness,
                onValueChange = { b -> onUpdateAdjustments { it.copy(brightness = b) } },
                valueRange = -0.5f..0.5f,
                modifier = Modifier.testTag("adj_brightness_slider")
            )
            Text("${strings.contrast}: ${(project.colorAdjustments.contrast * 100).roundToInt()}%", color = AngkorWhite)
            Slider(
                value = project.colorAdjustments.contrast,
                onValueChange = { c -> onUpdateAdjustments { it.copy(contrast = c) } },
                valueRange = 0.5f..1.8f,
                modifier = Modifier.testTag("adj_contrast_slider")
            )
            Text("${strings.saturation}: ${(project.colorAdjustments.saturation * 100).roundToInt()}%", color = AngkorWhite)
            Slider(
                value = project.colorAdjustments.saturation,
                onValueChange = { s -> onUpdateAdjustments { it.copy(saturation = s) } },
                valueRange = 0f..2f,
                modifier = Modifier.testTag("adj_saturation_slider")
            )
        }

        // Advanced Text Editor
        GlassCard(borderColor = AngkorRed.copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.textLayers,
                    style = MaterialTheme.typography.titleMedium,
                    color = AngkorWhite
                )
                Button(
                    onClick = onAddTextLayer,
                    colors = ButtonDefaults.buttonColors(containerColor = AngkorRed),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("add_text_layer_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addText)
                }
            }

            if (project.textLayers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(project.textLayers, key = { it.id }) { layer ->
                        FilterChip(
                            selected = activeText?.id == layer.id,
                            onClick = { onSelectTextLayer(layer.id) },
                            label = { Text(layer.text.take(16).ifBlank { "Text" }) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("select_text_${layer.id}")
                        )
                    }
                }
            }

            activeText?.let { layer ->
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = layer.text,
                        onValueChange = { txt -> onUpdateTextLayer(layer.id) { it.copy(text = txt) } },
                        label = { Text(strings.textLayers) },
                        modifier = Modifier.weight(1f).testTag("text_content_input")
                    )
                    IconButton(
                        onClick = { onDeleteTextLayer(layer.id) },
                        modifier = Modifier.testTag("delete_text_layer_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = AngkorRed)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.fontStyle, style = MaterialTheme.typography.labelLarge, color = AngkorWhite)
                    OutlinedButton(
                        onClick = { fontPicker.launch(arrayOf("font/*", "application/octet-stream", "*/*")) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("import_font_button")
                    ) {
                        Icon(Icons.Outlined.FontDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.importFont)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TextFontOption.entries) { opt ->
                        FilterChip(
                            selected = layer.customFontPath == null && layer.fontOption == opt,
                            onClick = {
                                onUpdateTextLayer(layer.id) {
                                    it.copy(fontOption = opt, customFontPath = null, customFontName = null)
                                }
                            },
                            label = { Text(opt.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    items(importedFonts) { imp ->
                        FilterChip(
                            selected = layer.customFontPath == imp.filePath,
                            onClick = {
                                onUpdateTextLayer(layer.id) {
                                    it.copy(customFontPath = imp.filePath, customFontName = imp.name)
                                }
                            },
                            label = { Text(imp.name) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FontWeightOption.entries) { fw ->
                        FilterChip(
                            selected = layer.fontWeight == fw,
                            onClick = { onUpdateTextLayer(layer.id) { it.copy(fontWeight = fw) } },
                            label = { Text(fw.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("${strings.fontSize}: ${layer.fontSizeSp.roundToInt()} px", color = AngkorWhite)
                Slider(
                    value = layer.fontSizeSp,
                    onValueChange = { sz -> onUpdateTextLayer(layer.id) { it.copy(fontSizeSp = sz) } },
                    valueRange = 8f..120f,
                    modifier = Modifier.testTag("text_size_slider")
                )

                Text(strings.textColor, style = MaterialTheme.typography.labelLarge, color = AngkorWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    textSwatches.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (layer.colorLong == hex) 2.5.dp else 1.dp,
                                    color = if (layer.colorLong == hex) AngkorBlue else AngkorGlassStroke,
                                    shape = CircleShape
                                )
                                .clickable { onUpdateTextLayer(layer.id) { it.copy(colorLong = hex) } }
                        )
                    }
                }

                IosSettingRow(
                    title = strings.gradientText,
                    checked = layer.useGradient,
                    onCheckedChange = { g -> onUpdateTextLayer(layer.id) { it.copy(useGradient = g) } },
                    testTag = "text_gradient_switch"
                )
                IosSettingRow(
                    title = strings.shadow,
                    checked = layer.shadowEnabled,
                    onCheckedChange = { s -> onUpdateTextLayer(layer.id) { it.copy(shadowEnabled = s) } },
                    testTag = "text_shadow_switch"
                )

                Text("${strings.opacity}: ${(layer.opacity * 100).roundToInt()}%", color = AngkorWhite)
                Slider(
                    value = layer.opacity,
                    onValueChange = { op -> onUpdateTextLayer(layer.id) { it.copy(opacity = op) } },
                    valueRange = 0.1f..1f
                )
                Text("${strings.rotation}: ${layer.rotationDegrees.roundToInt()}°", color = AngkorWhite)
                Slider(
                    value = layer.rotationDegrees,
                    onValueChange = { r -> onUpdateTextLayer(layer.id) { it.copy(rotationDegrees = r) } },
                    valueRange = -180f..180f
                )

                GlassChipRow(
                    items = TextAlignOption.entries,
                    selectedItem = layer.alignment,
                    labelFor = { it.label },
                    onSelect = { al -> onUpdateTextLayer(layer.id) { it.copy(alignment = al) } },
                    testTagPrefix = "text_align"
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(strings.textAnimations, style = MaterialTheme.typography.titleMedium, color = AngkorWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Text(strings.entranceAnim, style = MaterialTheme.typography.labelLarge, color = AngkorWhite)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TextEntranceAnim.entries) { anim ->
                        FilterChip(
                            selected = layer.entranceAnim == anim,
                            onClick = { onUpdateTextLayer(layer.id) { it.copy(entranceAnim = anim) } },
                            label = { Text(anim.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text(strings.exitAnim, style = MaterialTheme.typography.labelLarge, color = AngkorWhite)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TextExitAnim.entries) { anim ->
                        FilterChip(
                            selected = layer.exitAnim == anim,
                            onClick = { onUpdateTextLayer(layer.id) { it.copy(exitAnim = anim) } },
                            label = { Text(anim.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text(strings.loopAnim, style = MaterialTheme.typography.labelLarge, color = AngkorWhite)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TextLoopAnim.entries) { anim ->
                        FilterChip(
                            selected = layer.loopAnim == anim,
                            onClick = { onUpdateTextLayer(layer.id) { it.copy(loopAnim = anim) } },
                            label = { Text(anim.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        // Stickers & Image Layers
        GlassCard(borderColor = AngkorBlue.copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(strings.stickersAndImages, style = MaterialTheme.typography.titleMedium, color = AngkorWhite)
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("effects_add_image_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addImages)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(stickers) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, AngkorGlassStroke, RoundedCornerShape(12.dp))
                            .clickable { onAddSticker(emoji) }
                            .testTag("sticker_btn_$emoji"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 22.sp)
                    }
                }
            }

            if (project.imageLayers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(project.imageLayers, key = { it.id }) { img ->
                        FilterChip(
                            selected = activeImage?.id == img.id,
                            onClick = { onSelectImageLayer(img.id) },
                            label = { Text(img.stickerEmoji ?: "Image") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            activeImage?.let { img ->
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${strings.opacity}: ${(img.opacity * 100).roundToInt()}%", color = AngkorWhite)
                    IconButton(onClick = { onDeleteImageLayer(img.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = AngkorRed)
                    }
                }
                Slider(
                    value = img.opacity,
                    onValueChange = { op -> onUpdateImageLayer(img.id) { it.copy(opacity = op) } },
                    valueRange = 0.1f..1f
                )
                Text("Scale: ${String.format("%.1fx", img.scale)}", color = AngkorWhite)
                Slider(
                    value = img.scale,
                    onValueChange = { sc -> onUpdateImageLayer(img.id) { it.copy(scale = sc) } },
                    valueRange = 0.4f..2.5f
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
