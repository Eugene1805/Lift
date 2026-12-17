package com.eugene.lift.ui.feature.profile.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eugene.lift.R
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.usecase.settings.GetSettingsUseCase
import com.eugene.lift.domain.util.FfmiCalculator
import com.eugene.lift.domain.util.FfmiCategory
import com.eugene.lift.domain.util.FfmiReferenceSex
import com.eugene.lift.domain.util.FfmiResult
import com.eugene.lift.domain.util.WeightConverter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class FfmiCalculatorViewModel @Inject constructor(
    getSettingsUseCase: GetSettingsUseCase
) : ViewModel() {
    val defaultWeightUnit: StateFlow<WeightUnit> = getSettingsUseCase()
        .map { it.weightUnit }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeightUnit.KG)
}

@Composable
fun FfmiCalculatorRoute(
    onNavigateBack: () -> Unit,
    viewModel: FfmiCalculatorViewModel = hiltViewModel()
) {
    val defaultUnit by viewModel.defaultWeightUnit.collectAsStateWithLifecycle()
    FfmiCalculatorScreen(
        initialImperial = defaultUnit == WeightUnit.LBS,
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FfmiCalculatorScreen(
    initialImperial: Boolean = false,
    onNavigateBack: () -> Unit
) {
    var useImperial by rememberSaveable(initialImperial) { mutableStateOf(initialImperial) }
    var referenceSex by rememberSaveable { mutableStateOf(FfmiReferenceSex.MALE) }
    var weightText by rememberSaveable(useImperial) {
        mutableStateOf(if (useImperial) "170" else "77")
    }
    var heightCmText by rememberSaveable { mutableStateOf("178") }
    var heightFeetText by rememberSaveable { mutableStateOf("5") }
    var heightInchesText by rememberSaveable { mutableStateOf("10") }
    var bodyFatPct by rememberSaveable { mutableFloatStateOf(15f) }

    val weightKg = remember(weightText, useImperial) {
        val raw = weightText.toDoubleOrNull() ?: 0.0
        if (useImperial) WeightConverter.lbsToKg(raw) else raw
    }
    val heightCm = remember(heightCmText, heightFeetText, heightInchesText, useImperial) {
        if (useImperial) {
            val ft = heightFeetText.toIntOrNull() ?: 0
            val inches = heightInchesText.toDoubleOrNull() ?: 0.0
            FfmiCalculator.feetInchesToCm(ft, inches)
        } else {
            heightCmText.toDoubleOrNull() ?: 0.0
        }
    }

    val result = remember(weightKg, heightCm, bodyFatPct, referenceSex) {
        FfmiCalculator.calculate(
            weightKg = weightKg,
            heightCm = heightCm,
            bodyFatPercent = bodyFatPct.toDouble(),
            referenceSex = referenceSex
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ffmi_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FfmiControlsCard(
                    useImperial = useImperial,
                    onUnitSystemChange = { useImperial = it },
                    referenceSex = referenceSex,
                    onReferenceSexChange = { referenceSex = it },
                    weightText = weightText,
                    onWeightChange = { weightText = it },
                    heightCmText = heightCmText,
                    onHeightCmChange = { heightCmText = it },
                    heightFeetText = heightFeetText,
                    onHeightFeetChange = { heightFeetText = it },
                    heightInchesText = heightInchesText,
                    onHeightInchesChange = { heightInchesText = it },
                    bodyFatPct = bodyFatPct,
                    onBodyFatChange = { bodyFatPct = it }
                )
            }

            item {
                FfmiResultCard(
                    result = result,
                    referenceSex = referenceSex,
                    useImperial = useImperial
                )
            }

            item {
                FfmiReferenceBandsCard(
                    referenceSex = referenceSex,
                    activeCategory = result?.category
                )
            }
        }
    }
}

@Composable
private fun FfmiControlsCard(
    useImperial: Boolean,
    onUnitSystemChange: (Boolean) -> Unit,
    referenceSex: FfmiReferenceSex,
    onReferenceSexChange: (FfmiReferenceSex) -> Unit,
    weightText: String,
    onWeightChange: (String) -> Unit,
    heightCmText: String,
    onHeightCmChange: (String) -> Unit,
    heightFeetText: String,
    onHeightFeetChange: (String) -> Unit,
    heightInchesText: String,
    onHeightInchesChange: (String) -> Unit,
    bodyFatPct: Float,
    onBodyFatChange: (Float) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !useImperial,
                    onClick = { onUnitSystemChange(false) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text(stringResource(R.string.ffmi_unit_metric))
                }
                SegmentedButton(
                    selected = useImperial,
                    onClick = { onUnitSystemChange(true) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text(stringResource(R.string.ffmi_unit_imperial))
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = referenceSex == FfmiReferenceSex.MALE,
                    onClick = { onReferenceSexChange(FfmiReferenceSex.MALE) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text(stringResource(R.string.ffmi_sex_male))
                }
                SegmentedButton(
                    selected = referenceSex == FfmiReferenceSex.FEMALE,
                    onClick = { onReferenceSexChange(FfmiReferenceSex.FEMALE) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text(stringResource(R.string.ffmi_sex_female))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = onWeightChange,
                    label = {
                        Text(
                            stringResource(
                                R.string.ffmi_weight_label,
                                stringResource(if (useImperial) R.string.unit_lbs else R.string.unit_kg)
                            )
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )

                if (useImperial) {
                    OutlinedTextField(
                        value = heightFeetText,
                        onValueChange = onHeightFeetChange,
                        label = { Text(stringResource(R.string.ffmi_height_ft_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.5f)
                    )
                    OutlinedTextField(
                        value = heightInchesText,
                        onValueChange = onHeightInchesChange,
                        label = { Text(stringResource(R.string.ffmi_height_in_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.5f)
                    )
                } else {
                    OutlinedTextField(
                        value = heightCmText,
                        onValueChange = onHeightCmChange,
                        label = { Text(stringResource(R.string.ffmi_height_cm_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.ffmi_body_fat_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "${bodyFatPct.roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = bodyFatPct,
                    onValueChange = onBodyFatChange,
                    valueRange = 4f..45f
                )
            }
        }
    }
}

@Composable
private fun FfmiResultCard(
    result: FfmiResult?,
    referenceSex: FfmiReferenceSex,
    useImperial: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (result == null) {
            Text(
                text = stringResource(R.string.ffmi_invalid_inputs),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
            return@Card
        }

        val unitLabel = stringResource(if (useImperial) R.string.unit_lbs else R.string.unit_kg)
        val leanDisplay = if (useImperial) WeightConverter.kgToLbs(result.leanMassKg) else result.leanMassKg
        val fatDisplay = if (useImperial) WeightConverter.kgToLbs(result.fatMassKg) else result.fatMassKg
        val minRef = if (referenceSex == FfmiReferenceSex.MALE) 15.0 else 12.0
        val maxRef = if (referenceSex == FfmiReferenceSex.MALE) 26.0 else 22.0
        val fraction = ((result.normalizedFfmi - minRef) / (maxRef - minRef)).toFloat().coerceIn(0f, 1f)

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.ffmi_normalized_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", result.normalizedFfmi),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(categoryLabelRes(result.category)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(
                    label = stringResource(R.string.ffmi_raw_label),
                    value = String.format(Locale.US, "%.1f", result.ffmi),
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = stringResource(R.string.ffmi_lean_mass_label),
                    value = "${String.format(Locale.US, "%.1f", leanDisplay)} $unitLabel",
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = stringResource(R.string.ffmi_fat_mass_label),
                    value = "${String.format(Locale.US, "%.1f", fatDisplay)} $unitLabel",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FfmiReferenceBandsCard(
    referenceSex: FfmiReferenceSex,
    activeCategory: FfmiCategory?
) {
    val bands = remember(referenceSex) {
        if (referenceSex == FfmiReferenceSex.MALE) {
            listOf(
                FfmiCategory.BELOW_AVERAGE to "< 18.0",
                FfmiCategory.AVERAGE to "18.0 – 19.9",
                FfmiCategory.ABOVE_AVERAGE to "20.0 – 21.9",
                FfmiCategory.ATHLETIC to "22.0 – 22.9",
                FfmiCategory.SUPERIOR to "23.0 – 24.9",
                FfmiCategory.ELITE_NATURAL_LIMIT to "25.0+"
            )
        } else {
            listOf(
                FfmiCategory.BELOW_AVERAGE to "< 14.0",
                FfmiCategory.AVERAGE to "14.0 – 15.9",
                FfmiCategory.ABOVE_AVERAGE to "16.0 – 17.9",
                FfmiCategory.ATHLETIC to "18.0 – 19.4",
                FfmiCategory.SUPERIOR to "19.5 – 20.9",
                FfmiCategory.ELITE_NATURAL_LIMIT to "21.0+"
            )
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.ffmi_bands_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            bands.forEach { (category, range) ->
                val isCurrent = category == activeCategory
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(categoryLabelRes(category)),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = range,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = stringResource(R.string.ffmi_formula_footnote),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun categoryLabelRes(category: FfmiCategory): Int = when (category) {
    FfmiCategory.BELOW_AVERAGE -> R.string.ffmi_cat_below_average
    FfmiCategory.AVERAGE -> R.string.ffmi_cat_average
    FfmiCategory.ABOVE_AVERAGE -> R.string.ffmi_cat_above_average
    FfmiCategory.ATHLETIC -> R.string.ffmi_cat_athletic
    FfmiCategory.SUPERIOR -> R.string.ffmi_cat_superior
    FfmiCategory.ELITE_NATURAL_LIMIT -> R.string.ffmi_cat_elite
}
