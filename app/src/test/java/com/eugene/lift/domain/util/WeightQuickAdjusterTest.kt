package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightQuickAdjusterTest {

    @Test
    fun `stepFor returns 2_5 for KG and 5_0 for LBS`() {
        assertEquals(2.5, WeightQuickAdjuster.stepFor(WeightUnit.KG), 0.001)
        assertEquals(5.0, WeightQuickAdjuster.stepFor(WeightUnit.LBS), 0.001)
    }

    @Test
    fun `adjust increments and decrements cleanly in KG and LBS`() {
        assertEquals(82.5, WeightQuickAdjuster.adjust(80.0, +1, WeightUnit.KG), 0.001)
        assertEquals(77.5, WeightQuickAdjuster.adjust(80.0, -1, WeightUnit.KG), 0.001)
        assertEquals(25.0, WeightQuickAdjuster.adjust(22.5, +1, WeightUnit.KG), 0.001)
        assertEquals(140.0, WeightQuickAdjuster.adjust(135.0, +1, WeightUnit.LBS), 0.001)
        assertEquals(130.0, WeightQuickAdjuster.adjust(135.0, -1, WeightUnit.LBS), 0.001)
    }

    @Test
    fun `adjust clamps cleanly at zero and never returns negative weight`() {
        assertEquals(0.0, WeightQuickAdjuster.adjust(0.0, -1, WeightUnit.KG), 0.001)
        assertEquals(0.0, WeightQuickAdjuster.adjust(1.25, -1, WeightUnit.KG), 0.001)
        assertEquals(0.0, WeightQuickAdjuster.adjust(2.5, -2, WeightUnit.LBS), 0.001)
    }
}
