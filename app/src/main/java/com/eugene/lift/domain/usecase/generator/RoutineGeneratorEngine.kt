package com.eugene.lift.domain.usecase.generator

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.ExperienceLevel
import com.eugene.lift.domain.model.GeneratedRoutineDay
import com.eugene.lift.domain.model.GeneratedRoutinePlan
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.MuscleFocus
import com.eugene.lift.domain.model.RoutineDayTitleKey
import com.eugene.lift.domain.model.RoutineGeneratorRequest
import com.eugene.lift.domain.model.TemplateExercise
import com.eugene.lift.domain.model.TrainingGoal
import java.util.UUID
import javax.inject.Inject

private data class ExercisePrescription(
    val targetSets: Int,
    val targetReps: String,
    val restTimerSeconds: Int
)

/**
 * Deterministic, offline engine that builds multi-day training plans from the local exercise catalog.
 *
 * Uses order-independent set matching on [Exercise.bodyParts] because Room's `GROUP_CONCAT` returns
 * cross-referenced body parts sorted alphabetically rather than in primary-to-secondary order.
 */
class RoutineGeneratorEngine @Inject constructor() {

    fun generate(
        request: RoutineGeneratorRequest,
        catalog: List<Exercise>,
        folderName: String,
        folderColor: String,
        dayTitleResolver: (RoutineDayTitleKey) -> String
    ): GeneratedRoutinePlan {
        val eligible = filterEligibleCatalog(catalog)
        val split = RoutineSplitBlueprint.forDays(request.daysPerWeek)
        val usedInSplit = mutableSetOf<String>()

        val days = split.days.mapIndexed { dayIndex, dayBlueprint ->
            val slots = RoutineSplitBlueprint.resolveSlots(
                day = dayBlueprint,
                duration = request.duration,
                priorityMuscles = request.priorityMuscles
            )
            val usedInDay = mutableSetOf<String>()
            val templateExercises = mutableListOf<TemplateExercise>()

            slots.forEachIndexed { slotIndex, slot ->
                val picked = pickExerciseForSlot(
                    candidates = eligible,
                    slot = slot,
                    level = request.level,
                    usedInDay = usedInDay,
                    usedInSplit = usedInSplit,
                    variationOffset = if (request.variationSeed == 0) 0 else request.variationSeed + dayIndex + slotIndex
                ) ?: return@forEachIndexed

                usedInDay += picked.id
                usedInSplit += picked.id
                val prescription = computePrescription(
                    goal = request.goal,
                    level = request.level,
                    role = slot.role,
                    isPriority = slot.focus in request.priorityMuscles
                )
                templateExercises += TemplateExercise(
                    id = UUID.randomUUID().toString(),
                    exercise = picked,
                    orderIndex = templateExercises.size,
                    targetSets = prescription.targetSets,
                    targetReps = prescription.targetReps,
                    restTimerSeconds = prescription.restTimerSeconds
                )
            }

            GeneratedRoutineDay(
                id = UUID.randomUUID().toString(),
                dayNumber = dayBlueprint.dayNumber,
                titleKey = dayBlueprint.titleKey,
                name = dayTitleResolver(dayBlueprint.titleKey),
                focusAreas = dayBlueprint.focusAreas,
                exercises = templateExercises
            )
        }

        return GeneratedRoutinePlan(
            splitType = split.splitType,
            folderName = folderName,
            folderColor = folderColor,
            days = days
        )
    }

    /**
     * Suggests a deterministic alternative exercise targeting the same primary muscle focus.
     */
    fun suggestAlternative(
        currentExercise: Exercise,
        dayExercises: List<TemplateExercise>,
        catalog: List<Exercise>,
        attempt: Int
    ): Exercise? {
        val eligible = filterEligibleCatalog(catalog)
        val usedInDay = dayExercises.map { it.exercise.id }.toSet()
        val inferredFocus = inferMuscleFocus(currentExercise)
        val targetRole = if (isCompound(currentExercise)) SlotRole.COMPOUND else SlotRole.ISOLATION
        val dummySlot = ExerciseSlot(
            targetBodyParts = inferredFocus.primaryBodyParts,
            role = targetRole,
            focus = inferredFocus
        )

        val alternatives = eligible
            .filter { it.id != currentExercise.id && it.id !in usedInDay }
            .sortedWith(
                compareByDescending<Exercise> { scoreCandidate(it, dummySlot, ExperienceLevel.INTERMEDIATE, emptySet(), emptySet()) }
                    .thenBy { it.seedKey ?: it.name }
                    .thenBy { it.id }
            )

        if (alternatives.isEmpty()) return null
        val topPool = alternatives.take(6)
        return topPool[attempt.coerceAtLeast(0) % topPool.size]
    }

    private fun pickExerciseForSlot(
        candidates: List<Exercise>,
        slot: ExerciseSlot,
        level: ExperienceLevel,
        usedInDay: Set<String>,
        usedInSplit: Set<String>,
        variationOffset: Int
    ): Exercise? {
        val ranked = candidates
            .asSequence()
            .filter { it.id !in usedInDay }
            .map { exercise -> exercise to scoreCandidate(exercise, slot, level, usedInDay, usedInSplit) }
            .sortedWith(
                compareByDescending<Pair<Exercise, Int>> { it.second }
                    .thenBy { it.first.seedKey ?: it.first.name }
                    .thenBy { it.first.id }
            )
            .toList()

        if (ranked.isEmpty()) return null
        if (variationOffset == 0) return ranked.first().first

        val bestScore = ranked.first().second
        val nearBest = ranked.filter { bestScore - it.second <= 25 }.take(4)
        return nearBest[variationOffset % nearBest.size].first
    }

    private fun scoreCandidate(
        exercise: Exercise,
        slot: ExerciseSlot,
        level: ExperienceLevel,
        usedInDay: Set<String>,
        usedInSplit: Set<String>
    ): Int {
        var score = muscleFocusScore(exercise.bodyParts.toSet(), slot.focus)

        val compound = isCompound(exercise)
        if ((slot.role == SlotRole.COMPOUND) == compound) {
            score += 35
        }

        score += levelAffinityBonus(exercise.category, compound, level)
        if (exercise.seedKey in STAPLE_SEED_KEYS) score += 20

        if (exercise.id in usedInDay) score -= 1000
        if (exercise.id in usedInSplit) score -= 180
        return score
    }

    private fun inferMuscleFocus(exercise: Exercise): MuscleFocus {
        val parts = exercise.bodyParts.toSet()
        return MuscleFocus.entries.maxByOrNull { muscleFocusScore(parts, it) } ?: MuscleFocus.CHEST
    }

    private fun muscleFocusScore(parts: Set<BodyPart>, focus: MuscleFocus): Int {
        return when (focus) {
            MuscleFocus.CHEST ->
                if (BodyPart.CHEST in parts && BodyPart.QUADRICEPS !in parts && BodyPart.HAMSTRINGS !in parts) 100 else -120
            MuscleFocus.BACK -> when {
                BodyPart.GLUTES in parts || BodyPart.HAMSTRINGS in parts || BodyPart.QUADRICEPS in parts -> -150
                BodyPart.LATS in parts || BodyPart.BACK in parts -> 100
                BodyPart.TRAPS in parts -> 45
                else -> -120
            }
            MuscleFocus.SHOULDERS -> when {
                BodyPart.CHEST in parts || BodyPart.LATS in parts || BodyPart.QUADRICEPS in parts || BodyPart.HAMSTRINGS in parts || BodyPart.GLUTES in parts -> -120
                parts.any { it in MuscleFocus.SHOULDERS.primaryBodyParts } -> 100
                else -> -120
            }
            MuscleFocus.BICEPS -> when {
                BodyPart.BICEPS in parts && BodyPart.LATS !in parts && BodyPart.BACK !in parts -> 100
                BodyPart.FOREARMS in parts && BodyPart.LATS !in parts && BodyPart.HAMSTRINGS !in parts -> 30
                else -> -120
            }
            MuscleFocus.TRICEPS ->
                if (BodyPart.TRICEPS in parts && BodyPart.CHEST !in parts && BodyPart.FRONT_DELTS !in parts && BodyPart.SIDE_DELTS !in parts) 100 else -120
            MuscleFocus.QUADS ->
                if (BodyPart.QUADRICEPS in parts || BodyPart.LEGS in parts) 100 else -120
            MuscleFocus.POSTERIOR_CHAIN -> when {
                (BodyPart.HAMSTRINGS in parts || BodyPart.GLUTES in parts || BodyPart.LOWER_BACK in parts) && BodyPart.QUADRICEPS !in parts -> 100
                BodyPart.HAMSTRINGS in parts || BodyPart.GLUTES in parts -> 35
                else -> -120
            }
            MuscleFocus.CALVES ->
                if (BodyPart.CALVES in parts && BodyPart.QUADRICEPS !in parts && BodyPart.HAMSTRINGS !in parts) 100 else -120
            MuscleFocus.CORE ->
                if (BodyPart.CORE in parts && BodyPart.QUADRICEPS !in parts && BodyPart.CHEST !in parts && BodyPart.FRONT_DELTS !in parts && BodyPart.HAMSTRINGS !in parts) 100 else -120
        }
    }

    private fun levelAffinityBonus(
        category: ExerciseCategory,
        isCompound: Boolean,
        level: ExperienceLevel
    ): Int {
        return when (level) {
            ExperienceLevel.BEGINNER -> when {
                category == ExerciseCategory.MACHINE || category == ExerciseCategory.DUMBBELL -> 15
                category == ExerciseCategory.BODYWEIGHT && !isCompound -> 10
                else -> 0
            }
            ExperienceLevel.INTERMEDIATE -> when (category) {
                ExerciseCategory.BARBELL, ExerciseCategory.DUMBBELL -> 12
                ExerciseCategory.MACHINE -> 8
                else -> 4
            }
            ExperienceLevel.ADVANCED -> when {
                isCompound && (category == ExerciseCategory.BARBELL || category == ExerciseCategory.WEIGHTED_BODYWEIGHT) -> 16
                category == ExerciseCategory.DUMBBELL || category == ExerciseCategory.MACHINE -> 8
                else -> 4
            }
        }
    }

    private fun isCompound(exercise: Exercise): Boolean {
        val parts = exercise.bodyParts.toSet()
        if (BodyPart.FULL_BODY in parts) return true
        if (parts.none { it in COMPOUND_DRIVER_PARTS }) return false
        return parts.size >= 3 || (exercise.category == ExerciseCategory.BARBELL && parts.size >= 2)
    }

    private fun filterEligibleCatalog(catalog: List<Exercise>): List<Exercise> {
        val filtered = catalog.filter {
            it.category != ExerciseCategory.CARDIO && it.measureType != MeasureType.DISTANCE_TIME
        }
        return filtered.ifEmpty { catalog }
    }

    private fun computePrescription(
        goal: TrainingGoal,
        level: ExperienceLevel,
        role: SlotRole,
        isPriority: Boolean
    ): ExercisePrescription {
        val baseSets = when (goal) {
            TrainingGoal.HYPERTROPHY -> when (level) {
                ExperienceLevel.BEGINNER -> if (role == SlotRole.COMPOUND) 3 else 2
                ExperienceLevel.INTERMEDIATE -> if (role == SlotRole.COMPOUND) 4 else 3
                ExperienceLevel.ADVANCED -> if (role == SlotRole.COMPOUND) 4 else 3
            }
            TrainingGoal.STRENGTH -> when (level) {
                ExperienceLevel.BEGINNER -> if (role == SlotRole.COMPOUND) 3 else 2
                ExperienceLevel.INTERMEDIATE -> if (role == SlotRole.COMPOUND) 4 else 3
                ExperienceLevel.ADVANCED -> if (role == SlotRole.COMPOUND) 5 else 3
            }
            TrainingGoal.ENDURANCE_RECOMP -> when (level) {
                ExperienceLevel.BEGINNER -> 2
                ExperienceLevel.INTERMEDIATE -> 3
                ExperienceLevel.ADVANCED -> if (role == SlotRole.COMPOUND) 4 else 3
            }
        }
        val maxSets = if (level == ExperienceLevel.BEGINNER) 4 else 5
        val adjustedSets = if (isPriority) (baseSets + 1).coerceAtMost(maxSets) else baseSets

        return when (goal) {
            TrainingGoal.HYPERTROPHY -> ExercisePrescription(
                targetSets = adjustedSets,
                targetReps = if (role == SlotRole.COMPOUND) "8-10" else "10-15",
                restTimerSeconds = if (role == SlotRole.COMPOUND) 90 else 60
            )
            TrainingGoal.STRENGTH -> ExercisePrescription(
                targetSets = adjustedSets,
                targetReps = if (role == SlotRole.COMPOUND) "4-6" else "6-8",
                restTimerSeconds = if (role == SlotRole.COMPOUND) 150 else 90
            )
            TrainingGoal.ENDURANCE_RECOMP -> ExercisePrescription(
                targetSets = adjustedSets,
                targetReps = if (role == SlotRole.COMPOUND) "12-15" else "15-20",
                restTimerSeconds = if (role == SlotRole.COMPOUND) 60 else 45
            )
        }
    }

    private companion object {
        val COMPOUND_DRIVER_PARTS = setOf(
            BodyPart.CHEST,
            BodyPart.LATS,
            BodyPart.BACK,
            BodyPart.QUADRICEPS,
            BodyPart.HAMSTRINGS,
            BodyPart.GLUTES,
            BodyPart.FRONT_DELTS,
            BodyPart.LOWER_BACK,
            BodyPart.LEGS,
            BodyPart.FULL_BODY
        )

        val STAPLE_SEED_KEYS = setOf(
            "seed_bench_press",
            "seed_incline_dumbbell_press",
            "seed_incline_bench_barbell",
            "seed_incline_chest_press_machine",
            "seed_cable_fly",
            "seed_barbell_row",
            "seed_lat_pulldown",
            "seed_seated_cable_row",
            "seed_pullup",
            "seed_overhead_press",
            "seed_dumbbell_shoulder_press",
            "seed_lateral_raise",
            "seed_face_pull",
            "seed_squat",
            "seed_leg_press",
            "seed_front_squat",
            "seed_leg_extension",
            "seed_romanian_deadlift",
            "seed_deadlift",
            "seed_hip_thrust",
            "seed_leg_curl",
            "seed_seated_leg_curl",
            "seed_calf_raise",
            "seed_hammer_curl",
            "seed_incline_curl",
            "seed_barbell_curl",
            "seed_tricep_extension",
            "seed_skull_crusher",
            "seed_cable_crunch",
            "seed_hanging_leg_raise",
            "seed_plank"
        )
    }
}
