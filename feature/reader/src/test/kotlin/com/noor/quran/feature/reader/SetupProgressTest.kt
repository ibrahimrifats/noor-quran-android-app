package com.noor.quran.feature.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Port of iOS `SetupProgressTests` (the same cases as the web's setup-progress tests). */
class SetupProgressTest {
    @Test
    fun introFillsTwentyPercentInThreeSeconds() {
        assertEquals(0, SetupProgress.displayedPercent(0.0, 0.0, 0.0))
        assertEquals(10, SetupProgress.displayedPercent(0.0, 1.5, 1.5))
        assertEquals(20, SetupProgress.displayedPercent(0.0, 3.0, 0.0))
    }

    @Test
    fun downloadFillsTheOtherEightyPercent() {
        assertEquals(60, SetupProgress.displayedPercent(50.0, 10.0, 0.0))
    }

    @Test
    fun creepIsCappedAndOnlyAfterTheIntro() {
        assertEquals(13, SetupProgress.displayedPercent(0.0, 2.0, 2.0))
        assertEquals(25, SetupProgress.displayedPercent(0.0, 100.0, 100.0))
    }

    @Test
    fun waitsAtTheCeilingUntilTheRealEnd() {
        assertEquals(99, SetupProgress.displayedPercent(99.9, 60.0, 30.0))
        assertEquals(100, SetupProgress.displayedPercent(100.0, 0.0, 0.0))
    }

    @Test
    fun trackerNeverMovesBackwards() {
        val tracker = SetupProgressTracker()
        val start = 1_000_000L
        val high = tracker.percent(0.5, start + 10_000)
        val after = tracker.percent(0.1, start + 10_200)
        assertTrue(after >= high)
    }
}
