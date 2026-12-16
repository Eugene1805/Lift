package com.eugene.lift.ui.feature.history.compare

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eugene.lift.domain.model.SessionComparisonResult
import com.eugene.lift.domain.model.UserSettings
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.usecase.history.GetWorkoutHistoryUseCase
import com.eugene.lift.domain.usecase.history.SessionComparisonCalculator
import com.eugene.lift.domain.usecase.settings.GetSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SessionCompareUiState(
    val isLoading: Boolean = true,
    val sessions: List<WorkoutSession> = emptyList(),
    val userSettings: UserSettings = UserSettings(),
    val leftSession: WorkoutSession? = null,
    val rightSession: WorkoutSession? = null,
    val comparison: SessionComparisonResult? = null
)

@HiltViewModel
class SessionCompareViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getWorkoutHistoryUseCase: GetWorkoutHistoryUseCase,
    getSettingsUseCase: GetSettingsUseCase,
    private val comparisonCalculator: SessionComparisonCalculator
) : ViewModel() {

    private val initialSessionId: String? = savedStateHandle["initialSessionId"]

    private val selectedLeftId = MutableStateFlow<String?>(null)
    private val selectedRightId = MutableStateFlow<String?>(initialSessionId)

    val uiState: StateFlow<SessionCompareUiState> = combine(
        getWorkoutHistoryUseCase(),
        getSettingsUseCase(),
        selectedLeftId,
        selectedRightId
    ) { sessions, settings, leftId, rightId ->
        val right = sessions.firstOrNull { it.id == rightId } ?: sessions.firstOrNull()
        val left = sessions.firstOrNull { it.id == leftId && it.id != right?.id }
            ?: right?.let { comparisonCalculator.suggestBaselineSession(it, sessions) }

        val comparison = if (left != null && right != null) {
            comparisonCalculator.compare(left, right)
        } else {
            null
        }

        SessionCompareUiState(
            isLoading = false,
            sessions = sessions,
            userSettings = settings,
            leftSession = left,
            rightSession = right,
            comparison = comparison
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SessionCompareUiState()
    )

    fun selectLeftSession(sessionId: String) {
        selectedLeftId.value = sessionId
    }

    fun selectRightSession(sessionId: String) {
        selectedRightId.value = sessionId
    }

    fun swapSessions() {
        val currentLeft = uiState.value.leftSession?.id ?: return
        val currentRight = uiState.value.rightSession?.id ?: return
        selectedLeftId.value = currentRight
        selectedRightId.value = currentLeft
    }
}
