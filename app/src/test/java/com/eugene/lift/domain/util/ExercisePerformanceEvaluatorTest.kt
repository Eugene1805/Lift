package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.PrType
import com.eugene.lift.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExercisePerformanceEvaluatorTest {

    private val evaluator = ExercisePerformanceEvaluator()

    @Test
    fun `buildBaseline returns null when previous sets are empty or time-based`() {
        assertNull(evaluator.buildBaseline(emptyList(), MeasureType.REPS_AND_WEIGHT))
        assertNull(
            evaluator.buildBaseline(
                listOf(WorkoutSet("1", weight = 80.0, reps = 8, completed = false)),
                MeasureType.REPS_AND_WEIGHT
            )
        )
        assertNull(
            evaluator.buildBaseline(
                listOf(WorkoutSet("1", weight = 0.0, reps = 0, completed = true, timeSeconds = 60L)),
                MeasureType.TIME
            )
        )
    }

    @Test
    fun `evaluateSetAgainstBaseline distinguishes WEIGHT, ESTIMATED_1RM, WEIGHT_AND_E1RM and REPS`() {
        val baseline = evaluator.buildBaseline(
            listOf(WorkoutSet("0", weight = 60.0, reps = 20, completed = true)), // maxWeight=60, e1RM=100
            MeasureType.REPS_AND_WEIGHT
        )

        val heavierLowerE1rm = WorkoutSet("1", weight = 95.0, reps = 1, completed = true) // e1RM ~98.17
        val sameWeightMoreReps = WorkoutSet("2", weight = 60.0, reps = 22, completed = true) // e1RM=104
        val heavierAndHigherE1rm = WorkoutSet("3", weight = 90.0, reps = 5, completed = true) // e1RM=105
        val equalSet = WorkoutSet("4", weight = 60.0, reps = 20, completed = true)

        assertEquals(PrType.WEIGHT, evaluator.evaluateSetAgainstBaseline(heavierLowerE1rm, baseline, MeasureType.REPS_AND_WEIGHT))
        assertEquals(PrType.ESTIMATED_1RM, evaluator.evaluateSetAgainstBaseline(sameWeightMoreReps, baseline, MeasureType.REPS_AND_WEIGHT))
        assertEquals(PrType.WEIGHT_AND_E1RM, evaluator.evaluateSetAgainstBaseline(heavierAndHigherE1rm, baseline, MeasureType.REPS_AND_WEIGHT))
        assertNull(evaluator.evaluateSetAgainstBaseline(equalSet, baseline, MeasureType.REPS_AND_WEIGHT))

        val repsBaseline = evaluator.buildBaseline(
            listOf(WorkoutSet("r0", weight = 0.0, reps = 10, completed = true)),
            MeasureType.REPS_ONLY
        )
        assertEquals(
            PrType.REPS,
            evaluator.evaluateSetAgainstBaseline(
                WorkoutSet("r1", weight = 0.0, reps = 12, completed = true),
                repsBaseline,
                MeasureType.REPS_ONLY
            )
        )
        assertNull(
            evaluator.evaluateSetAgainstBaseline(
                WorkoutSet("r2", weight = 0.0, reps = 10, completed = true),
                repsBaseline,
                MeasureType.REPS_ONLY
            )
        )
    }

    @Test
    fun `evaluateSessionPr picks single winning set when multiple sets beat baseline`() {
        val baseline = ExercisePrBaseline(maxWeight = 80.0, bestE1Rm = 100.0, maxReps = 8)
        val sets = listOf(
            WorkoutSet("s0", weight = 85.0, reps = 8, completed = true),
            WorkoutSet("s1", weight = 85.0, reps = 8, completed = true),
            WorkoutSet("s2", weight = 70.0, reps = 10, completed = true)
        )

        val result = evaluator.evaluateSessionPr(sets, baseline, MeasureType.REPS_AND_WEIGHT)

        assertEquals(0, result?.winningSetIndex)
        assertEquals("s0", result?.winningSet?.id)
        assertEquals(PrType.WEIGHT_AND_E1RM, result?.prType)
    }
}
