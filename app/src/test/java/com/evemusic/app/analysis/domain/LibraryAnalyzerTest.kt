package com.evemusic.app.analysis.domain

import com.evemusic.app.library.domain.Song
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryAnalyzerTest {

    private val a = song(1)
    private val b = song(2)
    private val c = song(3)

    /** Each analysis takes 4 s of virtual time and reports progress every second. */
    private class FakeStore(val analyzed: MutableSet<Long> = mutableSetOf(), val failing: Set<Long> = emptySet()) : EnergyMapStore {
        val started = mutableListOf<Long>()
        override fun isAnalyzed(song: Song) = song.id in analyzed
        override suspend fun analyze(song: Song, onProgress: (Float) -> Unit): EnergyMap {
            started += song.id
            repeat(4) {
                delay(1_000)
                if (song.id in failing) error("cannot decode")
                onProgress((it + 1) / 4f)
            }
            analyzed += song.id
            return EnergyMap(50, FloatArray(4))
        }
        override suspend fun load(song: Song): EnergyMap? = if (song.id in analyzed) EnergyMap(50, FloatArray(4)) else null
    }

    private fun TestScope.analyzer(store: EnergyMapStore) = LibraryAnalyzer(store, backgroundScope)

    /** Background work is not covered by advanceUntilIdle, so run the virtual clock well past every analysis. */
    private fun TestScope.finishAll() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    @Test
    fun `next song prefers the playing song, then library order`() {
        val statuses = mapOf(a.id to AnalysisStatus.Ready, b.id to AnalysisStatus.Pending, c.id to AnalysisStatus.Pending)
        assertEquals(b, nextToAnalyze(listOf(a, b, c), statuses, priority = null))
        assertEquals(c, nextToAnalyze(listOf(a, b, c), statuses, priority = c))
        assertEquals(b, nextToAnalyze(listOf(a, b, c), statuses, priority = a))
    }

    @Test
    fun `nothing is next when every song is ready or failed`() {
        val statuses = mapOf(a.id to AnalysisStatus.Ready, b.id to AnalysisStatus.Failed)
        assertNull(nextToAnalyze(listOf(a, b), statuses, priority = null))
    }

    @Test
    fun `songs analyzed before start out ready and are not analyzed again`() = runTest {
        val store = FakeStore(analyzed = mutableSetOf(a.id))
        val analyzer = analyzer(store)
        analyzer.submitLibrary(listOf(a, b))
        finishAll()
        assertEquals(AnalysisStatus.Ready, analyzer.statuses.value[a.id])
        assertEquals(listOf(b.id), store.started)
    }

    @Test
    fun `the library is analyzed one song at a time in order, reporting progress`() = runTest {
        val store = FakeStore()
        val analyzer = analyzer(store)
        analyzer.submitLibrary(listOf(a, b))
        runCurrent()
        advanceTimeBy(2_500)
        assertEquals(AnalysisStatus.Analyzing(0.5f), analyzer.statuses.value[a.id])
        assertEquals(AnalysisStatus.Pending, analyzer.statuses.value[b.id])
        finishAll()
        assertEquals(AnalysisStatus.Ready, analyzer.statuses.value[a.id])
        assertEquals(AnalysisStatus.Ready, analyzer.statuses.value[b.id])
        assertEquals(listOf(a.id, b.id), store.started)
    }

    @Test
    fun `playing a pending song pauses the background analysis and analyzes it first`() = runTest {
        val store = FakeStore()
        val analyzer = analyzer(store)
        analyzer.submitLibrary(listOf(a, b, c))
        runCurrent()
        advanceTimeBy(1_500)
        analyzer.prioritize(c)
        runCurrent()
        assertEquals(AnalysisStatus.Pending, analyzer.statuses.value[a.id])
        advanceTimeBy(4_500)
        assertEquals(AnalysisStatus.Ready, analyzer.statuses.value[c.id])
        finishAll()
        assertEquals(listOf(a.id, c.id, a.id, b.id), store.started)
        assertTrue(analyzer.statuses.value.values.all { it == AnalysisStatus.Ready })
    }

    @Test
    fun `a song that fails is marked failed and the queue moves on`() = runTest {
        val store = FakeStore(failing = setOf(a.id))
        val analyzer = analyzer(store)
        analyzer.submitLibrary(listOf(a, b))
        finishAll()
        assertEquals(AnalysisStatus.Failed, analyzer.statuses.value[a.id])
        assertEquals(AnalysisStatus.Ready, analyzer.statuses.value[b.id])
    }

    @Test
    fun `a playing song missing from the library is still analyzed`() = runTest {
        val analyzer = analyzer(FakeStore())
        analyzer.prioritize(c)
        finishAll()
        assertEquals(AnalysisStatus.Ready, analyzer.statuses.value[c.id])
    }

    private fun song(id: Long) = Song(id, "Song $id", "Artist", 60_000, "content://media/$id", id)
}
