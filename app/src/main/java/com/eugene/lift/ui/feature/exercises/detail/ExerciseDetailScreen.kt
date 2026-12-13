package com.eugene.lift.ui.feature.exercises.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eugene.lift.R
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.ui.components.exerciseillustration.ExerciseHeroMedia

@Composable
fun ExerciseDetailRoute(
    onNavigateBack: () -> Unit,
    onEditClick: (String) -> Unit,
    viewModel: ExerciseDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ExerciseDetailScreen(
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                ExerciseDetailUiEvent.BackClicked -> onNavigateBack()
                ExerciseDetailUiEvent.EditClicked -> uiState.exercise?.let { onEditClick(it.id) }
                is ExerciseDetailUiEvent.TabSelected -> Unit
            }
            viewModel.onEvent(event)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(
    uiState: ExerciseDetailUiState,
    onEvent: (ExerciseDetailUiEvent) -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(uiState.exercise?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = { onEvent(ExerciseDetailUiEvent.BackClicked) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (uiState.exercise?.isSeeded != true) {
                        IconButton(onClick = { onEvent(ExerciseDetailUiEvent.EditClicked) }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.exercise_detail_edit)
                            )
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        val state = uiState.exercise
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.loading))
            }
            return@Scaffold
        }
        if (state == null) {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.exercise_detail_no_data))
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            ExerciseDetailTabs(
                selectedTab = uiState.selectedTab,
                onTabSelected = { onEvent(ExerciseDetailUiEvent.TabSelected(it)) }
            )

            when (uiState.selectedTab) {
                ExerciseDetailTab.ABOUT -> ExerciseAboutTab(
                    exercise = state,
                    modifier = Modifier.weight(1f)
                )
                ExerciseDetailTab.HISTORY -> ExerciseHistoryTab(
                    entries = uiState.historyEntries,
                    measureType = state.measureType,
                    weightUnit = uiState.weightUnit,
                    distanceUnit = uiState.distanceUnit,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExerciseDetailTabs(
    selectedTab: ExerciseDetailTab,
    onTabSelected: (ExerciseDetailTab) -> Unit
) {
    TabRow(selectedTabIndex = selectedTab.ordinal) {
        Tab(
            selected = selectedTab == ExerciseDetailTab.ABOUT,
            onClick = { onTabSelected(ExerciseDetailTab.ABOUT) },
            text = { Text(stringResource(R.string.exercise_detail_tab_about)) }
        )
        Tab(
            selected = selectedTab == ExerciseDetailTab.HISTORY,
            onClick = { onTabSelected(ExerciseDetailTab.HISTORY) },
            text = { Text(stringResource(R.string.exercise_detail_tab_history)) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseAboutTab(
    exercise: Exercise,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ExerciseHeroMedia(
            imagePath = exercise.imagePath,
            contentDescription = exercise.name,
            modifier = Modifier.fillMaxWidth()
        )

        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.exercise_detail_details),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SuggestionChip(
                    onClick = {},
                    label = { Text(stringResource(exercise.category.labelRes)) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
                exercise.bodyParts.forEach { part ->
                    SuggestionChip(
                        onClick = {},
                        label = { Text(stringResource(part.labelRes)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                stringResource(R.string.exercise_detail_instructions),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = exercise.instructions.ifBlank { stringResource(R.string.exercise_detail_no_instructions) },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
