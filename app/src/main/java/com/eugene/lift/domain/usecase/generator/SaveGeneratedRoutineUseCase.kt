package com.eugene.lift.domain.usecase.generator

import com.eugene.lift.core.util.SafeExecutor
import com.eugene.lift.domain.error.AppError
import com.eugene.lift.domain.error.AppResult
import com.eugene.lift.domain.model.Folder
import com.eugene.lift.domain.model.GeneratedRoutinePlan
import com.eugene.lift.domain.model.WorkoutTemplate
import com.eugene.lift.domain.repository.FolderRepository
import com.eugene.lift.domain.repository.TemplateRepository
import java.util.UUID
import javax.inject.Inject

/**
 * Persists a confirmed [GeneratedRoutinePlan] as a [Folder] containing one [WorkoutTemplate] per day.
 */
class SaveGeneratedRoutineUseCase @Inject constructor(
    private val folderRepository: FolderRepository,
    private val templateRepository: TemplateRepository,
    private val safeExecutor: SafeExecutor
) {
    suspend operator fun invoke(plan: GeneratedRoutinePlan): AppResult<String> {
        val trimmedFolderName = plan.folderName.trim()
        val hasInvalidDay = plan.days.any { day ->
            day.name.isBlank() || day.exercises.isEmpty()
        }
        if (trimmedFolderName.isBlank() || plan.days.isEmpty() || hasInvalidDay) {
            return AppResult.Error(AppError.Validation)
        }

        val folder = Folder(
            id = UUID.randomUUID().toString(),
            name = trimmedFolderName,
            color = plan.folderColor
        )

        return safeExecutor.execute {
            folderRepository.createFolder(folder)
            plan.days.forEachIndexed { dayIndex, day ->
                val normalizedExercises = day.exercises.mapIndexed { exIndex, templateExercise ->
                    templateExercise.copy(orderIndex = exIndex)
                }
                val template = WorkoutTemplate(
                    id = UUID.randomUUID().toString(),
                    name = day.name.trim(),
                    exercises = normalizedExercises,
                    folderId = folder.id,
                    sortOrder = dayIndex
                )
                templateRepository.saveTemplate(template)
            }
            folder.id
        }
    }
}
