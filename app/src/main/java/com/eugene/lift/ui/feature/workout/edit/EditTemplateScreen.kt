package com.eugene.lift.ui.feature.workout.edit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eugene.lift.R
import com.eugene.lift.domain.model.TemplateExercise
import com.eugene.lift.ui.util.rememberDragDropState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTemplateRoute(
    onNavigateBack: () -> Unit,
    onAddExerciseClick: () -> Unit,
    onReplaceExerciseClick: (Int) -> Unit = {},
    viewModel: EditTemplateViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaveCompleted) {
        if (uiState.isSaveCompleted) {
            onNavigateBack()
            viewModel.onEvent(EditTemplateUiEvent.NavigationHandled)
        }
    }

    EditTemplateScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onEvent = { event ->
            when (event) {
                EditTemplateUiEvent.AddExerciseClicked -> onAddExerciseClick()
                is EditTemplateUiEvent.ExerciseReplaceClicked -> onReplaceExerciseClick(event.exerciseIndex)
                else -> viewModel.onEvent(event)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EditTemplateScreen(
    uiState: EditTemplateUiState,
    onNavigateBack: () -> Unit,
    onEvent: (EditTemplateUiEvent) -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_edit_routine)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                },
                actions = {
                    Button(
                        onClick = { onEvent(EditTemplateUiEvent.SaveClicked) },
                        enabled = !uiState.isSaving && !uiState.isNameError
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onEvent(EditTemplateUiEvent.AddExerciseClicked) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text(stringResource(R.string.btn_add_exercise)) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            val isNameError = uiState.isNameError

            OutlinedTextField(
                value = uiState.name,
                onValueChange = { onEvent(EditTemplateUiEvent.NameChanged(it)) },
                label = { Text(stringResource(R.string.label_routine_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = isNameError,
                supportingText = {
                    Text(
                        text = stringResource(
                            id = R.string.text_field_character_counter,
                            uiState.name.length,
                            MAX_TEMPLATE_NAME_LENGTH
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        color = if (uiState.name.length > MAX_TEMPLATE_NAME_LENGTH) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(stringResource(R.string.exercises), style = MaterialTheme.typography.titleMedium)

            Spacer(modifier = Modifier.height(8.dp))

            val lazyListState = rememberLazyListState()
            val haptic = LocalHapticFeedback.current
            val currentExercises by rememberUpdatedState(uiState.exercises)
            val dragDropState = rememberDragDropState(
                lazyListState = lazyListState,
                headerCount = 0,
                itemCount = uiState.exercises.size,
                onMove = { from, to ->
                    onEvent(EditTemplateUiEvent.ExercisesReordered(from, to))
                }
            )

            LazyColumn(
                state = lazyListState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(uiState.exercises, key = { _, item -> item.id }) { index, item ->
                    val isDragging = dragDropState.draggingItemKey == item.id
                    val containerModifier = if (isDragging) {
                        Modifier
                            .fillMaxWidth()
                            .zIndex(1f)
                            .graphicsLayer {
                                translationY = dragDropState.translationYFor(item.id)
                                scaleX = 1.02f
                                scaleY = 1.02f
                            }
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .animateItem()
                    }

                    val dragHandleModifier = Modifier.pointerInput(item.id) {
                        detectDragGestures(
                            onDragStart = {
                                val currentIndex = currentExercises.indexOfFirst { it.id == item.id }
                                if (currentIndex >= 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    dragDropState.onDragStart(item.id, currentIndex)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (dragDropState.onDragBy(dragAmount.y)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = { dragDropState.onDragEnd() },
                            onDragCancel = { dragDropState.onDragCancelled() }
                        )
                    }

                    Box(modifier = containerModifier) {
                        TemplateExerciseRowDraggable(
                            item = item,
                            isDragging = isDragging,
                            dragHandleModifier = dragHandleModifier,
                            onReplace = { onEvent(EditTemplateUiEvent.ExerciseReplaceClicked(index)) },
                            onRemove = { onEvent(EditTemplateUiEvent.ExerciseRemoved(item.id)) },
                            onConfigChange = { s, r ->
                                onEvent(EditTemplateUiEvent.ExerciseConfigChanged(item.id, s, r))
                            }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
fun TemplateExerciseRowDraggable(
    item: TemplateExercise,
    isDragging: Boolean,
    dragHandleModifier: Modifier = Modifier,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    onConfigChange: (sets: String, reps: String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isDragging) Modifier.shadow(8.dp, MaterialTheme.shapes.medium) else Modifier),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = if (isDragging) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = dragHandleModifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = stringResource(R.string.exercise_drag_handle),
                    tint = if (isDragging) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = item.exercise.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicTextField(
                        value = item.targetSets.toString(),
                        onValueChange = { onConfigChange(it, item.targetReps) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = "  ×  ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicTextField(
                        value = item.targetReps,
                        onValueChange = { onConfigChange(item.targetSets.toString(), it) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            IconButton(onClick = onReplace, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.action_edit),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.component_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
