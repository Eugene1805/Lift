package com.eugene.lift.ui.feature.settings

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.eugene.lift.R
import com.eugene.lift.domain.model.DistanceUnit
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.ui.components.AppDropdown
import com.eugene.lift.ui.theme.liftThemeSpecFor

@Composable
fun SettingsHubList(
    uiState: SettingsUiState,
    versionName: String,
    onSubmenuSelected: (SettingsSubmenu) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeName = stringResource(liftThemeSpecFor(uiState.theme).nameRes)
    val languageName = if (uiState.languageCode == "es") {
        stringResource(R.string.language_spanish)
    } else {
        stringResource(R.string.language_english)
    }

    val appearanceSummary = formatAppearanceSummary(themeName, languageName)
    val unitsSummary = formatUnitsSummary(
        weightUnit = uiState.weightUnit,
        distanceUnit = uiState.distanceUnit,
        kmLabel = stringResource(R.string.unit_km),
        milesLabel = stringResource(R.string.unit_miles)
    )
    val workoutSummary = formatWorkoutSummary(
        effortMetric = uiState.effortMetric,
        autoTimerEnabled = uiState.autoTimerEnabled,
        rpeLabel = stringResource(R.string.active_workout_use_rpe),
        rirLabel = stringResource(R.string.active_workout_use_rir),
        hiddenLabel = stringResource(R.string.active_workout_hide_metric),
        autoTimerOnLabel = stringResource(R.string.settings_summary_auto_timer_on),
        autoTimerOffLabel = stringResource(R.string.settings_summary_auto_timer_off)
    )
    val dataSummary = stringResource(R.string.settings_summary_data)
    val aboutSummary = stringResource(R.string.settings_summary_about, versionName)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SettingsSubmenuRow(
            icon = Icons.Default.Palette,
            title = stringResource(SettingsSubmenu.APPEARANCE.titleRes),
            summary = appearanceSummary,
            onClick = { onSubmenuSelected(SettingsSubmenu.APPEARANCE) }
        )
        SettingsSubmenuRow(
            icon = Icons.Default.Straighten,
            title = stringResource(SettingsSubmenu.UNITS.titleRes),
            summary = unitsSummary,
            onClick = { onSubmenuSelected(SettingsSubmenu.UNITS) }
        )
        SettingsSubmenuRow(
            icon = Icons.Default.FitnessCenter,
            title = stringResource(SettingsSubmenu.WORKOUT.titleRes),
            summary = workoutSummary,
            onClick = { onSubmenuSelected(SettingsSubmenu.WORKOUT) }
        )
        SettingsSubmenuRow(
            icon = Icons.Default.Storage,
            title = stringResource(SettingsSubmenu.DATA.titleRes),
            summary = dataSummary,
            onClick = { onSubmenuSelected(SettingsSubmenu.DATA) }
        )
        SettingsSubmenuRow(
            icon = Icons.AutoMirrored.Filled.HelpOutline,
            title = stringResource(SettingsSubmenu.HELP.titleRes),
            summary = stringResource(R.string.settings_summary_help),
            onClick = { onSubmenuSelected(SettingsSubmenu.HELP) }
        )
        SettingsSubmenuRow(
            icon = Icons.Default.Info,
            title = stringResource(SettingsSubmenu.ABOUT.titleRes),
            summary = aboutSummary,
            onClick = { onSubmenuSelected(SettingsSubmenu.ABOUT) }
        )
    }
}

@Composable
private fun SettingsSubmenuRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AppearanceSettingsContent(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit
) {
    val context = LocalContext.current
    val languages = listOf(
        "en" to stringResource(R.string.language_english),
        "es" to stringResource(R.string.language_spanish)
    )
    val currentLangPair = languages.find { it.first == uiState.languageCode } ?: languages.first()

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        ThemeSwatchSelector(
            selectedTheme = uiState.theme,
            onThemeSelected = { onEvent(SettingsUiEvent.ThemeChanged(it)) }
        )

        AppDropdown(
            label = stringResource(R.string.label_language),
            options = languages,
            selectedOption = currentLangPair,
            onOptionSelected = { pair ->
                onEvent(SettingsUiEvent.LanguageChanged(pair.first))
                // Recreate Activity so attachBaseContext applies the updated locale to all windows.
                (context as? Activity)?.recreate()
            },
            labelProvider = { it.second }
        )
    }
}

@Composable
fun UnitsSettingsContent(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit
) {
    val segmentedColors = settingsSegmentedButtonColors()

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.label_weight),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                WeightUnit.entries.forEachIndexed { index, unit ->
                    SegmentedButton(
                        selected = uiState.weightUnit == unit,
                        onClick = { onEvent(SettingsUiEvent.WeightUnitChanged(unit)) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = WeightUnit.entries.size
                        ),
                        colors = segmentedColors
                    ) {
                        Text(unit.name)
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.label_distance),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                DistanceUnit.entries.forEachIndexed { index, unit ->
                    SegmentedButton(
                        selected = uiState.distanceUnit == unit,
                        onClick = { onEvent(SettingsUiEvent.DistanceUnitChanged(unit)) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = DistanceUnit.entries.size
                        ),
                        colors = segmentedColors
                    ) {
                        Text(
                            when (unit) {
                                DistanceUnit.KM -> stringResource(R.string.unit_km)
                                DistanceUnit.MILES -> stringResource(R.string.unit_miles)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WorkoutSettingsContent(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit
) {
    val segmentedColors = settingsSegmentedButtonColors()
    val options = listOf("RPE", "RIR", null)
    val labels = listOf(
        stringResource(R.string.active_workout_use_rpe),
        stringResource(R.string.active_workout_use_rir),
        stringResource(R.string.active_workout_hide_metric)
    )

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.settings_effort_metric_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = stringResource(R.string.settings_effort_metric_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = uiState.effortMetric == option,
                        onClick = { onEvent(SettingsUiEvent.EffortMetricChanged(option)) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = options.size
                        ),
                        colors = segmentedColors
                    ) {
                        Text(labels[index], style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.active_workout_auto_timer),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_auto_timer_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = uiState.autoTimerEnabled,
                onCheckedChange = { onEvent(SettingsUiEvent.AutoTimerToggled(it)) }
            )
        }

        WeeklySummarySettingRow(
            enabled = uiState.weeklySummaryEnabled,
            onToggle = { onEvent(SettingsUiEvent.WeeklySummaryToggled(it)) }
        )
    }
}

@Composable
private fun WeeklySummarySettingRow(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggle(true)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_weekly_summary_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.settings_weekly_summary_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = { wantEnabled ->
                if (!wantEnabled) {
                    onToggle(false)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onToggle(true)
                }
            }
        )
    }
}

@Composable
fun DataSettingsContent(onEvent: (SettingsUiEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsActionItem(
            icon = Icons.Default.FileDownload,
            title = stringResource(R.string.settings_export_title),
            subtitle = stringResource(R.string.settings_export_subtitle),
            onClick = { onEvent(SettingsUiEvent.ExportDataClicked) }
        )
        SettingsActionItem(
            icon = Icons.Default.FileUpload,
            title = stringResource(R.string.settings_import_title),
            subtitle = stringResource(R.string.settings_import_subtitle),
            onClick = { onEvent(SettingsUiEvent.ImportDataClicked) }
        )
    }
}

@Composable
fun AboutSettingsContent(
    versionName: String,
    onEvent: (SettingsUiEvent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsActionItem(
            icon = Icons.Default.Info,
            title = stringResource(R.string.setting_version_label),
            subtitle = stringResource(R.string.setting_version_value, versionName),
            onClick = {}
        )
        SettingsActionItem(
            icon = Icons.Default.Mail,
            title = stringResource(R.string.btn_contact_us),
            subtitle = stringResource(R.string.setting_contact_email),
            onClick = { onEvent(SettingsUiEvent.ContactUsClicked) }
        )
    }
}

@Composable
private fun settingsSegmentedButtonColors(): SegmentedButtonColors {
    return SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        activeBorderColor = MaterialTheme.colorScheme.outline,
        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        inactiveBorderColor = MaterialTheme.colorScheme.outline
    )
}

@Composable
fun SettingsActionItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 16.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
