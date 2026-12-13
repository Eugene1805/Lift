package com.eugene.lift.domain.usecase.exercise

import com.eugene.lift.domain.model.ExerciseHistoryEntry
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import com.eugene.lift.domain.repository.WorkoutRepository
import com.eugene.lift.domain.util.ExercisePerformanceEvaluator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetExerciseHistoryUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val performanceEvaluator: ExercisePerformanceEvaluator
) {
    operator fun invoke(
        exerciseId: String,
        measureType: MeasureType
    ): Flow<List<ExerciseHistoryEntry>> {
        return workoutRepository.getExerciseHistory(exerciseId).map { sessions ->
            sessions.mapNotNull { session ->
                mapSessionToEntry(session, exerciseId, measureType)
            }
        }
    }

    private fun mapSessionToEntry(
        session: WorkoutSession,
        exerciseId: String,
        measureType: MeasureType
    ): ExerciseHistoryEntry? {
        val matchingExercises = session.exercises.filter { it.exercise.id == exerciseId }
        val completedSets = matchingExercises
            .flatMap { it.sets }
            .filter { it.completed }
        if (completedSets.isEmpty()) return null

        val note = matchingExercises
            .mapNotNull { it.note?.trim()?.takeIf { trimmed -> trimmed.isNotEmpty() } }
            .joinToString("\n")
            .ifBlank { null }

        return ExerciseHistoryEntry(
            sessionId = session.id,
            sessionName = session.name,
            date = session.date,
            completedSets = completedSets,
            note = note,
            totalVolume = completedSets.sumOf { it.weight * it.reps },
            bestSet = resolveBestSet(completedSets, measureType),
            hasPr = completedSets.any { it.isPr }
        )
    }

    private fun resolveBestSet(
        sets: List<WorkoutSet>,
        measureType: MeasureType
    ): WorkoutSet? {
        return if (performanceEvaluator.supportsPrTracking(measureType)) {
            performanceEvaluator.bestCompletedSet(sets, measureType)
        } else {
            when (measureType) {
                MeasureType.TIME -> sets.maxByOrNull { it.timeSeconds ?: 0L }
                MeasureType.DISTANCE_TIME -> sets.maxWithOrNull(
                    compareBy({ it.distance ?: 0.0 }, { it.timeSeconds ?: 0L })
                )
                MeasureType.REPS_AND_WEIGHT,
                MeasureType.REPS_ONLY -> null
            }
        }
    }
}
