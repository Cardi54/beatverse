package com.beatverse.app.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.math.abs

class MicSampler(private val context: Context) {
    private val sampleRate = SoundSynthesizer.SAMPLE_RATE
    private val maxSamples = (sampleRate * 2.5f).toInt()
    private val samplesDir = File(context.filesDir, "samples").apply { mkdirs() }

    @Volatile private var recording = false
    private var recordThread: Thread? = null

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    fun startRecording(slot: Int, onFinished: (FloatArray?) -> Unit) {
        if (recording || !hasPermission()) {
            onFinished(null); return
        }
        recording = true
        recordThread = thread(start = true, name = "BeatVerseMic") {
            val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(2048)
            var recorder: AudioRecord? = null
            val captured = ArrayList<Short>(maxSamples)
            try {
                recorder = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2)
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recording = false; onFinished(null); return@thread
                }
                val buf = ShortArray(1024)
                recorder.startRecording()
                while (recording && captured.size < maxSamples) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) for (i in 0 until read) if (captured.size < maxSamples) captured.add(buf[i])
                }
                recorder.stop()
            } catch (_: SecurityException) {
                recording = false; onFinished(null); return@thread
            } finally {
                recorder?.release()
            }
            recording = false
            val processed = processAndTrim(captured)
            if (processed != null) savePcm(slot, processed)
            onFinished(processed)
        }
    }

    fun stopRecording() { recording = false }

    private fun processAndTrim(raw: List<Short>): FloatArray? {
        if (raw.size < 1500) return null
        val floats = FloatArray(raw.size) { raw[it] / 32768f }
        var peak = 0f
        for (s in floats) { val a = abs(s); if (a > peak) peak = a }
        if (peak < 0.01f) return null
        val norm = 0.88f / peak
        for (i in floats.indices) floats[i] = (floats[i] * norm).coerceIn(-1f, 1f)

        val thresh = 0.04f
        var start = 0
        while (start < floats.size - 100 && abs(floats[start]) < thresh) start++
        var end = floats.size - 1
        while (end > start + 800 && abs(floats[end]) < thresh) end--
        val trimmed = floats.copyOfRange(start, (end + 1).coerceAtMost(floats.size))
        val fade = 180.coerceAtMost(trimmed.size / 4)
        for (i in 0 until fade) {
            val g = i.toFloat() / fade
            trimmed[i] *= g
            trimmed[trimmed.size - 1 - i] *= g
        }
        return trimmed
    }

    private fun savePcm(slot: Int, data: FloatArray) {
        val file = File(samplesDir, "mic_$slot.pcm")
        val bb = ByteBuffer.allocate(data.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (s in data) bb.putShort((s * 32767f).toInt().coerceIn(-32768, 32767).toShort())
        file.writeBytes(bb.array())
    }

    fun loadSlot(slot: Int): FloatArray? {
        val file = File(samplesDir, "mic_$slot.pcm")
        if (!file.exists()) return null
        val bytes = file.readBytes()
        if (bytes.size < 4) return null
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(bytes.size / 2) { bb.short / 32768f }
    }

    fun resamplePitch(src: FloatArray, pitchRatio: Float): FloatArray {
        val ratio = pitchRatio.coerceIn(0.6f, 1.6f)
        if (abs(ratio - 1f) < 0.02f) return src
        val outLen = (src.size / ratio).toInt().coerceIn(500, maxSamples * 2)
        return FloatArray(outLen) { i ->
            val pos = i * ratio
            val idx = pos.toInt().coerceIn(0, src.size - 2)
            val frac = pos - idx
            src[idx] * (1f - frac) + src[idx + 1] * frac
        }
    }
}
