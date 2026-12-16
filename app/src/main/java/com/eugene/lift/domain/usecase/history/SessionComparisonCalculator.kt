package com.eugene.lift.domain.usecase.history

import com.eugene.lift.domain.model.ExerciseComparisonRow
import com.eugene.lift.domain.model.MetricDelta
import com.eugene.lift.domain.model.SessionComparisonResult
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.WorkoutSession
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Computes side-by-side workout session deltas and suggests the closest prior baseline session.
 */
class SessionComparisonCalculator @Inject constructor() {

    fun suggestBaselineSession(
        target: WorkoutSession,
        allSessions: List<WorkoutSession>
    ): WorkoutSession? {
        val candidates = allSessions.filter { it.id != target.id }
        if (candidates.isEmpty()) return null

        val earlier = candidates
            .filter { it.date.isBefore(target.date) }
            .sortedByDescending { it.date }
        val pool = earlier.ifEmpty { candidates.sortedByDescending { it.date } }

        val targetTemplateId = target.templateId
        if (!targetTemplateId.isNullOrBlank()) {
            pool.firstOrNull { it.templateId == targetTemplateId }?.let { return it }
        }

        pool.firstOrNull { it.name.equals(target.name, ignoreCase = true) }?.let { return it }

        return pool.firstOrNull()
    }

    fun compare(
        left: WorkoutSession,
        right: WorkoutSession
    ): SessionComparisonResult {
        val leftVol = completedVolume(left)
        val rightVol = completedVolume(right)
        val leftSets = completedSetCount(left).toDouble()
        val rightSets = completedSetCount(right).toDouble()
        val leftReps = completedRepCount(left).toDouble()
        val rightReps = completedRepCount(right).toDouble()

        val exerciseRows = buildExerciseRows(left.exercises, right.exercises)

        return SessionComparisonResult(
            leftSession = left,
            rightSession = right,
            volume = metricDelta(leftVol, rightVol),
            totalSets = metricDelta(leftSets, rightSets),
            totalReps = metricDelta(leftReps, rightReps),
            durationSeconds = metricDelta(
                left.durationSeconds.toDouble(),
                right.durationSeconds.toDouble()
            ),
            exerciseRows = exerciseRows
        )
    }

    private fun buildExerciseRows(
        leftExercises: List<SessionExercise>,
        rightExercises: List<SessionExercise>
    ): List<ExerciseComparisonRow> {
        val leftAgg = aggregateExercises(leftExercises)
        val rightAgg = aggregateExercises(rightExercises)

        val sharedIds = rightExercises.map { it.exercise.id }.distinct().filter { it in leftAgg }
        val rightOnlyIds = rightExercises.map { it.exercise.id }.distinct().filter { it !in leftAgg }
        val leftOnlyIds = leftExercises.map { it.exercise.id }.distinct().filter { it !in rightAgg }
        val orderedIds = sharedIds + rightOnlyIds + leftOnlyIds

        return orderedIds.map { exerciseId ->
            val l = leftAgg[exerciseId]
            val r = rightAgg[exerciseId]
            val ref = r?.exercise ?: l!!.exercise
            val lVol = l?.volume
            val rVol = r?.volume
            val volDelta = if (lVol != null && rVol != null) rVol - lVol else null

            ExerciseComparisonRow(
                exerciseId = exerciseId,
                exerciseName = ref.name,
                measureType = ref.measureType,
                leftBestWeight = l?.bestWeight,
                rightBestWeight = r?.bestWeight,
                leftVolume = lVol,
                rightVolume = rVol,
                leftSets = l?.completedSets ?: 0,
                rightSets = r?.completedSets ?: 0,
                volumeDelta = volDelta
            )
        }
    }

    private data class ExerciseAggregate(
        val exercise: com.eugene.lift.domain.model.Exercise,
        val completedSets: Int,
        val bestWeight: Double?,
        val volume: Double
    )

    private fun aggregateExercises(
        exercises: List<SessionExercise>
    ): Map<String, ExerciseAggregate> {
        val grouped = exercises.groupBy { it.exercise.id }
        return grouped.mapValues { (_, entries) ->
            val completedSets = entries.flatMap { it.sets }.filter { it.completed }
            val bestWeight = completedSets.filter { it.weight > 0.0 }.maxOfOrNull { it.weight }
            val volume = completedSets.sumOf { it.weight * it.reps }
            ExerciseAggregate(
                exercise = entries.first().exercise,
                completedSets = completedSets.size,
                bestWeight = bestWeight,
                volume = volume
            )
        }
    }

    private fun metricDelta(left: Double, right: Double): MetricDelta {
        val delta = right - left
        val pct = if (left > 0.0) {
            ((delta / left) * 100.0).roundToInt()
        } else {
            null
        }
        return MetricDelta(
            left = left,
            right = right,
            delta = delta,
            percentDelta = pct
        )
    }

    private fun completedVolume(session: WorkoutSession): Double =
        session.exercises.sumOf { ex ->
            ex.sets.filter { it.completed }.sumOf { it.weight * it.reps }
        }

    private fun completedSetCount(session: WorkoutSession): Int =
        session.exercises.sumOf { ex -> ex.sets.count { it.completed } }

    private fun completedRepCount(session: WorkoutSession): Int =
        session.exercises.sumOf { ex -> ex.sets.filter { it.completed }.sumOf { it.reps } }
}
