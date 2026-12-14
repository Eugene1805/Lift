package com.eugene.lift.ui.feature.workout.generator

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eugene.lift.R
import com.eugene.lift.ui.util.FolderColors
import kotlinx.coroutines.flow.collectLatest

@Composable
fun RoutineGeneratorRoute(
    onNavigateBack: () -> Unit,
    onPlanSaved: (String) -> Unit,
    viewModel: RoutineGeneratorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is RoutineGeneratorEffect.SavedAndClose -> onPlanSaved(effect.folderId)
            }
        }
    }

    RoutineGeneratorScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineGeneratorScreen(
    uiState: RoutineGeneratorUiState,
    onEvent: (RoutineGeneratorUiEvent) -> Unit,
    onNavigateBack: () -> Unit
) {
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val errorText = uiState.errorRes?.let { stringResource(it) }

    LaunchedEffect(uiState.errorRes) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(errorText)
            onEvent(RoutineGeneratorUiEvent.DismissError)
        }
    }

    BackHandler(enabled = uiState.step == GeneratorStep.PREVIEW) {
        onEvent(RoutineGeneratorUiEvent.BackToConfigureClicked)
    }

    val defaultFolderName = stringResource(
        R.string.generator_default_folder_format,
        stringResource(uiState.request.goal.labelRes),
        uiState.request.daysPerWeek
    )
    val defaultFolderColor = FolderColors[3]
    val dayTitleResolver: (com.eugene.lift.domain.model.RoutineDayTitleKey) -> String = { key ->
        resources.getString(key.labelRes)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (uiState.step == GeneratorStep.CONFIGURE) {
                                R.string.magic_generator_title
                            } else {
                                R.string.generator_preview_title
                            }
                        )
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (uiState.step == GeneratorStep.PREVIEW) {
                                onEvent(RoutineGeneratorUiEvent.BackToConfigureClicked)
                            } else {
                                onNavigateBack()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            GeneratorBottomBar(
                uiState = uiState,
                onGenerate = {
                    onEvent(
                        RoutineGeneratorUiEvent.GenerateClicked(
                            defaultFolderName = defaultFolderName,
                            defaultFolderColor = defaultFolderColor,
                            dayTitleResolver = dayTitleResolver
                        )
                    )
                },
                onSave = { onEvent(RoutineGeneratorUiEvent.SaveSplitClicked) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.step) {
                GeneratorStep.CONFIGURE -> {
                    RoutineGeneratorConfigureContent(
                        request = uiState.request,
                        onGoalSelected = { onEvent(RoutineGeneratorUiEvent.GoalSelected(it)) },
                        onDaysSelected = { onEvent(RoutineGeneratorUiEvent.DaysSelected(it)) },
                        onDurationSelected = { onEvent(RoutineGeneratorUiEvent.DurationSelected(it)) },
                        onLevelSelected = { onEvent(RoutineGeneratorUiEvent.LevelSelected(it)) },
                        onPriorityMuscleToggled = { onEvent(RoutineGeneratorUiEvent.PriorityMuscleToggled(it)) }
                    )
                }
                GeneratorStep.PREVIEW -> {
                    val plan = uiState.generatedPlan
                    if (plan != null) {
                        RoutineGeneratorPreviewContent(
                            plan = plan,
                            onFolderNameChanged = { onEvent(RoutineGeneratorUiEvent.FolderNameChanged(it)) },
                            onFolderColorChanged = { onEvent(RoutineGeneratorUiEvent.FolderColorChanged(it)) },
                            onRegenerateClick = {
                                onEvent(
                                    RoutineGeneratorUiEvent.RegenerateClicked(
                                        defaultFolderName = defaultFolderName,
                                        defaultFolderColor = defaultFolderColor,
                                        dayTitleResolver = dayTitleResolver
                                    )
                                )
                            },
                            onEditPreferencesClick = { onEvent(RoutineGeneratorUiEvent.BackToConfigureClicked) },
                            onDayRenamed = { dayId, name -> onEvent(RoutineGeneratorUiEvent.DayRenamed(dayId, name)) },
                            onExerciseSetsChanged = { dayId, exId, delta ->
                                onEvent(RoutineGeneratorUiEvent.ExerciseSetsChanged(dayId, exId, delta))
                            },
                            onExerciseSwapped = { dayId, exId ->
                                onEvent(RoutineGeneratorUiEvent.ExerciseSwapped(dayId, exId))
                            },
                            onExerciseRemoved = { dayId, exId ->
                                onEvent(RoutineGeneratorUiEvent.ExerciseRemoved(dayId, exId))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneratorBottomBar(
    uiState: RoutineGeneratorUiState,
    onGenerate: () -> Unit,
    onSave: () -> Unit
) {
    Surface(
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        val isPreview = uiState.step == GeneratorStep.PREVIEW
        val canSave = (uiState.generatedPlan?.folderName?.isNotBlank() == true) && !uiState.isSaving
        val isBusy = uiState.isGenerating || uiState.isSaving

        Button(
            onClick = if (isPreview) onSave else onGenerate,
            enabled = if (isPreview) canSave else !uiState.isGenerating,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    stringResource(
                        if (isPreview) R.string.generator_action_save_split else R.string.generator_action_generate
                    )
                )
            }
        }
    }
}
