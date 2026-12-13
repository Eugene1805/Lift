package com.eugene.lift.ui.feature.exercises.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eugene.lift.domain.usecase.exercise.GetExerciseDetailUseCase
import com.eugene.lift.domain.usecase.exercise.GetExerciseHistoryUseCase
import com.eugene.lift.domain.usecase.settings.GetSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getExerciseDetailUseCase: GetExerciseDetailUseCase,
    private val getExerciseHistoryUseCase: GetExerciseHistoryUseCase,
    private val getSettingsUseCase: GetSettingsUseCase
) : ViewModel() {
    private val exerciseId: String = checkNotNull(savedStateHandle["exerciseId"])
    private val selectedTab = MutableStateFlow(ExerciseDetailTab.ABOUT)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ExerciseDetailUiState> = getExerciseDetailUseCase(exerciseId)
        .flatMapLatest { exercise ->
            val settingsFlow = getSettingsUseCase()
            if (exercise == null) {
                combine(settingsFlow, selectedTab) { settings, tab ->
                    ExerciseDetailUiState(
                        exercise = null,
                        isLoading = false,
                        selectedTab = tab,
                        weightUnit = settings.weightUnit,
                        distanceUnit = settings.distanceUnit
                    )
                }
            } else {
                combine(
                    getExerciseHistoryUseCase(exerciseId, exercise.measureType),
                    settingsFlow,
                    selectedTab
                ) { history, settings, tab ->
                    ExerciseDetailUiState(
                        exercise = exercise,
                        isLoading = false,
                        selectedTab = tab,
                        historyEntries = history,
                        weightUnit = settings.weightUnit,
                        distanceUnit = settings.distanceUnit
                    )
                }
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ExerciseDetailUiState()
        )

    fun onEvent(event: ExerciseDetailUiEvent) {
        when (event) {
            ExerciseDetailUiEvent.BackClicked,
            ExerciseDetailUiEvent.EditClicked -> Unit
            is ExerciseDetailUiEvent.TabSelected -> {
                selectedTab.value = event.tab
            }
        }
    }
}
