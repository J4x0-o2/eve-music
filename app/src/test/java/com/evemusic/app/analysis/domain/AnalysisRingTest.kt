package com.evemusic.app.analysis.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnalysisRingTest {

    @Test
    fun `a pending song shows an empty ring`() {
        assertEquals(0f, libraryRingProgress(AnalysisStatus.Pending))
    }

    @Test
    fun `an analyzing song fills the ring with its progress`() {
        assertEquals(0.42f, libraryRingProgress(AnalysisStatus.Analyzing(0.42f)))
    }

    @Test
    fun `a ready song shows no ring in the library`() {
        assertNull(libraryRingProgress(AnalysisStatus.Ready))
    }

    @Test
    fun `a failed or unknown song shows no ring`() {
        assertNull(libraryRingProgress(AnalysisStatus.Failed))
        assertNull(libraryRingProgress(null))
    }
}
