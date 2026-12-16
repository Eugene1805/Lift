package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetDataValidatorTest {

    private val validator = SetDataValidator()

    private fun exercise(
        name: String = "Bench Press",
        category: ExerciseCategory = ExerciseCategory.BARBELL,
        measureType: MeasureType = MeasureType.REPS_AND_WEIGHT,
        bodyParts: List<BodyPart> = listOf(BodyPart.CHEST)
    ) = Exercise(
        id = "ex-1",
        name = name,
        category = category,
        measureType = measureType,
        instructions = "",
        imagePath = "",
        bodyParts = bodyParts
    )

    private fun set(weight: Double = 0.0, reps: Int = 10) = WorkoutSet(
        id = "set-1",
        weight = weight,
        reps = reps
    )

    @Test
    fun `normal bench press within history range returns null`() {
        val result = validator.validate(
            exercise = exercise(),
            set = set(weight = 80.0, reps = 10),
            unit = WeightUnit.KG,
            historicalSets = listOf(set(weight = 75.0, reps = 10))
        )
        assertNull(result)
    }

    @Test
    fun `500kg bench press triggers ExtremeWeight`() {
        val result = validator.validate(
            exercise = exercise(),
            set = set(weight = 500.0, reps = 5),
            unit = WeightUnit.KG,
            historicalSets = listOf(set(weight = 80.0, reps = 8))
        )
        assertTrue(result is SetValidationWarning.ExtremeWeight)
        assertEquals(500.0, (result as SetValidationWarning.ExtremeWeight).enteredWeight, 0.01)
    }

    @Test
    fun `450kg machine leg press is allowed without warning`() {
        val legPress = exercise(
            name = "Leg Press",
            category = ExerciseCategory.MACHINE,
            bodyParts = listOf(BodyPart.QUADRICEPS, BodyPart.LEGS)
        )
        val result = validator.validate(
            exercise = legPress,
            set = set(weight = 450.0, reps = 10),
            unit = WeightUnit.KG,
            historicalSets = emptyList()
        )
        assertNull(result)
    }

    @Test
    fun `650kg machine leg press triggers ExtremeWeight`() {
        val legPress = exercise(
            name = "Leg Press",
            category = ExerciseCategory.MACHINE,
            bodyParts = listOf(BodyPart.QUADRICEPS, BodyPart.LEGS)
        )
        val result = validator.validate(
            exercise = legPress,
            set = set(weight = 650.0, reps = 8),
            unit = WeightUnit.KG,
            historicalSets = emptyList()
        )
        assertTrue(result is SetValidationWarning.ExtremeWeight)
    }

    @Test
    fun `120kg dumbbell lateral raise triggers ExtremeWeight`() {
        val latRaise = exercise(
            name = "Lateral Raise",
            category = ExerciseCategory.DUMBBELL,
            bodyParts = listOf(BodyPart.SIDE_DELTS)
        )
        val result = validator.validate(
            exercise = latRaise,
            set = set(weight = 120.0, reps = 12),
            unit = WeightUnit.KG,
            historicalSets = emptyList()
        )
        assertTrue(result is SetValidationWarning.ExtremeWeight)
    }

    @Test
    fun `lbs unit converts accurately before validating`() {
        val normal = validator.validate(
            exercise = exercise(),
            set = set(weight = 225.0, reps = 5),
            unit = WeightUnit.LBS,
            historicalSets = emptyList()
        )
        assertNull(normal)

        val extreme = validator.validate(
            exercise = exercise(),
            set = set(weight = 700.0, reps = 5),
            unit = WeightUnit.LBS,
            historicalSets = emptyList()
        )
        assertTrue(extreme is SetValidationWarning.ExtremeWeight)
        assertEquals(WeightUnit.LBS, (extreme as SetValidationWarning.ExtremeWeight).unit)
    }

    @Test
    fun `sudden double weight jump over 40kg triggers SuddenWeightJump`() {
        val result = validator.validate(
            exercise = exercise(),
            set = set(weight = 200.0, reps = 5),
            unit = WeightUnit.KG,
            historicalSets = listOf(set(weight = 80.0, reps = 8))
        )
        assertTrue(result is SetValidationWarning.SuddenWeightJump)
        val jump = result as SetValidationWarning.SuddenWeightJump
        assertEquals(200.0, jump.enteredWeight, 0.01)
        assertEquals(80.0, jump.previousBestWeight, 0.01)
    }

    @Test
    fun `lightweight triple jump under 40kg delta returns null`() {
        val latRaise = exercise(
            name = "Lateral Raise",
            category = ExerciseCategory.DUMBBELL,
            bodyParts = listOf(BodyPart.SIDE_DELTS)
        )
        val result = validator.validate(
            exercise = latRaise,
            set = set(weight = 15.0, reps = 12),
            unit = WeightUnit.KG,
            historicalSets = listOf(set(weight = 5.0, reps = 12))
        )
        assertNull(result)
    }

    @Test
    fun `extreme reps over 100 triggers ExtremeReps while 30 reps returns null`() {
        assertNull(
            validator.validate(
                exercise = exercise(measureType = MeasureType.REPS_ONLY),
                set = set(weight = 0.0, reps = 30),
                unit = WeightUnit.KG,
                historicalSets = emptyList()
            )
        )

        val warning = validator.validate(
            exercise = exercise(measureType = MeasureType.REPS_ONLY),
            set = set(weight = 0.0, reps = 120),
            unit = WeightUnit.KG,
            historicalSets = emptyList()
        )
        assertTrue(warning is SetValidationWarning.ExtremeReps)
        assertEquals(120, (warning as SetValidationWarning.ExtremeReps).enteredReps)
    }

    @Test
    fun `time and distance exercises ignore weight and reps thresholds`() {
        val plank = exercise(
            name = "Plank",
            category = ExerciseCategory.DURATION,
            measureType = MeasureType.TIME,
            bodyParts = listOf(BodyPart.CORE)
        )
        val run = exercise(
            name = "Running",
            category = ExerciseCategory.CARDIO,
            measureType = MeasureType.DISTANCE_TIME,
            bodyParts = listOf(BodyPart.CARDIO)
        )

        assertNull(validator.validate(plank, set(weight = 999.0, reps = 999), WeightUnit.KG, emptyList()))
        assertNull(validator.validate(run, set(weight = 999.0, reps = 999), WeightUnit.KG, emptyList()))
    }
}
