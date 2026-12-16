package com.eugene.lift.ui.feature.workout.active

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eugene.lift.R
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.util.PlateBreakdown
import com.eugene.lift.domain.util.PlateCalculator
import com.eugene.lift.domain.util.WeightQuickAdjuster
import com.eugene.lift.ui.util.WeightFormatters
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlateCalculatorSheet(
    initialWeight: Double,
    weightUnit: WeightUnit,
    onDismiss: () -> Unit,
    onApplyWeight: ((Double) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unitLabel = stringResource(
        if (weightUnit == WeightUnit.LBS) R.string.unit_lbs else R.string.unit_kg
    )
    val defaultStart = if (initialWeight > 0.0) initialWeight else PlateCalculator.defaultBarWeight(weightUnit)
    var weightText by remember(initialWeight, weightUnit) {
        mutableStateOf(formatPlateNumber(defaultStart))
    }
    var barWeight by remember(weightUnit) {
        mutableDoubleStateOf(PlateCalculator.defaultBarWeight(weightUnit))
    }

    val numericTarget = weightText.toDoubleOrNull() ?: 0.0
    val breakdown = remember(numericTarget, weightUnit, barWeight) {
        PlateCalculator.calculate(
            targetWeight = numericTarget,
            weightUnit = weightUnit,
            barWeight = barWeight
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.plate_calculator_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )

            TargetWeightControlRow(
                weightText = weightText,
                unitLabel = unitLabel,
                weightUnit = weightUnit,
                onWeightTextChange = { weightText = it },
                onStepDelta = { delta ->
                    val updated = WeightQuickAdjuster.adjust(numericTarget, delta, weightUnit)
                    weightText = if (updated > 0.0) formatPlateNumber(updated) else "0"
                }
            )

            BarWeightPresetRow(
                presets = PlateCalculator.barPresets(weightUnit),
                selectedBarWeight = barWeight,
                unitLabel = unitLabel,
                onSelectBarWeight = { barWeight = it }
            )

            BarbellVisualCard(
                breakdown = breakdown,
                unitLabel = unitLabel
            )

            PlateBreakdownSummary(
                breakdown = breakdown,
                unitLabel = unitLabel
            )

            if (onApplyWeight != null) {
                Button(
                    onClick = {
                        onApplyWeight(breakdown.achievedTotalWeight)
                        onDismiss()
                    },
                    enabled = numericTarget > 0.0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.plate_calculator_apply,
                            formatPlateNumber(breakdown.achievedTotalWeight),
                            unitLabel
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun TargetWeightControlRow(
    weightText: String,
    unitLabel: String,
    weightUnit: WeightUnit,
    onWeightTextChange: (String) -> Unit,
    onStepDelta: (Int) -> Unit
) {
    val step = WeightFormatters.formatWeight(WeightQuickAdjuster.stepFor(weightUnit), weightUnit)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FilledTonalIconButton(onClick = { onStepDelta(-1) }) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = stringResource(R.string.plate_calculator_decrease_cd, step, unitLabel)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.plate_calculator_target_label, unitLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            CompactDecimalInput(
                value = weightText,
                onValueChange = onWeightTextChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("0") }
            )
        }

        FilledTonalIconButton(onClick = { onStepDelta(+1) }) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.plate_calculator_increase_cd, step, unitLabel)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BarWeightPresetRow(
    presets: List<Double>,
    selectedBarWeight: Double,
    unitLabel: String,
    onSelectBarWeight: (Double) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.plate_calculator_bar_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            presets.forEach { preset ->
                val label = if (preset == 0.0) {
                    stringResource(R.string.plate_calculator_no_bar)
                } else {
                    "${formatPlateNumber(preset)} $unitLabel"
                }
                FilterChip(
                    selected = selectedBarWeight == preset,
                    onClick = { onSelectBarWeight(preset) },
                    label = { Text(label) }
                )
            }
        }
    }
}

@Composable
private fun BarbellVisualCard(
    breakdown: PlateBreakdown,
    unitLabel: String
) {
    val barColor = MaterialTheme.colorScheme.onSurfaceVariant
    val plateFill = MaterialTheme.colorScheme.primary
    val plateOutline = MaterialTheme.colorScheme.onSurface
    val expandedPlates = remember(breakdown.platesPerSide) {
        breakdown.platesPerSide.flatMap { item -> List(item.countPerSide) { item.plateWeight } }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val centerY = size.height / 2f
                val shaftHeight = 8.dp.toPx()
                val collarWidth = 10.dp.toPx()
                val collarHeight = 28.dp.toPx()
                val plateGap = 4.dp.toPx()
                val plateMaxH = size.height * 0.86f
                val maxPlateRef = PlateCalculator.standardPlates(breakdown.weightUnit).firstOrNull() ?: 25.0

                // Symmetrical barbell sleeves from center outward
                val centerHalfGap = size.width * 0.14f
                drawRoundRect(
                    color = barColor.copy(alpha = 0.7f),
                    topLeft = Offset(12.dp.toPx(), centerY - shaftHeight / 2f),
                    size = Size(size.width - 24.dp.toPx(), shaftHeight),
                    cornerRadius = CornerRadius(4f, 4f)
                )

                val leftCollarX = size.width / 2f - centerHalfGap - collarWidth
                val rightCollarX = size.width / 2f + centerHalfGap
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(leftCollarX, centerY - collarHeight / 2f),
                    size = Size(collarWidth, collarHeight),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(rightCollarX, centerY - collarHeight / 2f),
                    size = Size(collarWidth, collarHeight),
                    cornerRadius = CornerRadius(3f, 3f)
                )

                var leftCursor = leftCollarX - plateGap
                var rightCursor = rightCollarX + collarWidth + plateGap

                expandedPlates.forEach { weight ->
                    val ratio = (weight / maxPlateRef).toFloat().coerceIn(0.32f, 1.0f)
                    val plateH = (plateMaxH * (0.38f + 0.62f * ratio))
                    val plateW = if (ratio >= 0.75f) 14.dp.toPx() else 10.dp.toPx()
                    val alpha = (0.55f + 0.45f * ratio).coerceIn(0.55f, 1f)
                    val fill = plateFill.copy(alpha = alpha)

                    if (leftCursor - plateW >= 8.dp.toPx()) {
                        drawPlateRect(
                            left = leftCursor - plateW,
                            top = centerY - plateH / 2f,
                            width = plateW,
                            height = plateH,
                            fill = fill,
                            outline = plateOutline
                        )
                        drawPlateRect(
                            left = rightCursor,
                            top = centerY - plateH / 2f,
                            width = plateW,
                            height = plateH,
                            fill = fill,
                            outline = plateOutline
                        )
                    }

                    leftCursor -= (plateW + plateGap)
                    rightCursor += (plateW + plateGap)
                }
            }

            if (expandedPlates.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    breakdown.platesPerSide.forEach { item ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${item.countPerSide}×${formatPlateNumber(item.plateWeight)} $unitLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPlateRect(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    fill: Color,
    outline: Color
) {
    val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    drawRoundRect(
        color = fill,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner
    )
    drawRoundRect(
        color = outline.copy(alpha = 0.25f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner,
        style = Stroke(width = 1.dp.toPx())
    )
}

@Composable
private fun PlateBreakdownSummary(
    breakdown: PlateBreakdown,
    unitLabel: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val headline = when {
            breakdown.isBelowBarWeight -> stringResource(
                R.string.plate_calculator_below_bar,
                formatPlateNumber(breakdown.barWeight),
                unitLabel
            )
            breakdown.platesPerSide.isEmpty() -> stringResource(
                R.string.plate_calculator_bar_only,
                formatPlateNumber(breakdown.barWeight),
                unitLabel
            )
            else -> {
                val perSideText = breakdown.platesPerSide.joinToString(" + ") { item ->
                    "${item.countPerSide}×${formatPlateNumber(item.plateWeight)}$unitLabel"
                }
                stringResource(R.string.plate_calculator_per_side, perSideText)
            }
        }

        Text(
            text = headline,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (!breakdown.isBelowBarWeight && breakdown.remainderPerSide > 0.0) {
            Text(
                text = stringResource(
                    R.string.plate_calculator_remainder_hint,
                    formatPlateNumber(breakdown.achievedTotalWeight),
                    unitLabel,
                    formatPlateNumber(breakdown.remainderPerSide)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatPlateNumber(value: Double): String {
    return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
