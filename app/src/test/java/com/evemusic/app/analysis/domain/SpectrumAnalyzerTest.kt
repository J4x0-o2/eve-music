package com.evemusic.app.analysis.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class SpectrumAnalyzerTest {

    private val sampleRate = 44_100

    private fun analyzerFed(seconds: Float, sample: (Int) -> Float): SpectrumAnalyzer {
        val analyzer = SpectrumAnalyzer(bandCount = 24)
        analyzer.configure(sampleRate)
        repeat((seconds * sampleRate).toInt()) { analyzer.push(sample(it)) }
        return analyzer
    }

    private fun sine(hz: Float, amplitude: Float = 0.5f): (Int) -> Float =
        { i -> amplitude * sin(2.0 * PI * hz * i / sampleRate).toFloat() }

    private fun FloatArray.brightest() = indices.maxBy { this[it] }

    @Test
    fun `a bass tone lights the low bands`() {
        val bands = analyzerFed(1f, sine(80f)).bands
        assertTrue(bands.joinToString(), bands.brightest() < bands.size / 4)
    }

    @Test
    fun `a high tone lights the high bands`() {
        val bands = analyzerFed(1f, sine(6_000f)).bands
        assertTrue(bands.joinToString(), bands.brightest() >= bands.size * 3 / 4)
    }

    @Test
    fun `silence leaves every band dark`() {
        val bands = analyzerFed(1f) { 0f }.bands
        bands.forEach { assertEquals(0f, it, 0.001f) }
    }

    @Test
    fun `levels stay between 0 and 1`() {
        val bands = analyzerFed(1f) { i -> sine(80f, 1f)(i) * 0.5f + sine(3_000f, 1f)(i) * 0.5f }.bands
        bands.forEach { assertTrue("$it", it in 0f..1f) }
    }

    @Test
    fun `reset darkens the bands`() {
        val analyzer = analyzerFed(0.5f, sine(80f))
        analyzer.reset()
        analyzer.bands.forEach { assertEquals(0f, it, 0f) }
    }
}
