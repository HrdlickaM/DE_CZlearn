package com.example.de_czlearn

import com.example.de_czlearn.audio.SoundSynthesizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SoundSynthesizerTest {

    @Test
    fun chimesAreNonEmptyNonSilentAndClickFreeAtEdges() {
        val chimes = listOf(
            SoundSynthesizer.correctPcm(),
            SoundSynthesizer.almostCorrectPcm(),
            SoundSynthesizer.wrongPcm(),
            SoundSynthesizer.completePcm()
        )
        chimes.forEach { pcm ->
            assertTrue("PCM should not be empty", pcm.size > SoundSynthesizer.SAMPLE_RATE / 5)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Peak amplitude ($peak) should be audible", peak > 3_000)
            assertTrue("Peak amplitude ($peak) should not clip", peak <= Short.MAX_VALUE)
            assertEquals("First sample should start at zero", 0, pcm.first().toInt())
            assertTrue("Last sample should fade to near zero", abs(pcm.last().toInt()) < 100)
        }
    }
}
