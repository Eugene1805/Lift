package com.eugene.lift.ui.feature.exercises.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eugene.lift.R
import com.eugene.lift.domain.model.DistanceUnit
import com.eugene.lift.domain.model.ExerciseHistoryEntry
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSet
import com.eugene.lift.domain.util.OneRepMaxCalculator
import com.eugene.lift.ui.util.WeightFormatters
import java.math.BigDecimal
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val SECONDS_PER_MINUTE = 60L

internal fun formatExerciseHistorySet(
    set: WorkoutSet,
    measureType: MeasureType,
    weightUnit: WeightUnit,
    weightLabel: String,
    repsLabel: String,
    distanceLabel: String
): String {
    return when (measureType) {
        MeasureType.REPS_AND_WEIGHT -> {
            if (set.weight > 0.0) {
                "${WeightFormatters.formatWeight(set.weight, weightUnit)} $weightLabel × ${set.reps} $repsLabel"
            } else {
                "${set.reps} $repsLabel"
            }
        }
        MeasureType.REPS_ONLY -> "${set.reps} $repsLabel"
        MeasureType.TIME -> formatDurationCompact(set.timeSeconds ?: 0L)
        MeasureType.DISTANCE_TIME -> formatDistanceAndTime(
            distance = set.distance,
            timeSeconds = set.timeSeconds,
            distanceLabel = distanceLabel
        )
    }
}

internal fun selectOverallBestSet(
    entries: List<ExerciseHistoryEntry>,
    measureType: MeasureType
): WorkoutSet? {
    val bestSets = entries.mapNotNull { it.bestSet }
    if (bestSets.isEmpty()) return null
    return when (measureType) {
        MeasureType.REPS_AND_WEIGHT -> bestSets.maxByOrNull { set ->
            if (set.reps > 0 && set.weight > 0.0) set.weight * (1.0 + set.reps / 30.0) else 0.0
        }
        MeasureType.REPS_ONLY -> bestSets.maxByOrNull { it.reps }
        MeasureType.TIME -> bestSets.maxByOrNull { it.timeSeconds ?: 0L }
        MeasureType.DISTANCE_TIME -> bestSets.maxWithOrNull(
            compareBy({ it.distance ?: 0.0 }, { it.timeSeconds ?: 0L })
        )
    }
}

private fun formatDurationCompact(seconds: Long): String {
    val safeSeconds = seconds.coerceAtLeast(0L)
    if (safeSeconds < SECONDS_PER_MINUTE) {
        return "${safeSeconds}s"
    }
    val minutes = safeSeconds / SECONDS_PER_MINUTE
    val remSeconds = safeSeconds % SECONDS_PER_MINUTE
    return "%d:%02d".format(minutes, remSeconds)
}

private fun formatDistanceAndTime(
    distance: Double?,
    timeSeconds: Long?,
    distanceLabel: String
): String {
    val parts = buildList {
        if (distance != null && distance > 0.0) {
            val formattedDistance = BigDecimal.valueOf(distance).stripTrailingZeros().toPlainString()
            add("$formattedDistance $distanceLabel")
        }
        if (timeSeconds != null && timeSeconds > 0L) {
            add(formatDurationCompact(timeSeconds))
        }
    }
    return parts.joinToString(" · ").ifEmpty { "-" }
}

private fun formatEffortTag(set: WorkoutSet): String? = when {
    set.rpe != null -> "RPE ${set.rpe}"
    set.rir != null -> "RIR ${set.rir}"
    else -> null
}

@Composable
fun ExerciseHistoryTab(
    entries: List<ExerciseHistoryEntry>,
    measureType: MeasureType,
    weightUnit: WeightUnit,
    distanceUnit: DistanceUnit,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) {
        ExerciseHistoryEmptyState(modifier = modifier)
        return
    }

    val weightLabel = if (weightUnit == WeightUnit.LBS) {
        stringResource(R.string.unit_lbs)
    } else {
        stringResource(R.string.unit_kg)
    }
    val repsLabel = stringResource(R.string.unit_reps)
    val distanceLabel = if (distanceUnit == DistanceUnit.MILES) {
        stringResource(R.string.unit_miles)
    } else {
        stringResource(R.string.unit_km)
    }
    val totalSets = remember(entries) { entries.sumOf { it.completedSets.size } }
    val bestSet = remember(entries, measureType) { selectOverallBestSet(entries, measureType) }
    val bestLabel = bestSet?.let {
        formatExerciseHistorySet(it, measureType, weightUnit, weightLabel, repsLabel, distanceLabel)
    } ?: "-"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "history_summary", contentType = "summary") {
            ExerciseHistorySummaryCard(
                sessionsCount = entries.size,
                bestLabel = bestLabel,
                totalSets = totalSets
            )
        }

        if (measureType == MeasureType.REPS_AND_WEIGHT && bestSet != null && bestSet.weight > 0.0 && bestSet.reps > 0) {
            item(key = "history_1rm", contentType = "one_rm") {
                EstimatedOneRepMaxCard(
                    bestSet = bestSet,
                    weightUnit = weightUnit,
                    weightLabel = weightLabel,
                    repsLabel = repsLabel
                )
            }
        }

        items(
            items = entries,
            key = { entry -> entry.sessionId },
            contentType = { "history_session" }
        ) { entry ->
            ExerciseHistorySessionCard(
                entry = entry,
                measureType = measureType,
                weightUnit = weightUnit,
                weightLabel = weightLabel,
                repsLabel = repsLabel,
                distanceLabel = distanceLabel
            )
        }
    }
}

@Composable
private fun ExerciseHistoryEmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.exercise_history_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.exercise_history_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ExerciseHistorySummaryCard(
    sessionsCount: Int,
    bestLabel: String,
    totalSets: Int
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SummaryMetricColumn(
                label = stringResource(R.string.exercise_history_sessions_label),
                value = sessionsCount.toString(),
                modifier = Modifier.weight(1f)
            )
            SummaryMetricColumn(
                label = stringResource(R.string.exercise_history_best_label),
                value = bestLabel,
                modifier = Modifier.weight(1.6f)
            )
            SummaryMetricColumn(
                label = stringResource(R.string.exercise_history_sets_label),
                value = totalSets.toString(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryMetricColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EstimatedOneRepMaxCard(
    bestSet: WorkoutSet,
    weightUnit: WeightUnit,
    weightLabel: String,
    repsLabel: String
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var weightInput by rememberSaveable(bestSet.weight) {
        mutableStateOf(WeightFormatters.formatWeight(bestSet.weight, weightUnit))
    }
    var repsInput by rememberSaveable(bestSet.reps) {
        mutableStateOf(bestSet.reps.toString())
    }

    val numericWeight = weightInput.toDoubleOrNull() ?: 0.0
    val numericReps = repsInput.toIntOrNull() ?: 0
    val estimated1Rm = remember(numericWeight, numericReps) {
        OneRepMaxCalculator.estimate(numericWeight, numericReps)
    }
    val zones = remember(estimated1Rm) {
        OneRepMaxCalculator.trainingZones(estimated1Rm)
    }
    val formatted1Rm = if (estimated1Rm > 0.0) {
        "${WeightFormatters.formatWeight(estimated1Rm, weightUnit)} $weightLabel"
    } else {
        "-"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.exercise_1rm_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatted1Rm,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(
                            R.string.exercise_1rm_based_on,
                            WeightFormatters.formatWeight(bestSet.weight, weightUnit),
                            weightLabel,
                            bestSet.reps,
                            repsLabel
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.exercise_1rm_zones_cta),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                                    weightInput = input
                                }
                            },
                            label = { Text(weightLabel.uppercase()) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = repsInput,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.all { it.isDigit() }) {
                                    repsInput = input.take(3)
                                }
                            },
                            label = { Text(repsLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (zones.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            maxItemsInEachRow = 2,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            zones.forEach { zone ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${zone.percentage}% (${zone.targetReps}r)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${WeightFormatters.formatWeight(zone.weight, weightUnit)} $weightLabel",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseHistorySessionCard(
    entry: ExerciseHistoryEntry,
    measureType: MeasureType,
    weightUnit: WeightUnit,
    weightLabel: String,
    repsLabel: String,
    distanceLabel: String
) {
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.sessionName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.date.format(dateFormatter),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (entry.totalVolume > 0.0) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${WeightFormatters.formatWeight(entry.totalVolume, weightUnit)} $weightLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                entry.completedSets.forEachIndexed { index, set ->
                    ExerciseHistorySetRow(
                        setNumber = index + 1,
                        set = set,
                        measureType = measureType,
                        weightUnit = weightUnit,
                        weightLabel = weightLabel,
                        repsLabel = repsLabel,
                        distanceLabel = distanceLabel
                    )
                }
            }

            if (!entry.note.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExerciseHistorySetRow(
    setNumber: Int,
    set: WorkoutSet,
    measureType: MeasureType,
    weightUnit: WeightUnit,
    weightLabel: String,
    repsLabel: String,
    distanceLabel: String
) {
    val setText = formatExerciseHistorySet(
        set = set,
        measureType = measureType,
        weightUnit = weightUnit,
        weightLabel = weightLabel,
        repsLabel = repsLabel,
        distanceLabel = distanceLabel
    )
    val effortTag = formatEffortTag(set)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.exercise_history_set_number, setNumber),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = setText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (effortTag != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = effortTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (set.isPr) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = stringResource(R.string.cd_pr_icon),
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
