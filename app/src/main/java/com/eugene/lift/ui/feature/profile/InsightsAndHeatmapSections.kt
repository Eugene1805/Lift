package com.eugene.lift.ui.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eugene.lift.R
import com.eugene.lift.domain.model.InsightTone
import com.eugene.lift.domain.model.TrainingInsight
import com.eugene.lift.domain.usecase.profile.BodyPartFrequency
import com.eugene.lift.domain.usecase.profile.HeatmapWindow

@Composable
fun SmartInsightsSection(
    insights: List<TrainingInsight>,
    modifier: Modifier = Modifier
) {
    if (insights.isEmpty()) return

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.insights_section_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            insights.forEach { insight ->
                InsightRow(insight = insight)
            }
        }
    }
}

@Composable
private fun InsightRow(insight: TrainingInsight) {
    val tint = insightTint(insight.tone)
    val icon = insightIcon(insight)
    val text = insightText(insight)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun insightTint(tone: InsightTone): Color = when (tone) {
    InsightTone.POSITIVE -> MaterialTheme.colorScheme.primary
    InsightTone.RECOVERY -> MaterialTheme.colorScheme.tertiary
    InsightTone.INFO -> MaterialTheme.colorScheme.secondary
    InsightTone.WARNING -> MaterialTheme.colorScheme.error
}

private fun insightIcon(insight: TrainingInsight): ImageVector = when (insight) {
    is TrainingInsight.VolumeTrend -> if (insight.isIncrease) {
        Icons.AutoMirrored.Filled.TrendingUp
    } else {
        Icons.AutoMirrored.Filled.TrendingDown
    }
    is TrainingInsight.RecoverySuggestion -> Icons.Default.SelfImprovement
    is TrainingInsight.ExerciseComparison -> Icons.Default.AutoGraph
    is TrainingInsight.DeloadSuggestion -> Icons.Default.BatteryAlert
}

@Composable
private fun insightText(insight: TrainingInsight): String = when (insight) {
    is TrainingInsight.VolumeTrend -> if (insight.isIncrease) {
        stringResource(R.string.insight_volume_up, insight.percentChange)
    } else {
        stringResource(R.string.insight_volume_down, insight.percentChange)
    }
    is TrainingInsight.RecoverySuggestion -> stringResource(
        R.string.insight_recovery_rest,
        insight.consecutiveDays
    )
    is TrainingInsight.ExerciseComparison -> {
        val slowerLabel = if (insight.slowerGainPercent >= 0) {
            "+${insight.slowerGainPercent}%"
        } else {
            "${insight.slowerGainPercent}%"
        }
        stringResource(
            R.string.insight_exercise_faster,
            insight.fasterExerciseName,
            insight.fasterGainPercent,
            insight.slowerExerciseName,
            slowerLabel
        )
    }
    is TrainingInsight.DeloadSuggestion -> stringResource(
        R.string.insight_deload_suggested,
        insight.highVolumeWeeks,
        insight.volumeIncreasePercent
    )
}

@Composable
fun BodyPartFrequencySection(
    frequencies: List<BodyPartFrequency>,
    selectedWindow: HeatmapWindow,
    onWindowChange: (HeatmapWindow) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.muscle_heatmap_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HeatmapWindowToggle(
                    selectedWindow = selectedWindow,
                    onWindowChange = onWindowChange
                )
            }

            if (frequencies.isEmpty()) {
                Text(
                    text = stringResource(R.string.muscle_heatmap_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    frequencies.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { item ->
                                BodyPartHeatmapTile(
                                    item = item,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                HeatmapIntensityLegend()
            }
        }
    }
}

@Composable
private fun HeatmapWindowToggle(
    selectedWindow: HeatmapWindow,
    onWindowChange: (HeatmapWindow) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        HeatmapWindow.entries.forEach { window ->
            val selected = window == selectedWindow
            val labelRes = if (window == HeatmapWindow.SEVEN_DAYS) {
                R.string.muscle_heatmap_window_7d
            } else {
                R.string.muscle_heatmap_window_30d
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onWindowChange(window) }
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun BodyPartHeatmapTile(
    item: BodyPartFrequency,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val fillAlpha = 0.08f + item.intensity * 0.32f
    val borderAlpha = 0.25f + item.intensity * 0.45f

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = primary.copy(alpha = fillAlpha),
        border = BorderStroke(1.dp, primary.copy(alpha = borderAlpha))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = stringResource(item.bodyPart.labelRes),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(
                    R.string.muscle_heatmap_sets_sessions,
                    item.completedSets,
                    item.sessionCount
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeatmapIntensityLegend() {
    val primary = MaterialTheme.colorScheme.primary
    val levels = listOf(0.10f, 0.20f, 0.30f, 0.40f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.muscle_heatmap_legend_low),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(6.dp))
        levels.forEach { alpha ->
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .padding(1.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(primary.copy(alpha = alpha))
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.muscle_heatmap_legend_high),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
