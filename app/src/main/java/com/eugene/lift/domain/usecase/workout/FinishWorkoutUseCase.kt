package com.eugene.lift.domain.usecase.workout

import com.eugene.lift.core.util.SafeExecutor
import com.eugene.lift.domain.error.AppError
import com.eugene.lift.domain.error.AppResult
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutCompletionSummary
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import com.eugene.lift.domain.repository.SettingsRepository
import com.eugene.lift.domain.repository.UserProfileRepository
import com.eugene.lift.domain.repository.WorkoutRepository
import com.eugene.lift.domain.util.ExercisePerformanceEvaluator
import com.eugene.lift.domain.util.ShareHighlightExtractor
import com.eugene.lift.domain.util.WeightConverter
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import javax.inject.Inject

class FinishWorkoutUseCase @Inject constructor(
    private val repository: WorkoutRepository,
    private val userProfileRepository: UserProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val performanceEvaluator: ExercisePerformanceEvaluator,
    private val safeExecutor: SafeExecutor
) {
    suspend operator fun invoke(activeSession: WorkoutSession): AppResult<WorkoutCompletionSummary> {
        val duration = calculateDuration(activeSession)
        val processedExercises = processExercises(activeSession.exercises)

        if (processedExercises.isEmpty()) {
            return AppResult.Error(AppError.Validation)
        }

        val finalSession = activeSession.copy(
            durationSeconds = duration,
            exercises = processedExercises
        )

        return safeExecutor.execute {
            val unit = settingsRepository.getSettings().first().weightUnit
            val summary = buildCompletionSummary(finalSession, unit)
            repository.saveSession(finalSession)
            recordUserStats(summary)
            summary
        }
    }

    private fun calculateDuration(session: WorkoutSession): Long {
        val endTime = LocalDateTime.now()
        return Duration.between(session.date, endTime).seconds
    }

    private suspend fun processExercises(
        exercises: List<SessionExercise>
    ): List<SessionExercise> {
        val completedExercises = exercises
            .map { exercise -> exercise.copy(sets = exercise.sets.filter { it.completed }.map { it.copy(isPr = false) }) }
            .filter { it.sets.isNotEmpty() }

        if (completedExercises.isEmpty()) return emptyList()

        val winningSetIdByExerciseId = resolveWinningSetIdsByExercise(completedExercises)

        return completedExercises.map { exercise ->
            val winningSetId = winningSetIdByExerciseId[exercise.exercise.id]
            if (winningSetId == null) {
                exercise
            } else {
                exercise.copy(
                    sets = exercise.sets.map { set ->
                        if (set.id == winningSetId) set.copy(isPr = true) else set
                    }
                )
            }
        }
    }

    private suspend fun resolveWinningSetIdsByExercise(
        completedExercises: List<SessionExercise>
    ): Map<String, String> {
        val winners = mutableMapOf<String, String>()
        val grouped = completedExercises.groupBy { it.exercise.id }

        for ((exerciseId, slots) in grouped) {
            val measureType = slots.first().exercise.measureType
            if (!performanceEvaluator.supportsPrTracking(measureType)) continue

            val combinedSets = slots.flatMap { it.sets }
            val previousSets = getPreviousCompletedSets(exerciseId)
            val baseline = performanceEvaluator.buildBaseline(previousSets, measureType) ?: continue
            val evaluation = performanceEvaluator.evaluateSessionPr(combinedSets, baseline, measureType) ?: continue

            winners[exerciseId] = evaluation.winningSet.id
        }
        return winners
    }

    private suspend fun getPreviousCompletedSets(exerciseId: String): List<WorkoutSet> {
        return repository.getExerciseHistory(exerciseId)
            .first()
            .flatMap { session ->
                session.exercises
                    .filter { sessionExercise -> sessionExercise.exercise.id == exerciseId }
                    .flatMap { sessionExercise -> sessionExercise.sets }
            }
            .filter { it.completed }
    }

    private fun buildCompletionSummary(
        session: WorkoutSession,
        unit: WeightUnit
    ): WorkoutCompletionSummary {
        val completedSets = session.exercises
            .flatMap { it.sets }
            .filter { it.completed }
        val totalVolume = completedSets.sumOf { set -> set.weight * set.reps }
        val totalVolumeKg = when (unit) {
            WeightUnit.KG -> totalVolume
            WeightUnit.LBS -> WeightConverter.lbsToKg(totalVolume)
        }
        val exercisePrCount = session.exercises
            .filter { ex -> ex.sets.any { it.completed && it.isPr } }
            .map { it.exercise.id }
            .distinct()
            .count()

        return WorkoutCompletionSummary(
            workoutName = session.name,
            durationSeconds = session.durationSeconds,
            completedExerciseCount = session.exercises.size,
            completedSetCount = completedSets.size,
            totalVolume = totalVolume,
            totalVolumeKg = totalVolumeKg,
            weightUnit = unit,
            personalRecordCount = exercisePrCount,
            completedDate = session.date.toLocalDate(),
            topHighlights = ShareHighlightExtractor.extractTopHighlights(session.exercises, unit)
        )
    }

    private suspend fun recordUserStats(summary: WorkoutCompletionSummary) {
        val profile = userProfileRepository.getCurrentProfileOnce() ?: return

        userProfileRepository.recordWorkoutCompleted(
            id = profile.id,
            volume = summary.totalVolumeKg,
            duration = summary.durationSeconds,
            prCount = summary.personalRecordCount
        )
    }
}
