package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSet
import javax.inject.Inject

/**
 * Non-blocking sanity check result for a set about to be marked complete.
 */
sealed interface SetValidationWarning {
    data class ExtremeWeight(
        val enteredWeight: Double,
        val unit: WeightUnit,
        val exerciseName: String
    ) : SetValidationWarning

    data class SuddenWeightJump(
        val enteredWeight: Double,
        val previousBestWeight: Double,
        val unit: WeightUnit,
        val exerciseName: String
    ) : SetValidationWarning

    data class ExtremeReps(
        val enteredReps: Int,
        val exerciseName: String
    ) : SetValidationWarning
}

/**
 * Evaluates whether a logged set contains an outlier weight or rep count (e.g. typo like 500 kg bench press)
 * so the UI can ask for confirmation without ever blocking legitimate lifts.
 */
class SetDataValidator @Inject constructor() {

    fun validate(
        exercise: Exercise,
        set: WorkoutSet,
        unit: WeightUnit,
        historicalSets: List<WorkoutSet>
    ): SetValidationWarning? {
        if (exercise.measureType == MeasureType.TIME || exercise.measureType == MeasureType.DISTANCE_TIME) {
            return null
        }

        if (exercise.measureType == MeasureType.REPS_AND_WEIGHT && set.weight > 0.0) {
            validateWeight(exercise, set.weight, unit, historicalSets)?.let { return it }
        }

        val tracksReps = exercise.measureType == MeasureType.REPS_AND_WEIGHT ||
            exercise.measureType == MeasureType.REPS_ONLY
        if (tracksReps && set.reps >= EXTREME_REPS_THRESHOLD) {
            return SetValidationWarning.ExtremeReps(
                enteredReps = set.reps,
                exerciseName = exercise.name
            )
        }

        return null
    }

    private fun validateWeight(
        exercise: Exercise,
        enteredWeight: Double,
        unit: WeightUnit,
        historicalSets: List<WorkoutSet>
    ): SetValidationWarning? {
        val weightKg = toKg(enteredWeight, unit)
        if (weightKg > maxPlausibleKg(exercise)) {
            return SetValidationWarning.ExtremeWeight(
                enteredWeight = enteredWeight,
                unit = unit,
                exerciseName = exercise.name
            )
        }

        val previousBest = historicalSets.filter { it.weight > 0.0 }.maxOfOrNull { it.weight }
        if (previousBest != null) {
            val prevBestKg = toKg(previousBest, unit)
            val isUnusuallyLargeJump = prevBestKg >= MIN_HISTORY_KG_FOR_JUMP &&
                weightKg >= prevBestKg * JUMP_MULTIPLIER &&
                (weightKg - prevBestKg) >= MIN_ABSOLUTE_JUMP_KG
            if (isUnusuallyLargeJump) {
                return SetValidationWarning.SuddenWeightJump(
                    enteredWeight = enteredWeight,
                    previousBestWeight = previousBest,
                    unit = unit,
                    exerciseName = exercise.name
                )
            }
        }

        return null
    }

    private fun maxPlausibleKg(exercise: Exercise): Double {
        val parts = exercise.bodyParts
        return when {
            parts.any { it in LOWER_BODY_PARTS } ->
                if (exercise.category == ExerciseCategory.MACHINE) MACHINE_LOWER_MAX_KG else FREE_LOWER_MAX_KG
            parts.any { it in UPPER_COMPOUND_PARTS } -> UPPER_COMPOUND_MAX_KG
            parts.any { it in ISOLATION_PARTS } ->
                if (exercise.category == ExerciseCategory.DUMBBELL) DUMBBELL_ISOLATION_MAX_KG else GENERAL_ISOLATION_MAX_KG
            else -> DEFAULT_MAX_KG
        }
    }

    private fun toKg(value: Double, unit: WeightUnit): Double =
        if (unit == WeightUnit.LBS) WeightConverter.lbsToKg(value) else value

    private companion object {
        const val EXTREME_REPS_THRESHOLD = 100
        const val MIN_HISTORY_KG_FOR_JUMP = 10.0
        const val JUMP_MULTIPLIER = 2.0
        const val MIN_ABSOLUTE_JUMP_KG = 40.0

        const val MACHINE_LOWER_MAX_KG = 600.0
        const val FREE_LOWER_MAX_KG = 400.0
        const val UPPER_COMPOUND_MAX_KG = 300.0
        const val DUMBBELL_ISOLATION_MAX_KG = 100.0
        const val GENERAL_ISOLATION_MAX_KG = 200.0
        const val DEFAULT_MAX_KG = 300.0

        val LOWER_BODY_PARTS = setOf(
            BodyPart.LEGS,
            BodyPart.QUADRICEPS,
            BodyPart.HAMSTRINGS,
            BodyPart.GLUTES,
            BodyPart.FULL_BODY
        )

        val UPPER_COMPOUND_PARTS = setOf(
            BodyPart.CHEST,
            BodyPart.BACK,
            BodyPart.LATS,
            BodyPart.TRAPS,
            BodyPart.LOWER_BACK
        )

        val ISOLATION_PARTS = setOf(
            BodyPart.BICEPS,
            BodyPart.TRICEPS,
            BodyPart.FOREARMS,
            BodyPart.SHOULDERS,
            BodyPart.FRONT_DELTS,
            BodyPart.SIDE_DELTS,
            BodyPart.REAR_DELTS,
            BodyPart.ARMS,
            BodyPart.CALVES,
            BodyPart.NECK,
            BodyPart.CORE
        )
    }
}
