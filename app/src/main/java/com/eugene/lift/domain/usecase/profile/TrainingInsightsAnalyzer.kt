package com.eugene.lift.domain.usecase.profile

import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.TrainingInsight
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.util.OneRepMaxCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Computes actionable training insights (deload fatigue detection, rest recovery,
 * 30-day volume trend, and comparative lift progression) purely offline.
 */
class TrainingInsightsAnalyzer @Inject constructor() {

    fun analyze(
        sessions: List<WorkoutSession>,
        today: LocalDate = LocalDate.now()
    ): List<TrainingInsight> {
        if (sessions.isEmpty()) return emptyList()

        return listOfNotNull(
            detectDeload(sessions, today),
            detectRecoveryStreak(sessions, today),
            detectVolumeTrend(sessions, today),
            detectExerciseComparison(sessions, today)
        )
    }

    private fun detectDeload(
        sessions: List<WorkoutSession>,
        today: LocalDate
    ): TrainingInsight.DeloadSuggestion? {
        val sessionsByWeek = sessions
            .filter { !it.date.toLocalDate().isAfter(today) }
            .groupBy { weekStartOf(it.date.toLocalDate()) }

        val currentWeek = weekStartOf(today)
        val anchorWeek = if ((sessionsByWeek[currentWeek]?.size ?: 0) >= MIN_SESSIONS_PER_HIGH_WEEK) {
            currentWeek
        } else {
            currentWeek.minusWeeks(1)
        }

        val highWeeks = mutableListOf<Pair<LocalDate, List<WorkoutSession>>>()
        var cursor = anchorWeek
        while (true) {
            val weekSessions = sessionsByWeek[cursor].orEmpty()
            if (weekSessions.size < MIN_SESSIONS_PER_HIGH_WEEK) break
            highWeeks.add(cursor to weekSessions)
            cursor = cursor.minusWeeks(1)
        }

        if (highWeeks.size < MIN_CONSECUTIVE_WEEKS_FOR_DELOAD) return null

        val chronological = highWeeks.asReversed()
        val firstVolume = chronological.first().second.sumOf(::completedVolumeOf)
        val latestVolume = chronological.last().second.sumOf(::completedVolumeOf)
        val volumeIncreasePct = if (firstVolume > 0.0) {
            (((latestVolume - firstVolume) / firstVolume) * 100.0).roundToInt()
        } else {
            0
        }
        val avgSessionsPerWeek = chronological.map { it.second.size }.average()

        val shouldDeload = (highWeeks.size >= MIN_CONSECUTIVE_WEEKS_FOR_DELOAD &&
            volumeIncreasePct >= MIN_DELOAD_VOLUME_INCREASE_PCT) ||
            (highWeeks.size >= EXTENDED_DELOAD_WEEKS && avgSessionsPerWeek >= HIGH_FREQUENCY_AVG)

        return if (shouldDeload) {
            TrainingInsight.DeloadSuggestion(
                highVolumeWeeks = highWeeks.size,
                volumeIncreasePercent = volumeIncreasePct.coerceAtLeast(0)
            )
        } else {
            null
        }
    }

    private fun detectRecoveryStreak(
        sessions: List<WorkoutSession>,
        today: LocalDate
    ): TrainingInsight.RecoverySuggestion? {
        val trainedDays = sessions.map { it.date.toLocalDate() }.toSet()
        var cursor = when {
            trainedDays.contains(today) -> today
            trainedDays.contains(today.minusDays(1)) -> today.minusDays(1)
            else -> return null
        }

        var streak = 0
        while (trainedDays.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }

        return if (streak >= MIN_CONSECUTIVE_DAYS_FOR_RECOVERY) {
            TrainingInsight.RecoverySuggestion(consecutiveDays = streak)
        } else {
            null
        }
    }

    private fun detectVolumeTrend(
        sessions: List<WorkoutSession>,
        today: LocalDate
    ): TrainingInsight.VolumeTrend? {
        val currentStart = today.minusDays(TREND_WINDOW_DAYS - 1)
        val previousStart = today.minusDays(TREND_WINDOW_DAYS * 2 - 1)
        val previousEnd = currentStart.minusDays(1)

        val currentSessions = sessions.filter {
            val d = it.date.toLocalDate()
            !d.isBefore(currentStart) && !d.isAfter(today)
        }
        val previousSessions = sessions.filter {
            val d = it.date.toLocalDate()
            !d.isBefore(previousStart) && !d.isAfter(previousEnd)
        }

        if (previousSessions.size < MIN_SESSIONS_IN_BASELINE_WINDOW) return null

        val currentVolume = currentSessions.sumOf(::completedVolumeOf)
        val previousVolume = previousSessions.sumOf(::completedVolumeOf)
        if (previousVolume <= 0.0) return null

        val percentDelta = (((currentVolume - previousVolume) / previousVolume) * 100.0).roundToInt()
        if (abs(percentDelta) < MIN_VOLUME_DELTA_PERCENT) return null

        return TrainingInsight.VolumeTrend(
            percentChange = abs(percentDelta),
            isIncrease = percentDelta > 0
        )
    }

    private fun detectExerciseComparison(
        sessions: List<WorkoutSession>,
        today: LocalDate
    ): TrainingInsight.ExerciseComparison? {
        val windowStart = today.minusDays(COMPARISON_WINDOW_DAYS - 1)
        val relevant = sessions.filter {
            val d = it.date.toLocalDate()
            !d.isBefore(windowStart) && !d.isAfter(today)
        }

        data class SessionE1rm(val date: LocalDate, val e1rm: Double)
        data class ExerciseProgress(val name: String, val gainPercent: Int)

        val seriesByExerciseId = mutableMapOf<String, MutableList<Pair<String, SessionE1rm>>>()

        relevant.forEach { session ->
            val sessionDate = session.date.toLocalDate()
            session.exercises.forEach { ex ->
                if (ex.exercise.measureType != MeasureType.REPS_AND_WEIGHT) return@forEach
                val bestE1rm = ex.sets
                    .filter { it.completed && it.weight > 0.0 && it.reps > 0 }
                    .maxOfOrNull { OneRepMaxCalculator.estimate(it.weight, it.reps) }
                    ?: return@forEach
                if (bestE1rm <= 0.0) return@forEach
                seriesByExerciseId.getOrPut(ex.exercise.id) { mutableListOf() }
                    .add(ex.exercise.name to SessionE1rm(sessionDate, bestE1rm))
            }
        }

        val gains = seriesByExerciseId.values.mapNotNull { entries ->
            val byDate = entries
                .groupBy { it.second.date }
                .mapValues { (_, dayEntries) -> dayEntries.maxOf { it.second.e1rm } }
                .toSortedMap()
            if (byDate.size < 2) return@mapNotNull null
            val earliest = byDate.values.first()
            val latest = byDate.values.last()
            if (earliest <= 0.0) return@mapNotNull null
            val pct = (((latest - earliest) / earliest) * 100.0).roundToInt()
            val latestName = entries.maxByOrNull { it.second.date }?.first ?: return@mapNotNull null
            ExerciseProgress(name = latestName, gainPercent = pct)
        }

        if (gains.size < 2) return null

        val sorted = gains.sortedByDescending { it.gainPercent }
        val faster = sorted.first()
        val slower = sorted.last()
        if (faster.gainPercent <= 0 || (faster.gainPercent - slower.gainPercent) < MIN_EXERCISE_GAP_PERCENT) {
            return null
        }

        return TrainingInsight.ExerciseComparison(
            fasterExerciseName = faster.name,
            slowerExerciseName = slower.name,
            fasterGainPercent = faster.gainPercent,
            slowerGainPercent = slower.gainPercent
        )
    }

    private fun completedVolumeOf(session: WorkoutSession): Double =
        session.exercises.sumOf { ex ->
            ex.sets.filter { it.completed }.sumOf { it.weight * it.reps }
        }

    private fun weekStartOf(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private companion object {
        const val TREND_WINDOW_DAYS = 30L
        const val COMPARISON_WINDOW_DAYS = 60L
        const val MIN_SESSIONS_IN_BASELINE_WINDOW = 2
        const val MIN_VOLUME_DELTA_PERCENT = 5
        const val MIN_CONSECUTIVE_DAYS_FOR_RECOVERY = 4
        const val MIN_SESSIONS_PER_HIGH_WEEK = 3
        const val MIN_CONSECUTIVE_WEEKS_FOR_DELOAD = 4
        const val MIN_DELOAD_VOLUME_INCREASE_PCT = 10
        const val EXTENDED_DELOAD_WEEKS = 5
        const val HIGH_FREQUENCY_AVG = 4.0
        const val MIN_EXERCISE_GAP_PERCENT = 5
    }
}
