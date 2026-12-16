package com.eugene.lift.ui.feature.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eugene.lift.R
import com.eugene.lift.domain.model.UserSettings
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.usecase.profile.HeatmapWindow
import com.eugene.lift.ui.components.HistoryEmptyState
import com.eugene.lift.ui.feature.profile.AchievementsSection
import com.eugene.lift.ui.feature.profile.BodyPartFrequencySection
import com.eugene.lift.ui.feature.profile.DashboardSection
import com.eugene.lift.ui.feature.profile.ExerciseProgressionSection
import com.eugene.lift.ui.feature.profile.HistogramSection
import com.eugene.lift.ui.feature.profile.ProfileHeader
import com.eugene.lift.ui.feature.profile.ProfileSkeletonLoader
import com.eugene.lift.ui.feature.profile.ProfileUiState
import com.eugene.lift.ui.feature.profile.ProfileViewModel
import com.eugene.lift.ui.feature.profile.SmartInsightsSection
import com.eugene.lift.ui.feature.profile.StreakMascotCard
import com.eugene.lift.ui.feature.profile.TimeRange
import com.eugene.lift.ui.util.WeightFormatters
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class HistoryProfileActions(
    val onEditProfileClick: () -> Unit = {},
    val onTimeRangeChange: (TimeRange) -> Unit = {},
    val onHeatmapWindowChange: (HeatmapWindow) -> Unit = {},
    val onShowExercisePicker: () -> Unit = {},
    val onHideExercisePicker: () -> Unit = {},
    val onToggleTrackedExercise: (String) -> Unit = {},
    val onRemoveTrackedExercise: (String) -> Unit = {}
)

internal enum class HistoryPrefixSlot(val key: String) {
    PROFILE_SKELETON("profile_skeleton"),
    PROFILE_HEADER("profile_header"),
    PROFILE_STREAK_MASCOT("profile_streak_mascot"),
    PROFILE_ACHIEVEMENTS("profile_achievements"),
    PROFILE_INSIGHTS("profile_insights"),
    PROFILE_MUSCLE_HEATMAP("profile_muscle_heatmap"),
    PROFILE_HISTOGRAM("profile_histogram"),
    PROFILE_DASHBOARD("profile_dashboard"),
    PROFILE_PROGRESSIONS("profile_progressions"),
    HISTORY_SECTION_HEADER("history_section_header")
}

internal fun buildHistoryPrefixSlots(isProfileLoading: Boolean): List<HistoryPrefixSlot> {
    return if (isProfileLoading) {
        listOf(HistoryPrefixSlot.PROFILE_SKELETON, HistoryPrefixSlot.HISTORY_SECTION_HEADER)
    } else {
        listOf(
            HistoryPrefixSlot.PROFILE_HEADER,
            HistoryPrefixSlot.PROFILE_STREAK_MASCOT,
            HistoryPrefixSlot.PROFILE_ACHIEVEMENTS,
            HistoryPrefixSlot.PROFILE_INSIGHTS,
            HistoryPrefixSlot.PROFILE_MUSCLE_HEATMAP,
            HistoryPrefixSlot.PROFILE_HISTOGRAM,
            HistoryPrefixSlot.PROFILE_DASHBOARD,
            HistoryPrefixSlot.PROFILE_PROGRESSIONS,
            HistoryPrefixSlot.HISTORY_SECTION_HEADER
        )
    }
}

internal fun computeHistoryScrollTargetIndex(
    scrollToDate: LocalDate?,
    historyItems: List<HistoryUiItem>,
    prefixCount: Int
): Int {
    if (scrollToDate == null) return -1
    val itemIndex = historyItems.indexOfFirst { item ->
        item is HistoryUiItem.SessionItem && item.session.date.toLocalDate() == scrollToDate
    }
    return if (itemIndex >= 0) prefixCount + itemIndex else -1
}

@Composable
fun HistoryRoute(
    onSessionClick: (String) -> Unit,
    onCalendarClick: () -> Unit,
    onCompareClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onEditProfileClick: () -> Unit = {},
    scrollToDate: LocalDate?,
    onScrollConsumed: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
    profileViewModel: ProfileViewModel = hiltViewModel()
) {
    val feedState by viewModel.feedState.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(scrollToDate) {
        scrollToDate?.let { viewModel.ensureDateVisible(it) }
    }

    val profileActions = remember(profileViewModel, onEditProfileClick) {
        HistoryProfileActions(
            onEditProfileClick = onEditProfileClick,
            onTimeRangeChange = profileViewModel::setTimeRange,
            onHeatmapWindowChange = profileViewModel::setHeatmapWindow,
            onShowExercisePicker = profileViewModel::showExercisePicker,
            onHideExercisePicker = profileViewModel::hideExercisePicker,
            onToggleTrackedExercise = profileViewModel::toggleTrackedExercise,
            onRemoveTrackedExercise = profileViewModel::removeTrackedExercise
        )
    }

    HistoryScreen(
        historyItems = feedState.items,
        isHistoryLoading = feedState.isLoading,
        hasMoreHistory = feedState.hasMore,
        onLoadMoreHistory = viewModel::loadMoreSessions,
        userSettings = userSettings,
        profileUiState = profileUiState,
        profileActions = profileActions,
        onSessionClick = onSessionClick,
        onCalendarClick = onCalendarClick,
        onCompareClick = onCompareClick,
        onSettingsClick = onSettingsClick,
        scrollToDate = scrollToDate,
        onScrollConsumed = {
            viewModel.clearPendingScrollDate()
            onScrollConsumed()
        }
    )
}

@Composable
fun HistoryScreen(
    historyItems: List<HistoryUiItem>,
    userSettings: UserSettings,
    isHistoryLoading: Boolean = false,
    hasMoreHistory: Boolean = false,
    onLoadMoreHistory: () -> Unit = {},
    profileUiState: ProfileUiState = ProfileUiState(isLoading = false),
    profileActions: HistoryProfileActions = HistoryProfileActions(),
    onSessionClick: (String) -> Unit,
    onCalendarClick: () -> Unit,
    onCompareClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    scrollToDate: LocalDate?,
    onScrollConsumed: () -> Unit
) {
    val listState = rememberLazyListState()
    val prefixSlots = remember(profileUiState.isLoading) {
        buildHistoryPrefixSlots(profileUiState.isLoading)
    }
    val targetScrollIndex = rememberTargetScrollIndex(
        scrollToDate = scrollToDate,
        historyItems = historyItems,
        prefixCount = prefixSlots.size
    )

    HistoryScrollEffect(
        scrollToDate = scrollToDate,
        targetScrollIndex = targetScrollIndex,
        isHistoryLoading = isHistoryLoading,
        hasMoreHistory = hasMoreHistory,
        listState = listState,
        onScrollConsumed = onScrollConsumed
    )

    HistoryScaffold(
        prefixSlots = prefixSlots,
        profileUiState = profileUiState,
        profileActions = profileActions,
        historyItems = historyItems,
        isHistoryLoading = isHistoryLoading,
        hasMoreHistory = hasMoreHistory,
        onLoadMoreHistory = onLoadMoreHistory,
        userSettings = userSettings,
        listState = listState,
        onSessionClick = onSessionClick,
        onCalendarClick = onCalendarClick,
        onCompareClick = onCompareClick,
        onSettingsClick = onSettingsClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryScaffold(
    prefixSlots: List<HistoryPrefixSlot>,
    profileUiState: ProfileUiState,
    profileActions: HistoryProfileActions,
    historyItems: List<HistoryUiItem>,
    isHistoryLoading: Boolean,
    hasMoreHistory: Boolean,
    onLoadMoreHistory: () -> Unit,
    userSettings: UserSettings,
    listState: LazyListState,
    onSessionClick: (String) -> Unit,
    onCalendarClick: () -> Unit,
    onCompareClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HistoryTopBar(
                onCalendarClick = onCalendarClick,
                onCompareClick = onCompareClick,
                onSettingsClick = onSettingsClick
            )
        }
    ) { innerPadding ->
        HistoryContent(
            prefixSlots = prefixSlots,
            profileUiState = profileUiState,
            profileActions = profileActions,
            historyItems = historyItems,
            isHistoryLoading = isHistoryLoading,
            hasMoreHistory = hasMoreHistory,
            onLoadMoreHistory = onLoadMoreHistory,
            userSettings = userSettings,
            listState = listState,
            innerPadding = innerPadding,
            onSessionClick = onSessionClick
        )
    }
}

@Composable
private fun rememberTargetScrollIndex(
    scrollToDate: LocalDate?,
    historyItems: List<HistoryUiItem>,
    prefixCount: Int
): Int {
    val targetScrollIndex by remember(scrollToDate, historyItems, prefixCount) {
        derivedStateOf {
            computeHistoryScrollTargetIndex(
                scrollToDate = scrollToDate,
                historyItems = historyItems,
                prefixCount = prefixCount
            )
        }
    }
    return targetScrollIndex
}

@Composable
private fun HistoryScrollEffect(
    scrollToDate: LocalDate?,
    targetScrollIndex: Int,
    isHistoryLoading: Boolean,
    hasMoreHistory: Boolean,
    listState: LazyListState,
    onScrollConsumed: () -> Unit
) {
    LaunchedEffect(scrollToDate, targetScrollIndex, isHistoryLoading, hasMoreHistory) {
        if (scrollToDate == null) return@LaunchedEffect
        if (targetScrollIndex >= 0) {
            listState.animateScrollToItem(targetScrollIndex)
            onScrollConsumed()
        } else if (!isHistoryLoading && !hasMoreHistory) {
            onScrollConsumed()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryTopBar(
    onCalendarClick: () -> Unit,
    onCompareClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    TopAppBar(
        title = { Text(stringResource(R.string.history_title)) },
        actions = {
            IconButton(onClick = onCompareClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                    contentDescription = stringResource(R.string.compare_sessions_action),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onCalendarClick) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = stringResource(R.string.history_calendar),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.title_settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
private fun HistoryContent(
    prefixSlots: List<HistoryPrefixSlot>,
    profileUiState: ProfileUiState,
    profileActions: HistoryProfileActions,
    historyItems: List<HistoryUiItem>,
    isHistoryLoading: Boolean,
    hasMoreHistory: Boolean,
    onLoadMoreHistory: () -> Unit,
    userSettings: UserSettings,
    listState: LazyListState,
    innerPadding: PaddingValues,
    onSessionClick: (String) -> Unit
) {
    val lastVisibleIndex by remember {
        derivedStateOf { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
    }
    LaunchedEffect(lastVisibleIndex, hasMoreHistory, historyItems.size) {
        val totalItems = listState.layoutInfo.totalItemsCount
        if (hasMoreHistory && totalItems > 0 && lastVisibleIndex >= totalItems - 3) {
            onLoadMoreHistory()
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
        modifier = Modifier
            .padding(innerPadding)
            .fillMaxSize()
    ) {
        items(
            items = prefixSlots,
            key = { slot -> slot.key },
            contentType = { "profile_slot" }
        ) { slot ->
            HistoryPrefixSlotItem(
                slot = slot,
                profileUiState = profileUiState,
                profileActions = profileActions
            )
        }

        if (!isHistoryLoading && historyItems.isEmpty()) {
            item(key = "history_empty", contentType = "history_empty") {
                HistoryEmptyState(modifier = Modifier.padding(vertical = 8.dp))
            }
        } else {
            items(
                items = historyItems,
                key = { item -> historyItemKey(item) },
                contentType = { item -> historyItemContentType(item) }
            ) { item ->
                HistoryListItem(
                    item = item,
                    userSettings = userSettings,
                    onSessionClick = onSessionClick
                )
            }
            if (hasMoreHistory) {
                item(key = "history_load_more", contentType = "history_load_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(onClick = onLoadMoreHistory) {
                            Text(text = stringResource(R.string.history_load_more))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryPrefixSlotItem(
    slot: HistoryPrefixSlot,
    profileUiState: ProfileUiState,
    profileActions: HistoryProfileActions
) {
    val cardModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 16.dp)

    when (slot) {
        HistoryPrefixSlot.PROFILE_SKELETON -> {
            ProfileSkeletonLoader(modifier = cardModifier)
        }
        HistoryPrefixSlot.PROFILE_HEADER -> {
            ProfileHeader(
                profile = profileUiState.profile,
                onEditClick = profileActions.onEditProfileClick,
                modifier = cardModifier,
                totalWorkouts = profileUiState.totalWorkouts
            )
        }
        HistoryPrefixSlot.PROFILE_STREAK_MASCOT -> {
            StreakMascotCard(
                mascotMood = profileUiState.mascotMood,
                currentStreak = profileUiState.currentStreak,
                longestStreak = profileUiState.longestStreak,
                activeDaysThisWeek = profileUiState.activeDaysThisWeek,
                weeklyWorkoutsCount = profileUiState.weeklyWorkoutsCount,
                modifier = cardModifier
            )
        }
        HistoryPrefixSlot.PROFILE_ACHIEVEMENTS -> {
            AchievementsSection(
                achievements = profileUiState.achievements,
                modifier = cardModifier
            )
        }
        HistoryPrefixSlot.PROFILE_INSIGHTS -> {
            SmartInsightsSection(
                insights = profileUiState.insights,
                modifier = cardModifier
            )
        }
        HistoryPrefixSlot.PROFILE_MUSCLE_HEATMAP -> {
            BodyPartFrequencySection(
                frequencies = profileUiState.bodyPartFrequencies,
                selectedWindow = profileUiState.heatmapWindow,
                onWindowChange = profileActions.onHeatmapWindowChange,
                modifier = cardModifier
            )
        }
        HistoryPrefixSlot.PROFILE_HISTOGRAM -> {
            HistogramSection(
                stats = profileUiState.stats,
                selectedTimeRange = profileUiState.selectedTimeRange,
                weightUnit = profileUiState.weightUnit,
                onTimeRangeChange = profileActions.onTimeRangeChange,
                modifier = cardModifier
            )
        }
        HistoryPrefixSlot.PROFILE_DASHBOARD -> {
            DashboardSection(
                stats = profileUiState.stats,
                modifier = cardModifier
            )
        }
        HistoryPrefixSlot.PROFILE_PROGRESSIONS -> {
            Box(modifier = cardModifier) {
                ExerciseProgressionSection(
                    progressions = profileUiState.progressions,
                    allExercises = profileUiState.allExercises,
                    trackedIds = profileUiState.progressions.map { it.exerciseId },
                    showPickerDialog = profileUiState.showExercisePickerDialog,
                    weightUnit = profileUiState.weightUnit,
                    onAddClick = profileActions.onShowExercisePicker,
                    onRemoveClick = profileActions.onRemoveTrackedExercise,
                    onToggleExercise = profileActions.onToggleTrackedExercise,
                    onDismissPicker = profileActions.onHideExercisePicker
                )
            }
        }
        HistoryPrefixSlot.HISTORY_SECTION_HEADER -> {
            Text(
                text = stringResource(R.string.history_recent_workouts),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }
}

private fun historyItemKey(item: HistoryUiItem): String {
    return when (item) {
        is HistoryUiItem.Header -> "header_${item.title}"
        is HistoryUiItem.SessionItem -> item.session.id
    }
}

private fun historyItemContentType(item: HistoryUiItem): String {
    return when (item) {
        is HistoryUiItem.Header -> "header"
        is HistoryUiItem.SessionItem -> "session"
    }
}

@Composable
private fun HistoryListItem(
    item: HistoryUiItem,
    userSettings: UserSettings,
    onSessionClick: (String) -> Unit
) {
    when (item) {
        is HistoryUiItem.Header -> HistoryHeader(title = item.title)
        is HistoryUiItem.SessionItem -> HistorySessionCard(
            session = item.session,
            userSettings = userSettings,
            onClick = { onSessionClick(item.session.id) }
        )
    }
}

@Composable
fun HistoryHeader(title: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun HistorySessionCard(
    session: WorkoutSession,
    userSettings: UserSettings,
    onClick: () -> Unit
) {
    // Expensive aggregations cached — only rerun when exercises list reference changes
    val totalVolume = remember(session.exercises) {
        session.exercises.flatMap { it.sets }
            .filter { it.completed }
            .sumOf { it.weight * it.reps }
        // weights already in display units (kg or lbs) from the repository
    }
    val weightLabel = if (userSettings.weightUnit == WeightUnit.LBS) {
        stringResource(R.string.unit_lbs)
    } else {
        stringResource(R.string.unit_kg)
    }
    val prCount = remember(session.exercises) {
        session.exercises.count { ex -> ex.sets.any { it.isPr } }
    }
    val repsLabel = stringResource(R.string.unit_reps)

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SessionHeaderRow(session)

            Spacer(modifier = Modifier.height(12.dp))

            SessionStatsRow(
                totalVolume = totalVolume,
                weightLabel = weightLabel,
                prCount = prCount,
                weightUnit = userSettings.weightUnit
            )

            BestSetsSection(
                exercises = session.exercises,
                userSettings = userSettings,
                weightLabel = weightLabel,
                repsLabel = repsLabel
            )

            SessionNoteSection(note = session.note)
        }
    }
}

@Composable
private fun SessionHeaderRow(session: WorkoutSession) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = session.date.format(DateTimeFormatter.ofPattern("HH:mm")),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        DurationBadge(durationSeconds = session.durationSeconds)
    }
}

@Composable
private fun DurationBadge(durationSeconds: Long) {
    Badge(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(formatDuration(durationSeconds))
        }
    }
}

@Composable
private fun SessionStatsRow(
    totalVolume: Double,
    weightLabel: String,
    prCount: Int,
    weightUnit: WeightUnit
) {
    if (totalVolume <= 0 && prCount <= 0) return

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (totalVolume > 0) VolumeStat(
            totalVolume = totalVolume,
            weightLabel = weightLabel,
            weightUnit = weightUnit
        )
        if (prCount > 0) PrStat(prCount = prCount)
    }
}

@Composable
private fun VolumeStat(totalVolume: Double, weightLabel: String, weightUnit: WeightUnit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "${WeightFormatters.formatWeight(totalVolume, weightUnit)} $weightLabel",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PrStat(prCount: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = stringResource(R.string.cd_pr_icon),
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.tertiary
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "$prCount ${stringResource(R.string.history_detail_prs)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BestSetsSection(
    exercises: List<com.eugene.lift.domain.model.SessionExercise>,
    userSettings: UserSettings,
    weightLabel: String,
    repsLabel: String
) {
    if (exercises.isEmpty()) return

    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Text(
            text = stringResource(R.string.history_best_set),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Spacer(modifier = Modifier.height(4.dp))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        exercises.forEach { sessionExercise ->
            ExerciseSummaryCard(
                sessionExercise = sessionExercise,
                weightLabel = weightLabel,
                weightUnit = userSettings.weightUnit,
                repsLabel = repsLabel
            )
        }
    }
}

@Composable
private fun ExerciseSummaryCard(
    sessionExercise: com.eugene.lift.domain.model.SessionExercise,
    weightLabel: String,
    weightUnit: WeightUnit,
    repsLabel: String
) {
    if (sessionExercise.sets.isEmpty()) return

    val completedSets = sessionExercise.sets.count { it.completed }
    val hasPR = sessionExercise.sets.any { it.isPr }
    val bestSet = sessionExercise.sets
        .filter { it.completed }
        .maxWithOrNull(compareBy({ it.weight }, { it.reps }))
    val bestSetText = getBestSetString(
        sessionExercise.sets,
        weightLabel,
        weightUnit,
        repsLabel
    )
    val effortText = bestSet.toEffortSuffix()

    Surface(
        color = if (hasPR) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)) {
            ExerciseSummaryHeader(
                completedSets = completedSets,
                hasPR = hasPR,
                exerciseName = sessionExercise.exercise.name,
                bestSetLabel = bestSetText + effortText
            )

            ExerciseNote(note = sessionExercise.note)
        }
    }
}

@Composable
private fun ExerciseSummaryHeader(
    completedSets: Int,
    hasPR: Boolean,
    exerciseName: String,
    bestSetLabel: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$completedSets",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (hasPR) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = stringResource(R.string.cd_pr_icon),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        Text(
            text = bestSetLabel,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SessionNoteSection(note: String?) {
    if (note.isNullOrBlank()) return

    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.history_session_note_label),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = note,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun ExerciseNote(note: String?) {
    if (note.isNullOrBlank()) return

    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.history_exercise_note_label),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        text = note,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface
    )
}

private fun com.eugene.lift.domain.model.WorkoutSet?.toEffortSuffix(): String {
    return this?.let { set ->
        when {
            set.rpe != null -> " RPE ${set.rpe}"
            set.rir != null -> " @${set.rir}"
            else -> ""
        }
    } ?: ""
}

@Composable
fun formatDuration(seconds: Long): String {
    val hoursLabel = stringResource(R.string.unit_hours_short)
    val minutesLabel = stringResource(R.string.unit_minutes_short)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return if (hours > 0) "$hours$hoursLabel $minutes$minutesLabel" else "$minutes$minutesLabel"
}

fun getBestSetString(
    sets: List<com.eugene.lift.domain.model.WorkoutSet>,
    kgLabel: String,
    weightUnit: WeightUnit,
    repsLabel: String
): String {
    val bestSet = sets.filter { it.completed }
        .maxWithOrNull(compareBy({ it.weight }, { it.reps }))
        ?: return "-"

    // Weights are already in the user's display unit (kg or lbs) from the repository layer.
    val displayWeight = bestSet.weight

    return when {
        displayWeight > 0 -> "${WeightFormatters.formatWeight(displayWeight, weightUnit)}$kgLabel × ${bestSet.reps}"
        bestSet.reps > 0 -> "${bestSet.reps} $repsLabel"
        (bestSet.timeSeconds ?: 0) > 0 -> formatDurationSimple(bestSet.timeSeconds!!)
        (bestSet.distance ?: 0.0) > 0 -> "${bestSet.distance} km"
        else -> "-"
    }
}

fun formatDurationSimple(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
