package com.beatverse.app.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.beatverse.app.audio.*
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.data.local.BeatVerseRepository
import com.beatverse.app.data.local.UserProfileState
import com.beatverse.app.domain.model.*
import com.beatverse.app.ui.theme.AppLang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class BeatVerseViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = BeatVerseRepository(app)
    private val micSampler = MicSampler(app)
    val audioEngine = BeatAudioEngine(repo.profile.value.lowLatencyAudio)
    val telemetry: StateFlow<AudioTelemetry> = audioEngine.telemetry
    val profile: StateFlow<UserProfileState> = repo.profile
    val savedProjects: StateFlow<List<BeatProject>> = repo.projects.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentProject = MutableStateFlow(PresetLibrary.createDefaultProject(MusicGenre.LO_FI, "Gece Lo-Fi"))
    val currentProject: StateFlow<BeatProject> = _currentProject.asStateFlow()
    private val _loopEnabled = MutableStateFlow(true)
    val loopEnabled: StateFlow<Boolean> = _loopEnabled.asStateFlow()
    private val _overdubRecord = MutableStateFlow(false)
    val overdubRecord: StateFlow<Boolean> = _overdubRecord.asStateFlow()
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()
    private val _videoExportProgress = MutableStateFlow<Float?>(null)
    val videoExportProgress: StateFlow<Float?> = _videoExportProgress.asStateFlow()
    private val _selectedPlaygroundPresets = MutableStateFlow(
        mapOf("Davul" to "pg_drum_lofi", "Bass" to "pg_bass_sub", "Melodi" to "pg_mel_rhodes", "Atmosfer" to "pg_fx_vinyl")
    )
    val selectedPlaygroundPresets: StateFlow<Map<String, String>> = _selectedPlaygroundPresets.asStateFlow()

    private val undoStack = ArrayDeque<BeatProject>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val rawMicBuffers = arrayOfNulls<FloatArray>(4)
    private val _micReady = MutableStateFlow(List(4) { false })
    val micReady: StateFlow<List<Boolean>> = _micReady.asStateFlow()
    private val _micPitch = MutableStateFlow(List(4) { 1.0f })
    val micPitch: StateFlow<List<Float>> = _micPitch.asStateFlow()
    private val _recordingMicSlot = MutableStateFlow<Int?>(null)
    val recordingMicSlot: StateFlow<Int?> = _recordingMicSlot.asStateFlow()

    private var lastTapMs = 0L
    private val tapIntervals = ArrayDeque<Long>()
    private fun isEn() = profile.value.appLang == AppLang.EN
    private fun msg(tr: String, en: String) { _statusMessage.value = if (isEn()) en else tr }

    init {
        for (slot in 0 until 4) {
            micSampler.loadSlot(slot)?.let { raw ->
                rawMicBuffers[slot] = raw; audioEngine.setCustomBuffer("mic_$slot", raw)
                _micReady.update { it.toMutableList().apply { this[slot] = true } }
            }
        }
        syncEngine()
    }

    private fun syncEngine() { audioEngine.updateSequencerProject(_currentProject.value, _loopEnabled.value) }

    private fun recordUndoAndUpdate(transform: (BeatProject) -> BeatProject) {
        if (undoStack.size >= 25) undoStack.removeFirst()
        undoStack.addLast(_currentProject.value)
        _canUndo.value = true
        _currentProject.update(transform)
        syncEngine()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        _currentProject.value = undoStack.removeLast()
        _canUndo.value = undoStack.isNotEmpty()
        syncEngine()
        msg("Son işlem geri alındı", "Undid last change")
    }

    fun clearMessage() { _statusMessage.value = null }
    fun chooseInitialLanguage(lang: AppLang) = repo.setLanguage(lang)
    fun togglePlayPause() { if (telemetry.value.isPlaying) audioEngine.pause() else { syncEngine(); audioEngine.play() } }
    fun stopPlayback() = audioEngine.stop()
    fun toggleLoop() { _loopEnabled.value = !_loopEnabled.value; syncEngine() }
    fun toggleOverdub() { _overdubRecord.value = !_overdubRecord.value }
    fun selectPattern(index: Int) { _currentProject.update { it.copy(activePatternIndex = index.coerceIn(0, it.patterns.lastIndex)) }; syncEngine() }
    fun toggleSongChainMode() {
        _currentProject.update { it.copy(songChainMode = !it.songChainMode) }; syncEngine()
        if (_currentProject.value.songChainMode) msg("Şarkı Zinciri (A→D) açıldı", "Song Chain (A→D) enabled")
        else msg("Tek Pattern döngüsü aktif", "Single pattern loop active")
    }
    fun setScaleMode(mode: ScaleMode) {
        recordUndoAndUpdate { it.copy(scaleMode = mode) }
        msg("Makam/Gam: ${if (isEn()) mode.enName else mode.trName}", "Scale: ${mode.enName}")
    }
    fun setBpm(bpm: Int) { _currentProject.update { it.copy(bpm = bpm.coerceIn(60, 180)) }; syncEngine() }
    fun tapTempo() {
        val now = System.currentTimeMillis()
        if (lastTapMs != 0L && (now - lastTapMs) in 250..1800) {
            tapIntervals.addLast(now - lastTapMs); if (tapIntervals.size > 4) tapIntervals.removeFirst()
            setBpm((60_000.0 / tapIntervals.average()).toInt().coerceIn(60, 180))
        } else if (now - lastTapMs > 1800) tapIntervals.clear()
        lastTapMs = now
    }
    fun setSwing(percent: Int) { _currentProject.update { it.copy(swingPercent = percent.coerceIn(0, 45)) }; syncEngine() }
    fun setEchoMix(mix: Float) { _currentProject.update { it.copy(echoMix = mix.coerceIn(0f, 0.6f)) }; syncEngine() }
    fun setSidechain(v: Float) { _currentProject.update { it.copy(sidechainPump = v.coerceIn(0f, 1f)) }; syncEngine() }
    fun setTapeWarmth(v: Float) { _currentProject.update { it.copy(tapeWarmth = v.coerceIn(0f, 1f)) }; syncEngine() }
    fun updateDjFx(active: Boolean, x: Float, y: Float, tapeStop: Boolean) = audioEngine.setDjFx(active, x, y, tapeStop)

    fun toggleMicRecord(slot: Int) {
        if (_recordingMicSlot.value == slot) { micSampler.stopRecording(); return }
        if (_recordingMicSlot.value != null) return
        _recordingMicSlot.value = slot
        micSampler.startRecording(slot) { data ->
            viewModelScope.launch(Dispatchers.Main) {
                _recordingMicSlot.value = null
                if (data != null) {
                    rawMicBuffers[slot] = data
                    audioEngine.setCustomBuffer("mic_$slot", micSampler.resamplePitch(data, _micPitch.value[slot]))
                    _micReady.update { it.toMutableList().apply { this[slot] = true } }
                    audioEngine.triggerOneShot("mic_$slot", 0.95f)
                    msg("Mic ${slot + 1} Pad'e atandı!", "Mic ${slot + 1} assigned to Pad!")
                } else msg("Mikrofon sesi algılanamadı", "No mic audio captured")
            }
        }
    }
    fun triggerMicPad(slot: Int) { if (_micReady.value.getOrElse(slot) { false }) audioEngine.triggerOneShot("mic_$slot", 0.95f) }
    fun setMicPitch(slot: Int, pitch: Float) {
        val p = pitch.coerceIn(0.6f, 1.6f)
        _micPitch.update { it.toMutableList().apply { this[slot] = p } }
        rawMicBuffers[slot]?.let { raw -> audioEngine.setCustomBuffer("mic_$slot", micSampler.resamplePitch(raw, p)) }
    }

    fun toggleStep(trackIndex: Int, stepIndex: Int) {
        recordUndoAndUpdate { proj -> proj.withUpdatedActiveTracks { tracks -> tracks.mapIndexed { idx, t ->
            if (idx != trackIndex) t else { val ns = t.steps.toMutableList(); ns[stepIndex] = !ns[stepIndex]; t.copy(steps = ns) }
        } } }
    }
    fun triggerPad(trackIndex: Int, patchIdOverride: String? = null) {
        val proj = _currentProject.value; val track = proj.tracks.getOrNull(trackIndex) ?: return
        val patchId = patchIdOverride ?: track.patchId; audioEngine.triggerOneShot(patchId, track.volume)
        if (_overdubRecord.value && telemetry.value.isPlaying) {
            val step = telemetry.value.currentStep
            recordUndoAndUpdate { p -> p.withUpdatedActiveTracks { tracks -> tracks.mapIndexed { idx, t ->
                if (idx != trackIndex) t else { val ns = t.steps.toMutableList(); ns[step] = true; t.copy(patchId = patchId, steps = ns) }
            } } }
        }
    }
    fun triggerChordOrNote(padIndex: Int) {
        audioEngine.triggerScalePad(padIndex, 0.85f)
        if (_overdubRecord.value && telemetry.value.isPlaying) {
            val step = telemetry.value.currentStep
            recordUndoAndUpdate { p -> p.withUpdatedActivePattern { pat -> val nm = pat.melodySteps.toMutableList(); nm[step] = padIndex; pat.copy(melodySteps = nm) } }
        }
    }
    fun toggleMelodyStep(stepIndex: Int, selectedPadIndex: Int) {
        recordUndoAndUpdate { p -> p.withUpdatedActivePattern { pat ->
            val nm = pat.melodySteps.toMutableList(); nm[stepIndex] = if (nm[stepIndex] == selectedPadIndex) -1 else selectedPadIndex; pat.copy(melodySteps = nm)
        } }
    }
    fun toggleTrackMute(trackIndex: Int) {
        recordUndoAndUpdate { p -> p.withUpdatedActiveTracks { it.mapIndexed { i, t -> if (i == trackIndex) t.copy(muted = !t.muted, solo = if (!t.muted) false else t.solo) else t } } }
    }
    fun toggleTrackSolo(trackIndex: Int) {
        recordUndoAndUpdate { p -> p.withUpdatedActiveTracks { it.mapIndexed { i, t -> if (i == trackIndex) t.copy(solo = !t.solo, muted = if (!t.solo) false else t.muted) else t } } }
    }
    fun setTrackVolume(trackIndex: Int, volume: Float) {
        _currentProject.update { p -> p.withUpdatedActiveTracks { it.mapIndexed { i, t -> if (i == trackIndex) t.copy(volume = volume.coerceIn(0f, 1f)) else t } } }; syncEngine()
    }
    fun setTrackPatch(trackIndex: Int, patchId: String) {
        recordUndoAndUpdate { p -> p.withUpdatedActiveTracks { it.mapIndexed { i, t -> if (i == trackIndex) t.copy(patchId = patchId) else t } } }
        audioEngine.triggerOneShot(patchId, 0.85f)
    }
    fun clearAllSteps() {
        recordUndoAndUpdate { p -> p.withUpdatedActivePattern { pat -> pat.copy(tracks = pat.tracks.map { it.copy(steps = List(16) { false }) }, melodySteps = List(16) { -1 }) } }
        msg("Aktif pattern temizlendi", "Active pattern cleared")
    }
    fun generateInspiringGroove() {
        val proj = _currentProject.value
        recordUndoAndUpdate { p ->
            p.withUpdatedActivePattern { pat ->
                val composed = PresetLibrary.composeSmartGroove(proj.genre, pat.label, System.currentTimeMillis())
                val preserved = composed.tracks.map { nt ->
                    val old = pat.tracks.find { it.role == nt.role }
                    nt.copy(muted = old?.muted ?: false, solo = old?.solo ?: false, volume = old?.volume ?: nt.volume)
                }
                composed.copy(tracks = preserved)
            }
        }
        if (!telemetry.value.isPlaying) audioEngine.play()
        msg("${proj.genre.title} için özgün beat bestelendi!", "Fresh ${proj.genre.title} beat composed!")
    }
    fun loadGenreTemplate(genre: MusicGenre) {
        recordUndoAndUpdate { PresetLibrary.createDefaultProject(genre) }
        repo.recordGenreExplored(genre)
        msg("${genre.title} şablonu yüklendi (${genre.defaultBpm} BPM)", "${genre.title} template loaded (${genre.defaultBpm} BPM)")
    }
    fun previewPatch(patch: SoundPatch) { audioEngine.triggerOneShot(patch.id, 0.9f); repo.recordGenreExplored(patch.genre) }
    fun assignPatchToProject(patch: SoundPatch) {
        recordUndoAndUpdate { p -> p.withUpdatedActiveTracks { it.map { t -> if (t.role == patch.role) t.copy(patchId = patch.id) else t } }.copy(genre = patch.genre) }
        audioEngine.triggerOneShot(patch.id, 0.9f); msg("${patch.name} kanala eklendi", "${patch.name} assigned")
    }
    fun applyPlaygroundPreset(preset: PlaygroundPreset) {
        _selectedPlaygroundPresets.update { it + (preset.layerCategory to preset.id) }
        val targetRoles = when (preset.layerCategory) {
            "Davul" -> setOf(InstrumentRole.KICK, InstrumentRole.SNARE, InstrumentRole.HI_HAT, InstrumentRole.CLAP)
            "Bass" -> setOf(InstrumentRole.BASS); "Melodi" -> setOf(InstrumentRole.SYNTH, InstrumentRole.PLUCK); else -> setOf(InstrumentRole.FX)
        }
        recordUndoAndUpdate { p ->
            p.withUpdatedActiveTracks { tracks ->
                tracks.map { t -> if (t.role in targetRoles) t.copy(steps = preset.stepsByRole[t.role] ?: t.steps, patchId = preset.patchByRole[t.role] ?: t.patchId) else t }
            }.copy(genre = preset.genre)
        }
        repo.recordGenreExplored(preset.genre); if (!telemetry.value.isPlaying) audioEngine.play()
    }
    fun togglePlaygroundLayerMute(layerCategory: String) {
        val roles = when (layerCategory) {
            "Davul" -> setOf(InstrumentRole.KICK, InstrumentRole.SNARE, InstrumentRole.HI_HAT, InstrumentRole.CLAP)
            "Bass" -> setOf(InstrumentRole.BASS); "Melodi" -> setOf(InstrumentRole.SYNTH, InstrumentRole.PLUCK); else -> setOf(InstrumentRole.FX)
        }
        recordUndoAndUpdate { p -> val anyAct = p.tracks.any { it.role in roles && !it.muted }
            p.withUpdatedActiveTracks { it.map { t -> if (t.role in roles) t.copy(muted = anyAct) else t } } }
    }
    fun setVisualizerStyle(style: VisualizerStyle) { _currentProject.update { it.copy(visualizerStyle = style) } }
    fun updateCoverDesign(name: String, cover: CoverDesign) { _currentProject.update { it.copy(name = name.ifBlank { it.name }, cover = cover) } }
    fun saveCurrentProject(customName: String? = null) {
        viewModelScope.launch {
            val target = _currentProject.value.let { if (!customName.isNullOrBlank()) it.copy(name = customName, cover = it.cover.copy(title = customName)) else it }
            val newId = repo.saveProject(target); _currentProject.value = target.copy(id = newId)
            msg("'${target.name}' kaydedildi! (+XP)", "'${target.name}' saved! (+XP)")
        }
    }
    fun loadProject(project: BeatProject) {
        undoStack.clear(); _canUndo.value = false
        _currentProject.value = project; syncEngine(); msg("'${project.name}' yüklendi", "'${project.name}' loaded")
    }
    fun duplicateProject(project: BeatProject) {
        viewModelScope.launch { repo.saveProject(project.copy(id = 0L, name = "${project.name} (Copy)", cover = project.cover.copy(title = "${project.name} (Copy)"))); msg("Proje çoğaltıldı", "Project duplicated") }
    }
    fun deleteProject(project: BeatProject) { viewModelScope.launch { repo.deleteProject(project.id); msg("Proje silindi", "Project deleted") } }
    fun exportProjectToWav(project: BeatProject, shareAfter: Boolean = true) {
        viewModelScope.launch {
            msg("WAV hazırlanıyor...", "Preparing WAV...")
            val bars = if (project.songChainMode) project.patterns.size else 4
            val result = withContext(Dispatchers.IO) { WavExporter.exportProject(getApplication(), project, bars = bars) }
            result.onSuccess { file -> repo.recordWavExport(); msg("WAV hazır: ${file.name}", "WAV ready: ${file.name}"); if (shareAfter) shareFile(file, "audio/wav", "RITMIXA") }
                .onFailure { msg("Hata: ${it.localizedMessage}", "Error: ${it.localizedMessage}") }
        }
    }
    fun exportProjectToVideo(project: BeatProject) {
        if (_videoExportProgress.value != null) return
        viewModelScope.launch {
            _videoExportProgress.value = 0.02f
            val result = withContext(Dispatchers.IO) {
                VideoExporter.exportReelsMp4(getApplication(), project, profile.value.producerName, showWatermark = true) { p -> _videoExportProgress.value = p }
            }
            _videoExportProgress.value = null
            result.onSuccess { file -> repo.recordWavExport(); msg("Reels MP4 hazır!", "Reels MP4 ready!"); shareFile(file, "video/mp4", "RITMIXA Reels") }
                .onFailure { msg("Video hatası: ${it.localizedMessage}", "Video error: ${it.localizedMessage}") }
        }
    }
    fun shareProjectCard(project: BeatProject) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { ShareCardExporter.exportCardPng(getApplication(), project, profile.value.producerName) }
            result.onSuccess { shareFile(it, "image/png", "RITMIXA Card") }.onFailure { msg("Hata: ${it.localizedMessage}", "Error: ${it.localizedMessage}") }
        }
    }
    private fun shareFile(file: File, mimeType: String, title: String) {
        val app = getApplication<Application>()
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply { type = mimeType; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK) }
        app.startActivity(Intent.createChooser(intent, title).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
    fun selectTheme(themeId: String) = repo.setTheme(themeId)
    fun updateProfileSettings(name: String, lowLatency: Boolean, haptic: Boolean, lang: AppLang) {
        repo.updateSettings(name, lowLatency, haptic, lang); audioEngine.setLowLatencyMode(lowLatency); msg("Ayarlar uygulandı", "Settings saved")
    }
    override fun onCleared() { micSampler.stopRecording(); audioEngine.release(); super.onCleared() }
}
