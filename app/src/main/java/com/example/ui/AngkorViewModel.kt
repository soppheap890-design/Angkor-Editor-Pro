package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ProjectRepository
import com.example.media.Media3Exporter
import com.example.media.VoiceoverRecorder
import com.example.model.AudioTrackConfig
import com.example.model.ColorAdjustments
import com.example.model.ColorFilterPreset
import com.example.model.EditorProject
import com.example.model.ExportCodec
import com.example.model.ExportFps
import com.example.model.ExportResolution
import com.example.model.ExportSettingsState
import com.example.model.ImageLayerItem
import com.example.model.ImportedFont
import com.example.model.TextLayerItem
import com.example.model.TransitionPreset
import com.example.model.VideoClipItem
import com.example.util.AngkorStrings
import com.example.util.AppLanguage
import com.example.util.MediaMetadataHelper
import com.example.util.TranslationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AngkorDestination {
    SPLASH,
    HOME,
    EDITOR,
    AUDIO,
    EFFECTS,
    EXPORT,
    SETTINGS
}

class AngkorViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("angkor_editor_prefs", Context.MODE_PRIVATE)
    private val translationManager = TranslationManager(application)
    private val repository = ProjectRepository(AppDatabase.getInstance(application).projectDao())
    private val voiceRecorder = VoiceoverRecorder(application)

    val language: StateFlow<AppLanguage> = translationManager.language
    val strings: StateFlow<AngkorStrings> = translationManager.language
        .map { translationManager.stringsFor(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            translationManager.stringsFor(translationManager.language.value)
        )

    val savedProjects: StateFlow<List<EditorProject>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _destination = MutableStateFlow(AngkorDestination.SPLASH)
    val destination: StateFlow<AngkorDestination> = _destination.asStateFlow()

    private val _project = MutableStateFlow(EditorProject())
    val project: StateFlow<EditorProject> = _project.asStateFlow()

    private val _selectedClipIndex = MutableStateFlow(0)
    val selectedClipIndex: StateFlow<Int> = _selectedClipIndex.asStateFlow()

    private val _selectedTextId = MutableStateFlow<String?>(null)
    val selectedTextId: StateFlow<String?> = _selectedTextId.asStateFlow()

    private val _selectedImageId = MutableStateFlow<String?>(null)
    val selectedImageId: StateFlow<String?> = _selectedImageId.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isRecordingVoice = MutableStateFlow(false)
    val isRecordingVoice: StateFlow<Boolean> = _isRecordingVoice.asStateFlow()

    private val _exportState = MutableStateFlow(ExportSettingsState())
    val exportState: StateFlow<ExportSettingsState> = _exportState.asStateFlow()

    private val _importedFonts = MutableStateFlow<List<ImportedFont>>(emptyList())
    val importedFonts: StateFlow<List<ImportedFont>> = _importedFonts.asStateFlow()

    private val _hardwareAccel = MutableStateFlow(prefs.getBoolean("hw_accel", true))
    val hardwareAccel: StateFlow<Boolean> = _hardwareAccel.asStateFlow()

    private val _highQualityPreview = MutableStateFlow(prefs.getBoolean("hq_preview", true))
    val highQualityPreview: StateFlow<Boolean> = _highQualityPreview.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun finishSplash() {
        if (_destination.value == AngkorDestination.SPLASH) {
            _destination.value = AngkorDestination.HOME
        }
    }

    fun navigateTo(dest: AngkorDestination) {
        _destination.value = dest
    }

    fun setLanguage(lang: AppLanguage) {
        translationManager.setLanguage(lang)
    }

    fun setHardwareAccel(enabled: Boolean) {
        prefs.edit().putBoolean("hw_accel", enabled).apply()
        _hardwareAccel.value = enabled
    }

    fun setHighQualityPreview(enabled: Boolean) {
        prefs.edit().putBoolean("hq_preview", enabled).apply()
        _highQualityPreview.value = enabled
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- Projects & Media Import ---

    fun createNewProject() {
        _project.value = EditorProject(title = "Angkor ${(savedProjects.value.size + 1)}")
        _selectedClipIndex.value = 0
        _selectedTextId.value = null
        _selectedImageId.value = null
        _playheadMs.value = 0L
        _isPlaying.value = false
        _destination.value = AngkorDestination.EDITOR
    }

    fun openProject(p: EditorProject) {
        _project.value = p
        _selectedClipIndex.value = 0
        _selectedTextId.value = p.textLayers.firstOrNull()?.id
        _selectedImageId.value = p.imageLayers.firstOrNull()?.id
        _playheadMs.value = 0L
        _isPlaying.value = false
        _destination.value = AngkorDestination.EDITOR
    }

    fun deleteSavedProject(id: String) {
        viewModelScope.launch { repository.deleteProject(id) }
    }

    fun importVideos(uris: List<Uri>, openEditor: Boolean = true) {
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            val newClips = uris.map { MediaMetadataHelper.inspectVideoClip(app, it) }
            updateAndSaveProject { p ->
                p.copy(clips = p.clips + newClips)
            }
            if (openEditor) {
                _destination.value = AngkorDestination.EDITOR
            }
        }
    }

    fun importImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val totalEnd = _project.value.totalDurationMs.coerceAtLeast(5000L)
        val layers = uris.mapIndexed { i, uri ->
            ImageLayerItem(
                uriString = uri.toString(),
                xFraction = (0.35f + (i % 3) * 0.15f).coerceIn(0.2f, 0.8f),
                yFraction = 0.4f,
                startMs = 0L,
                endMs = totalEnd
            )
        }
        updateAndSaveProject { p -> p.copy(imageLayers = p.imageLayers + layers) }
        _selectedImageId.value = layers.lastOrNull()?.id
    }

    fun addSticker(emoji: String) {
        val totalEnd = _project.value.totalDurationMs.coerceAtLeast(5000L)
        val sticker = ImageLayerItem(
            stickerEmoji = emoji,
            startMs = 0L,
            endMs = totalEnd
        )
        updateAndSaveProject { p -> p.copy(imageLayers = p.imageLayers + sticker) }
        _selectedImageId.value = sticker.id
    }

    // --- Video Timeline Editing ---

    fun selectClip(index: Int) {
        _selectedClipIndex.value = index.coerceIn(0, (_project.value.clips.size - 1).coerceAtLeast(0))
    }

    fun updatePlayhead(ms: Long) {
        _playheadMs.value = ms.coerceAtLeast(0L)
    }

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun updateSelectedClip(transform: (VideoClipItem) -> VideoClipItem) {
        val idx = _selectedClipIndex.value
        updateAndSaveProject { p ->
            if (idx !in p.clips.indices) return@updateAndSaveProject p
            val updated = p.clips.toMutableList()
            updated[idx] = transform(updated[idx])
            p.copy(clips = updated)
        }
    }

    fun splitSelectedClipAtPlayhead() {
        val idx = _selectedClipIndex.value
        val p = _project.value
        if (idx !in p.clips.indices) return
        val clip = p.clips[idx]
        val mid = ((clip.trimStartMs + clip.trimEndMs) / 2L)
            .coerceIn(clip.trimStartMs + 300L, clip.trimEndMs - 300L)
        if (clip.trimEndMs - clip.trimStartMs < 800L) return

        val firstHalf = clip.copy(trimEndMs = mid)
        val secondHalf = clip.copy(
            id = UUID.randomUUID().toString(),
            displayName = "${clip.displayName} (2)",
            trimStartMs = mid
        )
        updateAndSaveProject { cur ->
            val list = cur.clips.toMutableList()
            list[idx] = firstHalf
            list.add(idx + 1, secondHalf)
            cur.copy(clips = list)
        }
    }

    fun moveSelectedClip(offset: Int) {
        val idx = _selectedClipIndex.value
        val target = idx + offset
        val list = _project.value.clips.toMutableList()
        if (idx !in list.indices || target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        _selectedClipIndex.value = target
        updateAndSaveProject { it.copy(clips = list) }
    }

    fun deleteSelectedClip() {
        val idx = _selectedClipIndex.value
        val list = _project.value.clips.toMutableList()
        if (idx !in list.indices) return
        list.removeAt(idx)
        _selectedClipIndex.value = idx.coerceAtMost((list.size - 1).coerceAtLeast(0))
        updateAndSaveProject { it.copy(clips = list) }
    }

    // --- Text & Image Overlays ---

    fun addTextLayer(initialText: String = "Angkor Editor") {
        val endMs = _project.value.totalDurationMs.coerceAtLeast(5000L)
        val layer = TextLayerItem(text = initialText, startMs = 0L, endMs = endMs)
        updateAndSaveProject { p -> p.copy(textLayers = p.textLayers + layer) }
        _selectedTextId.value = layer.id
    }

    fun selectTextLayer(id: String) {
        _selectedTextId.value = id
    }

    fun updateTextLayer(id: String, transform: (TextLayerItem) -> TextLayerItem) {
        updateAndSaveProject { p ->
            p.copy(textLayers = p.textLayers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun deleteTextLayer(id: String) {
        updateAndSaveProject { p ->
            val next = p.textLayers.filterNot { it.id == id }
            if (_selectedTextId.value == id) _selectedTextId.value = next.firstOrNull()?.id
            p.copy(textLayers = next)
        }
    }

    fun importCustomFont(uri: Uri) {
        val app = getApplication<Application>()
        val imported = MediaMetadataHelper.importFontFile(app, uri)
        if (imported == null) {
            _toastMessage.value = "Could not import font file"
            return
        }
        val font = ImportedFont(name = imported.first, filePath = imported.second)
        _importedFonts.update { it + font }
        _selectedTextId.value?.let { id ->
            updateTextLayer(id) {
                it.copy(customFontPath = font.filePath, customFontName = font.name)
            }
        }
    }

    fun selectImageLayer(id: String) {
        _selectedImageId.value = id
    }

    fun updateImageLayer(id: String, transform: (ImageLayerItem) -> ImageLayerItem) {
        updateAndSaveProject { p ->
            p.copy(imageLayers = p.imageLayers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun deleteImageLayer(id: String) {
        updateAndSaveProject { p ->
            val next = p.imageLayers.filterNot { it.id == id }
            if (_selectedImageId.value == id) _selectedImageId.value = next.firstOrNull()?.id
            p.copy(imageLayers = next)
        }
    }

    // --- Audio & Effects ---

    fun pickBgm(uri: Uri) {
        val name = MediaMetadataHelper.resolveDisplayName(getApplication(), uri)
        updateAudioConfig { it.copy(bgmUriString = uri.toString(), bgmName = name) }
    }

    fun clearBgm() {
        updateAudioConfig { it.copy(bgmUriString = null, bgmName = "") }
    }

    fun updateAudioConfig(transform: (AudioTrackConfig) -> AudioTrackConfig) {
        updateAndSaveProject { p -> p.copy(audioConfig = transform(p.audioConfig)) }
    }

    fun toggleVoiceRecording() {
        if (_isRecordingVoice.value) {
            val savedPath = voiceRecorder.stopRecording()
            _isRecordingVoice.value = false
            if (savedPath != null) {
                updateAudioConfig { it.copy(voiceoverPath = savedPath) }
                _toastMessage.value = "Voiceover recorded"
            }
        } else {
            runCatching {
                voiceRecorder.startRecording()
                _isRecordingVoice.value = true
            }.onFailure {
                _isRecordingVoice.value = false
                _toastMessage.value = it.message ?: "Unable to start microphone"
            }
        }
    }

    fun selectFilter(preset: ColorFilterPreset) {
        updateAndSaveProject { it.copy(filterPreset = preset) }
    }

    fun selectTransition(preset: TransitionPreset) {
        updateAndSaveProject { it.copy(transitionPreset = preset) }
    }

    fun updateAdjustments(transform: (ColorAdjustments) -> ColorAdjustments) {
        updateAndSaveProject { p -> p.copy(colorAdjustments = transform(p.colorAdjustments)) }
    }

    // --- Export ---

    fun setExportResolution(res: ExportResolution) {
        _exportState.update { it.copy(resolution = res, errorMessage = null) }
    }

    fun setExportFps(fps: ExportFps) {
        _exportState.update { it.copy(fps = fps, errorMessage = null) }
    }

    fun setExportCodec(codec: ExportCodec) {
        _exportState.update { it.copy(codec = codec, errorMessage = null) }
    }

    fun startExport() {
        val curProject = _project.value
        val curStrings = strings.value
        if (curProject.clips.isEmpty()) {
            _exportState.update { it.copy(errorMessage = curStrings.noClipsToExport) }
            return
        }
        if (_exportState.value.isExporting) return

        _exportState.update {
            it.copy(
                isExporting = true,
                progressPercent = 0,
                lastExportedDisplayPath = null,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val savedName = Media3Exporter.exportToGallery(
                    context = getApplication(),
                    project = curProject,
                    settings = _exportState.value,
                    onProgress = { pct ->
                        _exportState.update { it.copy(progressPercent = pct) }
                    }
                )
                _exportState.update {
                    it.copy(
                        isExporting = false,
                        progressPercent = 100,
                        lastExportedDisplayPath = savedName
                    )
                }
                _toastMessage.value = curStrings.exportSuccess
            } catch (e: Exception) {
                _exportState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = e.message ?: curStrings.exportError
                    )
                }
            }
        }
    }

    private fun updateAndSaveProject(transform: (EditorProject) -> EditorProject) {
        val next = transform(_project.value).copy(updatedAtMillis = System.currentTimeMillis())
        _project.value = next
        if (next.clips.isNotEmpty() || next.textLayers.isNotEmpty() || next.imageLayers.isNotEmpty()) {
            viewModelScope.launch { repository.saveProject(next) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceRecorder.release()
    }
}
