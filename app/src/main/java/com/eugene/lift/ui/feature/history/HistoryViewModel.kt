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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import javax.inject.Inject

internal const val HISTORY_PAGE_SIZE = 30

internal data class PaginatedSessions(
    val visible: List<WorkoutSession>,
    val hasMore: Boolean,
    val totalCount: Int
)

internal fun paginateHistorySessions(
    sessions: List<WorkoutSession>,
    limit: Int
): PaginatedSessions {
    val safeLimit = limit.coerceAtLeast(1)
    val visible = if (sessions.size <= safeLimit) sessions else sessions.take(safeLimit)
    return PaginatedSessions(
        visible = visible,
        hasMore = sessions.size > visible.size,
        totalCount = sessions.size
    )
}

internal fun requiredLimitForDate(
    sessions: List<WorkoutSession>,
    targetDate: LocalDate,
    currentLimit: Int,
    pageSize: Int = HISTORY_PAGE_SIZE
): Int {
    val index = sessions.indexOfFirst { it.date.toLocalDate() == targetDate }
    if (index < 0 || index < currentLimit) return currentLimit
    val safePage = pageSize.coerceAtLeast(1)
    return ((index / safePage) + 1) * safePage
}

sealed interface HistoryUiItem {
    data class Header(val title: String) : HistoryUiItem
    data class SessionItem(val session: WorkoutSession) : HistoryUiItem
}

data class HistoryFeedState(
    val items: List<HistoryUiItem> = emptyList(),
    val isLoading: Boolean = true,
    val hasMore: Boolean = false,
    val totalSessions: Int = 0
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

    private val allSessions = getWorkoutHistoryUseCase()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    val workoutDays: StateFlow<Set<LocalDate>> = allSessions
        .map { sessions -> sessions.map { it.date.toLocalDate() }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val visibleLimit = MutableStateFlow(HISTORY_PAGE_SIZE)
    private val pendingScrollDate = MutableStateFlow<LocalDate?>(null)
    private var latestSessions: List<WorkoutSession> = emptyList()

    val feedState: StateFlow<HistoryFeedState> = combine(
        allSessions,
        languageCode,
        visibleLimit,
        pendingScrollDate
    ) { sessions, lang, limit, targetDate ->
        latestSessions = sessions
        val effectiveLimit = targetDate?.let {
            requiredLimitForDate(sessions, it, limit)
        } ?: limit
        if (effectiveLimit > visibleLimit.value) {
            visibleLimit.value = effectiveLimit
        }

        val page = paginateHistorySessions(sessions, effectiveLimit)
        HistoryFeedState(
            items = groupSessionsByDate(page.visible, lang),
            isLoading = false,
            hasMore = page.hasMore,
            totalSessions = page.totalCount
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

    fun loadMoreSessions() {
        val currentTotal = latestSessions.size
        if (visibleLimit.value < currentTotal) {
            visibleLimit.value += HISTORY_PAGE_SIZE
        }
    }

    fun ensureDateVisible(date: LocalDate) {
        pendingScrollDate.value = date
        val required = requiredLimitForDate(latestSessions, date, visibleLimit.value)
        if (required > visibleLimit.value) {
            visibleLimit.value = required
        }
    }

    fun clearPendingScrollDate() {
        pendingScrollDate.value = null
    }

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
