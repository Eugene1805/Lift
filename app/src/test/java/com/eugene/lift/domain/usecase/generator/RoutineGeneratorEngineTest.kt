package com.eugene.lift.domain.usecase.generator

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.ExperienceLevel
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.MuscleFocus
import com.eugene.lift.domain.model.RoutineGeneratorRequest
import com.eugene.lift.domain.model.SessionDuration
import com.eugene.lift.domain.model.SplitType
import com.eugene.lift.domain.model.TrainingGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineGeneratorEngineTest {

    private val engine = RoutineGeneratorEngine()

    private val richCatalog: List<Exercise> = listOf(
        // Chest
        ex("chest_barbell", "Bench Press (Barbell)", ExerciseCategory.BARBELL, listOf(BodyPart.CHEST, BodyPart.TRICEPS, BodyPart.FRONT_DELTS)),
        ex("chest_db", "Incline Dumbbell Press", ExerciseCategory.DUMBBELL, listOf(BodyPart.CHEST, BodyPart.FRONT_DELTS, BodyPart.TRICEPS)),
        ex("chest_machine", "Cable Fly", ExerciseCategory.MACHINE, listOf(BodyPart.CHEST, BodyPart.FRONT_DELTS)),
        ex("chest_bw", "Push-up", ExerciseCategory.BODYWEIGHT, listOf(BodyPart.CHEST, BodyPart.TRICEPS, BodyPart.CORE), MeasureType.REPS_ONLY),
        // Back (Lats / Traps / Lower Back)
        ex("back_barbell", "Barbell Row", ExerciseCategory.BARBELL, listOf(BodyPart.LATS, BodyPart.TRAPS, BodyPart.BICEPS, BodyPart.REAR_DELTS)),
        ex("back_machine", "Lat Pulldown", ExerciseCategory.MACHINE, listOf(BodyPart.LATS, BodyPart.BICEPS, BodyPart.REAR_DELTS)),
        ex("back_db", "Single-Arm Dumbbell Row", ExerciseCategory.DUMBBELL, listOf(BodyPart.LATS, BodyPart.REAR_DELTS, BodyPart.BICEPS)),
        ex("back_trap", "Barbell Shrug", ExerciseCategory.BARBELL, listOf(BodyPart.TRAPS)),
        ex("seed_deadlift", "Deadlift (Barbell)", ExerciseCategory.BARBELL, listOf(BodyPart.LOWER_BACK, BodyPart.GLUTES, BodyPart.HAMSTRINGS, BodyPart.TRAPS)),
        // Shoulders
        ex("sh_barbell", "Overhead Press (Barbell)", ExerciseCategory.BARBELL, listOf(BodyPart.FRONT_DELTS, BodyPart.SIDE_DELTS, BodyPart.TRICEPS)),
        ex("sh_db", "Dumbbell Shoulder Press", ExerciseCategory.DUMBBELL, listOf(BodyPart.FRONT_DELTS, BodyPart.SIDE_DELTS, BodyPart.TRICEPS)),
        ex("sh_lat", "Lateral Raise (Dumbbell)", ExerciseCategory.DUMBBELL, listOf(BodyPart.SIDE_DELTS)),
        ex("sh_rear", "Face Pull", ExerciseCategory.MACHINE, listOf(BodyPart.REAR_DELTS, BodyPart.TRAPS)),
        // Arms
        ex("bi_barbell", "Barbell Curl", ExerciseCategory.BARBELL, listOf(BodyPart.BICEPS, BodyPart.FOREARMS)),
        ex("bi_db", "Hammer Curl", ExerciseCategory.DUMBBELL, listOf(BodyPart.BICEPS, BodyPart.FOREARMS)),
        ex("tri_cable", "Tricep Pushdown", ExerciseCategory.MACHINE, listOf(BodyPart.TRICEPS)),
        ex("tri_db", "Overhead Tricep Extension", ExerciseCategory.DUMBBELL, listOf(BodyPart.TRICEPS)),
        // Quads
        ex("seed_squat", "Back Squat", ExerciseCategory.BARBELL, listOf(BodyPart.QUADRICEPS, BodyPart.GLUTES, BodyPart.HAMSTRINGS, BodyPart.CORE)),
        ex("quad_machine", "Leg Press", ExerciseCategory.MACHINE, listOf(BodyPart.QUADRICEPS, BodyPart.GLUTES, BodyPart.HAMSTRINGS)),
        ex("quad_ext", "Leg Extension", ExerciseCategory.MACHINE, listOf(BodyPart.QUADRICEPS)),
        ex("adductors_machine", "Hip Adduction", ExerciseCategory.MACHINE, listOf(BodyPart.ADDUCTORS)),
        // Posterior Chain
        ex("post_deadlift", "Romanian Deadlift", ExerciseCategory.BARBELL, listOf(BodyPart.HAMSTRINGS, BodyPart.GLUTES, BodyPart.LOWER_BACK)),
        ex("post_hip", "Barbell Hip Thrust", ExerciseCategory.BARBELL, listOf(BodyPart.GLUTES, BodyPart.HAMSTRINGS)),
        ex("post_curl", "Seated Leg Curl", ExerciseCategory.MACHINE, listOf(BodyPart.HAMSTRINGS)),
        // Calves & Core
        ex("calves_stand", "Standing Calf Raise", ExerciseCategory.MACHINE, listOf(BodyPart.CALVES)),
        ex("calves_seat", "Seated Calf Raise", ExerciseCategory.MACHINE, listOf(BodyPart.CALVES)),
        ex("core_ab", "Ab Wheel Rollout", ExerciseCategory.BODYWEIGHT, listOf(BodyPart.CORE), MeasureType.REPS_ONLY),
        ex("core_cable", "Cable Crunch", ExerciseCategory.MACHINE, listOf(BodyPart.CORE)),
        // Cardio (must be excluded when strength/resistance catalog is present)
        ex("cardio_run", "Treadmill Run", ExerciseCategory.CARDIO, listOf(BodyPart.CARDIO), MeasureType.DISTANCE_TIME)
    )

    @Test
    fun `forDays maps expected split structure for 2 through 6 days`() {
        val expectations = mapOf(
            2 to (SplitType.FULL_BODY to 2),
            3 to (SplitType.FULL_BODY to 3),
            4 to (SplitType.UPPER_LOWER to 4),
            5 to (SplitType.UPPER_LOWER_PPL to 5),
            6 to (SplitType.PUSH_PULL_LEGS to 6)
        )

        expectations.forEach { (days, expected) ->
            val plan = engine.generate(
                request = RoutineGeneratorRequest(daysPerWeek = days),
                catalog = richCatalog,
                folderName = "Split $days",
                folderColor = "#2196F3",
                dayTitleResolver = { it.name }
            )
            assertEquals(expected.first, plan.splitType)
            assertEquals(expected.second, plan.days.size)
        }
    }

    @Test
    fun `duration scales exercise count per day cleanly without intra-day duplicates or cardio`() {
        val countsByDuration = listOf(
            SessionDuration.SHORT_30 to 4,
            SessionDuration.MEDIUM_45 to 5,
            SessionDuration.STANDARD_60 to 6,
            SessionDuration.LONG_90 to 8
        )

        countsByDuration.forEach { (duration, expectedCount) ->
            val plan = engine.generate(
                request = RoutineGeneratorRequest(daysPerWeek = 4, duration = duration),
                catalog = richCatalog,
                folderName = "Test",
                folderColor = "#2196F3",
                dayTitleResolver = { it.name }
            )
            plan.days.forEach { day ->
                assertEquals(expectedCount, day.exercises.size)
                val ids = day.exercises.map { it.exercise.id }
                assertEquals(ids.size, ids.distinct().size)
                assertTrue(day.exercises.none { it.exercise.category == ExerciseCategory.CARDIO })
            }
        }
    }

    @Test
    fun `goals configure appropriate rep ranges and rest timers`() {
        val strengthPlan = engine.generate(
            request = RoutineGeneratorRequest(goal = TrainingGoal.STRENGTH, daysPerWeek = 3),
            catalog = richCatalog,
            folderName = "Strength",
            folderColor = "#2196F3",
            dayTitleResolver = { it.name }
        )
        val endurancePlan = engine.generate(
            request = RoutineGeneratorRequest(goal = TrainingGoal.ENDURANCE_RECOMP, daysPerWeek = 3),
            catalog = richCatalog,
            folderName = "Endurance",
            folderColor = "#2196F3",
            dayTitleResolver = { it.name }
        )

        val strengthFirst = strengthPlan.days.first().exercises.first()
        val enduranceFirst = endurancePlan.days.first().exercises.first()
        assertEquals("4-6", strengthFirst.targetReps)
        assertEquals(150, strengthFirst.restTimerSeconds)
        assertEquals("12-15", enduranceFirst.targetReps)
        assertEquals(60, enduranceFirst.restTimerSeconds)
    }

    @Test
    fun `priority muscles boost set volume and generation varies cleanly with seed`() {
        val baseRequest = RoutineGeneratorRequest(
            goal = TrainingGoal.HYPERTROPHY,
            daysPerWeek = 4,
            duration = SessionDuration.STANDARD_60,
            level = ExperienceLevel.INTERMEDIATE,
            priorityMuscles = setOf(MuscleFocus.CHEST),
            variationSeed = 0
        )

        val planA1 = engine.generate(baseRequest, richCatalog, "Plan A", "#2196F3") { it.name }
        val planA2 = engine.generate(baseRequest, richCatalog, "Plan A", "#2196F3") { it.name }
        val planVaried = engine.generate(baseRequest.copy(variationSeed = 1), richCatalog, "Plan A", "#2196F3") { it.name }

        // Deterministic on seed 0
        assertEquals(
            planA1.days.flatMap { d -> d.exercises.map { it.exercise.id } },
            planA2.days.flatMap { d -> d.exercises.map { it.exercise.id } }
        )

        // Chest priority raises Chest compound sets from 4 -> 5 for intermediate hypertrophy
        val upperFirstChest = planA1.days.first().exercises.first { BodyPart.CHEST in it.exercise.bodyParts }
        assertEquals(5, upperFirstChest.targetSets)

        // Lower back primary hinge exercises must not appear on Upper A even with Back priority
        val upperWithBackPriority = engine.generate(
            baseRequest.copy(priorityMuscles = setOf(MuscleFocus.CHEST, MuscleFocus.BACK)),
            richCatalog,
            "Upper/Lower",
            "#2196F3"
        ) { it.name }
        val upperExercises = upperWithBackPriority.days.first().exercises
        assertTrue(upperExercises.none { it.exercise.id == "seed_deadlift" })
        val lowerFirstExercise = upperWithBackPriority.days[1].exercises.first().exercise
        assertEquals("seed_squat", lowerFirstExercise.id)
        assertNotEquals("adductors_machine", lowerFirstExercise.id)

        // Upper A and Upper B vary exercise choices across the week
        val upperADay = planA1.days[0].exercises.map { it.exercise.id }.toSet()
        val upperBDay = planA1.days[2].exercises.map { it.exercise.id }.toSet()
        assertTrue(upperADay != upperBDay)

        // Variation seed rotates selections
        assertNotEquals(
            planA1.days.flatMap { d -> d.exercises.map { it.exercise.id } },
            planVaried.days.flatMap { d -> d.exercises.map { it.exercise.id } }
        )
    }

    @Test
    fun `suggestAlternative finds unused exercise targeting same muscle group`() {
        val plan = engine.generate(
            request = RoutineGeneratorRequest(daysPerWeek = 4),
            catalog = richCatalog,
            folderName = "Test",
            folderColor = "#2196F3",
            dayTitleResolver = { it.name }
        )
        val day = plan.days.first()
        val firstExercise = day.exercises.first()

        val replacement = engine.suggestAlternative(
            currentExercise = firstExercise.exercise,
            dayExercises = day.exercises,
            catalog = richCatalog,
            attempt = 0
        )

        assertNotNull(replacement)
        assertNotEquals(firstExercise.exercise.id, replacement!!.id)
        assertTrue(day.exercises.none { it.exercise.id == replacement.id })
    }

    @Test
    fun `minimal catalog degrades gracefully without crashing`() {
        val tinyCatalog = listOf(
            ex("only_one", "Single Lift", ExerciseCategory.BARBELL, listOf(BodyPart.FULL_BODY))
        )
        val plan = engine.generate(
            request = RoutineGeneratorRequest(daysPerWeek = 2, duration = SessionDuration.STANDARD_60),
            catalog = tinyCatalog,
            folderName = "Minimal",
            folderColor = "#2196F3",
            dayTitleResolver = { it.name }
        )

        assertEquals(2, plan.days.size)
        plan.days.forEach { day ->
            assertEquals(1, day.exercises.size)
            assertEquals("only_one", day.exercises.first().exercise.id)
        }
    }

    @Test
    fun `alphabetically sorted Room bodyParts preserve accurate split and swap classification`() {
        val roomSortedCatalog = richCatalog.map { exercise ->
            exercise.copy(bodyParts = exercise.bodyParts.sortedBy { it.name })
        }

        val plan = engine.generate(
            request = RoutineGeneratorRequest(
                goal = TrainingGoal.HYPERTROPHY,
                daysPerWeek = 4,
                duration = SessionDuration.STANDARD_60,
                level = ExperienceLevel.INTERMEDIATE,
                priorityMuscles = setOf(MuscleFocus.CHEST, MuscleFocus.BACK),
                variationSeed = 0
            ),
            catalog = roomSortedCatalog,
            folderName = "Room Sorted",
            folderColor = "#2196F3",
            dayTitleResolver = { it.name }
        )

        val upperA = plan.days[0].exercises.map { it.exercise.id }
        assertTrue("seed_deadlift" !in upperA)
        assertTrue(upperA.contains("chest_barbell"))
        assertTrue(upperA.contains("back_barbell") || upperA.contains("back_machine"))

        val lowerA = plan.days[1]
        assertEquals("seed_squat", lowerA.exercises.first().exercise.id)
        assertTrue(lowerA.exercises.any { it.exercise.id in setOf("seed_deadlift", "post_deadlift", "post_hip") })

        val squatSwap = engine.suggestAlternative(
            currentExercise = lowerA.exercises.first().exercise,
            dayExercises = lowerA.exercises,
            catalog = roomSortedCatalog,
            attempt = 0
        )
        assertNotNull(squatSwap)
        assertTrue(BodyPart.QUADRICEPS in squatSwap!!.bodyParts)
    }

    private fun ex(
        id: String,
        name: String,
        category: ExerciseCategory,
        bodyParts: List<BodyPart>,
        measureType: MeasureType = MeasureType.REPS_AND_WEIGHT
    ) = Exercise(
        id = id,
        name = name,
        category = category,
        measureType = measureType,
        instructions = "",
        imagePath = null,
        bodyParts = bodyParts,
        seedKey = id
    )
}
