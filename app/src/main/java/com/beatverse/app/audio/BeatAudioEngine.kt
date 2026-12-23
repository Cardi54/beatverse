package com.beatverse.app.audio

import android.media.*
import android.os.Build
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.domain.model.BeatPattern
import com.beatverse.app.domain.model.BeatProject
import kotlinx.coroutines.flow.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.tanh

data class AudioTelemetry(
    val isPlaying: Boolean = false, val currentStep: Int = 0, val activePatternIndex: Int = 0,
    val amplitude: Float = 0f, val bassEnergy: Float = 0f, val highEnergy: Float = 0f
)

class BeatAudioEngine(initialLowLatency: Boolean = true) {
    private class VoiceSlot {
        @Volatile var buffer: FloatArray? = null
        @Volatile var position: Int = 0
        @Volatile var gain: Float = 1f
        @Volatile var isBass: Boolean = false
        @Volatile var echoSend: Float = 0f
        @Volatile var active: Boolean = false
    }

    private val sampleRate = SoundSynthesizer.SAMPLE_RATE
    private val buffers = ConcurrentHashMap<String, FloatArray>()
    private val voices = Array(32) { VoiceSlot() }
    private val voiceLock = Any()
    private val delayBuffer = FloatArray(26460)
    private var delayWritePos = 0

    @Volatile private var running = true
    @Volatile private var isPlaying = false
    @Volatile private var bpm = 92
    @Volatile private var swingPercent = 12
    @Volatile private var echoMix = 0.22f
    @Volatile private var loopEnabled = true
    @Volatile private var lowLatencyMode = initialLowLatency
    @Volatile private var restartRequested = false
    @Volatile private var patternsSnapshot: List<BeatPattern> = emptyList()
    @Volatile private var activePatternIndex = 0
    @Volatile private var songChainMode = false
    @Volatile private var currentRootHz = 220f
    @Volatile private var currentStep = 0
    @Volatile private var sampleInStep = 0L

    private val _telemetry = MutableStateFlow(AudioTelemetry())
    val telemetry: StateFlow<AudioTelemetry> = _telemetry.asStateFlow()
    private var audioTrack: AudioTrack? = null
    private var renderThread: Thread? = null

    init {
        PresetLibrary.allPatches.forEach { buffers[it.id] = SoundSynthesizer.generatePatchBuffer(it) }
        startAudioThread()
    }

    private fun buildAudioTrack(): AudioTrack {
        val baseMin = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(2048)
        val builder = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(if (lowLatencyMode) baseMin else baseMin * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setPerformanceMode(if (lowLatencyMode) AudioTrack.PERFORMANCE_MODE_LOW_LATENCY else AudioTrack.PERFORMANCE_MODE_POWER_SAVING)
        }
        return builder.build().apply { play() }
    }

    private fun startAudioThread() {
        audioTrack = buildAudioTrack()
        renderThread = thread(start = true, name = "BeatVerseAudio", priority = Thread.MAX_PRIORITY) {
            val chunkSize = 512
            val mixFloat = FloatArray(chunkSize)
            val pcmOut = ShortArray(chunkSize)
            var tick = 0
            while (running) {
                if (restartRequested) { restartRequested = false; audioTrack?.run { stop(); release() }; audioTrack = buildAudioTrack() }
                mixFloat.fill(0f)
                val baseStep = (sampleRate * 60.0) / (bpm.coerceIn(50, 200) * 4.0)
                val delaySamples = (baseStep * 3.0).toInt().coerceIn(3000, delayBuffer.size - 1)
                var bassSum = 0f; var highSum = 0f

                for (i in 0 until chunkSize) {
                    if (isPlaying) {
                        val swingFactor = if (currentStep % 2 == 0) 1.0 + (swingPercent / 100.0) * 0.45 else 1.0 - (swingPercent / 100.0) * 0.45
                        val stepLen = (baseStep * swingFactor).toLong().coerceAtLeast(1000L)
                        if (sampleInStep == 0L) triggerStep(currentStep)
                        sampleInStep++
                        if (sampleInStep >= stepLen) {
                            sampleInStep = 0L
                            val next = currentStep + 1
                            if (next >= 16) {
                                currentStep = 0
                                if (songChainMode && patternsSnapshot.isNotEmpty()) activePatternIndex = (activePatternIndex + 1) % patternsSnapshot.size
                                else if (!loopEnabled) isPlaying = false
                            } else currentStep = next
                        }
                    }
                    var drySum = 0f; var wetSend = 0f
                    synchronized(voiceLock) {
                        for (v in voices) {
                            if (!v.active) continue
                            val buf = v.buffer ?: continue
                            val pos = v.position
                            if (pos < buf.size) {
                                val s = buf[pos] * v.gain
                                drySum += s; wetSend += s * v.echoSend
                                if (v.isBass) bassSum += abs(s) else highSum += abs(s)
                                v.position = pos + 1
                            } else v.active = false
                        }
                    }
                    val readPos = (delayWritePos - delaySamples + delayBuffer.size) % delayBuffer.size
                    val delayed = delayBuffer[readPos]
                    delayBuffer[delayWritePos] = (wetSend + delayed * 0.38f).coerceIn(-1f, 1f)
                    delayWritePos = (delayWritePos + 1) % delayBuffer.size
                    mixFloat[i] = tanh((drySum + delayed * echoMix).toDouble()).toFloat()
                    pcmOut[i] = (mixFloat[i] * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }
                audioTrack?.write(pcmOut, 0, chunkSize)
                tick++
                if (tick % 2 == 0) {
                    var peak = 0f
                    for (s in mixFloat) { val a = abs(s); if (a > peak) peak = a }
                    _telemetry.value = AudioTelemetry(isPlaying, currentStep, activePatternIndex, peak.coerceIn(0f, 1f),
                        (bassSum / chunkSize * 2.5f).coerceIn(0f, 1f), (highSum / chunkSize * 3.0f).coerceIn(0f, 1f))
                }
            }
        }
    }

    private fun triggerStep(step: Int) {
        val pattern = patternsSnapshot.getOrNull(activePatternIndex) ?: return
        for (t in pattern.tracks) if (!t.muted && step < t.steps.size && t.steps[step]) triggerOneShot(t.patchId, t.volume)
        val melIdx = pattern.melodySteps.getOrElse(step) { -1 }
        if (melIdx in 0..11) triggerScalePad(melIdx, 0.78f)
    }

    fun triggerOneShot(patchId: String, volume: Float = 0.9f) {
        val buf = buffers[patchId] ?: return
        val isBass = patchId.contains("kick") || patchId.contains("bass")
        val echoSend = when { isBass || patchId.contains("hh") -> 0f; patchId.contains("snare") || patchId.contains("clap") -> 0.35f; else -> 0.85f }
        synchronized(voiceLock) {
            val target = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.position } ?: voices[0]
            target.buffer = buf; target.position = 0; target.gain = volume; target.isBass = isBass; target.echoSend = echoSend; target.active = true
        }
    }

    fun triggerScalePad(padIndex: Int, volume: Float = 0.85f) {
        val key = "scale_${currentRootHz.toInt()}_$padIndex"
        val buf = buffers[key] ?: SoundSynthesizer.generateScaleNoteBuffer(currentRootHz, padIndex).also { buffers[key] = it }
        synchronized(voiceLock) {
            val target = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.position } ?: voices[0]
            target.buffer = buf; target.position = 0; target.gain = volume; target.isBass = false; target.echoSend = 0.9f; target.active = true
        }
    }

    fun updateSequencerProject(project: BeatProject, loop: Boolean) {
        bpm = project.bpm; loopEnabled = loop; patternsSnapshot = project.patterns
        if (!project.songChainMode) activePatternIndex = project.activePatternIndex
        songChainMode = project.songChainMode; currentRootHz = project.genre.rootMidiHz
        swingPercent = project.swingPercent.coerceIn(0, 45); echoMix = project.echoMix.coerceIn(0f, 0.6f)
    }

    fun setLowLatencyMode(enabled: Boolean) { if (lowLatencyMode != enabled) { lowLatencyMode = enabled; restartRequested = true } }
    fun play() { isPlaying = true }
    fun pause() { isPlaying = false }
    fun stop() {
        isPlaying = false; currentStep = 0; sampleInStep = 0L; delayBuffer.fill(0f)
        synchronized(voiceLock) { voices.forEach { it.active = false } }
        _telemetry.value = AudioTelemetry(false, 0, activePatternIndex)
    }
    fun release() { running = false; renderThread?.join(350); audioTrack?.run { stop(); release() }; audioTrack = null }
}
