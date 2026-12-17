package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateCalculatorTest {

    private fun exercise(
        name: String,
        category: ExerciseCategory,
        seedKey: String? = null,
        measureType: MeasureType = MeasureType.REPS_AND_WEIGHT
    ) = Exercise(
        id = "id-$name",
        name = name,
        category = category,
        measureType = measureType,
        instructions = "",
        imagePath = "",
        bodyParts = listOf(BodyPart.CHEST),
        seedKey = seedKey
    )

    @Test
    fun `calculate decomposes standard KG barbell loads cleanly`() {
        val b100 = PlateCalculator.calculate(100.0, WeightUnit.KG, barWeight = 20.0)
        assertFalse(b100.isBelowBarWeight)
        assertFalse(b100.isSingleStack)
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
    fun `calculate singleStack decomposes total weight without halving or barbell offset`() {
        val dipBelt = PlateCalculator.calculate(
            targetWeight = 35.0,
            weightUnit = WeightUnit.KG,
            barWeight = 20.0, // ignored in singleStack mode
            singleStack = true
        )
        assertTrue(dipBelt.isSingleStack)
        assertFalse(dipBelt.isBelowBarWeight)
        assertEquals(0.0, dipBelt.barWeight, 0.001)
        assertEquals(35.0, dipBelt.achievedTotalWeight, 0.001)
        assertEquals(0.0, dipBelt.remainderPerSide, 0.001)
        assertEquals(listOf(PlateCount(25.0, 1), PlateCount(10.0, 1)), dipBelt.platesPerSide)
    }

    @Test
    fun `loadingModeFor allows barbells, plate-loaded machines, smith, and weighted belt lifts only`() {
        assertEquals(
            PlateLoadingMode.BARBELL,
            PlateCalculator.loadingModeFor(exercise("Bench Press", ExerciseCategory.BARBELL, "seed_bench_press"))
        )
        assertEquals(
            PlateLoadingMode.SINGLE_STACK,
            PlateCalculator.loadingModeFor(exercise("Weighted Dip", ExerciseCategory.WEIGHTED_BODYWEIGHT, "seed_weighted_dip"))
        )
        assertEquals(
            PlateLoadingMode.SINGLE_STACK,
            PlateCalculator.loadingModeFor(exercise("T-Bar Row", ExerciseCategory.BARBELL, "seed_t_bar_row"))
        )
        assertEquals(
            PlateLoadingMode.PLATE_LOADED_MACHINE,
            PlateCalculator.loadingModeFor(exercise("Pendulum Squat", ExerciseCategory.MACHINE, "seed_pendulum_squat"))
        )
        assertEquals(
            PlateLoadingMode.BARBELL,
            PlateCalculator.loadingModeFor(exercise("Smith Bench", ExerciseCategory.MACHINE, "seed_smith_machine_bench"))
        )

        assertNull(PlateCalculator.loadingModeFor(exercise("Lat Pulldown", ExerciseCategory.MACHINE, "seed_lat_pulldown")))
        assertNull(PlateCalculator.loadingModeFor(exercise("Rope Tricep Pushdown", ExerciseCategory.MACHINE, "seed_cable_tricep_pushdown")))
        assertNull(PlateCalculator.loadingModeFor(exercise("Machine Lateral Raise", ExerciseCategory.MACHINE, "seed_machine_lateral_raise")))
        assertNull(PlateCalculator.loadingModeFor(exercise("Dumbbell Press", ExerciseCategory.DUMBBELL, "seed_dumbbell_press")))
    }

    @Test
    fun `defaultBarWeightFor picks 20kg for barbell, 10kg for EZ bar, and 0kg for belt or machines`() {
        assertEquals(20.0, PlateCalculator.defaultBarWeightFor(exercise("Squat", ExerciseCategory.BARBELL, "seed_squat"), WeightUnit.KG), 0.01)
        assertEquals(10.0, PlateCalculator.defaultBarWeightFor(exercise("EZ Bar Curl", ExerciseCategory.BARBELL, "seed_ez_bar_curl"), WeightUnit.KG), 0.01)
        assertEquals(0.0, PlateCalculator.defaultBarWeightFor(exercise("Weighted Pullup", ExerciseCategory.WEIGHTED_BODYWEIGHT, "seed_weighted_pullup"), WeightUnit.KG), 0.01)
        assertEquals(0.0, PlateCalculator.defaultBarWeightFor(exercise("Leg Press", ExerciseCategory.MACHINE, "seed_leg_press"), WeightUnit.KG), 0.01)
        assertEquals(0.0, PlateCalculator.defaultBarWeightFor(exercise("Smith Squat", ExerciseCategory.MACHINE, "seed_smith_machine_squat"), WeightUnit.KG), 0.01)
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
