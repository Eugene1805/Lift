package com.eugene.lift.ui.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eugene.lift.R
import com.eugene.lift.domain.usecase.profile.HeatmapWindow

enum class ProgressHubTab {
    INSIGHTS,
    CHARTS,
    EXERCISES
}

@Composable
fun ProgressHubRoute(
    onNavigateBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProgressHubScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onTimeRangeChange = viewModel::setTimeRange,
        onHeatmapWindowChange = viewModel::setHeatmapWindow,
        onShowExercisePicker = viewModel::showExercisePicker,
        onHideExercisePicker = viewModel::hideExercisePicker,
        onToggleTrackedExercise = viewModel::toggleTrackedExercise,
        onRemoveTrackedExercise = viewModel::removeTrackedExercise
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressHubScreen(
    uiState: ProfileUiState,
    onNavigateBack: () -> Unit,
    onTimeRangeChange: (TimeRange) -> Unit,
    onHeatmapWindowChange: (HeatmapWindow) -> Unit,
    onShowExercisePicker: () -> Unit,
    onHideExercisePicker: () -> Unit,
    onToggleTrackedExercise: (String) -> Unit,
    onRemoveTrackedExercise: (String) -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(ProgressHubTab.INSIGHTS) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.progress_hub_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                ProgressHubTab.entries.forEachIndexed { index, tab ->
                    val labelRes = when (tab) {
                        ProgressHubTab.INSIGHTS -> R.string.progress_hub_tab_insights
                        ProgressHubTab.CHARTS -> R.string.progress_hub_tab_charts
                        ProgressHubTab.EXERCISES -> R.string.progress_hub_tab_exercises
                    }
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ProgressHubTab.entries.size
                        )
                    ) {
                        Text(stringResource(labelRes), maxLines = 1)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (selectedTab) {
                    ProgressHubTab.INSIGHTS -> {
                        if (uiState.insights.isEmpty()) {
                            item(key = "insights_empty") {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = stringResource(R.string.insights_section_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = stringResource(R.string.progress_hub_no_insights),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            item(key = "insights") {
                                SmartInsightsSection(
                                    insights = uiState.insights,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        item(key = "heatmap") {
                            BodyPartFrequencySection(
                                frequencies = uiState.bodyPartFrequencies,
                                selectedWindow = uiState.heatmapWindow,
                                onWindowChange = onHeatmapWindowChange,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item(key = "achievements") {
                            AchievementsSection(
                                achievements = uiState.achievements,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    ProgressHubTab.CHARTS -> {
                        item(key = "histograms") {
                            HistogramSection(
                                stats = uiState.stats,
                                selectedTimeRange = uiState.selectedTimeRange,
                                weightUnit = uiState.weightUnit,
                                onTimeRangeChange = onTimeRangeChange,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item(key = "dashboard") {
                            DashboardSection(
                                stats = uiState.stats,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    ProgressHubTab.EXERCISES -> {
                        item(key = "progressions") {
                            ExerciseProgressionSection(
                                progressions = uiState.progressions,
                                allExercises = uiState.allExercises,
                                trackedIds = uiState.progressions.map { it.exerciseId },
                                showPickerDialog = uiState.showExercisePickerDialog,
                                weightUnit = uiState.weightUnit,
                                onAddClick = onShowExercisePicker,
                                onRemoveClick = onRemoveTrackedExercise,
                                onToggleExercise = onToggleTrackedExercise,
                                onDismissPicker = onHideExercisePicker
                            )
                        }
                    }
                }
            }
        }
    }
}
