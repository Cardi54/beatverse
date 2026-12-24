package com.beatverse.app.audio

import com.beatverse.app.domain.model.ScaleMode
import com.beatverse.app.domain.model.SoundPatch
import com.beatverse.app.domain.model.SynthType
import kotlin.math.*
import kotlin.random.Random

object SoundSynthesizer {
    const val SAMPLE_RATE = 44100

    private fun chordsFor(mode: ScaleMode): List<List<Int>> = when (mode) {
        ScaleMode.MINOR -> listOf(listOf(0, 3, 7, 10), listOf(-4, 0, 3, 7), listOf(3, 7, 10, 14), listOf(-5, -2, 2, 5))
        ScaleMode.MAJOR -> listOf(listOf(0, 4, 7, 11), listOf(-3, 0, 4, 7), listOf(5, 9, 12, 16), listOf(7, 11, 14, 17))
        ScaleMode.HICAZ -> listOf(listOf(0, 4, 7, 10), listOf(1, 5, 8, 12), listOf(4, 7, 10, 13), listOf(-2, 1, 5, 8))
        ScaleMode.KURDI -> listOf(listOf(0, 3, 7, 10), listOf(1, 5, 8, 12), listOf(3, 7, 10, 13), listOf(-2, 1, 5, 8))
        ScaleMode.PENTATONIC -> listOf(listOf(0, 3, 7, 10), listOf(-2, 3, 5, 10), listOf(3, 7, 10, 14), listOf(-5, 0, 3, 7))
    }

    private fun melodyNotesFor(mode: ScaleMode): List<Int> = when (mode) {
        ScaleMode.MINOR -> listOf(12, 14, 15, 17, 19, 20, 22, 24)
        ScaleMode.MAJOR -> listOf(12, 14, 16, 17, 19, 21, 23, 24)
        ScaleMode.HICAZ -> listOf(12, 13, 16, 17, 19, 20, 22, 24)
        ScaleMode.KURDI -> listOf(12, 13, 15, 17, 19, 20, 22, 24)
        ScaleMode.PENTATONIC -> listOf(12, 15, 17, 19, 22, 24, 27, 29)
    }

    fun generateScaleNoteBuffer(rootHz: Float, padIndex: Int, scaleMode: ScaleMode = ScaleMode.MINOR): FloatArray {
        val isChord = padIndex in 0..3
        val totalSamples = (SAMPLE_RATE * (if (isChord) 0.72f else 0.44f)).toInt()
        val out = FloatArray(totalSamples)
        val semitones = if (isChord) chordsFor(scaleMode)[padIndex] else listOf(melodyNotesFor(scaleMode)[(padIndex - 4).coerceIn(0, 7)])
        val freqs = semitones.map { st -> rootHz * 2.0.pow(st / 12.0).toFloat() }
        val phases = DoubleArray(freqs.size)
        var lp = 0f
        val isMakam = scaleMode == ScaleMode.HICAZ || scaleMode == ScaleMode.KURDI
        for (i in 0 until totalSamples) {
            val t = i.toFloat() / SAMPLE_RATE; val progress = i.toFloat() / totalSamples
            val attack = (t / (if (isChord) 0.025f else 0.006f)).coerceAtMost(1f)
            val decay = exp((if (isChord) -2.4f else -4.6f) * progress)
            var sum = 0f
            for (k in freqs.indices) {
                phases[k] += 2.0 * PI * freqs[k] / SAMPLE_RATE
                val harmonic = if (isMakam && !isChord) sin(phases[k] * 3.0).toFloat() * 0.14f else 0f
                sum += sin(phases[k]).toFloat() * 0.7f + sin(phases[k] * 2.0).toFloat() * 0.24f + harmonic
            }
            lp += (if (isChord) 0.24f else 0.48f) * ((sum / freqs.size) - lp)
            out[i] = (lp * attack * decay * 0.85f).coerceIn(-1f, 1f)
        }
        return out
    }

    fun generatePatchBuffer(patch: SoundPatch): FloatArray {
        val totalSamples = ((patch.decayMs / 1000f) * SAMPLE_RATE).toInt().coerceIn(800, SAMPLE_RATE * 2)
        val out = FloatArray(totalSamples)
        val rng = Random(patch.id.hashCode())
        var phase = 0.0; var phase2 = 0.0; var phase3 = 0.0
        var lpState = 0f; var svfLp = 0f; var svfBp = 0f; var f2Lp = 0f; var f2Bp = 0f

        val ksPeriod = (SAMPLE_RATE / patch.baseFreq.coerceIn(70f, 1200f)).toInt().coerceIn(20, 1000)
        val ksBuf = if (patch.synthType == SynthType.PLUCK_GUITAR || patch.synthType == SynthType.OUD_PLUCK) {
            FloatArray(ksPeriod) { (rng.nextFloat() * 2f - 1f) * 0.9f }
        } else FloatArray(0)
        var ksIdx = 0

        for (i in 0 until totalSamples) {
            val t = i.toFloat() / SAMPLE_RATE; val progress = i.toFloat() / totalSamples
            val env = exp(-4.5f * progress)
            val sample = when (patch.synthType) {
                SynthType.KICK_PUNCH, SynthType.KICK_808, SynthType.KICK_DISTORTED, SynthType.KICK_SUB_DEEP -> {
                    val drop = when (patch.synthType) {
                        SynthType.KICK_808 -> 135f * exp(-26f * t); SynthType.KICK_DISTORTED -> 190f * exp(-34f * t)
                        SynthType.KICK_SUB_DEEP -> 95f * exp(-20f * t); else -> 165f * exp(-38f * t)
                    }
                    phase += 2.0 * PI * (patch.baseFreq + drop) / SAMPLE_RATE
                    val click = if (t < 0.005f) (1f - t / 0.005f) * (if (patch.synthType == SynthType.KICK_SUB_DEEP) 0.15f else 0.4f) else 0f
                    val dec = when (patch.synthType) { SynthType.KICK_808, SynthType.KICK_SUB_DEEP -> -2.5f; SynthType.KICK_DISTORTED -> -3.1f; else -> -5.2f }
                    val drive = if (patch.synthType == SynthType.KICK_DISTORTED) 2.8f else 1.4f
                    tanh(((sin(phase).toFloat() * exp(dec * progress)) * drive + click).toDouble()).toFloat() * 0.9f
                }
                SynthType.SNARE_CRISP, SynthType.SNARE_LOFI, SynthType.SNARE_TRAP -> {
                    val fMod = if (patch.synthType == SynthType.SNARE_TRAP) patch.baseFreq * 1.35f + 120f * exp(-45f * t) else patch.baseFreq
                    phase += 2.0 * PI * fMod / SAMPLE_RATE
                    val body = sin(phase).toFloat() * exp(-14f * progress) * 0.45f
                    val raw = rng.nextFloat() * 2f - 1f
                    val alpha = when (patch.synthType) { SynthType.SNARE_LOFI -> 0.22f; SynthType.SNARE_TRAP -> 0.85f; else -> 0.68f }
                    lpState += alpha * (raw - lpState)
                    (body + lpState * exp((if (patch.synthType == SynthType.SNARE_TRAP) -8.5f else -6.2f) * progress) * 0.78f) * 0.85f
                }
                SynthType.RIMSHOT -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 3.4f) / SAMPLE_RATE
                    (sin(phase).toFloat() * 0.6f + sin(phase2).toFloat() * 0.45f) * exp(-22f * progress) * 0.85f
                }
                SynthType.HIHAT_CLOSED, SynthType.HIHAT_OPEN -> {
                    val raw = rng.nextFloat() * 2f - 1f
                    val metallic = sin(2.0 * PI * patch.baseFreq * 0.45 * t).toFloat() * 0.25f + sin(2.0 * PI * patch.baseFreq * 0.75 * t).toFloat() * 0.2f
                    val hp = raw - lpState; lpState += 0.6f * (raw - lpState)
                    (hp * 0.65f + metallic) * exp((if (patch.synthType == SynthType.HIHAT_OPEN) -3.5f else -9.0f) * progress) * 0.6f
                }
                SynthType.SHAKER -> { val raw = rng.nextFloat() * 2f - 1f; val hp = raw - lpState; lpState += 0.45f * (raw - lpState); hp * sin(PI * progress).toFloat() * exp(-2.5f * progress) * 0.65f }
                SynthType.CLAP -> {
                    val burst = when { t < 0.012f -> 1f; t < 0.024f -> 0.85f; t < 0.036f -> 0.95f; else -> exp(-8f * (progress - 0.15f).coerceAtLeast(0f)) }
                    val raw = rng.nextFloat() * 2f - 1f; lpState += 0.45f * (raw - lpState); (raw - lpState * 0.4f) * burst * 0.7f
                }
                SynthType.TOM_PERC, SynthType.DARBUKA_DUM, SynthType.DARBUKA_TEK -> {
                    val drop = when (patch.synthType) { SynthType.DARBUKA_DUM -> 120f * exp(-24f * t); SynthType.DARBUKA_TEK -> 240f * exp(-42f * t); else -> 95f * exp(-20f * t) }
                    phase += 2.0 * PI * (patch.baseFreq + drop) / SAMPLE_RATE
                    val slap = if (patch.synthType == SynthType.DARBUKA_TEK) (rng.nextFloat() * 2f - 1f) * exp(-26f * progress) * 0.35f else 0f
                    tanh(((sin(phase).toFloat() + 0.25f * sin(phase * 1.58).toFloat()) * exp(-5.5f * progress) + slap).toDouble()).toFloat() * 0.85f
                }
                SynthType.COWBELL_808 -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 1.48) / SAMPLE_RATE
                    val sq = ((if (sin(phase) >= 0.0) 0.5f else -0.5f) + (if (sin(phase2) >= 0.0) 0.5f else -0.5f)) * 0.65f
                    lpState += 0.35f * (sq - lpState); tanh((lpState * exp(-7.2f * progress) * 1.5f).toDouble()).toFloat() * 0.82f
                }
                SynthType.COWBELL_DRIFT -> {
                    val glide = 1f + 0.24f * exp(-18f * t)
                    phase += 2.0 * PI * patch.baseFreq * glide / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 1.5 * glide) / SAMPLE_RATE
                    tanh((((if (sin(phase) >= 0.0) 0.6f else -0.6f) + sin(phase2).toFloat() * 0.45f) * exp(-5.8f * progress) * 1.6f).toDouble()).toFloat() * 0.8f
                }
                SynthType.BELL_FM_DARK -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE
                    val mod = sin(phase * 2.41).toFloat() * exp(-8f * progress) * 2.2f
                    (sin(phase + mod).toFloat() * 0.7f + sin(phase * 0.5).toFloat() * 0.35f) * exp(-4.2f * progress) * 0.82f
                }
                SynthType.BELL_CHORUS -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 1.009) / SAMPLE_RATE; phase3 += 2.0 * PI * (patch.baseFreq * 1.5) / SAMPLE_RATE
                    val mix = (sin(phase).toFloat() + sin(phase2).toFloat() + sin(phase3).toFloat() * 0.45f) / 2.2f
                    lpState += 0.4f * (mix - lpState); lpState * exp(-3.2f * progress) * 0.82f
                }
                SynthType.BELL_METALLIC_ARP -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE
                    val ping = sin(phase * 3.5).toFloat() * exp(-16f * progress) * 0.45f
                    sin(phase + ping).toFloat() * (t / 0.003f).coerceAtMost(1f) * exp(-6.0f * progress) * 0.8f
                }
                SynthType.BASS_SUB, SynthType.BASS_REESE, SynthType.BASS_PLUCK, SynthType.BASS_FM_GROWLER -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 1.008) / SAMPLE_RATE
                    val raw = when (patch.synthType) {
                        SynthType.BASS_SUB -> sin(phase).toFloat() + 0.22f * sin(phase * 2.0).toFloat()
                        SynthType.BASS_PLUCK -> sin(phase).toFloat() * 0.65f + (if (sin(phase * 2.0) >= 0.0) 0.3f else -0.3f) * exp(-11f * progress)
                        SynthType.BASS_FM_GROWLER -> tanh((sin(phase + sin(phase * 3.0).toFloat() * 2.4f * (1f - progress * 0.4f)) * 1.8).toFloat().toDouble()).toFloat()
                        else -> ((((phase / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f) + (((phase2 / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f)) * 0.5f
                    }
                    lpState += (0.14f + patch.tone * 0.24f) * (raw - lpState)
                    lpState * (t / 0.006f).coerceAtMost(1f) * exp((if (patch.synthType == SynthType.BASS_PLUCK) -7.5f else -4.2f) * progress) * 0.86f
                }
                SynthType.BASS_ACID -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE
                    val cutoff = 120f + exp(-5.5f * progress) * (1700f + patch.tone * 1400f)
                    val f = (2f * sin(PI * cutoff / SAMPLE_RATE).toFloat()).coerceIn(0.01f, 0.7f)
                    val osc = ((phase / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f
                    val hp = osc - svfLp - 0.35f * svfBp
                    svfBp = (svfBp + f * hp).coerceIn(-2f, 2f); svfLp = (svfLp + f * svfBp).coerceIn(-2f, 2f)
                    tanh((svfLp * 1.35f).toDouble()).toFloat() * (t / 0.005f).coerceAtMost(1f) * env * 0.85f
                }
                SynthType.SYNTH_SAW, SynthType.SYNTH_WARM -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 1.5) / SAMPLE_RATE
                    val osc1 = if (patch.synthType == SynthType.SYNTH_SAW) ((phase / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f else sin(phase).toFloat() * 0.7f
                    lpState += (0.15f + patch.tone * 0.35f) * ((osc1 + sin(phase2).toFloat() * 0.35f) - lpState)
                    lpState * (t / 0.02f).coerceAtMost(1f) * exp(-2.6f * progress) * 0.65f
                }
                SynthType.SYNTH_SUPERSAW, SynthType.STRINGS_ENSEMBLE -> {
                    val isStr = patch.synthType == SynthType.STRINGS_ENSEMBLE
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 1.007) / SAMPLE_RATE; phase3 += 2.0 * PI * (patch.baseFreq * 0.993) / SAMPLE_RATE
                    val s = (((phase / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f) + (((phase2 / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f) + (((phase3 / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f)
                    lpState += (if (isStr) 0.14f else 0.34f) * (s / 3f - lpState)
                    lpState * (t / (if (isStr) 0.09f else 0.015f)).coerceAtMost(1f) * exp(-2.1f * progress) * 0.72f
                }
                SynthType.EP_RHODES -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE
                    val tine = sin(phase * 4.0).toFloat() * exp(-18f * progress) * 0.25f
                    val warm = sin(phase).toFloat() * 0.75f + sin(phase * 2.0).toFloat() * 0.15f
                    tanh(((warm + tine) * (t / 0.008f).coerceAtMost(1f) * exp(-2.4f * progress)).toDouble()).toFloat() * 0.8f
                }
                SynthType.BRASS_CINEMATIC -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 0.5) / SAMPLE_RATE
                    val saw = (((phase / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f) * 0.65f + sin(phase2).toFloat() * 0.45f
                    lpState += (0.08f + (t / 0.12f).coerceAtMost(1f) * 0.38f) * (saw - lpState)
                    lpState * (t / 0.05f).coerceAtMost(1f) * exp(-1.9f * progress) * 0.8f
                }
                SynthType.CHOIR_PAD -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 1.004) / SAMPLE_RATE
                    val saw = ((((phase / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f) + (((phase2 / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f)) * 0.5f
                    val f1 = (2f * sin(PI * 720.0 / SAMPLE_RATE).toFloat()).coerceIn(0.02f, 0.5f)
                    val f2 = (2f * sin(PI * 1240.0 / SAMPLE_RATE).toFloat()).coerceIn(0.02f, 0.5f)
                    svfBp = (svfBp + f1 * (saw - svfLp - 0.35f * svfBp)).coerceIn(-2f, 2f); svfLp = (svfLp + f1 * svfBp).coerceIn(-2f, 2f)
                    f2Bp = (f2Bp + f2 * (saw - f2Lp - 0.4f * f2Bp)).coerceIn(-2f, 2f); f2Lp = (f2Lp + f2 * f2Bp).coerceIn(-2f, 2f)
                    ((svfBp * 0.7f + f2Bp * 0.5f) * (t / 0.1f).coerceAtMost(1f) * sin(PI * progress).toFloat()).coerceIn(-1f, 1f) * 0.85f
                }
                SynthType.PLUCK_BELL, SynthType.ARP_CHIP, SynthType.MARIMBA_FM -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE
                    val c = when (patch.synthType) {
                        SynthType.ARP_CHIP -> if (sin(phase) >= 0.0) 0.7f else -0.7f
                        SynthType.MARIMBA_FM -> sin(phase + sin(phase * 4.0).toFloat() * exp(-12f * progress) * 1.2f).toFloat()
                        else -> sin(phase + sin(phase * 2.0).toFloat() * (1f - progress) * 1.5f).toFloat()
                    }
                    c * (t / 0.004f).coerceAtMost(1f) * exp(-5.2f * progress) * 0.7f
                }
                SynthType.PLUCK_GUITAR, SynthType.OUD_PLUCK -> {
                    val nextIdx = (ksIdx + 1) % ksPeriod
                    val avg = 0.5f * (ksBuf[ksIdx] + ksBuf[nextIdx]) * (if (patch.synthType == SynthType.OUD_PLUCK) 0.992f else 0.995f)
                    ksBuf[ksIdx] = avg; ksIdx = nextIdx; avg * exp(-1.5f * progress) * 0.9f
                }
                SynthType.FX_RISER -> { phase += 2.0 * PI * (180f + progress * 1400f) / SAMPLE_RATE; (sin(phase).toFloat() * 0.4f + (rng.nextFloat() * 2f - 1f) * 0.25f) * progress * (1f - progress * 0.2f) }
                SynthType.FX_VINYL -> ((if (rng.nextFloat() > 0.996f) (rng.nextFloat() * 2f - 1f) * 0.7f else 0f) + (rng.nextFloat() * 2f - 1f) * 0.08f) * (1f - progress * 0.5f)
                SynthType.FX_CINEMATIC -> { phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 0.5) / SAMPLE_RATE; (sin(phase).toFloat() * 0.5f + sin(phase2).toFloat() * 0.5f) * sin(PI * progress).toFloat() * 0.75f }
            }
            out[i] = sample.coerceIn(-1f, 1f)
        }
        return out
    }
}
