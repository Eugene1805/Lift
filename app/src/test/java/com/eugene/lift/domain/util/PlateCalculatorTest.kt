package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateCalculatorTest {

    @Test
    fun `calculate decomposes standard KG barbell loads cleanly`() {
        val b100 = PlateCalculator.calculate(100.0, WeightUnit.KG, barWeight = 20.0)
        assertFalse(b100.isBelowBarWeight)
        assertEquals(0.0, b100.remainderPerSide, 0.001)
        assertEquals(100.0, b100.achievedTotalWeight, 0.001)
        assertEquals(
            listOf(PlateCount(25.0, 1), PlateCount(15.0, 1)),
            b100.platesPerSide
        )

        val b80 = PlateCalculator.calculate(80.0, WeightUnit.KG, barWeight = 20.0)
        assertEquals(
            listOf(PlateCount(25.0, 1), PlateCount(5.0, 1)),
            b80.platesPerSide
        )

        val b70 = PlateCalculator.calculate(70.0, WeightUnit.KG, barWeight = 20.0)
        assertEquals(listOf(PlateCount(25.0, 1)), b70.platesPerSide)
    }

    @Test
    fun `calculate decomposes standard LBS barbell load`() {
        val b225 = PlateCalculator.calculate(225.0, WeightUnit.LBS, barWeight = 45.0)
        assertFalse(b225.isBelowBarWeight)
        assertEquals(0.0, b225.remainderPerSide, 0.001)
        assertEquals(225.0, b225.achievedTotalWeight, 0.001)
        assertEquals(listOf(PlateCount(45.0, 2)), b225.platesPerSide)
    }

    @Test
    fun `calculate supports zero bar weight for plate-loaded machines`() {
        val machineLoad = PlateCalculator.calculate(80.0, WeightUnit.KG, barWeight = 0.0)
        assertEquals(
            listOf(PlateCount(25.0, 1), PlateCount(15.0, 1)),
            machineLoad.platesPerSide
        )
        assertEquals(80.0, machineLoad.achievedTotalWeight, 0.001)
    }

    @Test
    fun `calculate distinguishes exact bar weight from below bar weight`() {
        val barOnly = PlateCalculator.calculate(20.0, WeightUnit.KG, barWeight = 20.0)
        assertFalse(barOnly.isBelowBarWeight)
        assertTrue(barOnly.platesPerSide.isEmpty())
        assertEquals(20.0, barOnly.achievedTotalWeight, 0.001)

        val belowBar = PlateCalculator.calculate(10.0, WeightUnit.KG, barWeight = 20.0)
        assertTrue(belowBar.isBelowBarWeight)
        assertTrue(belowBar.platesPerSide.isEmpty())
    }

    @Test
    fun `calculate reports remainder per side when target cannot be matched exactly`() {
        val oddLoad = PlateCalculator.calculate(61.0, WeightUnit.KG, barWeight = 20.0)
        assertEquals(60.0, oddLoad.achievedTotalWeight, 0.001)
        assertEquals(0.5, oddLoad.remainderPerSide, 0.001)
        assertEquals(listOf(PlateCount(20.0, 1)), oddLoad.platesPerSide)
    }
}
