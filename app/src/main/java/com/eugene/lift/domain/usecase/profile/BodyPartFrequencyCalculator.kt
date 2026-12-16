package com.eugene.lift.domain.usecase.profile

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.WorkoutSession
import java.time.LocalDate
import javax.inject.Inject

enum class HeatmapWindow(val days: Long) {
    SEVEN_DAYS(7L),
    THIRTY_DAYS(30L)
}

data class BodyPartFrequency(
    val bodyPart: BodyPart,
    val completedSets: Int,
    val sessionCount: Int,
    val intensity: Float
)

/**
 * Aggregates completed set counts and session counts per targeted [BodyPart]
 * within a rolling time window for visual frequency heatmaps.
 */
class BodyPartFrequencyCalculator @Inject constructor() {

    fun calculate(
        sessions: List<WorkoutSession>,
        window: HeatmapWindow,
        today: LocalDate = LocalDate.now()
    ): List<BodyPartFrequency> {
        val windowStart = today.minusDays(window.days - 1)
        val setsByPart = mutableMapOf<BodyPart, Int>()
        val sessionsByPart = mutableMapOf<BodyPart, MutableSet<String>>()

        sessions.forEach { session ->
            val sessionDate = session.date.toLocalDate()
            if (sessionDate.isBefore(windowStart) || sessionDate.isAfter(today)) return@forEach

            session.exercises.forEach { sessionExercise ->
                val completedSets = sessionExercise.sets.count { it.completed }
                if (completedSets <= 0) return@forEach

                sessionExercise.exercise.bodyParts.distinct().forEach { part ->
                    setsByPart[part] = (setsByPart[part] ?: 0) + completedSets
                    sessionsByPart.getOrPut(part) { mutableSetOf() }.add(session.id)
                }
            }
        }

        val maxSets = setsByPart.values.maxOrNull() ?: return emptyList()
        if (maxSets <= 0) return emptyList()

        return setsByPart.entries
            .map { (part, sets) ->
                BodyPartFrequency(
                    bodyPart = part,
                    completedSets = sets,
                    sessionCount = sessionsByPart[part]?.size ?: 0,
                    intensity = (sets.toFloat() / maxSets.toFloat()).coerceIn(0f, 1f)
                )
            }
            .sortedWith(
                compareByDescending<BodyPartFrequency> { it.completedSets }
                    .thenByDescending { it.sessionCount }
                    .thenBy { it.bodyPart.ordinal }
            )
    }
}
