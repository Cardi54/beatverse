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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

class BeatVerseViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = BeatVerseRepository(app)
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
    private val _selectedPlaygroundPresets = MutableStateFlow(
        mapOf("Davul" to "pg_drum_lofi", "Bass" to "pg_bass_sub", "Melodi" to "pg_mel_lofi", "Atmosfer" to "pg_fx_vinyl")
    )
    val selectedPlaygroundPresets: StateFlow<Map<String, String>> = _selectedPlaygroundPresets.asStateFlow()

    private var lastTapMs = 0L
    private val tapIntervals = ArrayDeque<Long>()

    init { syncEngine() }
    private fun syncEngine() { audioEngine.updateSequencerProject(_currentProject.value, _loopEnabled.value) }
    fun clearMessage() { _statusMessage.value = null }

    fun togglePlayPause() {
        if (telemetry.value.isPlaying) audioEngine.pause() else { syncEngine(); audioEngine.play() }
    }
    fun stopPlayback() = audioEngine.stop()
    fun toggleLoop() { _loopEnabled.value = !_loopEnabled.value; syncEngine() }
    fun toggleOverdub() { _overdubRecord.value = !_overdubRecord.value }

    fun selectPattern(index: Int) {
        _currentProject.update { it.copy(activePatternIndex = index.coerceIn(0, it.patterns.lastIndex)) }
        syncEngine()
    }

    fun toggleSongChainMode() {
        _currentProject.update { it.copy(songChainMode = !it.songChainMode) }
        syncEngine()
        _statusMessage.value = if (_currentProject.value.songChainMode) "Şarkı Zinciri (A→D) açıldı" else "Tek Pattern döngüsü aktif"
    }

    fun setBpm(bpm: Int) { _currentProject.update { it.copy(bpm = bpm.coerceIn(60, 180)) }; syncEngine() }

    fun tapTempo() {
        val now = System.currentTimeMillis()
        if (lastTapMs != 0L && (now - lastTapMs) in 250..1800) {
            tapIntervals.addLast(now - lastTapMs)
            if (tapIntervals.size > 4) tapIntervals.removeFirst()
            setBpm((60_000.0 / tapIntervals.average()).toInt().coerceIn(60, 180))
        } else if (now - lastTapMs > 1800) tapIntervals.clear()
        lastTapMs = now
    }

    fun setSwing(percent: Int) { _currentProject.update { it.copy(swingPercent = percent.coerceIn(0, 45)) }; syncEngine() }
    fun setEchoMix(mix: Float) { _currentProject.update { it.copy(echoMix = mix.coerceIn(0f, 0.6f)) }; syncEngine() }

    fun toggleStep(trackIndex: Int, stepIndex: Int) {
        _currentProject.update { proj ->
            proj.withUpdatedActiveTracks { tracks ->
                tracks.mapIndexed { idx, track ->
                    if (idx != trackIndex) track
                    else { val ns = track.steps.toMutableList(); ns[stepIndex] = !ns[stepIndex]; track.copy(steps = ns) }
                }
            }
        }
        syncEngine()
    }

    fun triggerPad(trackIndex: Int, patchIdOverride: String? = null) {
        val proj = _currentProject.value
        val track = proj.tracks.getOrNull(trackIndex) ?: return
        val patchId = patchIdOverride ?: track.patchId
        audioEngine.triggerOneShot(patchId, track.volume)
        if (_overdubRecord.value && telemetry.value.isPlaying) {
            val step = telemetry.value.currentStep
            _currentProject.update { p ->
                p.withUpdatedActiveTracks { tracks ->
                    tracks.mapIndexed { idx, t ->
                        if (idx != trackIndex) t else { val ns = t.steps.toMutableList(); ns[step] = true; t.copy(patchId = patchId, steps = ns) }
                    }
                }
            }
            syncEngine()
        }
    }

    fun triggerChordOrNote(padIndex: Int) {
        audioEngine.triggerScalePad(padIndex, 0.85f)
        if (_overdubRecord.value && telemetry.value.isPlaying) {
            val step = telemetry.value.currentStep
            _currentProject.update { proj ->
                proj.withUpdatedActivePattern { pat ->
                    val nm = pat.melodySteps.toMutableList(); nm[step] = padIndex; pat.copy(melodySteps = nm)
                }
            }
            syncEngine()
        }
    }

    fun toggleMelodyStep(stepIndex: Int, selectedPadIndex: Int) {
        _currentProject.update { proj ->
            proj.withUpdatedActivePattern { pat ->
                val nm = pat.melodySteps.toMutableList()
                nm[stepIndex] = if (nm[stepIndex] == selectedPadIndex) -1 else selectedPadIndex
                pat.copy(melodySteps = nm)
            }
        }
        syncEngine()
    }

    fun toggleTrackMute(trackIndex: Int) {
        _currentProject.update { proj -> proj.withUpdatedActiveTracks { it.mapIndexed { i, t -> if (i == trackIndex) t.copy(muted = !t.muted) else t } } }
        syncEngine()
    }

    fun setTrackVolume(trackIndex: Int, volume: Float) {
        _currentProject.update { proj -> proj.withUpdatedActiveTracks { it.mapIndexed { i, t -> if (i == trackIndex) t.copy(volume = volume.coerceIn(0f, 1f)) else t } } }
        syncEngine()
    }

    fun setTrackPatch(trackIndex: Int, patchId: String) {
        _currentProject.update { proj -> proj.withUpdatedActiveTracks { it.mapIndexed { i, t -> if (i == trackIndex) t.copy(patchId = patchId) else t } } }
        syncEngine(); audioEngine.triggerOneShot(patchId, 0.85f)
    }

    fun clearAllSteps() {
        _currentProject.update { proj -> proj.withUpdatedActivePattern { p -> p.copy(tracks = p.tracks.map { it.copy(steps = List(16) { false }) }, melodySteps = List(16) { -1 }) } }
        syncEngine(); _statusMessage.value = "Aktif pattern temizlendi"
    }

    fun generateInspiringGroove() {
        val proj = _currentProject.value
        val rng = Random(System.currentTimeMillis())
        _currentProject.update { p ->
            p.withUpdatedActivePattern { pat ->
                val nextTracks = pat.tracks.map { track ->
                    val newSteps = when (track.role) {
                        InstrumentRole.KICK -> List(16) { it == 0 || (it % 4 == 0 && rng.nextFloat() > 0.35f) || (it in listOf(3, 6, 10) && rng.nextFloat() > 0.55f) }
                        InstrumentRole.SNARE -> List(16) { it == 4 || it == 12 || (it == 15 && rng.nextFloat() > 0.65f) }
                        InstrumentRole.HI_HAT -> List(16) { it % 2 == 0 || rng.nextFloat() > 0.6f }
                        InstrumentRole.CLAP -> List(16) { it == 12 || (it == 4 && rng.nextFloat() > 0.5f) }
                        InstrumentRole.BASS -> List(16) { it == 0 || (it in listOf(3, 6, 8, 10, 14) && rng.nextFloat() > 0.45f) }
                        InstrumentRole.SYNTH -> List(16) { it == 0 || it == 8 }
                        InstrumentRole.PLUCK -> List(16) { rng.nextFloat() > 0.72f }
                        InstrumentRole.FX -> List(16) { it == 0 }
                    }
                    track.copy(steps = newSteps, muted = false)
                }
                val nextMelody = List(16) { step -> when { step % 4 == 0 -> rng.nextInt(0, 4); rng.nextFloat() > 0.65f -> rng.nextInt(4, 12); else -> -1 } }
                pat.copy(tracks = nextTracks, melodySteps = nextMelody)
            }
        }
        syncEngine(); if (!telemetry.value.isPlaying) audioEngine.play()
        _statusMessage.value = "${proj.genre.title} için yeni ritim ve akor ilhamı üretildi!"
    }

    fun loadGenreTemplate(genre: MusicGenre) {
        _currentProject.value = PresetLibrary.createDefaultProject(genre)
        syncEngine(); repo.recordGenreExplored(genre)
        _statusMessage.value = "${genre.title} şablonu yüklendi (${genre.defaultBpm} BPM)"
    }

    fun previewPatch(patch: SoundPatch) { audioEngine.triggerOneShot(patch.id, 0.9f); repo.recordGenreExplored(patch.genre) }

    fun assignPatchToProject(patch: SoundPatch) {
        _currentProject.update { proj -> proj.withUpdatedActiveTracks { it.map { t -> if (t.role == patch.role) t.copy(patchId = patch.id) else t } }.copy(genre = patch.genre) }
        syncEngine(); audioEngine.triggerOneShot(patch.id, 0.9f); _statusMessage.value = "${patch.name} aktif kanala eklendi"
    }

    fun applyPlaygroundPreset(preset: PlaygroundPreset) {
        _selectedPlaygroundPresets.update { it + (preset.layerCategory to preset.id) }
        _currentProject.update { proj ->
            proj.withUpdatedActiveTracks { tracks ->
                tracks.map { t -> t.copy(steps = preset.stepsByRole[t.role] ?: t.steps, patchId = preset.patchByRole[t.role] ?: t.patchId, muted = false) }
            }.copy(genre = preset.genre)
        }
        syncEngine(); repo.recordGenreExplored(preset.genre); if (!telemetry.value.isPlaying) audioEngine.play()
    }

    fun togglePlaygroundLayerMute(layerCategory: String) {
        val roles = when (layerCategory) {
            "Davul" -> setOf(InstrumentRole.KICK, InstrumentRole.SNARE, InstrumentRole.HI_HAT, InstrumentRole.CLAP)
            "Bass" -> setOf(InstrumentRole.BASS); "Melodi" -> setOf(InstrumentRole.SYNTH, InstrumentRole.PLUCK); else -> setOf(InstrumentRole.FX)
        }
        _currentProject.update { proj ->
            val anyActive = proj.tracks.any { it.role in roles && !it.muted }
            proj.withUpdatedActiveTracks { it.map { t -> if (t.role in roles) t.copy(muted = anyActive) else t } }
        }
        syncEngine()
    }

    fun setVisualizerStyle(style: VisualizerStyle) { _currentProject.update { it.copy(visualizerStyle = style) } }
    fun updateCoverDesign(name: String, cover: CoverDesign) { _currentProject.update { it.copy(name = name.ifBlank { it.name }, cover = cover) } }

    fun saveCurrentProject(customName: String? = null) {
        viewModelScope.launch {
            val target = _currentProject.value.let { if (!customName.isNullOrBlank()) it.copy(name = customName, cover = it.cover.copy(title = customName)) else it }
            val newId = repo.saveProject(target)
            _currentProject.value = target.copy(id = newId)
            _statusMessage.value = "'${target.name}' kaydedildi! (+XP)"
        }
    }

    fun loadProject(project: BeatProject) { _currentProject.value = project; syncEngine(); _statusMessage.value = "'${project.name}' yüklendi" }

    fun duplicateProject(project: BeatProject) {
        viewModelScope.launch {
            repo.saveProject(project.copy(id = 0L, name = "${project.name} (Kopya)", cover = project.cover.copy(title = "${project.name} (Kopya)")))
            _statusMessage.value = "Proje çoğaltıldı"
        }
    }

    fun deleteProject(project: BeatProject) { viewModelScope.launch { repo.deleteProject(project.id); _statusMessage.value = "'${project.name}' silindi" } }

    fun exportProjectToWav(project: BeatProject, shareAfter: Boolean = true) {
        viewModelScope.launch {
            _statusMessage.value = "WAV hazırlanıyor..."
            val bars = if (project.songChainMode) project.patterns.size else 4
            val result = withContext(Dispatchers.IO) { WavExporter.exportProject(getApplication(), project, bars = bars) }
            result.onSuccess { file ->
                repo.recordWavExport(); _statusMessage.value = "WAV hazır: ${file.name}"
                if (shareAfter) shareFile(file, "audio/wav", "BEATVERSE Parçasını Paylaş")
            }.onFailure { _statusMessage.value = "WAV hatası: ${it.localizedMessage}" }
        }
    }

    fun shareProjectCard(project: BeatProject) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { ShareCardExporter.exportCardPng(getApplication(), project, profile.value.producerName) }
            result.onSuccess { shareFile(it, "image/png", "BEATVERSE Kapak Kartını Paylaş") }
                .onFailure { _statusMessage.value = "Kart hatası: ${it.localizedMessage}" }
        }
    }

    private fun shareFile(file: File, mimeType: String, title: String) {
        val app = getApplication<Application>()
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType; putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        app.startActivity(Intent.createChooser(intent, title).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }

    fun selectTheme(themeId: String) = repo.setTheme(themeId)
    fun updateProfileSettings(name: String, lowLatency: Boolean, haptic: Boolean) {
        repo.updateSettings(name, lowLatency, haptic); audioEngine.setLowLatencyMode(lowLatency); _statusMessage.value = "Ayarlar uygulandı"
    }
    override fun onCleared() { audioEngine.release(); super.onCleared() }
}
