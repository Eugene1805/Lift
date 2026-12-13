package com.eugene.lift.ui.feature.history

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eugene.lift.R
import com.eugene.lift.common.localization.createLocalizedContext
import com.eugene.lift.common.localization.systemLanguageCode
import com.eugene.lift.domain.model.UserSettings
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.usecase.history.GetWorkoutHistoryUseCase
import com.eugene.lift.domain.usecase.settings.GetSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import javax.inject.Inject

sealed interface HistoryUiItem {
    data class Header(val title: String) : HistoryUiItem
    data class SessionItem(val session: WorkoutSession) : HistoryUiItem
}

data class HistoryFeedState(
    val items: List<HistoryUiItem> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    getWorkoutHistoryUseCase: GetWorkoutHistoryUseCase,
    getSettingsUseCase: GetSettingsUseCase,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val userSettings = getSettingsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val languageCode: StateFlow<String> = userSettings
        .map { it.languageCode.ifBlank { systemLanguageCode() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), systemLanguageCode())

    val feedState: StateFlow<HistoryFeedState> = combine(
        getWorkoutHistoryUseCase(),
        languageCode
    ) { sessions, lang ->
        HistoryFeedState(
            items = groupSessionsByDate(sessions, lang),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryFeedState()
    )

    val historyItems: StateFlow<List<HistoryUiItem>> = feedState
        .map { it.items }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private fun groupSessionsByDate(sessions: List<WorkoutSession>, languageCode: String): List<HistoryUiItem> {
        if (sessions.isEmpty()) return emptyList()

        val localizedContext = context.createLocalizedContext(languageCode)
        val grouped = sessions.groupBy { session -> session.date.toLocalDate() }

        val uiList = mutableListOf<HistoryUiItem>()
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)

        grouped.forEach { (date, sessionsInDate) ->
            val title = when (date) {
                today -> localizedContext.getString(R.string.history_today)
                yesterday -> localizedContext.getString(R.string.history_yesterday)
                else -> {
                    val locale = localizedContext.resources.configuration.locales[0] ?: Locale.getDefault()
                    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
                        .replaceFirstChar { it.titlecase(locale) }
                }
            }
            uiList.add(HistoryUiItem.Header(title))

            sessionsInDate.forEach { session ->
                uiList.add(HistoryUiItem.SessionItem(session))
            }
        }
        return uiList
    }
}
