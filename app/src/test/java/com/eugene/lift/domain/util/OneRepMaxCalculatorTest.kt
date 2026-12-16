package com.eugene.lift.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OneRepMaxCalculatorTest {

    @Test
    fun `estimate returns zero for non-positive weights or reps`() {
        assertEquals(0.0, OneRepMaxCalculator.estimate(0.0, 8), 0.001)
        assertEquals(0.0, OneRepMaxCalculator.estimate(80.0, 0), 0.001)
        assertEquals(0.0, OneRepMaxCalculator.estimate(-40.0, 5), 0.001)
    }

    @Test
    fun `estimate returns exact rounded weight for 1RM and applies Epley for multi-rep sets`() {
        assertEquals(120.0, OneRepMaxCalculator.estimate(120.0, 1), 0.001)
        assertEquals(133.5, OneRepMaxCalculator.estimate(100.0, 10), 0.001)
        assertEquals(106.5, OneRepMaxCalculator.estimate(80.0, 10), 0.001)
    }

    @Test
    fun `trainingZones computes 100 to 70 percent weights rounded to half unit`() {
        assertTrue(OneRepMaxCalculator.trainingZones(0.0).isEmpty())

        val zones = OneRepMaxCalculator.trainingZones(100.0)
        assertEquals(7, zones.size)
        assertEquals(TrainingZone(100, 1, 100.0), zones[0])
        assertEquals(TrainingZone(95, 2, 95.0), zones[1])
        assertEquals(TrainingZone(85, 6, 85.0), zones[3])
        assertEquals(TrainingZone(70, 12, 70.0), zones[6])
    }
}
