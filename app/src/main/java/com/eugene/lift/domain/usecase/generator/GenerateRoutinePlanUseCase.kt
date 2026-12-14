package com.eugene.lift.domain.usecase.generator

import com.eugene.lift.core.util.SafeExecutor
import com.eugene.lift.domain.error.AppResult
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.GeneratedRoutinePlan
import com.eugene.lift.domain.model.RoutineDayTitleKey
import com.eugene.lift.domain.model.RoutineGeneratorRequest
import com.eugene.lift.domain.model.TemplateExercise
import com.eugene.lift.domain.repository.ExerciseRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Generates an editable multi-day [GeneratedRoutinePlan] from the locally seeded exercise catalog.
 */
class GenerateRoutinePlanUseCase @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val engine: RoutineGeneratorEngine,
    private val safeExecutor: SafeExecutor
) {
    suspend operator fun invoke(
        request: RoutineGeneratorRequest,
        folderName: String,
        folderColor: String,
        dayTitleResolver: (RoutineDayTitleKey) -> String
    ): AppResult<GeneratedRoutinePlan> {
        return safeExecutor.execute {
            val catalog = exerciseRepository.getExercises().first()
            require(catalog.isNotEmpty()) { "Exercise catalog is empty" }
            engine.generate(
                request = request,
                catalog = catalog,
                folderName = folderName,
                folderColor = folderColor,
                dayTitleResolver = dayTitleResolver
            )
        }
    }

    suspend fun findAlternativeExercise(
        currentExercise: Exercise,
        dayExercises: List<TemplateExercise>,
        attempt: Int
    ): AppResult<Exercise> {
        return safeExecutor.execute {
            val catalog = exerciseRepository.getExercises().first()
            val replacement = engine.suggestAlternative(
                currentExercise = currentExercise,
                dayExercises = dayExercises,
                catalog = catalog,
                attempt = attempt
            )
            replacement ?: throw IllegalStateException("No alternative exercise available")
        }
    }
}
