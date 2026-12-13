package com.eugene.lift.ui.feature.profile

import com.eugene.lift.domain.model.WorkoutSession
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject

class ProfileStatsCalculator @Inject constructor() {

    fun calculateStats(
        allSessions: List<WorkoutSession>,
        range: TimeRange,
        today: LocalDate = LocalDate.now(),
        locale: Locale = Locale.getDefault()
    ): ProfileStats {
        val rangeStart = resolveRangeStart(range, today)
        val sessions = if (rangeStart == null) {
            allSessions
        } else {
            allSessions.filter { it.date.toLocalDate() >= rangeStart }
        }
        if (sessions.isEmpty()) return ProfileStats()

        val groupedByWeek = sessions.groupBy { session ->
            weekStartOf(session.date.toLocalDate())
        }

        val currentWeekStart = weekStartOf(today)
        val earliestSessionWeek = sessions.minOf { weekStartOf(it.date.toLocalDate()) }
        val rangeStartWeek = rangeStart?.let(::weekStartOf) ?: earliestSessionWeek
        val effectiveStartWeek = if (range == TimeRange.ALL_TIME || earliestSessionWeek.isAfter(rangeStartWeek)) {
            earliestSessionWeek
        } else {
            rangeStartWeek
        }

        val continuousWeeks = buildContinuousWeeks(effectiveStartWeek, currentWeekStart)
        val weekLabelFmt = DateTimeFormatter.ofPattern("MMM d", locale)

        val durationData = continuousWeeks.map { weekStart ->
            val weekSessions = groupedByWeek[weekStart].orEmpty()
            val totalMinutes = weekSessions.sumOf { it.durationSeconds } / 60.0
            HistogramDataPoint(label = weekStart.format(weekLabelFmt), value = totalMinutes)
        }

        val volumeData = continuousWeeks.map { weekStart ->
            val weekSessions = groupedByWeek[weekStart].orEmpty()
            val totalVolume = weekSessions.sumOf { session ->
                session.exercises.flatMap { it.sets }
                    .filter { it.completed }
                    .sumOf { it.weight * it.reps }
            }
            HistogramDataPoint(label = weekStart.format(weekLabelFmt), value = totalVolume)
        }

        val repsData = continuousWeeks.map { weekStart ->
            val weekSessions = groupedByWeek[weekStart].orEmpty()
            val totalReps = weekSessions.sumOf { session ->
                session.exercises.flatMap { it.sets }
                    .filter { it.completed }
                    .sumOf { it.reps }
            }
            HistogramDataPoint(label = weekStart.format(weekLabelFmt), value = totalReps.toDouble())
        }

        val workoutsPerWeek = continuousWeeks.map { weekStart ->
            val weekSessions = groupedByWeek[weekStart].orEmpty()
            HistogramDataPoint(label = weekStart.format(weekLabelFmt), value = weekSessions.size.toDouble())
        }

        val avgWorkoutsPerWeek = if (continuousWeeks.isNotEmpty()) {
            sessions.size.toDouble() / continuousWeeks.size
        } else {
            0.0
        }

        return ProfileStats(
            durationData = durationData,
            volumeData = volumeData,
            repsData = repsData,
            workoutsPerWeek = workoutsPerWeek,
            averageWorkoutsPerWeek = avgWorkoutsPerWeek
        )
    }

    fun calculateCurrentWeekStreak(
        workoutDays: Set<LocalDate>,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (workoutDays.isEmpty()) return 0

        val weekStarts = workoutDays.map(::weekStartOf).toSet()
        val currentWeekStart = weekStartOf(today)
        val previousWeekStart = currentWeekStart.minusWeeks(1)

        var cursor = when {
            weekStarts.contains(currentWeekStart) -> currentWeekStart
            weekStarts.contains(previousWeekStart) -> previousWeekStart
            else -> return 0
        }

        var streak = 0
        while (weekStarts.contains(cursor)) {
            streak += 1
            cursor = cursor.minusWeeks(1)
        }
        return streak
    }

    fun calculateLongestWeekStreak(workoutDays: Set<LocalDate>): Int {
        if (workoutDays.isEmpty()) return 0

        val weekStarts = workoutDays.map(::weekStartOf).toSet().sorted()
        var best = 0
        var current = 0
        var previous: LocalDate? = null

        for (weekStart in weekStarts) {
            current = when {
                previous == null -> 1
                weekStart == previous.plusWeeks(1) -> current + 1
                else -> 1
            }
            if (current > best) best = current
            previous = weekStart
        }

        return best
    }

    private fun resolveRangeStart(range: TimeRange, today: LocalDate): LocalDate? = when (range) {
        TimeRange.WEEK -> weekStartOf(today)
        TimeRange.MONTH -> today.minusMonths(1)
        TimeRange.THREE_MONTHS -> today.minusMonths(3)
        TimeRange.SIX_MONTHS -> today.minusMonths(6)
        TimeRange.YEAR -> today.minusYears(1)
        TimeRange.ALL_TIME -> null
    }

    private fun weekStartOf(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun buildContinuousWeeks(startWeek: LocalDate, endWeek: LocalDate): List<LocalDate> {
        if (startWeek.isAfter(endWeek)) return listOf(endWeek)
        val weeks = mutableListOf<LocalDate>()
        var cursor = startWeek
        while (!cursor.isAfter(endWeek)) {
            weeks.add(cursor)
            cursor = cursor.plusWeeks(1)
        }
        return weeks
    }
}
