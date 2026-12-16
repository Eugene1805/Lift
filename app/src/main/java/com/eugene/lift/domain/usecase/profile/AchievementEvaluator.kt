package com.eugene.lift.domain.usecase.profile

import com.eugene.lift.domain.model.AchievementId
import com.eugene.lift.domain.model.AchievementProgress
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.util.WeightConverter
import com.eugene.lift.ui.feature.profile.ProfileStatsCalculator
import javax.inject.Inject
import kotlin.math.roundToLong

/**
 * Computes offline achievement badge progress strictly from recorded workout history.
 */
class AchievementEvaluator @Inject constructor(
    private val statsCalculator: ProfileStatsCalculator
) {

    fun evaluate(
        sessions: List<WorkoutSession>,
        weightUnit: WeightUnit
    ): List<AchievementProgress> {
        val totalWorkouts = sessions.size.toLong()
        val totalPrCount = sessions.sumOf { session ->
            session.exercises.count { ex -> ex.sets.any { it.completed && it.isPr } }
        }.toLong()

        val sessionVolumesKg = sessions.map { session -> sessionVolumeKg(session, weightUnit) }
        val maxSessionVolumeKg = (sessionVolumesKg.maxOrNull() ?: 0.0).roundToLong()
        val lifetimeVolumeKg = sessionVolumesKg.sum().roundToLong()

        val workoutDays = sessions.map { it.date.toLocalDate() }.toSet()
        val maxDaysInCalendarWeek = workoutDays
            .groupBy { date -> statsCalculator.weekStartOf(date) }
            .maxOfOrNull { (_, days) -> days.size }
            ?.toLong() ?: 0L
        val longestWeekStreak = statsCalculator.calculateLongestWeekStreak(workoutDays).toLong()

        return listOf(
            progress(AchievementId.FIRST_WORKOUT, totalWorkouts, 1L),
            progress(AchievementId.FIRST_PR, totalPrCount, 1L),
            progress(AchievementId.TEN_WORKOUTS, totalWorkouts, 10L),
            progress(AchievementId.FIFTY_WORKOUTS, totalWorkouts, 50L),
            progress(AchievementId.CENTURY_CLUB, totalWorkouts, 100L),
            progress(AchievementId.IRON_WARRIOR, maxSessionVolumeKg, 1_000L),
            progress(AchievementId.VOLUME_10K, lifetimeVolumeKg, 10_000L),
            progress(AchievementId.VOLUME_100K, lifetimeVolumeKg, 100_000L),
            progress(AchievementId.PERFECT_WEEK, maxDaysInCalendarWeek, 7L),
            progress(AchievementId.STREAK_4_WEEKS, longestWeekStreak, 4L),
            progress(AchievementId.STREAK_12_WEEKS, longestWeekStreak, 12L)
        )
    }

    private fun sessionVolumeKg(session: WorkoutSession, weightUnit: WeightUnit): Double {
        val rawVolume = session.exercises
            .flatMap { it.sets }
            .filter { it.completed }
            .sumOf { it.weight * it.reps }
        return when (weightUnit) {
            WeightUnit.KG -> rawVolume
            WeightUnit.LBS -> WeightConverter.lbsToKg(rawVolume)
        }
    }

    private fun progress(
        id: AchievementId,
        current: Long,
        target: Long
    ): AchievementProgress {
        val coercedCurrent = current.coerceAtLeast(0L)
        return AchievementProgress(
            id = id,
            unlocked = coercedCurrent >= target,
            currentValue = coercedCurrent.coerceAtMost(target),
            targetValue = target
        )
    }
}
