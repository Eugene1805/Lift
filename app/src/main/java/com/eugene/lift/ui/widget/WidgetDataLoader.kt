package com.eugene.lift.ui.widget

import android.content.Context
import com.eugene.lift.common.localization.createLocalizedContext
import com.eugene.lift.domain.model.MascotMood
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.repository.SettingsRepository
import com.eugene.lift.domain.repository.TemplateRepository
import com.eugene.lift.domain.repository.WorkoutRepository
import com.eugene.lift.domain.usecase.profile.MascotMoodResolver
import com.eugene.lift.domain.usecase.workout.RoutineSuggestionEngine
import com.eugene.lift.domain.usecase.workout.SuggestedRoutine
import com.eugene.lift.ui.feature.profile.ProfileStatsCalculator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LiftWidgetEntryPoint {
    fun workoutRepository(): WorkoutRepository
    fun templateRepository(): TemplateRepository
    fun settingsRepository(): SettingsRepository
    fun statsCalculator(): ProfileStatsCalculator
    fun mascotMoodResolver(): MascotMoodResolver
    fun routineSuggestionEngine(): RoutineSuggestionEngine
}

data class LastWorkoutWidgetSummary(
    val sessionId: String,
    val name: String,
    val date: LocalDate,
    val durationSeconds: Long,
    val volume: Double,
    val prCount: Int
)

data class WidgetSnapshot(
    val localizedContext: Context,
    val locale: Locale,
    val today: LocalDate,
    val weightUnit: WeightUnit,
    val currentStreak: Int,
    val weeklyWorkoutsCount: Int,
    val activeDaysThisWeek: Set<DayOfWeek>,
    val mascotMood: MascotMood,
    val suggestedRoutine: SuggestedRoutine?,
    val lastWorkout: LastWorkoutWidgetSummary?,
    val sevenDayVolume: Double,
    val sevenDaySessionsCount: Int
)

suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot = withContext(Dispatchers.IO) {
    val entryPoint = EntryPointAccessors.fromApplication(
        context.applicationContext,
        LiftWidgetEntryPoint::class.java
    )
    val settings = entryPoint.settingsRepository().getSettings().first()
    val localizedContext = context.createLocalizedContext(settings.languageCode)
    val locale = localizedContext.resources.configuration.locales[0] ?: Locale.getDefault()

    val sessions = entryPoint.workoutRepository().getHistory(from = null, to = null).first()
    val templates = entryPoint.templateRepository().getTemplates(isArchived = false).first()
    val statsCalculator = entryPoint.statsCalculator()

    val today = LocalDate.now()
    val workoutDays = sessions.map { it.date.toLocalDate() }.toSet()
    val weekStart = statsCalculator.weekStartOf(today)
    val weekEnd = weekStart.plusDays(6)

    val sessionsThisWeek = sessions.filter { s ->
        val d = s.date.toLocalDate()
        !d.isBefore(weekStart) && !d.isAfter(weekEnd)
    }

    val currentStreak = statsCalculator.calculateCurrentWeekStreak(workoutDays, today)
    val mascotMood = entryPoint.mascotMoodResolver().resolve(
        currentStreak = currentStreak,
        workedOutThisWeek = sessionsThisWeek.isNotEmpty(),
        today = today
    )

    val suggestedRoutine = entryPoint.routineSuggestionEngine().suggest(
        sessions = sessions,
        templates = templates,
        today = today
    )

    val latestSession = sessions.maxByOrNull { it.date }
    val lastWorkout = latestSession?.let { s ->
        LastWorkoutWidgetSummary(
            sessionId = s.id,
            name = s.name,
            date = s.date.toLocalDate(),
            durationSeconds = s.durationSeconds,
            volume = sessionVolume(s),
            prCount = s.exercises.count { ex -> ex.sets.any { it.completed && it.isPr } }
        )
    }

    val sevenDaysCutoff = today.minusDays(6)
    val lastSevenDaysSessions = sessions.filter { !it.date.toLocalDate().isBefore(sevenDaysCutoff) }
    val sevenDayVolume = lastSevenDaysSessions.sumOf(::sessionVolume)

    WidgetSnapshot(
        localizedContext = localizedContext,
        locale = locale,
        today = today,
        weightUnit = settings.weightUnit,
        currentStreak = currentStreak,
        weeklyWorkoutsCount = sessionsThisWeek.size,
        activeDaysThisWeek = sessionsThisWeek.map { it.date.toLocalDate().dayOfWeek }.toSet(),
        mascotMood = mascotMood,
        suggestedRoutine = suggestedRoutine,
        lastWorkout = lastWorkout,
        sevenDayVolume = sevenDayVolume,
        sevenDaySessionsCount = lastSevenDaysSessions.size
    )
}

private fun sessionVolume(session: WorkoutSession): Double {
    return session.exercises
        .flatMap { it.sets }
        .filter { it.completed }
        .sumOf { it.weight * it.reps }
}
