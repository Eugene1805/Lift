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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eugene.lift.R
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.util.PlateBreakdown
import com.eugene.lift.domain.util.PlateCalculator
import com.eugene.lift.domain.util.PlateLoadingMode
import com.eugene.lift.domain.util.WeightQuickAdjuster
import com.eugene.lift.ui.util.WeightFormatters
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlateCalculatorSheet(
    initialWeight: Double,
    weightUnit: WeightUnit,
    loadingMode: PlateLoadingMode = PlateLoadingMode.BARBELL,
    defaultBarWeight: Double = PlateCalculator.defaultBarWeight(weightUnit),
    onDismiss: () -> Unit,
    onApplyWeight: ((Double) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unitLabel = stringResource(
        if (weightUnit == WeightUnit.LBS) R.string.unit_lbs else R.string.unit_kg
    )
    val isSingleStack = loadingMode == PlateLoadingMode.SINGLE_STACK
    val defaultStart = when {
        initialWeight > 0.0 -> initialWeight
        isSingleStack -> 0.0
        defaultBarWeight > 0.0 -> defaultBarWeight
        else -> 0.0
    }
    var weightText by remember(initialWeight, weightUnit, loadingMode) {
        mutableStateOf(formatPlateNumber(defaultStart))
    }
    var barWeight by remember(weightUnit, defaultBarWeight, loadingMode) {
        mutableDoubleStateOf(if (isSingleStack) 0.0 else defaultBarWeight)
    }

    val numericTarget = weightText.toDoubleOrNull() ?: 0.0
    val breakdown = remember(numericTarget, weightUnit, barWeight, isSingleStack) {
        PlateCalculator.calculate(
            targetWeight = numericTarget,
            weightUnit = weightUnit,
            barWeight = if (isSingleStack) 0.0 else barWeight,
            singleStack = isSingleStack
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

            if (!isSingleStack) {
                BarWeightPresetRow(
                    presets = PlateCalculator.barPresets(weightUnit),
                    selectedBarWeight = barWeight,
                    unitLabel = unitLabel,
                    onSelectBarWeight = { barWeight = it }
                )
            }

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

@OptIn(ExperimentalLayoutApi::class)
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
    val maxPlateRef = remember(breakdown.weightUnit) {
        PlateCalculator.standardPlates(breakdown.weightUnit).firstOrNull() ?: 25.0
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
                if (breakdown.isSingleStack) {
                    drawSingleStackPin(
                        expandedPlates = expandedPlates,
                        maxPlateRef = maxPlateRef,
                        pinColor = barColor,
                        plateFill = plateFill,
                        plateOutline = plateOutline
                    )
                } else {
                    drawBarbellSleeves(
                        expandedPlates = expandedPlates,
                        maxPlateRef = maxPlateRef,
                        barColor = barColor,
                        plateFill = plateFill,
                        plateOutline = plateOutline
                    )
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

private fun DrawScope.drawSingleStackPin(
    expandedPlates: List<Double>,
    maxPlateRef: Double,
    pinColor: Color,
    plateFill: Color,
    plateOutline: Color
) {
    val centerY = size.height / 2f
    val pinThickness = 6.dp.toPx()
    val stopWidth = 8.dp.toPx()
    val stopHeight = 30.dp.toPx()
    val plateGap = 5.dp.toPx()
    val plateMaxH = size.height * 0.86f

    val pinLeft = 28.dp.toPx()
    val pinRight = size.width - 28.dp.toPx()
    drawRoundRect(
        color = pinColor.copy(alpha = 0.65f),
        topLeft = Offset(pinLeft, centerY - pinThickness / 2f),
        size = Size(pinRight - pinLeft, pinThickness),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = pinColor,
        topLeft = Offset(pinLeft, centerY - stopHeight / 2f),
        size = Size(stopWidth, stopHeight),
        cornerRadius = CornerRadius(3f, 3f)
    )

    var cursor = pinLeft + stopWidth + 8.dp.toPx()
    expandedPlates.forEach { weight ->
        val ratio = (weight / maxPlateRef).toFloat().coerceIn(0.32f, 1.0f)
        val plateH = plateMaxH * (0.38f + 0.62f * ratio)
        val plateW = if (ratio >= 0.75f) 16.dp.toPx() else 11.dp.toPx()
        val alpha = (0.55f + 0.45f * ratio).coerceIn(0.55f, 1f)
        if (cursor + plateW <= pinRight - 8.dp.toPx()) {
            drawPlateRect(
                left = cursor,
                top = centerY - plateH / 2f,
                width = plateW,
                height = plateH,
                fill = plateFill.copy(alpha = alpha),
                outline = plateOutline
            )
        }
        cursor += plateW + plateGap
    }
}

private fun DrawScope.drawBarbellSleeves(
    expandedPlates: List<Double>,
    maxPlateRef: Double,
    barColor: Color,
    plateFill: Color,
    plateOutline: Color
) {
    val centerY = size.height / 2f
    val shaftHeight = 8.dp.toPx()
    val collarWidth = 10.dp.toPx()
    val collarHeight = 28.dp.toPx()
    val plateGap = 4.dp.toPx()
    val plateMaxH = size.height * 0.86f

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
        val plateH = plateMaxH * (0.38f + 0.62f * ratio)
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

private fun DrawScope.drawPlateRect(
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
            breakdown.isSingleStack && breakdown.platesPerSide.isEmpty() -> stringResource(
                R.string.plate_calculator_no_plates
            )
            breakdown.isSingleStack -> {
                val totalText = breakdown.platesPerSide.joinToString(" + ") { item ->
                    "${item.countPerSide}×${formatPlateNumber(item.plateWeight)}$unitLabel"
                }
                stringResource(R.string.plate_calculator_total_plates, totalText)
            }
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
            val remainderRes = if (breakdown.isSingleStack) {
                R.string.plate_calculator_remainder_total_hint
            } else {
                R.string.plate_calculator_remainder_hint
            }
            Text(
                text = stringResource(
                    remainderRes,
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
