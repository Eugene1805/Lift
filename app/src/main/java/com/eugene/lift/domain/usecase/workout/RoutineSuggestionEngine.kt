package com.eugene.lift.domain.usecase.workout

import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutTemplate
import com.eugene.lift.ui.feature.profile.ProfileStatsCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

sealed interface SuggestionReason {
    data class WeekdayHabit(val dayOfWeek: DayOfWeek) : SuggestionReason
    data object NextInRotation : SuggestionReason
    data object FirstActive : SuggestionReason
}

data class SuggestedRoutine(
    val template: WorkoutTemplate,
    val reason: SuggestionReason
)

/**
 * Recommends which routine to perform next using offline history.
 * Activates weekday-habit detection once the user has at least 4 distinct weeks of training history;
 * otherwise rotates cleanly through active templates based on the most recent workout.
 */
class RoutineSuggestionEngine @Inject constructor(
    private val statsCalculator: ProfileStatsCalculator
) {

    companion object {
        private const val MIN_WEEKS_FOR_HABIT = 4
        private const val MIN_WEEKDAY_OCCURRENCES = 2
    }

    fun suggest(
        sessions: List<WorkoutSession>,
        templates: List<WorkoutTemplate>,
        today: LocalDate = LocalDate.now()
    ): SuggestedRoutine? {
        val activeTemplates = templates
            .filter { !it.isArchived }
            .sortedWith(compareBy({ it.folderId ?: "" }, { it.sortOrder }, { it.name }))
        if (activeTemplates.isEmpty()) return null

        val activeById = activeTemplates.associateBy { it.id }
        val distinctWeeks = sessions
            .map { statsCalculator.weekStartOf(it.date.toLocalDate()) }
            .toSet()
            .size

        if (distinctWeeks >= MIN_WEEKS_FOR_HABIT) {
            detectWeekdayHabit(sessions, activeById, today.dayOfWeek)?.let { habitTemplate ->
                return SuggestedRoutine(habitTemplate, SuggestionReason.WeekdayHabit(today.dayOfWeek))
            }
        }

        val latestActiveSession = sessions
            .filter { it.templateId in activeById }
            .maxByOrNull { it.date }
        if (latestActiveSession != null) {
            val lastTemplate = activeById.getValue(requireNotNull(latestActiveSession.templateId))
            val sameFolderPeers = activeTemplates.filter { it.folderId == lastTemplate.folderId }
            val rotationList = if (sameFolderPeers.size >= 2) sameFolderPeers else activeTemplates
            val lastIndex = rotationList.indexOfFirst { it.id == lastTemplate.id }.coerceAtLeast(0)
            val nextTemplate = rotationList[(lastIndex + 1) % rotationList.size]
            return SuggestedRoutine(nextTemplate, SuggestionReason.NextInRotation)
        }

        return SuggestedRoutine(activeTemplates.first(), SuggestionReason.FirstActive)
    }

    private fun detectWeekdayHabit(
        sessions: List<WorkoutSession>,
        activeById: Map<String, WorkoutTemplate>,
        targetDay: DayOfWeek
    ): WorkoutTemplate? {
        val weekdaySessions = sessions.filter { session ->
            session.date.toLocalDate().dayOfWeek == targetDay && session.templateId in activeById
        }
        if (weekdaySessions.isEmpty()) return null

        val winnerEntry = weekdaySessions
            .groupBy { requireNotNull(it.templateId) }
            .entries
            .maxWithOrNull(
                compareBy<Map.Entry<String, List<WorkoutSession>>>(
                    { it.value.size },
                    { it.value.maxOf { s -> s.date } }
                )
            ) ?: return null

        val count = winnerEntry.value.size
        val isDominantHabit = count >= MIN_WEEKDAY_OCCURRENCES && count * 2 >= weekdaySessions.size
        return if (isDominantHabit) activeById[winnerEntry.key] else null
    }
}
