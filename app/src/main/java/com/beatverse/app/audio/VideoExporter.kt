package com.beatverse.app.audio

import android.content.Context
import android.graphics.*
import android.media.*
import android.os.Environment
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.domain.model.BeatProject
import com.beatverse.app.domain.model.VisualizerStyle
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

object VideoExporter {
    private const val WIDTH = 576
    private const val HEIGHT = 1024
    private const val FPS = 24

    fun exportReelsMp4(
        context: Context,
        project: BeatProject,
        producerName: String,
        showWatermark: Boolean = true,
        onProgress: (Float) -> Unit
    ): Result<File> = runCatching {
        val sampleRate = SoundSynthesizer.SAMPLE_RATE
        val bars = if (project.songChainMode) project.patterns.size else 4
        val pcmMix = renderMonoPcm(project, bars)
        val maxSamples = (sampleRate * 14) // Reels için hızlı render (max ~14 sn)
        val usedSamples = pcmMix.size.coerceAtMost(maxSamples)
        val durationSec = usedSamples.toFloat() / sampleRate
        val totalFrames = (durationSec * FPS).toInt().coerceAtLeast(24)

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            ?: File(context.filesDir, "exports").apply { mkdirs() }
        if (!dir.exists()) dir.mkdirs()
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "beatverse_reels" }
        val outFile = File(dir, "${safeName}_reels_${System.currentTimeMillis()}.mp4")

        // 1) Sesi AAC-LC olarak kodla
        val (audioFormat, audioPackets) = encodeAudioAac(pcmMix, usedSamples, sampleRate)

        // 2) Videoyu H.264 kodla ve MediaMuxer ile birleştir
        val videoFmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, WIDTH, HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, 2_200_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val vCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pixels = IntArray(WIDTH * HEIGHT)
        val particles = List(32) { Triple(Random(it).nextFloat(), Random(it + 99).nextFloat(), 5f + (it % 7) * 2f) }

        var vTrack = -1
        var aTrack = -1
        var muxerStarted = false
        var audioCursor = 0

        try {
            vCodec.configure(videoFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            vCodec.start()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var frameIdx = 0

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = vCodec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        if (frameIdx >= totalFrames) {
                            vCodec.queueInputBuffer(inIdx, 0, 0, (frameIdx * 1_000_000L) / FPS, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val amp = sampleWindowPeak(pcmMix, (frameIdx * sampleRate) / FPS, sampleRate / FPS)
                            drawVideoFrame(canvas, project, producerName, frameIdx, amp, particles, showWatermark)
                            bmp.getPixels(pixels, 0, WIDTH, 0, 0, WIDTH, HEIGHT)
                            val img = vCodec.getInputImage(inIdx)
                            if (img != null) {
                                fillYuvImage(img, pixels, WIDTH, HEIGHT)
                                img.close()
                                vCodec.queueInputBuffer(inIdx, 0, WIDTH * HEIGHT * 3 / 2, (frameIdx * 1_000_000L) / FPS, 0)
                            } else {
                                val buf = vCodec.getInputBuffer(inIdx)!!
                                fillYuvBuffer(buf, pixels, WIDTH, HEIGHT)
                                vCodec.queueInputBuffer(inIdx, 0, WIDTH * HEIGHT * 3 / 2, (frameIdx * 1_000_000L) / FPS, 0)
                            }
                            frameIdx++
                            onProgress((frameIdx.toFloat() / totalFrames).coerceIn(0f, 0.98f))
                        }
                    }
                }

                val outIdx = vCodec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        vTrack = muxer.addTrack(vCodec.outputFormat)
                        aTrack = muxer.addTrack(audioFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIdx >= 0 -> {
                        val outBuf = vCodec.getOutputBuffer(outIdx)
                        if (outBuf != null && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0 && muxerStarted) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(vTrack, outBuf, info)
                            while (audioCursor < audioPackets.size && audioPackets[audioCursor].second.presentationTimeUs <= info.presentationTimeUs) {
                                val (bytes, aInfo) = audioPackets[audioCursor++]
                                muxer.writeSampleData(aTrack, ByteBuffer.wrap(bytes), aInfo)
                            }
                        }
                        vCodec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                    }
                }
            }
            if (muxerStarted) {
                while (audioCursor < audioPackets.size) {
                    val (bytes, aInfo) = audioPackets[audioCursor++]
                    muxer.writeSampleData(aTrack, ByteBuffer.wrap(bytes), aInfo)
                }
            }
            onProgress(1f)
        } finally {
            bmp.recycle()
            runCatching { vCodec.stop() }
            runCatching { vCodec.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
        outFile
    }

    private fun encodeAudioAac(pcm: FloatArray, usedSamples: Int, sampleRate: Int): Pair<MediaFormat, List<Pair<ByteArray, MediaCodec.BufferInfo>>> {
        val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val aCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val packets = ArrayList<Pair<ByteArray, MediaCodec.BufferInfo>>()
        var outFmt: MediaFormat = fmt
        try {
            aCodec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            aCodec.start()
            val info = MediaCodec.BufferInfo()
            var sampleCursor = 0
            var inputDone = false
            var outputDone = false
            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = aCodec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = aCodec.getInputBuffer(inIdx)!!
                        buf.clear()
                        val maxShorts = (buf.remaining() / 2).coerceAtMost(2048)
                        val count = (usedSamples - sampleCursor).coerceAtMost(maxShorts)
                        if (count <= 0) {
                            aCodec.queueInputBuffer(inIdx, 0, 0, (sampleCursor * 1_000_000L) / sampleRate, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val pts = (sampleCursor * 1_000_000L) / sampleRate
                            for (i in 0 until count) {
                                val s = (pcm[sampleCursor + i] * 32767f).toInt().coerceIn(-32768, 32767)
                                buf.put((s and 0xFF).toByte())
                                buf.put(((s shr 8) and 0xFF).toByte())
                            }
                            aCodec.queueInputBuffer(inIdx, 0, count * 2, pts, 0)
                            sampleCursor += count
                        }
                    }
                }
                val outIdx = aCodec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> outFmt = aCodec.outputFormat
                    outIdx >= 0 -> {
                        val outBuf = aCodec.getOutputBuffer(outIdx)
                        if (outBuf != null && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) {
                            val arr = ByteArray(info.size)
                            outBuf.position(info.offset); outBuf.limit(info.offset + info.size); outBuf.get(arr)
                            val ci = MediaCodec.BufferInfo().apply { set(0, info.size, info.presentationTimeUs, info.flags) }
                            packets.add(arr to ci)
                        }
                        aCodec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                    }
                }
            }
        } finally {
            runCatching { aCodec.stop() }
            runCatching { aCodec.release() }
        }
        return outFmt to packets
    }

    private fun drawVideoFrame(
        canvas: Canvas, project: BeatProject, producer: String,
        frameIdx: Int, amp: Float, particles: List<Triple<Float, Float, Float>>, showWatermark: Boolean
    ) {
        val palettes = listOf(
            intArrayOf(0xFF140B29.toInt(), 0xFF9D4EDD.toInt(), 0xFF00F5D4.toInt()),
            intArrayOf(0xFF260A06.toInt(), 0xFFFF6D00.toInt(), 0xFFFFBE0B.toInt()),
            intArrayOf(0xFF061A2B.toInt(), 0xFF00BBF9.toInt(), 0xFF00F5D4.toInt()),
            intArrayOf(0xFF230827.toInt(), 0xFFF72585.toInt(), 0xFF4CC9F0.toInt())
        )
        val cols = palettes[project.cover.paletteIndex % palettes.size]
        val phase = frameIdx * 0.18f

        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, HEIGHT.toFloat(), cols[0], 0xFF08090F.toInt(), Shader.TileMode.CLAMP)
        })

        val cx = WIDTH / 2f
        val cy = HEIGHT * 0.43f

        // Görselleştirici efekt
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f }
        when (project.visualizerStyle) {
            VisualizerStyle.NEON_WAVES -> {
                for (wIdx in 0..2) {
                    val path = Path()
                    val wa = (22f + amp * 95f) * (1f - wIdx * 0.22f)
                    for (x in 0..WIDTH step 12) {
                        val y = cy + sin(x * 0.02f + phase + wIdx) * wa
                        if (x == 0) path.moveTo(x.toFloat(), y) else path.lineTo(x.toFloat(), y)
                    }
                    strokeP.color = cols[(wIdx + 1) % 3]
                    canvas.drawPath(path, strokeP)
                }
            }
            VisualizerStyle.GEOMETRIC_PULSE -> {
                for (r in 1..4) {
                    strokeP.color = if (r % 2 == 0) cols[2] else cols[1]
                    val rad = (45f + r * 32f) * (1f + amp * 0.35f)
                    canvas.save()
                    canvas.rotate(phase * 15f * if (r % 2 == 0) 1f else -1f, cx, cy)
                    canvas.drawRect(cx - rad, cy - rad, cx + rad, cy + rad, strokeP)
                    canvas.restore()
                }
            }
            VisualizerStyle.PARTICLE_STORM -> {
                val pPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                particles.forEachIndexed { idx, (px, py, rad) ->
                    pPaint.color = cols[idx % 3]
                    val x = ((px - 0.5f) * (1f + amp * 0.7f) + 0.5f) * WIDTH
                    val y = ((py - 0.5f) * (1f + amp * 0.7f) + 0.5f + sin(phase + idx) * 0.03f) * HEIGHT
                    canvas.drawCircle(x, y, rad * (1f + amp * 1.4f), pPaint)
                }
            }
            VisualizerStyle.FREQUENCY_AURORA -> {
                val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 18f; strokeCap = Paint.Cap.ROUND }
                for (b in 0 until 14) {
                    bPaint.color = if (b % 2 == 0) cols[2] else cols[1]
                    val bh = 30f + amp * 260f * (0.5f + 0.5f * abs(sin(phase + b)))
                    val bx = 68f + b * 34f
                    canvas.drawLine(bx, cy + 120f, bx, cy + 120f - bh, bPaint)
                }
            }
        }

        // Merkez nabız kapağı
        canvas.drawCircle(cx, 250f, 64f + amp * 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(cx - 70f, 180f, cx + 70f, 320f, cols[1], cols[2], Shader.TileMode.CLAMP)
        })

        // Parça Başlığı & Tür
        canvas.drawText(project.cover.title.take(22), cx, 730f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 42f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
        })
        canvas.drawText("${project.genre.title} • ${project.bpm} BPM • $producer", cx, 785f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cols[2]; textSize = 24f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
        })

        if (showWatermark) {
            canvas.drawText("Made with RITMIXA", cx, 955f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCCFFFFFF.toInt(); textSize = 22f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
            })
        }
    }

    private fun renderMonoPcm(project: BeatProject, bars: Int): FloatArray {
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
        val totalSamples = stepOffsets[totalSteps] + sampleRate
        val dry = FloatArray(totalSamples)
        val wet = FloatArray(totalSamples)
        val cache = mutableMapOf<String, FloatArray>()

        for (stepIdx in 0 until totalSteps) {
            val stepInBar = stepIdx % 16
            val start = stepOffsets[stepIdx]
            val patIdx = if (project.songChainMode) (stepIdx / 16) % project.patterns.size else project.activePatternIndex
            val pattern = project.patterns[patIdx]
            for (track in pattern.tracks) {
                val anySolo = pattern.tracks.any { it.solo }; val act = if (anySolo) track.solo else !track.muted; if (!act || !track.steps.getOrElse(stepInBar) { false }) continue
                val buf = cache.getOrPut(track.patchId) { SoundSynthesizer.generatePatchBuffer(PresetLibrary.findPatch(track.patchId)) }
                val isDry = track.patchId.contains("kick") || track.patchId.contains("bass") || track.patchId.contains("hh")
                val send = if (isDry) 0f else 0.7f
                for (i in buf.indices) {
                    val out = start + i; if (out >= totalSamples) break
                    val s = buf[i] * track.volume; dry[out] += s; if (send > 0f) wet[out] += s * send
                }
            }
            val melIdx = pattern.melodySteps.getOrElse(stepInBar) { -1 }
            if (melIdx in 0..11) {
                val mKey = "scale_${project.scaleMode.name}_${project.genre.rootMidiHz.toInt()}_$melIdx"
                val mBuf = cache.getOrPut(mKey) { SoundSynthesizer.generateScaleNoteBuffer(project.genre.rootMidiHz, melIdx, project.scaleMode) }
                for (i in mBuf.indices) {
                    val out = start + i; if (out >= totalSamples) break
                    val s = mBuf[i] * 0.78f; dry[out] += s; wet[out] += s * 0.85f
                }
            }
        }
        val dLen = (baseStep * 3.0).toInt().coerceIn(3000, 26000)
        val dLine = FloatArray(dLen); var dIdx = 0
        return FloatArray(totalSamples) { i ->
            val del = dLine[dIdx]; dLine[dIdx] = (wet[i] + del * 0.38f).coerceIn(-1f, 1f); dIdx = (dIdx + 1) % dLen
            tanh((dry[i] + del * project.echoMix).toDouble()).toFloat()
        }
    }

    private fun sampleWindowPeak(pcm: FloatArray, start: Int, len: Int): Float {
        var peak = 0f
        val end = (start + len).coerceAtMost(pcm.size)
        for (i in start.coerceAtLeast(0) until end step 8) {
            val a = abs(pcm[i]); if (a > peak) peak = a
        }
        return peak.coerceIn(0f, 1f)
    }

    private fun fillYuvImage(img: Image, pixels: IntArray, w: Int, h: Int) {
        val yPlane = img.planes[0]; val uPlane = img.planes[1]; val vPlane = img.planes[2]
        val yBuf = yPlane.buffer; val uBuf = uPlane.buffer; val vBuf = vPlane.buffer
        val yRow = yPlane.rowStride; val yPix = yPlane.pixelStride
        val uRow = uPlane.rowStride; val uPix = uPlane.pixelStride
        val vRow = vPlane.rowStride; val vPix = vPlane.pixelStride
        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = pixels[y * w + x]
                val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
                val yVal = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                yBuf.put(y * yRow + x * yPix, yVal.toByte())
                if ((x and 1) == 0 && (y and 1) == 0) {
                    val uVal = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val vVal = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    uBuf.put((y shr 1) * uRow + (x shr 1) * uPix, uVal.toByte())
                    vBuf.put((y shr 1) * vRow + (x shr 1) * vPix, vVal.toByte())
                }
            }
        }
    }

    private fun fillYuvBuffer(buf: ByteBuffer, pixels: IntArray, w: Int, h: Int) {
        buf.clear()
        val frameSize = w * h
        var yIdx = 0; var uIdx = frameSize; var vIdx = frameSize + frameSize / 4
        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = pixels[y * w + x]
                val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
                buf.put(yIdx++, ((((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)).toByte())
                if ((x and 1) == 0 && (y and 1) == 0) {
                    buf.put(uIdx++, ((((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)).toByte())
                    buf.put(vIdx++, ((((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)).toByte())
                }
            }
        }
    }
}
