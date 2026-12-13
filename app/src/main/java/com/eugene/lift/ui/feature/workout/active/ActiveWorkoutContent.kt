package com.eugene.lift.ui.feature.workout.active

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.eugene.lift.R
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.WorkoutSet
import com.eugene.lift.ui.util.DragDropState
import com.eugene.lift.ui.util.rememberDragDropState

@Composable
fun WorkoutContent(
    uiState: ActiveWorkoutUiState,
    weightUnitLabel: String,
    onEvent: (ActiveWorkoutUiEvent) -> Unit,
    showSessionNote: Boolean,
    modifier: Modifier = Modifier
) {
    val lazyListState = rememberLazyListState()
    val dragDropState = rememberDragDropState(
        lazyListState = lazyListState,
        headerCount = if (showSessionNote) 1 else 0,
        itemCount = uiState.exercises.size,
        onMove = { from, to ->
            onEvent(ActiveWorkoutUiEvent.ExercisesReordered(from, to))
        }
    )

    Box(modifier = modifier.fillMaxSize()) {
        WorkoutContentList(
            uiState = uiState,
            weightUnitLabel = weightUnitLabel,
            onEvent = onEvent,
            showSessionNote = showSessionNote,
            lazyListState = lazyListState,
            dragDropState = dragDropState
        )
    }
}

@Composable
private fun WorkoutContentList(
    uiState: ActiveWorkoutUiState,
    weightUnitLabel: String,
    onEvent: (ActiveWorkoutUiEvent) -> Unit,
    showSessionNote: Boolean,
    lazyListState: LazyListState,
    dragDropState: DragDropState
) {
    LazyColumn(
        state = lazyListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showSessionNote) {
            item(key = "session_note") { SessionNoteSection(uiState = uiState, onEvent = onEvent) }
        }
        workoutExerciseItems(
            uiState = uiState,
            weightUnitLabel = weightUnitLabel,
            onEvent = onEvent,
            dragDropState = dragDropState
        )
        item(key = "add_exercise") { AddExerciseButton(onEvent = onEvent) }
        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun SessionNoteSection(
    uiState: ActiveWorkoutUiState,
    onEvent: (ActiveWorkoutUiEvent) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(text = stringResource(R.string.active_workout_notes_label), style = MaterialTheme.typography.labelMedium)
        CompactTextInput(
            value = uiState.sessionNote ?: "",
            onValueChange = { onEvent(ActiveWorkoutUiEvent.SessionNoteChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Text,
            filterInput = { it }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.workoutExerciseItems(
    uiState: ActiveWorkoutUiState,
    weightUnitLabel: String,
    onEvent: (ActiveWorkoutUiEvent) -> Unit,
    dragDropState: DragDropState
) {
    itemsIndexed(uiState.exercises, key = { _, item -> item.id }) { exIndex, exercise ->
        val isDragging = dragDropState.draggingItemKey == exercise.id
        val itemModifier = if (isDragging) {
            Modifier
                .zIndex(1f)
                .graphicsLayer {
                    translationY = dragDropState.translationYFor(exercise.id)
                    scaleX = 1.02f
                    scaleY = 1.02f
                }
        } else {
            Modifier.animateItem()
        }

        WorkoutExerciseItem(
            uiState = uiState,
            exercise = exercise,
            exIndex = exIndex,
            isDragging = isDragging,
            weightUnitLabel = weightUnitLabel,
            dragDropState = dragDropState,
            onEvent = onEvent,
            modifier = itemModifier
        )
    }
}

@Composable
private fun WorkoutExerciseItem(
    uiState: ActiveWorkoutUiState,
    exercise: SessionExercise,
    exIndex: Int,
    isDragging: Boolean,
    weightUnitLabel: String,
    dragDropState: DragDropState,
    onEvent: (ActiveWorkoutUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val exerciseHistory = uiState.history[exercise.exercise.id] ?: emptyList()
    val callbacks = buildExerciseCallbacks(exIndex = exIndex, exerciseId = exercise.exercise.id, onEvent = onEvent)

    Box(
        modifier = modifier
            .animateContentSize()
            .padding(horizontal = 8.dp)
    ) {
        WorkoutExerciseCardBody(
            uiState = uiState,
            exercise = exercise,
            exerciseHistory = exerciseHistory,
            isDragging = isDragging,
            weightUnitLabel = weightUnitLabel,
            callbacks = callbacks,
            dragDropState = dragDropState
        )
    }
}

@Composable
private fun WorkoutExerciseCardBody(
    uiState: ActiveWorkoutUiState,
    exercise: SessionExercise,
    exerciseHistory: List<WorkoutSet>,
    isDragging: Boolean,
    weightUnitLabel: String,
    callbacks: ExerciseCallbacks,
    dragDropState: DragDropState
) {
    if (uiState.reorderState.isReorderMode) {
        val haptic = LocalHapticFeedback.current
        val currentExercises by rememberUpdatedState(uiState.exercises)
        val dragModifier = Modifier.pointerInput(exercise.id) {
            detectDragGestures(
                onDragStart = {
                    val currentIndex = currentExercises.indexOfFirst { it.id == exercise.id }
                    if (currentIndex >= 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragDropState.onDragStart(exercise.id, currentIndex)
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

        CompactExerciseRow(
            exerciseName = exercise.exercise.name,
            imagePath = exercise.exercise.imagePath,
            isDragging = isDragging,
            modifier = dragModifier,
            dragHandle = {
                Box(
                    modifier = Modifier.size(48.dp),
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
            }
        )
    } else {
        ActiveExerciseCard(
            exercise = exercise,
            exerciseHistory = exerciseHistory,
            effortMetric = uiState.effortMetric,
            weightUnitLabel = weightUnitLabel,
            userSettings = uiState.userSettings,
            callbacks = callbacks
        )
    }
}

private fun buildExerciseCallbacks(
    exIndex: Int,
    exerciseId: String,
    onEvent: (ActiveWorkoutUiEvent) -> Unit
): ExerciseCallbacks {
    val dispatcher = ExerciseEventDispatcher(
        exIndex = exIndex,
        exerciseId = exerciseId,
        onEvent = onEvent
    )
    return ExerciseCallbacks(
        onWeightChange = dispatcher::onWeightChange,
        onRepsChange = dispatcher::onRepsChange,
        onDistanceChange = dispatcher::onDistanceChange,
        onTimeChange = dispatcher::onTimeChange,
        onRpeChange = dispatcher::onRpeChange,
        onRirChange = dispatcher::onRirChange,
        onSetCompleted = dispatcher::onSetCompleted,
        onAddSet = dispatcher::onAddSet,
        onRemoveSet = dispatcher::onRemoveSet,
        onExerciseClick = dispatcher::onExerciseClick,
        onExerciseNoteChange = dispatcher::onExerciseNoteChange,
        onDeleteExercise = dispatcher::onDeleteExercise,
        onReplaceExercise = dispatcher::onReplaceExercise
    )
}

private class ExerciseEventDispatcher(
    private val exIndex: Int,
    private val exerciseId: String,
    private val onEvent: (ActiveWorkoutUiEvent) -> Unit
) {
    fun onWeightChange(setIdx: Int, value: String) = onEvent(ActiveWorkoutUiEvent.WeightChanged(exIndex, setIdx, value))
    fun onRepsChange(setIdx: Int, value: String) = onEvent(ActiveWorkoutUiEvent.RepsChanged(exIndex, setIdx, value))
    fun onDistanceChange(setIdx: Int, value: String) = onEvent(ActiveWorkoutUiEvent.DistanceChanged(exIndex, setIdx, value))
    fun onTimeChange(setIdx: Int, value: String) = onEvent(ActiveWorkoutUiEvent.TimeChanged(exIndex, setIdx, value))
    fun onRpeChange(setIdx: Int, value: Double?) = onEvent(ActiveWorkoutUiEvent.RpeChanged(exIndex, setIdx, value))
    fun onRirChange(setIdx: Int, value: Int?) = onEvent(ActiveWorkoutUiEvent.RirChanged(exIndex, setIdx, value))
    fun onSetCompleted(setIdx: Int) = onEvent(ActiveWorkoutUiEvent.SetCompleted(exIndex, setIdx))
    fun onAddSet() = onEvent(ActiveWorkoutUiEvent.AddSet(exIndex))
    fun onRemoveSet(setIdx: Int) = onEvent(ActiveWorkoutUiEvent.RemoveSet(exIndex, setIdx))
    fun onExerciseClick() = onEvent(ActiveWorkoutUiEvent.ExerciseClicked(exerciseId))
    fun onExerciseNoteChange(note: String) = onEvent(ActiveWorkoutUiEvent.ExerciseNoteChanged(exIndex, note))
    fun onDeleteExercise() = onEvent(ActiveWorkoutUiEvent.RemoveExercise(exIndex))
    fun onReplaceExercise() = onEvent(ActiveWorkoutUiEvent.ReplaceExercise(exIndex))
}

@Composable
private fun AddExerciseButton(onEvent: (ActiveWorkoutUiEvent) -> Unit) {
    OutlinedButton(
        onClick = { onEvent(ActiveWorkoutUiEvent.AddExerciseClicked) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.active_workout_add_exercise))
    }
}

@Composable
fun CompactExerciseRow(
    exerciseName: String,
    imagePath: String?,
    dragHandle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isDragging: Boolean = false
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(if (isDragging) Modifier.shadow(8.dp, MaterialTheme.shapes.medium) else Modifier),
        shape = MaterialTheme.shapes.medium,
        color = if (isDragging) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (isDragging) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WorkoutExerciseThumbnail(
                exerciseName = exerciseName,
                imagePath = imagePath,
                size = 34.dp,
                cornerRadius = 10.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = exerciseName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            dragHandle()
        }
    }
}
