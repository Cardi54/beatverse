package com.beatverse.app.audio

import com.beatverse.app.domain.model.SoundPatch
import com.beatverse.app.domain.model.SynthType
import kotlin.math.*
import kotlin.random.Random

object SoundSynthesizer {
    const val SAMPLE_RATE = 44100
    val scalePadLabels = listOf("i7 Akor", "VI7 Akor", "III7 Akor", "v7 Akor", "Kök", "2'li", "3'lü", "4'lü", "5'li", "6'lı", "7'li", "Oktav")
    private val chordIntervals = listOf(listOf(0, 3, 7, 10), listOf(-4, 0, 3, 7), listOf(3, 7, 10, 14), listOf(-5, -2, 2, 5))
    private val melodySemitones = listOf(12, 14, 15, 17, 19, 20, 22, 24)

    fun generateScaleNoteBuffer(rootHz: Float, padIndex: Int): FloatArray {
        val isChord = padIndex in 0..3
        val totalSamples = (SAMPLE_RATE * (if (isChord) 0.72f else 0.42f)).toInt()
        val out = FloatArray(totalSamples)
        val semitones = if (isChord) chordIntervals[padIndex] else listOf(melodySemitones[(padIndex - 4).coerceIn(0, 7)])
        val freqs = semitones.map { st -> rootHz * 2.0.pow(st / 12.0).toFloat() }
        val phases = DoubleArray(freqs.size)
        var lp = 0f
        for (i in 0 until totalSamples) {
            val t = i.toFloat() / SAMPLE_RATE
            val progress = i.toFloat() / totalSamples
            val attack = (t / (if (isChord) 0.025f else 0.006f)).coerceAtMost(1f)
            val decay = exp((if (isChord) -2.4f else -4.8f) * progress)
            var sum = 0f
            for (k in freqs.indices) {
                phases[k] += 2.0 * PI * freqs[k] / SAMPLE_RATE
                sum += sin(phases[k]).toFloat() * 0.7f + sin(phases[k] * 2.0).toFloat() * 0.25f
            }
            lp += (if (isChord) 0.22f else 0.45f) * ((sum / freqs.size) - lp)
            out[i] = (lp * attack * decay * 0.85f).coerceIn(-1f, 1f)
        }
        return out
    }

    fun generatePatchBuffer(patch: SoundPatch): FloatArray {
        val totalSamples = ((patch.decayMs / 1000f) * SAMPLE_RATE).toInt().coerceIn(800, SAMPLE_RATE * 2)
        val out = FloatArray(totalSamples)
        val rng = Random(patch.id.hashCode())
        var phase = 0.0; var phase2 = 0.0; var lpState = 0f
        for (i in 0 until totalSamples) {
            val t = i.toFloat() / SAMPLE_RATE
            val progress = i.toFloat() / totalSamples
            val env = exp(-4.5f * progress)
            val sample = when (patch.synthType) {
                SynthType.KICK_PUNCH, SynthType.KICK_808 -> {
                    val is808 = patch.synthType == SynthType.KICK_808
                    val instFreq = patch.baseFreq + (if (is808) 140f * exp(-28f * t) else 160f * exp(-38f * t))
                    phase += 2.0 * PI * instFreq / SAMPLE_RATE
                    val click = if (t < 0.005f) (1f - t / 0.005f) * 0.35f else 0f
                    val body = sin(phase).toFloat() * exp((if (is808) -2.8f else -5.2f) * progress)
                    tanh((body * 1.4f + click).toDouble()).toFloat() * 0.9f
                }
                SynthType.SNARE_CRISP, SynthType.SNARE_LOFI -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE
                    val body = sin(phase).toFloat() * exp(-14f * progress) * 0.45f
                    val raw = rng.nextFloat() * 2f - 1f
                    lpState += (if (patch.synthType == SynthType.SNARE_LOFI) 0.25f else 0.7f) * (raw - lpState)
                    (body + lpState * exp(-6.5f * progress) * 0.75f) * 0.85f
                }
                SynthType.HIHAT_CLOSED, SynthType.HIHAT_OPEN -> {
                    val raw = rng.nextFloat() * 2f - 1f
                    val metallic = sin(2.0 * PI * 3200.0 * t).toFloat() * 0.25f + sin(2.0 * PI * 5400.0 * t).toFloat() * 0.2f
                    val hp = raw - lpState; lpState += 0.6f * (raw - lpState)
                    (hp * 0.65f + metallic) * exp((if (patch.synthType == SynthType.HIHAT_OPEN) -3.5f else -9.0f) * progress) * 0.6f
                }
                SynthType.CLAP -> {
                    val burst = when { t < 0.012f -> 1f; t < 0.024f -> 0.85f; t < 0.036f -> 0.95f; else -> exp(-8f * (progress - 0.15f).coerceAtLeast(0f)) }
                    val raw = rng.nextFloat() * 2f - 1f; lpState += 0.45f * (raw - lpState)
                    (raw - lpState * 0.4f) * burst * 0.7f
                }
                SynthType.BASS_SUB, SynthType.BASS_REESE -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE
                    phase2 += 2.0 * PI * (patch.baseFreq * 1.008f) / SAMPLE_RATE
                    val raw = if (patch.synthType == SynthType.BASS_SUB) sin(phase).toFloat() + 0.22f * sin(phase * 2.0).toFloat()
                    else ((((phase / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f) + (((phase2 / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f)) * 0.5f
                    lpState += (0.12f + patch.tone * 0.2f) * (raw - lpState)
                    lpState * (t / 0.008f).coerceAtMost(1f) * env * 0.85f
                }
                SynthType.SYNTH_SAW, SynthType.SYNTH_WARM -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 1.5f) / SAMPLE_RATE
                    val osc1 = if (patch.synthType == SynthType.SYNTH_SAW) ((phase / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f else sin(phase).toFloat() * 0.7f
                    lpState += (0.15f + patch.tone * 0.35f) * ((osc1 + sin(phase2).toFloat() * 0.35f) - lpState)
                    lpState * (t / 0.02f).coerceAtMost(1f) * exp(-2.6f * progress) * 0.65f
                }
                SynthType.PLUCK_BELL, SynthType.ARP_CHIP -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE
                    val c = if (patch.synthType == SynthType.ARP_CHIP) (if (sin(phase) >= 0.0) 0.7f else -0.7f) else sin(phase + sin(phase * 2.0).toFloat() * (1f - progress) * 1.5f).toFloat()
                    c * (t / 0.004f).coerceAtMost(1f) * exp(-5.5f * progress) * 0.65f
                }
                SynthType.FX_RISER -> {
                    phase += 2.0 * PI * (180f + progress * 1400f) / SAMPLE_RATE
                    (sin(phase).toFloat() * 0.4f + (rng.nextFloat() * 2f - 1f) * 0.25f) * progress * (1f - progress * 0.2f)
                }
                SynthType.FX_VINYL -> ((if (rng.nextFloat() > 0.996f) (rng.nextFloat() * 2f - 1f) * 0.7f else 0f) + (rng.nextFloat() * 2f - 1f) * 0.08f) * (1f - progress * 0.5f)
                SynthType.FX_CINEMATIC -> {
                    phase += 2.0 * PI * patch.baseFreq / SAMPLE_RATE; phase2 += 2.0 * PI * (patch.baseFreq * 0.5f) / SAMPLE_RATE
                    (sin(phase).toFloat() * 0.5f + sin(phase2).toFloat() * 0.5f) * sin(PI * progress).toFloat() * 0.75f
                }
            }
            out[i] = sample.coerceIn(-1f, 1f)
        }
        return out
    }
}
