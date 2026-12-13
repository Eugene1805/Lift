package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.PrType
import com.eugene.lift.domain.model.WorkoutSet
import javax.inject.Inject
import kotlin.math.abs

data class ExercisePrBaseline(
    val maxWeight: Double,
    val bestE1Rm: Double,
    val maxReps: Int
)

data class SessionPrEvaluation(
    val winningSetIndex: Int,
    val winningSet: WorkoutSet,
    val prType: PrType
)

class ExercisePerformanceEvaluator @Inject constructor() {

    fun supportsPrTracking(measureType: MeasureType): Boolean {
        return when (measureType) {
            MeasureType.REPS_AND_WEIGHT,
            MeasureType.REPS_ONLY -> true
            MeasureType.TIME,
            MeasureType.DISTANCE_TIME -> false
        }
    }

    fun bestCompletedSet(sets: List<WorkoutSet>, measureType: MeasureType): WorkoutSet? {
        if (!supportsPrTracking(measureType)) {
            return null
        }

        return sets
            .asSequence()
            .filter { it.completed }
            .filter { performanceValue(it, measureType) > 0.0 }
            .maxByOrNull { performanceValue(it, measureType) }
    }

    fun bestCompletedValue(sets: List<WorkoutSet>, measureType: MeasureType): Double {
        return bestCompletedSet(sets, measureType)
            ?.let { set -> performanceValue(set, measureType) }
            ?: 0.0
    }

    fun performanceValue(set: WorkoutSet, measureType: MeasureType): Double {
        return when (measureType) {
            MeasureType.REPS_AND_WEIGHT -> estimatedOneRepMax(set.weight, set.reps)
            MeasureType.REPS_ONLY -> set.reps.toDouble()
            MeasureType.TIME,
            MeasureType.DISTANCE_TIME -> 0.0
        }
    }

    fun matchesPerformance(set: WorkoutSet, expectedValue: Double, measureType: MeasureType): Boolean {
        return abs(performanceValue(set, measureType) - expectedValue) < EPSILON
    }

    fun estimatedOneRepMax(weight: Double, reps: Int): Double {
        if (reps <= 0 || weight <= 0.0) return 0.0
        return weight * (1.0 + reps / 30.0)
    }

    fun buildBaseline(previousSets: List<WorkoutSet>, measureType: MeasureType): ExercisePrBaseline? {
        if (!supportsPrTracking(measureType)) return null
        val validSets = previousSets.filter { it.completed && performanceValue(it, measureType) > 0.0 }
        if (validSets.isEmpty()) return null

        return when (measureType) {
            MeasureType.REPS_AND_WEIGHT -> ExercisePrBaseline(
                maxWeight = validSets.maxOf { it.weight },
                bestE1Rm = validSets.maxOf { estimatedOneRepMax(it.weight, it.reps) },
                maxReps = validSets.maxOf { it.reps }
            )
            MeasureType.REPS_ONLY -> ExercisePrBaseline(
                maxWeight = 0.0,
                bestE1Rm = 0.0,
                maxReps = validSets.maxOf { it.reps }
            )
            MeasureType.TIME,
            MeasureType.DISTANCE_TIME -> null
        }
    }

    fun evaluateSetAgainstBaseline(
        set: WorkoutSet,
        baseline: ExercisePrBaseline?,
        measureType: MeasureType
    ): PrType? {
        if (baseline == null || !set.completed || !supportsPrTracking(measureType)) return null
        if (performanceValue(set, measureType) <= 0.0) return null

        return when (measureType) {
            MeasureType.REPS_AND_WEIGHT -> {
                val beatsWeight = set.weight > baseline.maxWeight + EPSILON
                val beatsE1Rm = estimatedOneRepMax(set.weight, set.reps) > baseline.bestE1Rm + EPSILON
                when {
                    beatsWeight && beatsE1Rm -> PrType.WEIGHT_AND_E1RM
                    beatsWeight -> PrType.WEIGHT
                    beatsE1Rm -> PrType.ESTIMATED_1RM
                    else -> null
                }
            }
            MeasureType.REPS_ONLY -> {
                if (set.reps > baseline.maxReps) PrType.REPS else null
            }
            MeasureType.TIME,
            MeasureType.DISTANCE_TIME -> null
        }
    }

    fun evaluateSessionPr(
        sets: List<WorkoutSet>,
        baseline: ExercisePrBaseline?,
        measureType: MeasureType
    ): SessionPrEvaluation? {
        if (baseline == null || !supportsPrTracking(measureType)) return null

        val validIndexedSets = sets.withIndex().filter { (_, set) ->
            set.completed && performanceValue(set, measureType) > 0.0
        }
        if (validIndexedSets.isEmpty()) return null

        return when (measureType) {
            MeasureType.REPS_AND_WEIGHT -> evaluateWeightBasedSessionPr(validIndexedSets, baseline)
            MeasureType.REPS_ONLY -> evaluateRepsOnlySessionPr(validIndexedSets, baseline)
            MeasureType.TIME,
            MeasureType.DISTANCE_TIME -> null
        }
    }

    private fun evaluateWeightBasedSessionPr(
        validSets: List<IndexedValue<WorkoutSet>>,
        baseline: ExercisePrBaseline
    ): SessionPrEvaluation? {
        val weightBreakers = validSets.filter { it.value.weight > baseline.maxWeight + EPSILON }
        val e1RmBreakers = validSets.filter {
            estimatedOneRepMax(it.value.weight, it.value.reps) > baseline.bestE1Rm + EPSILON
        }

        val bestWeight = weightBreakers.maxWithOrNull(
            compareBy<IndexedValue<WorkoutSet>> { it.value.weight }
                .thenBy { it.value.reps }
                .thenByDescending { it.index }
        )
        val bestE1Rm = e1RmBreakers.maxWithOrNull(
            compareBy<IndexedValue<WorkoutSet>> { estimatedOneRepMax(it.value.weight, it.value.reps) }
                .thenBy { it.value.weight }
                .thenByDescending { it.index }
        )

        val bothBreakers = weightBreakers.filter { candidate ->
            estimatedOneRepMax(candidate.value.weight, candidate.value.reps) > baseline.bestE1Rm + EPSILON
        }
        val bestBoth = bothBreakers.maxWithOrNull(
            compareBy<IndexedValue<WorkoutSet>> { it.value.weight }
                .thenBy { estimatedOneRepMax(it.value.weight, it.value.reps) }
                .thenByDescending { it.index }
        )

        return when {
            bestBoth != null -> SessionPrEvaluation(bestBoth.index, bestBoth.value, PrType.WEIGHT_AND_E1RM)
            bestWeight != null && bestE1Rm != null -> {
                SessionPrEvaluation(bestWeight.index, bestWeight.value, PrType.WEIGHT_AND_E1RM)
            }
            bestWeight != null -> SessionPrEvaluation(bestWeight.index, bestWeight.value, PrType.WEIGHT)
            bestE1Rm != null -> SessionPrEvaluation(bestE1Rm.index, bestE1Rm.value, PrType.ESTIMATED_1RM)
            else -> null
        }
    }

    private fun evaluateRepsOnlySessionPr(
        validSets: List<IndexedValue<WorkoutSet>>,
        baseline: ExercisePrBaseline
    ): SessionPrEvaluation? {
        val bestReps = validSets
            .filter { it.value.reps > baseline.maxReps }
            .maxWithOrNull(
                compareBy<IndexedValue<WorkoutSet>> { it.value.reps }
                    .thenByDescending { it.index }
            ) ?: return null

        return SessionPrEvaluation(bestReps.index, bestReps.value, PrType.REPS)
    }

    private companion object {
        const val EPSILON = 0.0001
    }
}
