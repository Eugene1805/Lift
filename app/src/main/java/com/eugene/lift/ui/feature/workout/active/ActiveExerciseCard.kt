package com.eugene.lift.ui.feature.workout.active

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eugene.lift.R
import com.eugene.lift.domain.model.DistanceUnit
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.UserSettings
import com.eugene.lift.domain.model.WorkoutSet
import com.eugene.lift.domain.util.PlateCalculator
import com.eugene.lift.ui.components.DeleteConfirmationRow
import com.eugene.lift.ui.components.SwipeableSetRowWrapper
import com.eugene.lift.ui.components.exerciseillustration.ExerciseThumbnail
import com.eugene.lift.ui.util.WeightFormatters

@Composable
fun ActiveExerciseCard(
    exercise: SessionExercise,
    exerciseHistory: List<WorkoutSet>,
    effortMetric: String?,
    weightUnitLabel: String,
    userSettings: UserSettings,
    callbacks: ExerciseCallbacks
) {
    val setsInDeleteMode = remember { mutableStateListOf<String>() }
    var showNoteField by remember(exercise.id) { mutableStateOf(!exercise.note.isNullOrEmpty()) }
    var showPlateCalculator by remember(exercise.id) { mutableStateOf(false) }
    val plateLoadingMode = remember(exercise.exercise) {
        PlateCalculator.loadingModeFor(exercise.exercise)
    }
    val supportsPlateCalculator = plateLoadingMode != null

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ExerciseHeader(
                title = exercise.exercise.name,
                imagePath = exercise.exercise.imagePath,
                hasNote = !exercise.note.isNullOrEmpty(),
                showPlateCalculatorAction = supportsPlateCalculator,
                onPlateCalculatorClick = { showPlateCalculator = true },
                onExerciseClick = callbacks.onExerciseClick,
                onAddEditNote = { showNoteField = true },
                onDelete = callbacks.onDeleteExercise,
                onReplace = callbacks.onReplaceExercise
            )
            SetHeaders(
                measureType = exercise.exercise.measureType,
                weightUnitLabel = weightUnitLabel,
                effortMetric = effortMetric,
                userSettings = userSettings
            )

            exercise.sets.forEachIndexed { setIndex, set ->
                val historySet = exerciseHistory.getOrNull(setIndex)

                key(set.id) {
                    if (set.id in setsInDeleteMode) {
                        DeleteConfirmationRow(
                            setNumber = setIndex + 1,
                            onConfirm = {
                                callbacks.onRemoveSet(setIndex)
                                setsInDeleteMode.remove(set.id)
                            },
                            onCancel = { setsInDeleteMode.remove(set.id) }
                        )
                    } else {
                        SwipeableSetRowWrapper(
                            itemKey = set.id,
                            onSwipeTriggered = { setsInDeleteMode.add(set.id) }
                        ) {
                            SetRowItem(
                                set = set,
                                callbacks = callbacks.asSetRowCallbacks(setIndex),
                                context = SetRowContext(
                                    measureType = exercise.exercise.measureType,
                                    setNumber = setIndex + 1,
                                    historySet = historySet,
                                    effortMetric = effortMetric,
                                    weightUnitLabel = weightUnitLabel,
                                    userSettings = userSettings
                                )
                            )
                        }
                    }
                }
            }

            ExerciseFooter(
                onAddSet = callbacks.onAddSet,
                showNoteField = showNoteField,
                note = exercise.note ?: "",
                onNoteChange = { value ->
                    callbacks.onExerciseNoteChange(value)
                    if (value.isEmpty()) showNoteField = false
                }
            )
        }
    }

    if (showPlateCalculator && plateLoadingMode != null) {
        val targetSetIndex = remember(exercise.sets) {
            exercise.sets.indexOfFirst { !it.completed }.takeIf { it >= 0 }
                ?: exercise.sets.lastIndex.takeIf { it >= 0 }
        }
        val seedWeight = remember(exercise.sets, targetSetIndex) {
            targetSetIndex?.let { exercise.sets[it].weight }?.takeIf { it > 0.0 }
                ?: exercise.sets.maxOfOrNull { it.weight }?.takeIf { it > 0.0 }
                ?: 0.0
        }
        val defaultBarWeight = remember(exercise.exercise, userSettings.weightUnit) {
            PlateCalculator.defaultBarWeightFor(exercise.exercise, userSettings.weightUnit)
        }

        PlateCalculatorSheet(
            initialWeight = seedWeight,
            weightUnit = userSettings.weightUnit,
            loadingMode = plateLoadingMode,
            defaultBarWeight = defaultBarWeight,
            onDismiss = { showPlateCalculator = false },
            onApplyWeight = targetSetIndex?.let { idx ->
                { appliedWeight ->
                    callbacks.onWeightChange(
                        idx,
                        WeightFormatters.formatWeight(appliedWeight, userSettings.weightUnit)
                    )
                }
            }
        )
    }
}

@Composable
private fun ExerciseHeader(
    title: String,
    imagePath: String?,
    hasNote: Boolean,
    showPlateCalculatorAction: Boolean,
    onPlateCalculatorClick: () -> Unit,
    onExerciseClick: () -> Unit,
    onAddEditNote: () -> Unit,
    onDelete: () -> Unit,
    onReplace: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onExerciseClick)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WorkoutExerciseThumbnail(
                exerciseName = title,
                imagePath = imagePath,
                size = 42.dp,
                cornerRadius = 12.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Black
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showPlateCalculatorAction) {
                IconButton(onClick = onPlateCalculatorClick) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = stringResource(R.string.cd_plate_calculator),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (hasNote) stringResource(R.string.active_workout_edit_note)
                                else stringResource(R.string.active_workout_add_note)
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.Note, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onAddEditNote()
                        }
                    )

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.active_workout_replace_exercise)) },
                        leadingIcon = {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onReplace()
                        }
                    )

                    if (showPlateCalculatorAction) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plate_calculator_title)) },
                            leadingIcon = {
                                Icon(Icons.Default.Calculate, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onPlateCalculatorClick()
                            }
                        )
                    }

                    HorizontalDivider()

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.active_workout_delete_exercise),
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SetHeaders(measureType: MeasureType, weightUnitLabel: String, effortMetric: String?, userSettings: UserSettings) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.active_workout_set), modifier = Modifier.width(32.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)

        when (measureType) {
            MeasureType.REPS_AND_WEIGHT -> {
                Text(weightUnitLabel.uppercase(), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.active_workout_reps), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
            }
            MeasureType.REPS_ONLY -> {
                Text(stringResource(R.string.active_workout_reps), modifier = Modifier.weight(2f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
            }
            MeasureType.DISTANCE_TIME -> {
                val distUnit = if (userSettings.distanceUnit == DistanceUnit.KM) "KM" else "MI"
                Text(distUnit, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.active_workout_time_label), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
            }
            MeasureType.TIME -> {
                Text(stringResource(R.string.active_workout_time_label), modifier = Modifier.weight(2f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
            }
        }

        if (effortMetric != null) {
            Text(
                text = effortMetric,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.width(48.dp))
    }
}

@Composable
private fun ExerciseFooter(
    onAddSet: () -> Unit,
    showNoteField: Boolean,
    note: String,
    onNoteChange: (String) -> Unit
) {
    TextButton(
        onClick = onAddSet,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Icon(Icons.Default.Add, stringResource(R.string.cd_add), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.active_workout_add_set))
    }

    if (showNoteField) {
        Text(
            stringResource(R.string.active_workout_exercise_notes_label),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 0.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CompactTextInput(
            value = note,
            onValueChange = onNoteChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
            filterInput = { it }
        )
    }
}

private fun ExerciseCallbacks.asSetRowCallbacks(setIndex: Int): SetRowCallbacks =
    SetRowCallbacks(
        onWeightChange = { onWeightChange(setIndex, it) },
        onRepsChange = { onRepsChange(setIndex, it) },
        onDistanceChange = { onDistanceChange(setIndex, it) },
        onTimeChange = { onTimeChange(setIndex, it) },
        onRpeChange = { onRpeChange(setIndex, it) },
        onRirChange = { onRirChange(setIndex, it) },
        onCompleted = { onSetCompleted(setIndex) }
    )

@Composable
fun WorkoutExerciseThumbnail(
    exerciseName: String,
    imagePath: String?,
    size: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    ExerciseThumbnail(
        exerciseName = exerciseName,
        imagePath = imagePath,
        size = size,
        cornerRadius = cornerRadius,
        modifier = modifier
    )
}
