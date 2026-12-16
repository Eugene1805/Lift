package com.eugene.lift.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eugene.lift.common.localization.createLocalizedContext
import com.eugene.lift.common.localization.systemLanguageCode
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.domain.model.DistanceUnit
import com.eugene.lift.domain.model.UserSettings
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.repository.SettingsRepository
import com.eugene.lift.domain.usecase.settings.GetSettingsUseCase
import com.eugene.lift.ui.theme.LiftTheme
import com.eugene.lift.ui.widget.WidgetLaunchDestination

/**
 * Root composable for the Lift app that sets up theming and localization.
 *
 * This composable:
 * - Observes user settings (theme, language)
 * - Applies localization by creating a localized context
 * - Applies the selected theme
 * - Renders the main app shell
 *
 * @param getSettingsUseCase Use case for retrieving user settings
 */
@Composable
fun LiftApp(
    getSettingsUseCase: GetSettingsUseCase,
    settingsRepository: SettingsRepository,
    pendingWidgetDestination: WidgetLaunchDestination? = null,
    onWidgetDestinationConsumed: () -> Unit = {}
) {
    val settingsState by getSettingsUseCase()
        .collectAsStateWithLifecycle(
            initialValue = UserSettings(
                theme = AppTheme.ORCA,
                weightUnit = WeightUnit.KG,
                distanceUnit = DistanceUnit.KM,
                languageCode = systemLanguageCode()
            )
        )

    val context = LocalContext.current
    val localizedContext = remember(settingsState.languageCode) {
        context.createLocalizedContext(settingsState.languageCode)
    }

    CompositionLocalProvider(LocalContext provides localizedContext) {
        val useDarkTheme = isSystemInDarkTheme()

        LiftTheme(
            appTheme = settingsState.theme,
            darkTheme = useDarkTheme
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                MainAppShell(
                    settingsRepository = settingsRepository,
                    pendingWidgetDestination = pendingWidgetDestination,
                    onWidgetDestinationConsumed = onWidgetDestinationConsumed
                )
            }
        }
    }
}
