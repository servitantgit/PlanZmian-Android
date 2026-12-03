package com.grafik.update

import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun newerPatchVersionIsDetected() {
        assertEquals(1, UpdateChecker.compareVersions("1.0.1", "1.0"))
    }

    @Test
    fun olderVersionIsNotNewer() {
        assertEquals(-1, UpdateChecker.compareVersions("1.0", "1.0.1"))
    }

    @Test
    fun trailingZeroSegmentsAreEquivalent() {
        assertEquals(0, UpdateChecker.compareVersions("1.0.0", "1.0"))
    }

    @Test
    fun majorAndMinorVersionsAreComparedNumerically() {
        assertEquals(1, UpdateChecker.compareVersions("1.10", "1.9"))
    }
}
