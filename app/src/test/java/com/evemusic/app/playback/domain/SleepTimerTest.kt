package com.evemusic.app.playback.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SleepTimerTest {

    private var stops = 0
    private fun TestScope.timer() = SleepTimer(scope = backgroundScope, now = { testScheduler.currentTime }, onExpire = { stops++ })

    @Test
    fun `minutes run from 5 to 250 in steps of 5`() {
        assertEquals(5, SleepTimer.clampMinutes(0))
        assertEquals(5, SleepTimer.clampMinutes(3))
        assertEquals(45, SleepTimer.clampMinutes(44))
        assertEquals(250, SleepTimer.clampMinutes(400))
    }

    @Test
    fun `playback stops when the set time runs out, not before`() = runTest {
        val t = timer()
        t.start(5)
        advanceTimeBy(5 * 60_000L - 1)
        runCurrent()
        assertEquals(0, stops)
        advanceTimeBy(2)
        runCurrent()
        assertEquals(1, stops)
        assertNull(t.endsAtMs.value)
    }

    @Test
    fun `the time left counts down from the chosen minutes`() = runTest {
        val t = timer()
        t.start(30)
        advanceTimeBy(10 * 60_000L)
        assertEquals(20 * 60_000L, t.remainingMs())
    }

    @Test
    fun `a cancelled timer never stops playback`() = runTest {
        val t = timer()
        t.start(5)
        t.cancel()
        advanceTimeBy(10 * 60_000L)
        runCurrent()
        assertEquals(0, stops)
        assertNull(t.endsAtMs.value)
    }

    @Test
    fun `starting again replaces the previous timer`() = runTest {
        val t = timer()
        t.start(5)
        t.start(60)
        advanceTimeBy(30 * 60_000L)
        runCurrent()
        assertEquals(0, stops)
        advanceTimeBy(30 * 60_000L + 1)
        runCurrent()
        assertEquals(1, stops)
    }

    @Test
    fun `out of range minutes are clamped when starting`() = runTest {
        val t = timer()
        t.start(1_000)
        assertEquals(250 * 60_000L, t.remainingMs())
    }
}
