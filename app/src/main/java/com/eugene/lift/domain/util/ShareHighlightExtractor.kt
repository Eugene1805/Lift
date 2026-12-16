package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.ShareLiftHighlight
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSet
import kotlin.math.roundToLong

/**
 * Extracts top lift highlights from a completed workout session for summary cards.
 * Keeps formatting pure inside domain so both FinishWorkoutUseCase and UI mappers share one source of truth.
 */
object ShareHighlightExtractor {

    const val MAX_HIGHLIGHTS = 6

    fun extractTopHighlights(
        exercises: List<SessionExercise>,
        weightUnit: WeightUnit,
        limit: Int = MAX_HIGHLIGHTS
    ): List<ShareLiftHighlight> {
        val unitLabel = if (weightUnit == WeightUnit.LBS) "lbs" else "kg"

        val candidates = exercises.mapIndexedNotNull { originalIndex, sessionExercise ->
            val completedSets = sessionExercise.sets.filter { it.completed }
            if (completedSets.isEmpty()) return@mapIndexedNotNull null

            val hasPr = completedSets.any { it.isPr }
            val bestSet = completedSets.maxWithOrNull(
                compareBy<WorkoutSet>(
                    { it.isPr },
                    { it.weight * it.reps },
                    { it.weight },
                    { it.reps },
                    { it.timeSeconds ?: 0L }
                )
            ) ?: return@mapIndexedNotNull null

            val display = formatBestSet(bestSet, unitLabel)
            val sortScore = (bestSet.weight * itOrMinReps(bestSet.reps))
            CandidateHighlight(
                originalIndex = originalIndex,
                highlight = ShareLiftHighlight(
                    exerciseName = sessionExercise.exercise.name,
                    bestSetDisplay = display,
                    isPr = hasPr,
                    completedSets = completedSets.size
                ),
                score = sortScore
            )
        }

        if (candidates.size <= limit) {
            return candidates.map { it.highlight }
        }

        return candidates
            .sortedWith(
                compareByDescending<CandidateHighlight> { it.highlight.isPr }
                    .thenByDescending { it.score }
            )
            .take(limit)
            .sortedBy { it.originalIndex }
            .map { it.highlight }
    }

    private fun itOrMinReps(reps: Int): Int = reps.coerceAtLeast(1)

    private fun formatBestSet(set: WorkoutSet, unitLabel: String): String {
        val weightText = formatRoundedWeight(set.weight)
        val hasWeight = set.weight > 0.0
        val hasReps = set.reps > 0
        val timeSec = set.timeSeconds ?: 0L

        return when {
            hasWeight && hasReps -> "$weightText $unitLabel × ${set.reps}"
            hasWeight -> "$weightText $unitLabel"
            hasReps -> "${set.reps} reps"
            timeSec > 0L -> formatShortTime(timeSec)
            else -> "✓"
        }
    }

    private fun formatRoundedWeight(value: Double): String {
        if (value == 0.0) return "0"
        val rounded = (value * 2.0).roundToLong() / 2.0
        return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
    }

    private fun formatShortTime(seconds: Long): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
    }

    private data class CandidateHighlight(
        val originalIndex: Int,
        val highlight: ShareLiftHighlight,
        val score: Double
    )
}
