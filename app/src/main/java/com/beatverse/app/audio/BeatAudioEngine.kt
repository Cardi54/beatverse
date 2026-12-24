package com.beatverse.app.audio

import android.media.*
import android.os.Build
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.domain.model.BeatPattern
import com.beatverse.app.domain.model.BeatProject
import com.beatverse.app.domain.model.MusicGenre
import kotlinx.coroutines.flow.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread
import kotlin.math.*

data class AudioTelemetry(
    val isPlaying: Boolean = false, val currentStep: Int = 0, val activePatternIndex: Int = 0,
    val amplitude: Float = 0f, val bassEnergy: Float = 0f, val highEnergy: Float = 0f
)

class BeatAudioEngine(initialLowLatency: Boolean = true) {
    private class VoiceSlot {
        @Volatile var buffer: FloatArray? = null
        @Volatile var position: Int = 0
        @Volatile var gain: Float = 1f
        @Volatile var pan: Float = 0f
        @Volatile var isBass: Boolean = false
        @Volatile var isKick: Boolean = false
        @Volatile var echoSend: Float = 0f
        @Volatile var active: Boolean = false
    }

    private val sampleRate = SoundSynthesizer.SAMPLE_RATE
    private val buffers = ConcurrentHashMap<String, FloatArray>()
    private val voices = Array(32) { VoiceSlot() }
    private val voiceLock = Any()
    private val delayBufferL = FloatArray(26460)
    private val delayBufferR = FloatArray(26460)
    private var delayWritePos = 0

    private val fxRingSize = 16384
    private val fxRingL = FloatArray(fxRingSize)
    private val fxRingR = FloatArray(fxRingSize)
    private var fxWritePos = 0
    private var stutterActivePrev = false
    private var stutterReadPos = 0
    private var stutterCounter = 0
    private var tapeActivePrev = false
    private var tapeReadFloat = 0f
    private var tapeSpeed = 1f

    @Volatile private var running = true
    @Volatile private var isPlaying = false
    @Volatile private var bpm = 92
    @Volatile private var swingPercent = 12
    @Volatile private var echoMix = 0.22f
    @Volatile private var sidechainPump = 0.25f
    @Volatile private var tapeWarmth = 0.18f
    @Volatile private var djFxActive = false
    @Volatile private var djFilterX = 0.5f
    @Volatile private var djStutterY = 0.0f
    @Volatile private var djTapeStop = false
    private var smoothDjX = 0.5f
    private var smoothDjY = 0f
    private var sidechainEnv = 1f
    private var djLpL = 0f; private var djBpL = 0f
    private var djLpR = 0f; private var djBpR = 0f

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
        PresetLibrary.patchesForGenre(MusicGenre.LO_FI).forEach { buffers[it.id] = SoundSynthesizer.generatePatchBuffer(it) }
        thread(start = true, name = "RitmixaPatchPreload") {
            PresetLibrary.allPatches.forEach { p ->
                if (!buffers.containsKey(p.id)) buffers[p.id] = SoundSynthesizer.generatePatchBuffer(p)
            }
        }
        startAudioThread()
    }

    private fun buildAudioTrack(): AudioTrack {
        val baseMin = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
        val builder = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
            .setBufferSizeInBytes(if (lowLatencyMode) baseMin else baseMin * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setPerformanceMode(if (lowLatencyMode) AudioTrack.PERFORMANCE_MODE_LOW_LATENCY else AudioTrack.PERFORMANCE_MODE_POWER_SAVING)
        }
        return builder.build().apply { play() }
    }

    private fun startAudioThread() {
        audioTrack = buildAudioTrack()
        renderThread = thread(start = true, name = "RitmixaStereoAudio", priority = Thread.MAX_PRIORITY) {
            val chunkSize = 512
            val pcmOut = ShortArray(chunkSize * 2)
            var tick = 0
            while (running) {
                if (restartRequested) { restartRequested = false; audioTrack?.run { stop(); release() }; audioTrack = buildAudioTrack() }
                val baseStep = (sampleRate * 60.0) / (bpm.coerceIn(50, 200) * 4.0)
                val delaySamples = (baseStep * 3.0).toInt().coerceIn(3000, delayBufferL.size - 1)
                var bassSum = 0f; var highSum = 0f; var peak = 0f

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

                    sidechainEnv += (1f - sidechainEnv) * 0.00022f
                    smoothDjX += (djFilterX - smoothDjX) * 0.01f
                    smoothDjY += (djStutterY - smoothDjY) * 0.01f

                    var dryL = 0f; var dryR = 0f; var wetL = 0f; var wetR = 0f
                    synchronized(voiceLock) {
                        for (v in voices) {
                            if (!v.active) continue
                            val buf = v.buffer ?: continue
                            val pos = v.position
                            if (pos < buf.size) {
                                val duck = if (v.isKick) 1f else sidechainEnv
                                val s = buf[pos] * v.gain * duck
                                val gL = (1f - v.pan).coerceIn(0.2f, 1.4f) * 0.72f
                                val gR = (1f + v.pan).coerceIn(0.2f, 1.4f) * 0.72f
                                dryL += s * gL; dryR += s * gR
                                wetL += s * gL * v.echoSend; wetR += s * gR * v.echoSend
                                if (v.isBass) bassSum += abs(s) else highSum += abs(s)
                                v.position = pos + 1
                            } else v.active = false
                        }
                    }

                    val effEcho = if (djFxActive) (echoMix + smoothDjY * 0.75f).coerceIn(0f, 0.85f) else echoMix
                    val readPos = (delayWritePos - delaySamples + delayBufferL.size) % delayBufferL.size
                    val delL = delayBufferL[readPos]; val delR = delayBufferR[readPos]
                    delayBufferL[delayWritePos] = (wetL + delR * 0.42f).coerceIn(-1f, 1f)
                    delayBufferR[delayWritePos] = (wetR + delL * 0.42f).coerceIn(-1f, 1f)
                    delayWritePos = (delayWritePos + 1) % delayBufferL.size

                    var outL = dryL + delL * effEcho
                    var outR = dryR + delR * effEcho

                    // 3 kademeli anlık Beat Repeat + Tape Stop
                    val stutterLen = when {
                        smoothDjY > 0.86f -> (baseStep * 0.5).toInt()
                        smoothDjY > 0.68f -> baseStep.toInt()
                        else -> (baseStep * 2.0).toInt()
                    }.coerceIn(1200, fxRingSize - 1)
                    val stutterOn = djFxActive && smoothDjY > 0.40f

                    if (djTapeStop) {
                        if (!tapeActivePrev) { tapeReadFloat = fxWritePos.toFloat(); tapeSpeed = 1f }
                        tapeActivePrev = true
                        val idx = ((tapeReadFloat.toInt() % fxRingSize) + fxRingSize) % fxRingSize
                        outL = fxRingL[idx] * tapeSpeed; outR = fxRingR[idx] * tapeSpeed
                        tapeReadFloat += tapeSpeed; tapeSpeed = (tapeSpeed - 0.000045f).coerceAtLeast(0.04f)
                    } else {
                        tapeActivePrev = false
                        if (stutterOn) {
                            if (!stutterActivePrev) { stutterReadPos = (fxWritePos - stutterLen + fxRingSize) % fxRingSize; stutterCounter = 0 }
                            stutterActivePrev = true
                            val idx = (stutterReadPos + stutterCounter) % fxRingSize
                            outL = fxRingL[idx]; outR = fxRingR[idx]
                            stutterCounter = (stutterCounter + 1) % stutterLen
                        } else {
                            stutterActivePrev = false
                            fxRingL[fxWritePos] = outL; fxRingR[fxWritePos] = outR
                            fxWritePos = (fxWritePos + 1) % fxRingSize
                        }
                    }

                    // Süper hassas 2-Kutuplu Rezonanslı SVF DJ Filtre (Logaritmik)
                    if (djFxActive) {
                        if (smoothDjX < 0.48f) {
                            val t = (smoothDjX / 0.48f).coerceIn(0f, 1f)
                            val cutoff = 160f * 87.5f.pow(t)
                            val f = (2f * sin(PI * cutoff / sampleRate).toFloat()).coerceIn(0.01f, 0.72f)
                            val hpL = outL - djLpL - 0.55f * djBpL
                            djBpL = (djBpL + f * hpL).coerceIn(-2f, 2f); djLpL = (djLpL + f * djBpL).coerceIn(-2f, 2f); outL = djLpL
                            val hpR = outR - djLpR - 0.55f * djBpR
                            djBpR = (djBpR + f * hpR).coerceIn(-2f, 2f); djLpR = (djLpR + f * djBpR).coerceIn(-2f, 2f); outR = djLpR
                        } else if (smoothDjX > 0.52f) {
                            val t = ((smoothDjX - 0.52f) / 0.48f).coerceIn(0f, 1f)
                            val cutoff = 50f * 84f.pow(t)
                            val f = (2f * sin(PI * cutoff / sampleRate).toFloat()).coerceIn(0.01f, 0.65f)
                            val hpL = outL - djLpL - 0.55f * djBpL
                            djBpL = (djBpL + f * hpL).coerceIn(-2f, 2f); djLpL = (djLpL + f * djBpL).coerceIn(-2f, 2f); outL = hpL
                            val hpR = outR - djLpR - 0.55f * djBpR
                            djBpR = (djBpR + f * hpR).coerceIn(-2f, 2f); djLpR = (djLpR + f * djBpR).coerceIn(-2f, 2f); outR = hpR
                        }
                    } else {
                        djLpL = outL; djLpR = outR; djBpL = 0f; djBpR = 0f
                    }

                    if (tapeWarmth > 0.01f) { outL += tapeWarmth * 0.18f * outL * outL; outR += tapeWarmth * 0.18f * outR * outR }
                    outL = tanh(outL.toDouble()).toFloat(); outR = tanh(outR.toDouble()).toFloat()

                    peak = max(peak, max(abs(outL), abs(outR)))
                    pcmOut[i * 2] = (outL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                    pcmOut[i * 2 + 1] = (outR * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }
                audioTrack?.write(pcmOut, 0, chunkSize * 2)
                tick++
                if (tick % 2 == 0) {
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

    fun setCustomBuffer(patchId: String, buf: FloatArray) { buffers[patchId] = buf }

    fun triggerOneShot(patchId: String, volume: Float = 0.9f) {
        val buf = buffers[patchId] ?: SoundSynthesizer.generatePatchBuffer(PresetLibrary.findPatch(patchId)).also { buffers[patchId] = it }
        val isKick = patchId.contains("kick")
        if (isKick && sidechainPump > 0.02f) sidechainEnv = (1f - sidechainPump * 0.72f).coerceIn(0.25f, 1f)
        val isBass = isKick || patchId.contains("bass")
        val pan = when {
            isBass || patchId.contains("snare") -> 0f; patchId.contains("clap") -> -0.25f
            patchId.contains("hh") || patchId.contains("shaker") -> 0.35f; patchId.contains("synth") || patchId.contains("lead1") -> -0.30f
            patchId.contains("pluck") || patchId.contains("bell") || patchId.contains("lead2") -> 0.30f; patchId.startsWith("mic_") -> 0f; else -> -0.15f
        }
        val echoSend = when { isBass || patchId.contains("hh") || patchId.contains("shaker") -> 0f; patchId.contains("snare") || patchId.contains("clap") -> 0.35f; else -> 0.85f }
        synchronized(voiceLock) {
            val target = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.position } ?: voices[0]
            target.buffer = buf; target.position = 0; target.gain = volume; target.pan = pan
            target.isBass = isBass; target.isKick = isKick; target.echoSend = echoSend; target.active = true
        }
    }

    fun triggerScalePad(padIndex: Int, volume: Float = 0.85f) {
        val key = "scale_${currentRootHz.toInt()}_$padIndex"
        val buf = buffers[key] ?: SoundSynthesizer.generateScaleNoteBuffer(currentRootHz, padIndex).also { buffers[key] = it }
        val pan = if (padIndex < 4) -0.18f else 0.24f
        synchronized(voiceLock) {
            val target = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.position } ?: voices[0]
            target.buffer = buf; target.position = 0; target.gain = volume; target.pan = pan
            target.isBass = false; target.isKick = false; target.echoSend = 0.9f; target.active = true
        }
    }

    fun setDjFx(active: Boolean, xFilter: Float, yStutter: Float, tapeStop: Boolean) {
        djFxActive = active; djFilterX = xFilter.coerceIn(0f, 1f); djStutterY = yStutter.coerceIn(0f, 1f); djTapeStop = tapeStop
    }

    fun updateSequencerProject(project: BeatProject, loop: Boolean) {
        bpm = project.bpm; loopEnabled = loop; patternsSnapshot = project.patterns
        if (!project.songChainMode) activePatternIndex = project.activePatternIndex
        songChainMode = project.songChainMode; currentRootHz = project.genre.rootMidiHz
        swingPercent = project.swingPercent.coerceIn(0, 45); echoMix = project.echoMix.coerceIn(0f, 0.6f)
        sidechainPump = project.sidechainPump.coerceIn(0f, 1f); tapeWarmth = project.tapeWarmth.coerceIn(0f, 1f)
    }

    fun setLowLatencyMode(enabled: Boolean) { if (lowLatencyMode != enabled) { lowLatencyMode = enabled; restartRequested = true } }
    fun play() { isPlaying = true }
    fun pause() { isPlaying = false }
    fun stop() {
        isPlaying = false; currentStep = 0; sampleInStep = 0L; delayBufferL.fill(0f); delayBufferR.fill(0f)
        synchronized(voiceLock) { voices.forEach { it.active = false } }
        _telemetry.value = AudioTelemetry(false, 0, activePatternIndex)
    }
    fun release() { running = false; renderThread?.join(350); audioTrack?.run { stop(); release() }; audioTrack = null }
}
