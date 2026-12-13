package com.eugene.lift.domain.usecase.exercise

import com.eugene.lift.domain.model.ExerciseProgression
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.PrRecord
import com.eugene.lift.domain.model.ProgressionDataPoint
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.repository.WorkoutRepository
import com.eugene.lift.domain.util.ExercisePerformanceEvaluator
import com.eugene.lift.domain.util.ExercisePrBaseline
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Computes the progression of a specific exercise across all workout history.
 *
 * The first historical session establishes the baseline and is not counted as a PR.
 * Each subsequent session can earn at most one PR (Weight PR, e1RM PR, Weight & e1RM PR, or Reps PR).
 */
class GetExerciseProgressionUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val performanceEvaluator: ExercisePerformanceEvaluator
) {
    operator fun invoke(
        exerciseId: String,
        exerciseName: String,
        measureType: MeasureType
    ): Flow<ExerciseProgression> {
        return workoutRepository.getExerciseHistory(exerciseId).map { sessions ->
            buildProgression(exerciseId, exerciseName, measureType, sessions)
        }
    }

    fun buildProgression(
        exerciseId: String,
        exerciseName: String,
        measureType: MeasureType,
        sessions: List<WorkoutSession>
    ): ExerciseProgression {
        val isWeightBased = measureType == MeasureType.REPS_AND_WEIGHT
        val chronological = sessions.sortedBy { it.date }

        val dataPoints = mutableListOf<ProgressionDataPoint>()
        val prHistory = mutableListOf<PrRecord>()
        var baseline: ExercisePrBaseline? = null

        for (session in chronological) {
            val completedSets = session.exercises
                .filter { it.exercise.id == exerciseId }
                .flatMap { it.sets }
                .filter { it.completed }
            if (completedSets.isEmpty()) continue

            val bestSet = performanceEvaluator.bestCompletedSet(completedSets, measureType) ?: continue
            val e1RM = if (isWeightBased) {
                performanceEvaluator.estimatedOneRepMax(bestSet.weight, bestSet.reps)
            } else {
                0.0
            }
            val date = session.date.toLocalDate()
            dataPoints.add(
                ProgressionDataPoint(
                    date = date,
                    weight = bestSet.weight,
                    reps = bestSet.reps,
                    estimatedOneRepMax = e1RM,
                    sessionName = session.name
                )
            )

            val sessionBaseline = performanceEvaluator.buildBaseline(completedSets, measureType) ?: continue
            val currentBaseline = baseline
            if (currentBaseline == null) {
                // First session establishes baseline without awarding a PR.
                baseline = sessionBaseline
            } else {
                val evaluation = performanceEvaluator.evaluateSessionPr(completedSets, currentBaseline, measureType)
                if (evaluation != null) {
                    prHistory.add(
                        PrRecord(
                            date = date,
                            weight = evaluation.winningSet.weight,
                            reps = evaluation.winningSet.reps,
                            sessionName = session.name,
                            prType = evaluation.prType
                        )
                    )
                    baseline = ExercisePrBaseline(
                        maxWeight = maxOf(currentBaseline.maxWeight, sessionBaseline.maxWeight),
                        bestE1Rm = maxOf(currentBaseline.bestE1Rm, sessionBaseline.bestE1Rm),
                        maxReps = maxOf(currentBaseline.maxReps, sessionBaseline.maxReps)
                    )
                }
            }
        }

        return ExerciseProgression(
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            dataPoints = dataPoints,
            prHistory = prHistory.asReversed(),
            currentPr = prHistory.lastOrNull()
        )
    }

    /**
     * Epley formula: e1RM = weight × (1 + reps / 30).
     */
    fun estimatedOneRepMax(weight: Double, reps: Int): Double {
        return performanceEvaluator.estimatedOneRepMax(weight, reps)
    }

    companion object {
        /** Maximum number of exercises that can be tracked simultaneously. */
        const val MAX_TRACKED = 5
    }
}
