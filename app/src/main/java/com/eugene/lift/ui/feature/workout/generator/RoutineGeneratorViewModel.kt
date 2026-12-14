package com.eugene.lift.ui.feature.workout.generator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eugene.lift.R
import com.eugene.lift.domain.error.AppResult
import com.eugene.lift.domain.model.MuscleFocus
import com.eugene.lift.domain.model.RoutineDayTitleKey
import com.eugene.lift.domain.model.RoutineGeneratorRequest
import com.eugene.lift.domain.usecase.generator.GenerateRoutinePlanUseCase
import com.eugene.lift.domain.usecase.generator.SaveGeneratedRoutineUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RoutineGeneratorViewModel @Inject constructor(
    private val generateRoutinePlanUseCase: GenerateRoutinePlanUseCase,
    private val saveGeneratedRoutineUseCase: SaveGeneratedRoutineUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoutineGeneratorUiState())
    val uiState: StateFlow<RoutineGeneratorUiState> = _uiState.asStateFlow()

    private val _effects = Channel<RoutineGeneratorEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val swapAttempts = mutableMapOf<String, Int>()

    fun onEvent(event: RoutineGeneratorUiEvent) {
        when (event) {
            is RoutineGeneratorUiEvent.GoalSelected -> updateRequest { it.copy(goal = event.goal) }
            is RoutineGeneratorUiEvent.DaysSelected -> updateRequest { it.copy(daysPerWeek = event.days.coerceIn(2, 6)) }
            is RoutineGeneratorUiEvent.DurationSelected -> updateRequest { it.copy(duration = event.duration) }
            is RoutineGeneratorUiEvent.LevelSelected -> updateRequest { it.copy(level = event.level) }
            is RoutineGeneratorUiEvent.PriorityMuscleToggled -> togglePriorityMuscle(event.muscle)
            is RoutineGeneratorUiEvent.GenerateClicked -> generatePlan(
                request = _uiState.value.request.copy(variationSeed = 0),
                folderName = event.defaultFolderName,
                folderColor = event.defaultFolderColor,
                dayTitleResolver = event.dayTitleResolver
            )
            is RoutineGeneratorUiEvent.RegenerateClicked -> {
                val nextRequest = _uiState.value.request.copy(
                    variationSeed = _uiState.value.request.variationSeed + 1
                )
                val existingPlan = _uiState.value.generatedPlan
                generatePlan(
                    request = nextRequest,
                    folderName = existingPlan?.folderName?.ifBlank { event.defaultFolderName } ?: event.defaultFolderName,
                    folderColor = existingPlan?.folderColor ?: event.defaultFolderColor,
                    dayTitleResolver = event.dayTitleResolver
                )
            }
            RoutineGeneratorUiEvent.BackToConfigureClicked -> {
                _uiState.update { it.copy(step = GeneratorStep.CONFIGURE, errorRes = null) }
            }
            is RoutineGeneratorUiEvent.FolderNameChanged -> updatePlan { it.copy(folderName = event.name) }
            is RoutineGeneratorUiEvent.FolderColorChanged -> updatePlan { it.copy(folderColor = event.color) }
            is RoutineGeneratorUiEvent.DayRenamed -> renameDay(event.dayId, event.name)
            is RoutineGeneratorUiEvent.ExerciseSetsChanged -> changeExerciseSets(event.dayId, event.exerciseId, event.delta)
            is RoutineGeneratorUiEvent.ExerciseSwapped -> swapExercise(event.dayId, event.exerciseId)
            is RoutineGeneratorUiEvent.ExerciseRemoved -> removeExercise(event.dayId, event.exerciseId)
            RoutineGeneratorUiEvent.SaveSplitClicked -> saveSplit()
            RoutineGeneratorUiEvent.DismissError -> _uiState.update { it.copy(errorRes = null) }
        }
    }

    private fun updateRequest(transform: (RoutineGeneratorRequest) -> RoutineGeneratorRequest) {
        _uiState.update { it.copy(request = transform(it.request), errorRes = null) }
    }

    private fun togglePriorityMuscle(muscle: MuscleFocus) {
        updateRequest { request ->
            val current = request.priorityMuscles
            val updated = when {
                muscle in current -> current - muscle
                current.size < MAX_PRIORITY_MUSCLES -> current + muscle
                else -> current
            }
            request.copy(priorityMuscles = updated)
        }
    }

    private fun generatePlan(
        request: RoutineGeneratorRequest,
        folderName: String,
        folderColor: String,
        dayTitleResolver: (RoutineDayTitleKey) -> String
    ) {
        if (_uiState.value.isGenerating) return
        viewModelScope.launch {
            _uiState.update { it.copy(request = request, isGenerating = true, errorRes = null) }
            when (val result = generateRoutinePlanUseCase(request, folderName, folderColor, dayTitleResolver)) {
                is AppResult.Success -> {
                    swapAttempts.clear()
                    _uiState.update {
                        it.copy(
                            step = GeneratorStep.PREVIEW,
                            generatedPlan = result.data,
                            isGenerating = false
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            errorRes = R.string.generator_error_empty_catalog
                        )
                    }
                }
            }
        }
    }

    private fun renameDay(dayId: String, name: String) {
        if (name.isBlank()) return
        updatePlan { plan ->
            plan.copy(
                days = plan.days.map { day ->
                    if (day.id == dayId) day.copy(name = name.trim()) else day
                }
            )
        }
    }

    private fun changeExerciseSets(dayId: String, exerciseId: String, delta: Int) {
        updatePlan { plan ->
            plan.copy(
                days = plan.days.map { day ->
                    if (day.id != dayId) return@map day
                    day.copy(
                        exercises = day.exercises.map { ex ->
                            if (ex.id == exerciseId) {
                                ex.copy(targetSets = (ex.targetSets + delta).coerceIn(MIN_SETS, MAX_SETS))
                            } else {
                                ex
                            }
                        }
                    )
                }
            )
        }
    }

    private fun swapExercise(dayId: String, exerciseId: String) {
        val plan = _uiState.value.generatedPlan ?: return
        val day = plan.days.firstOrNull { it.id == dayId } ?: return
        val current = day.exercises.firstOrNull { it.id == exerciseId } ?: return
        val attempt = swapAttempts.getOrDefault(exerciseId, 0)

        viewModelScope.launch {
            when (val result = generateRoutinePlanUseCase.findAlternativeExercise(current.exercise, day.exercises, attempt)) {
                is AppResult.Success -> {
                    swapAttempts[exerciseId] = attempt + 1
                    updatePlan { latestPlan ->
                        latestPlan.copy(
                            days = latestPlan.days.map { d ->
                                if (d.id != dayId) return@map d
                                d.copy(
                                    exercises = d.exercises.map { ex ->
                                        if (ex.id == exerciseId) ex.copy(exercise = result.data) else ex
                                    }
                                )
                            }
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(errorRes = R.string.generator_error_no_alternative) }
                }
            }
        }
    }

    private fun removeExercise(dayId: String, exerciseId: String) {
        updatePlan { plan ->
            plan.copy(
                days = plan.days.map { day ->
                    if (day.id != dayId || day.exercises.size <= 1) return@map day
                    val remaining = day.exercises
                        .filterNot { it.id == exerciseId }
                        .mapIndexed { idx, ex -> ex.copy(orderIndex = idx) }
                    day.copy(exercises = remaining)
                }
            )
        }
    }

    private fun saveSplit() {
        val plan = _uiState.value.generatedPlan ?: return
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorRes = null) }
            when (val result = saveGeneratedRoutineUseCase(plan)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSaving = false) }
                    _effects.send(RoutineGeneratorEffect.SavedAndClose(result.data))
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorRes = R.string.generator_error_save
                        )
                    }
                }
            }
        }
    }

    private inline fun updatePlan(transform: (com.eugene.lift.domain.model.GeneratedRoutinePlan) -> com.eugene.lift.domain.model.GeneratedRoutinePlan) {
        _uiState.update { state ->
            val current = state.generatedPlan ?: return@update state
            state.copy(generatedPlan = transform(current), errorRes = null)
        }
    }

    private companion object {
        const val MAX_PRIORITY_MUSCLES = 3
        const val MIN_SETS = 1
        const val MAX_SETS = 8
    }
}
