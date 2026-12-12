package com.example.de_czlearn.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

data class NoteSpec(
    val freqHz: Double,
    val startMs: Int,
    val durationMs: Int,
    val amplitude: Double = 0.55,
    val warmth: Double = 0.22
)

object SoundSynthesizer {

    const val SAMPLE_RATE: Int = 44_100

    fun synthesizeSequence(notes: List<NoteSpec>): ShortArray {
        if (notes.isEmpty()) return ShortArray(0)
        val totalMs = notes.maxOf { it.startMs + it.durationMs }
        val totalSamples = ((totalMs.toDouble() * SAMPLE_RATE) / 1000.0).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        val attackSamples = (0.006 * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val releaseSamples = (0.010 * SAMPLE_RATE).roundToInt().coerceAtLeast(1)

        for (note in notes) {
            val startIdx = ((note.startMs.toDouble() * SAMPLE_RATE) / 1000.0).roundToInt().coerceAtLeast(0)
            val lenSamples = ((note.durationMs.toDouble() * SAMPLE_RATE) / 1000.0).roundToInt().coerceAtLeast(1)
            val endIdx = (startIdx + lenSamples).coerceAtMost(totalSamples)

            for (i in startIdx until endIdx) {
                val localIdx = i - startIdx
                val t = localIdx.toDouble() / SAMPLE_RATE
                val normPos = localIdx.toDouble() / lenSamples

                val attackEnv = if (localIdx < attackSamples) {
                    localIdx.toDouble() / attackSamples
                } else {
                    1.0
                }
                val decayEnv = exp(-3.4 * normPos)
                val tailLeft = lenSamples - 1 - localIdx
                val releaseEnv = if (tailLeft < releaseSamples) {
                    tailLeft.toDouble() / releaseSamples
                } else {
                    1.0
                }
                val env = attackEnv * decayEnv * releaseEnv

                val omega = 2.0 * PI * note.freqHz * t
                val wave = sin(omega) +
                    note.warmth * sin(2.0 * omega) +
                    (note.warmth * 0.35) * sin(3.0 * omega)

                mix[i] += wave * note.amplitude * env
            }
        }

        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val clamped = mix[i].coerceIn(-0.95, 0.95)
            out[i] = (clamped * Short.MAX_VALUE).roundToInt().toShort()
        }
        return out
    }

    /** Bright rising major-fifth chime (C5 -> G5), ~295 ms. */
    fun correctPcm(): ShortArray = synthesizeSequence(
        listOf(
            NoteSpec(freqHz = 523.25, startMs = 0, durationMs = 135, amplitude = 0.45, warmth = 0.22),
            NoteSpec(freqHz = 783.99, startMs = 95, durationMs = 200, amplitude = 0.50, warmth = 0.20)
        )
    )

    /** Soft warm chime (D5 -> F5) for minor diacritic/typo warning, ~260 ms. */
    fun almostCorrectPcm(): ShortArray = synthesizeSequence(
        listOf(
            NoteSpec(freqHz = 587.33, startMs = 0, durationMs = 120, amplitude = 0.38, warmth = 0.18),
            NoteSpec(freqHz = 698.46, startMs = 90, durationMs = 170, amplitude = 0.40, warmth = 0.16)
        )
    )

    /** Gentle low descending double thud (E3 -> C3), ~290 ms. */
    fun wrongPcm(): ShortArray = synthesizeSequence(
        listOf(
            NoteSpec(freqHz = 164.81, startMs = 0, durationMs = 130, amplitude = 0.52, warmth = 0.28),
            NoteSpec(freqHz = 130.81, startMs = 110, durationMs = 180, amplitude = 0.55, warmth = 0.28)
        )
    )

    /** Cheerful rising completion fanfare (C5 -> E5 -> G5 -> C6), ~540 ms. */
    fun completePcm(): ShortArray = synthesizeSequence(
        listOf(
            NoteSpec(freqHz = 523.25, startMs = 0, durationMs = 130, amplitude = 0.40, warmth = 0.20),
            NoteSpec(freqHz = 659.25, startMs = 95, durationMs = 130, amplitude = 0.42, warmth = 0.20),
            NoteSpec(freqHz = 783.99, startMs = 190, durationMs = 140, amplitude = 0.44, warmth = 0.20),
            NoteSpec(freqHz = 1046.50, startMs = 290, durationMs = 250, amplitude = 0.48, warmth = 0.18)
        )
    )
}
