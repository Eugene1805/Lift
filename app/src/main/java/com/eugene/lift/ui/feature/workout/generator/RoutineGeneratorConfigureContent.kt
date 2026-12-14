package com.eugene.lift.ui.feature.workout.generator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eugene.lift.R
import com.eugene.lift.domain.model.ExperienceLevel
import com.eugene.lift.domain.model.MuscleFocus
import com.eugene.lift.domain.model.RoutineGeneratorRequest
import com.eugene.lift.domain.model.SessionDuration
import com.eugene.lift.domain.model.TrainingGoal
import com.eugene.lift.domain.usecase.generator.RoutineSplitBlueprint

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineGeneratorConfigureContent(
    request: RoutineGeneratorRequest,
    onGoalSelected: (TrainingGoal) -> Unit,
    onDaysSelected: (Int) -> Unit,
    onDurationSelected: (SessionDuration) -> Unit,
    onLevelSelected: (ExperienceLevel) -> Unit,
    onPriorityMuscleToggled: (MuscleFocus) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSplitType = RoutineSplitBlueprint.forDays(request.daysPerWeek).splitType

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "goal_section") {
            GeneratorSection(title = stringResource(R.string.generator_section_goal)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrainingGoal.entries.forEach { goal ->
                        SelectableOptionCard(
                            title = stringResource(goal.labelRes),
                            description = stringResource(goal.descriptionRes),
                            selected = request.goal == goal,
                            onClick = { onGoalSelected(goal) }
                        )
                    }
                }
            }
        }

        item(key = "days_section") {
            GeneratorSection(
                title = stringResource(R.string.generator_section_days),
                subtitle = stringResource(
                    R.string.generator_split_preview,
                    stringResource(activeSplitType.labelRes)
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (2..6).forEach { dayCount ->
                        val isSelected = request.daysPerWeek == dayCount
                        FilterChip(
                            selected = isSelected,
                            onClick = { onDaysSelected(dayCount) },
                            label = {
                                Text(
                                    text = "$dayCount",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item(key = "duration_section") {
            GeneratorSection(title = stringResource(R.string.generator_section_duration)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SessionDuration.entries.forEach { duration ->
                        FilterChip(
                            selected = request.duration == duration,
                            onClick = { onDurationSelected(duration) },
                            label = { Text(stringResource(duration.labelRes)) }
                        )
                    }
                }
            }
        }

        item(key = "level_section") {
            GeneratorSection(title = stringResource(R.string.generator_section_level)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExperienceLevel.entries.forEach { level ->
                        SelectableOptionCard(
                            title = stringResource(level.labelRes),
                            description = stringResource(level.descriptionRes),
                            selected = request.level == level,
                            onClick = { onLevelSelected(level) }
                        )
                    }
                }
            }
        }

        item(key = "priority_section") {
            GeneratorSection(
                title = stringResource(R.string.generator_section_priority),
                subtitle = stringResource(R.string.generator_priority_hint, request.priorityMuscles.size)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MuscleFocus.entries.forEach { focus ->
                        val isSelected = focus in request.priorityMuscles
                        val canSelectMore = request.priorityMuscles.size < 3
                        FilterChip(
                            selected = isSelected,
                            onClick = { onPriorityMuscleToggled(focus) },
                            enabled = isSelected || canSelectMore,
                            label = { Text(stringResource(focus.labelRes)) },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GeneratorSection(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        content()
    }
}

@Composable
private fun SelectableOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.cd_check_selected),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .size(20.dp)
                )
            }
        }
    }
}
