package com.eugene.lift.ui.feature.workout.active

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eugene.lift.R
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.util.SetValidationWarning
import com.eugene.lift.ui.util.WeightFormatters

@Composable
fun ActiveSaveAsTemplateDialog(show: Boolean, onDismiss: () -> Unit, onSave: () -> Unit, onSkip: () -> Unit) {
    if (!show) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_as_template_title)) },
        text = { Text(stringResource(R.string.save_as_template_message)) },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.save_as_template_confirm)) } },
        dismissButton = { TextButton(onClick = onSkip) { Text(stringResource(R.string.save_as_template_decline)) } }
    )
}

@Composable
fun ActiveUpdateTemplateDialog(show: Boolean, onDismiss: () -> Unit, onUpdate: () -> Unit, onKeep: () -> Unit) {
    if (!show) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_template_title)) },
        text = { Text(stringResource(R.string.update_template_message)) },
        confirmButton = { TextButton(onClick = onUpdate) { Text(stringResource(R.string.update_template_confirm)) } },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(R.string.update_template_decline)) } }
    )
}

@Composable
fun ActiveExitWorkoutDialog(show: Boolean, onDismiss: () -> Unit, onConfirmExit: () -> Unit) {
    if (!show) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.exit_workout_title)) },
        text = { Text(stringResource(R.string.exit_workout_message)) },
        confirmButton = { TextButton(onClick = onConfirmExit) { Text(stringResource(R.string.exit_workout_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.exit_workout_cancel)) } }
    )
}

@Composable
fun ActiveFinishBlockedDialog(
    show: Boolean,
    titleResId: Int,
    messageResId: Int,
    onDismiss: () -> Unit,
    onKeepEditing: () -> Unit,
    onSaveDraft: () -> Unit
) {
    if (!show) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleResId)) },
        text = { Text(stringResource(messageResId)) },
        confirmButton = {
            TextButton(onClick = onKeepEditing) {
                Text(stringResource(R.string.workout_finish_keep_editing))
            }
        },
        dismissButton = {
            TextButton(onClick = onSaveDraft) {
                Text(stringResource(R.string.workout_finish_save_draft))
            }
        }
    )
}

@Composable
fun ActiveSetValidationDialog(
    pending: PendingSetValidation?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val warning = pending?.warning ?: return
    val kgLabel = stringResource(R.string.unit_kg)
    val lbsLabel = stringResource(R.string.unit_lbs)

    val message = when (warning) {
        is SetValidationWarning.ExtremeWeight -> {
            val unitLabel = if (warning.unit == WeightUnit.KG) kgLabel else lbsLabel
            stringResource(
                R.string.set_validation_extreme_weight,
                WeightFormatters.formatWeight(warning.enteredWeight, warning.unit),
                unitLabel,
                warning.exerciseName
            )
        }
        is SetValidationWarning.SuddenWeightJump -> {
            val unitLabel = if (warning.unit == WeightUnit.KG) kgLabel else lbsLabel
            stringResource(
                R.string.set_validation_weight_jump,
                WeightFormatters.formatWeight(warning.enteredWeight, warning.unit),
                unitLabel,
                WeightFormatters.formatWeight(warning.previousBestWeight, warning.unit),
                warning.exerciseName
            )
        }
        is SetValidationWarning.ExtremeReps -> stringResource(
            R.string.set_validation_extreme_reps,
            warning.enteredReps,
            warning.exerciseName
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.set_validation_title)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.set_validation_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_validation_edit))
            }
        }
    )
}
