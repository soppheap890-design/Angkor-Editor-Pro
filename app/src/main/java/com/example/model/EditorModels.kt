package com.example.model

import java.util.UUID

enum class CropAspect(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    SQUARE("1:1", 1f),
    PORTRAIT("9:16", 9f / 16f),
    LANDSCAPE("16:9", 16f / 9f),
    CLASSIC("4:3", 4f / 3f)
}

enum class ColorFilterPreset(val labelKm: String, val labelEn: String) {
    NORMAL("ធម្មតា", "Normal"),
    VIVID("ពណ៌ភ្លឺច្បាស់", "Vivid"),
    NOIR("ស-ខ្មៅ", "Noir"),
    WARM_ANGKOR("អង្គរកក់ក្តៅ", "Warm Angkor"),
    CYBER_NEON("ណេអុងខៀវ-ក្រហម", "Cyber Neon"),
    CINEMA_COOL("ភាពយន្តត្រជាក់", "Cinema Cool")
}

enum class TransitionPreset(val labelKm: String, val labelEn: String) {
    NONE("គ្មាន", "None"),
    CROSSFADE("រលាយចូលគ្នា", "Crossfade"),
    SLIDE("រុញឆ្លង", "Slide"),
    ZOOM("ពង្រីក", "Zoom")
}

enum class FontWeightOption(val label: String, val weightValue: Int, val italic: Boolean = false) {
    REGULAR("Regular", 400),
    BOLD("Bold", 700),
    ITALIC("Italic", 400, italic = true),
    THIN("Thin", 100),
    LIGHT("Light", 300),
    MEDIUM("Medium", 500),
    SEMI_BOLD("Semi Bold", 600),
    EXTRA_BOLD("Extra Bold", 800)
}

enum class TextFontOption(val key: String, val label: String) {
    KANTUMRUY("kantumruy", "Kantumruy Pro (ខ្មែរ)"),
    NOTO_KHMER("noto_khmer", "Noto Sans Khmer"),
    OUTFIT("outfit", "Outfit Modern"),
    PLUS_JAKARTA("jakarta", "Plus Jakarta Sans"),
    BEBAS("bebas", "Bebas Neue"),
    PACIFICO("pacifico", "Pacifico Script"),
    PLAYFAIR("playfair", "Playfair Display"),
    MONO("mono", "JetBrains Mono")
}

enum class TextAlignOption(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right")
}

enum class TextEntranceAnim(val label: String) {
    NONE("None"),
    FADE_IN("Fade In"),
    SLIDE_UP("Slide Up"),
    SLIDE_DOWN("Slide Down"),
    SLIDE_LEFT("Slide Left"),
    SLIDE_RIGHT("Slide Right"),
    ZOOM_IN("Zoom In"),
    BOUNCE_IN("Bounce In"),
    TYPEWRITER("Typewriter")
}

enum class TextExitAnim(val label: String) {
    NONE("None"),
    FADE_OUT("Fade Out"),
    SLIDE_OUT("Slide Out"),
    ZOOM_OUT("Zoom Out"),
    BOUNCE_OUT("Bounce Out")
}

enum class TextLoopAnim(val label: String) {
    NONE("None"),
    PULSE("Pulse"),
    FLOATING("Floating"),
    SHAKE("Shake"),
    SWING("Swing"),
    BLINK("Blink")
}

enum class ExportResolution(val width: Int, val height: Int, val label: String) {
    P480(854, 480, "480p"),
    P720(1280, 720, "720p HD"),
    P1080(1920, 1080, "1080p Full HD"),
    QHD_2K(2560, 1440, "2K QHD"),
    UHD_4K(3840, 2160, "4K UHD")
}

enum class ExportFps(val value: Int, val label: String) {
    FPS_24(24, "24 FPS"),
    FPS_30(30, "30 FPS"),
    FPS_60(60, "60 FPS"),
    FPS_90(90, "90 FPS"),
    FPS_120(120, "120 FPS")
}

enum class ExportCodec(val mimeType: String, val label: String) {
    H264("video/avc", "H.264 / AVC"),
    H265("video/hevc", "H.265 / HEVC")
}

data class VideoClipItem(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val displayName: String,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val muted: Boolean = false,
    val rotationDegrees: Int = 0,
    val cropAspect: CropAspect = CropAspect.ORIGINAL
) {
    val effectiveDurationMs: Long
        get() = ((trimEndMs - trimStartMs).coerceAtLeast(300L) / speed.coerceIn(0.25f, 4f)).toLong()
}

data class TextLayerItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "Angkor Editor",
    val fontOption: TextFontOption = TextFontOption.KANTUMRUY,
    val customFontPath: String? = null,
    val customFontName: String? = null,
    val fontWeight: FontWeightOption = FontWeightOption.BOLD,
    val fontSizeSp: Float = 28f,
    val colorLong: Long = 0xFFFFFFFF,
    val useGradient: Boolean = false,
    val gradientEndLong: Long = 0xFFFF304F,
    val backgroundLong: Long = 0x00000000,
    val strokeLong: Long = 0xFF08090D,
    val strokeEnabled: Boolean = true,
    val shadowEnabled: Boolean = true,
    val letterSpacingSp: Float = 0f,
    val lineHeightMultiplier: Float = 1.2f,
    val alignment: TextAlignOption = TextAlignOption.CENTER,
    val opacity: Float = 1f,
    val rotationDegrees: Float = 0f,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.78f,
    val startMs: Long = 0L,
    val endMs: Long = 5000L,
    val entranceAnim: TextEntranceAnim = TextEntranceAnim.FADE_IN,
    val exitAnim: TextExitAnim = TextExitAnim.FADE_OUT,
    val loopAnim: TextLoopAnim = TextLoopAnim.NONE,
    val animDurationMs: Long = 600L,
    val animDelayMs: Long = 0L,
    val animSpeed: Float = 1f
)

data class ImageLayerItem(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String? = null,
    val stickerEmoji: String? = null,
    val opacity: Float = 1f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.35f,
    val startMs: Long = 0L,
    val endMs: Long = 5000L,
    val hasBorder: Boolean = false,
    val hasShadow: Boolean = true,
    val loopAnim: TextLoopAnim = TextLoopAnim.NONE
)

data class AudioTrackConfig(
    val bgmUriString: String? = null,
    val bgmName: String = "",
    val bgmVolume: Float = 0.7f,
    val videoVolume: Float = 1f,
    val voiceoverPath: String? = null,
    val voiceoverVolume: Float = 1f,
    val extractAudioOnly: Boolean = false
)

data class ColorAdjustments(
    val brightness: Float = 0f, // -0.5 .. 0.5
    val contrast: Float = 1f,   // 0.5 .. 1.8
    val saturation: Float = 1f  // 0f .. 2f
)

data class ImportedFont(
    val name: String,
    val filePath: String
)

data class ExportSettingsState(
    val resolution: ExportResolution = ExportResolution.P1080,
    val fps: ExportFps = ExportFps.FPS_30,
    val codec: ExportCodec = ExportCodec.H264,
    val isExporting: Boolean = false,
    val progressPercent: Int = 0,
    val lastExportedDisplayPath: String? = null,
    val errorMessage: String? = null
)

data class EditorProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Angkor Project",
    val clips: List<VideoClipItem> = emptyList(),
    val textLayers: List<TextLayerItem> = emptyList(),
    val imageLayers: List<ImageLayerItem> = emptyList(),
    val audioConfig: AudioTrackConfig = AudioTrackConfig(),
    val filterPreset: ColorFilterPreset = ColorFilterPreset.NORMAL,
    val transitionPreset: TransitionPreset = TransitionPreset.CROSSFADE,
    val colorAdjustments: ColorAdjustments = ColorAdjustments(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.effectiveDurationMs }
}
