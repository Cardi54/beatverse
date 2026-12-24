package com.beatverse.app.audio

import android.content.Context
import android.os.Environment
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.domain.model.BeatProject
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.tanh

object WavExporter {
    fun exportProject(context: Context, project: BeatProject, bars: Int = 4): Result<File> = runCatching {
        val sampleRate = SoundSynthesizer.SAMPLE_RATE
        val baseStep = (sampleRate * 60.0) / (project.bpm.coerceIn(50, 200) * 4.0)
        val totalSteps = 16 * bars
        val stepOffsets = IntArray(totalSteps + 1)
        var cursor = 0.0
        for (s in 0 until totalSteps) {
            stepOffsets[s] = cursor.toInt()
            val sf = if (s % 2 == 0) 1.0 + (project.swingPercent / 100.0) * 0.45 else 1.0 - (project.swingPercent / 100.0) * 0.45
            cursor += baseStep * sf
        }
        stepOffsets[totalSteps] = cursor.toInt()
        val totalSamples = stepOffsets[totalSteps] + (sampleRate * 1.5).toInt()
        val dryMix = FloatArray(totalSamples)
        val wetSendMix = FloatArray(totalSamples)
        val patchCache = mutableMapOf<String, FloatArray>()

        for (stepIdx in 0 until totalSteps) {
            val stepInBar = stepIdx % 16
            val startOffset = stepOffsets[stepIdx]
            val patIdx = if (project.songChainMode) (stepIdx / 16) % project.patterns.size else project.activePatternIndex
            val pattern = project.patterns[patIdx]
            val anySolo = pattern.tracks.any { it.solo }
            for (track in pattern.tracks) {
                val active = if (anySolo) track.solo else !track.muted
                if (!active || !track.steps.getOrElse(stepInBar) { false }) continue
                val buf = patchCache.getOrPut(track.patchId) { SoundSynthesizer.generatePatchBuffer(PresetLibrary.findPatch(track.patchId)) }
                val isDry = track.patchId.contains("kick") || track.patchId.contains("bass") || track.patchId.contains("hh") || track.patchId.contains("shaker")
                val sendAmt = when { isDry -> 0f; track.patchId.contains("snare") || track.patchId.contains("clap") -> 0.35f; else -> 0.85f }
                for (i in buf.indices) {
                    val outIdx = startOffset + i; if (outIdx >= totalSamples) break
                    val sample = buf[i] * track.volume; dryMix[outIdx] += sample
                    if (sendAmt > 0f) wetSendMix[outIdx] += sample * sendAmt
                }
            }
            val melIdx = pattern.melodySteps.getOrElse(stepInBar) { -1 }
            if (melIdx in 0..11 && !anySolo) {
                val mKey = "scale_${project.scaleMode.name}_${project.genre.rootMidiHz.toInt()}_$melIdx"
                val mBuf = patchCache.getOrPut(mKey) { SoundSynthesizer.generateScaleNoteBuffer(project.genre.rootMidiHz, melIdx, project.scaleMode) }
                for (i in mBuf.indices) {
                    val outIdx = startOffset + i; if (outIdx >= totalSamples) break
                    val s = mBuf[i] * 0.78f; dryMix[outIdx] += s; wetSendMix[outIdx] += s * 0.9f
                }
            }
        }

        val delaySamples = (baseStep * 3.0).toInt().coerceIn(3000, 26000)
        val delayLine = FloatArray(delaySamples); var dIdx = 0
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: File(context.filesDir, "exports").apply { mkdirs() }
        if (!dir.exists()) dir.mkdirs()
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "ritmixa_track" }
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.wav")
        val dataBytes = totalSamples * 2
        FileOutputStream(file).use { fos ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray()); putInt(36 + dataBytes); put("WAVE".toByteArray())
                put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1)
                putInt(sampleRate); putInt(sampleRate * 2); putShort(2); putShort(16)
                put("data".toByteArray()); putInt(dataBytes)
            }
            fos.write(header.array())
            val pcmBuffer = ByteBuffer.allocate(8192).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until totalSamples) {
                val delayed = delayLine[dIdx]; delayLine[dIdx] = (wetSendMix[i] + delayed * 0.38f).coerceIn(-1f, 1f)
                dIdx = (dIdx + 1) % delaySamples
                val clipped = tanh((dryMix[i] + delayed * project.echoMix).toDouble()).toFloat()
                pcmBuffer.putShort((clipped * 32767f).toInt().coerceIn(-32768, 32767).toShort())
                if (!pcmBuffer.hasRemaining()) { fos.write(pcmBuffer.array()); pcmBuffer.clear() }
            }
            if (pcmBuffer.position() > 0) fos.write(pcmBuffer.array(), 0, pcmBuffer.position())
        }
        file
    }
}
