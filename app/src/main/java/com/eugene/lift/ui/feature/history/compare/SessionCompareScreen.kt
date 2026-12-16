package com.eugene.lift.ui.feature.history.compare

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eugene.lift.R
import com.eugene.lift.domain.model.ExerciseComparisonRow
import com.eugene.lift.domain.model.MetricDelta
import com.eugene.lift.domain.model.SessionComparisonResult
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.ui.feature.history.formatDurationSimple
import com.eugene.lift.ui.util.WeightFormatters
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class PickerSide { LEFT, RIGHT }

@Composable
fun SessionCompareRoute(
    onNavigateBack: () -> Unit,
    viewModel: SessionCompareViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SessionCompareScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onSelectLeft = viewModel::selectLeftSession,
        onSelectRight = viewModel::selectRightSession,
        onSwap = viewModel::swapSessions
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionCompareScreen(
    uiState: SessionCompareUiState,
    onNavigateBack: () -> Unit,
    onSelectLeft: (String) -> Unit,
    onSelectRight: (String) -> Unit,
    onSwap: () -> Unit
) {
    var activePickerSide by remember { mutableStateOf<PickerSide?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.compare_sessions_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    if (uiState.comparison != null) {
                        IconButton(onClick = onSwap) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = stringResource(R.string.compare_swap_action)
                            )
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            uiState.sessions.size < 2 || uiState.comparison == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = stringResource(R.string.compare_need_two_sessions),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            else -> {
                val comparison = uiState.comparison
                val unit = uiState.userSettings.weightUnit
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SessionSelectorRow(
                            leftSession = comparison.leftSession,
                            rightSession = comparison.rightSession,
                            onPickLeft = { activePickerSide = PickerSide.LEFT },
                            onPickRight = { activePickerSide = PickerSide.RIGHT }
                        )
                    }
                    item {
                        ComparisonSummaryCard(
                            comparison = comparison,
                            weightUnit = unit
                        )
                    }
                    item {
                        Text(
                            text = stringResource(R.string.compare_exercises_header),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    items(comparison.exerciseRows, key = { it.exerciseId }) { row ->
                        ExerciseComparisonCard(
                            row = row,
                            weightUnit = unit
                        )
                    }
                }
            }
        }
    }

    activePickerSide?.let { side ->
        val excludedId = when (side) {
            PickerSide.LEFT -> uiState.rightSession?.id
            PickerSide.RIGHT -> uiState.leftSession?.id
        }
        SessionPickerBottomSheet(
            sessions = uiState.sessions,
            excludedSessionId = excludedId,
            weightUnit = uiState.userSettings.weightUnit,
            onSelect = { selectedId ->
                when (side) {
                    PickerSide.LEFT -> onSelectLeft(selectedId)
                    PickerSide.RIGHT -> onSelectRight(selectedId)
                }
                activePickerSide = null
            },
            onDismiss = { activePickerSide = null }
        )
    }
}

@Composable
private fun SessionSelectorRow(
    leftSession: WorkoutSession,
    rightSession: WorkoutSession,
    onPickLeft: () -> Unit,
    onPickRight: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SessionSelectorTile(
            badge = stringResource(R.string.compare_badge_a),
            session = leftSession,
            onClick = onPickLeft,
            modifier = Modifier.weight(1f)
        )
        SessionSelectorTile(
            badge = stringResource(R.string.compare_badge_b),
            session = rightSession,
            onClick = onPickRight,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SessionSelectorTile(
    badge: String,
    session: WorkoutSession,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d") }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = session.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = session.date.format(dateFmt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ComparisonSummaryCard(
    comparison: SessionComparisonResult,
    weightUnit: WeightUnit
) {
    val unitLabel = if (weightUnit == WeightUnit.LBS) {
        stringResource(R.string.unit_lbs)
    } else {
        stringResource(R.string.unit_kg)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCompareRow(
                label = stringResource(R.string.compare_metric_volume),
                leftValue = "${WeightFormatters.formatWeight(comparison.volume.left, weightUnit)} $unitLabel",
                rightValue = "${WeightFormatters.formatWeight(comparison.volume.right, weightUnit)} $unitLabel",
                delta = comparison.volume
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            MetricCompareRow(
                label = stringResource(R.string.compare_metric_sets),
                leftValue = comparison.totalSets.left.roundToInt().toString(),
                rightValue = comparison.totalSets.right.roundToInt().toString(),
                delta = comparison.totalSets
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            MetricCompareRow(
                label = stringResource(R.string.compare_metric_reps),
                leftValue = comparison.totalReps.left.roundToInt().toString(),
                rightValue = comparison.totalReps.right.roundToInt().toString(),
                delta = comparison.totalReps
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            MetricCompareRow(
                label = stringResource(R.string.compare_metric_duration),
                leftValue = formatDurationSimple(comparison.durationSeconds.left.toLong()),
                rightValue = formatDurationSimple(comparison.durationSeconds.right.toLong()),
                delta = comparison.durationSeconds
            )
        }
    }
}

@Composable
private fun MetricCompareRow(
    label: String,
    leftValue: String,
    rightValue: String,
    delta: MetricDelta
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.1f)
        )
        Text(
            text = leftValue,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End
        )
        Text(
            text = rightValue,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End
        )
        Spacer(modifier = Modifier.width(8.dp))
        DeltaBadge(percentDelta = delta.percentDelta, rawDelta = delta.delta)
    }
}

@Composable
private fun DeltaBadge(percentDelta: Int?, rawDelta: Double) {
    val label = when {
        percentDelta != null && percentDelta > 0 -> "+$percentDelta%"
        percentDelta != null && percentDelta < 0 -> "$percentDelta%"
        abs(rawDelta) < 0.01 -> "="
        else -> "0%"
    }
    val tint: Color
    val bg: Color
    when {
        rawDelta > 0.01 -> {
            tint = MaterialTheme.colorScheme.primary
            bg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        }
        rawDelta < -0.01 -> {
            tint = MaterialTheme.colorScheme.error
            bg = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
        }
        else -> {
            tint = MaterialTheme.colorScheme.onSurfaceVariant
            bg = MaterialTheme.colorScheme.surfaceContainerHighest
        }
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
private fun ExerciseComparisonCard(
    row: ExerciseComparisonRow,
    weightUnit: WeightUnit
) {
    val unitLabel = if (weightUnit == WeightUnit.LBS) {
        stringResource(R.string.unit_lbs)
    } else {
        stringResource(R.string.unit_kg)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.exerciseName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                row.volumeDelta?.let { volDelta ->
                    val pct = row.leftVolume?.takeIf { it > 0.0 }?.let { ((volDelta / it) * 100.0).roundToInt() }
                    DeltaBadge(percentDelta = pct, rawDelta = volDelta)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExerciseSideSummary(
                    badge = stringResource(R.string.compare_badge_a),
                    setsCount = row.leftSets,
                    bestWeight = row.leftBestWeight,
                    weightUnit = weightUnit,
                    unitLabel = unitLabel,
                    modifier = Modifier.weight(1f)
                )
                ExerciseSideSummary(
                    badge = stringResource(R.string.compare_badge_b),
                    setsCount = row.rightSets,
                    bestWeight = row.rightBestWeight,
                    weightUnit = weightUnit,
                    unitLabel = unitLabel,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExerciseSideSummary(
    badge: String,
    setsCount: Int,
    bestWeight: Double?,
    weightUnit: WeightUnit,
    unitLabel: String,
    modifier: Modifier = Modifier
) {
    val bestText = bestWeight?.let { "${WeightFormatters.formatWeight(it, weightUnit)} $unitLabel" } ?: "-"
    Column(modifier = modifier) {
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (setsCount > 0) {
                stringResource(R.string.compare_sets_best_format, setsCount, bestText)
            } else {
                stringResource(R.string.compare_not_performed)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionPickerBottomSheet(
    sessions: List<WorkoutSession>,
    excludedSessionId: String?,
    weightUnit: WeightUnit,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d · HH:mm") }
    val unitLabel = if (weightUnit == WeightUnit.LBS) {
        stringResource(R.string.unit_lbs)
    } else {
        stringResource(R.string.unit_kg)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.compare_pick_session),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(sessions.filter { it.id != excludedSessionId }, key = { it.id }) { item ->
                val volume = item.exercises.sumOf { ex ->
                    ex.sets.filter { it.completed }.sumOf { it.weight * it.reps }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(item.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.date.format(dateFmt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (volume > 0.0) {
                            Text(
                                text = "${WeightFormatters.formatWeight(volume, weightUnit)} $unitLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
