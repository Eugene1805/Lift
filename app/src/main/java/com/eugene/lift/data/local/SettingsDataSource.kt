package com.eugene.lift.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.eugene.lift.common.localization.resolveSupportedLanguageCode
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.domain.model.DistanceUnit
import com.eugene.lift.domain.model.UserSettings
import com.eugene.lift.domain.model.WeightUnit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton


val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

@Singleton
class SettingsDataSource @Inject constructor(
    @get:ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    companion object {
        private const val TAG = "SettingsDataSource"
    }

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val TRACKED_EXERCISE_IDS = stringPreferencesKey("tracked_exercise_ids")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val SWIPE_HINT_SEEN = booleanPreferencesKey("swipe_hint_seen")
        val EFFORT_METRIC = stringPreferencesKey("effort_metric") // "RPE", "RIR", or "NONE"
        val AUTO_TIMER_ENABLED = booleanPreferencesKey("auto_timer_enabled")
        val WEEKLY_SUMMARY_ENABLED = booleanPreferencesKey("weekly_summary_enabled")
        val APP_TOUR_SEEN = booleanPreferencesKey("app_tour_seen")
    }

    // Leemos y convertimos los Strings guardados a Enums
    val userSettings: Flow<UserSettings> = dataStore.data.map { preferences ->
        val themeName = preferences[Keys.THEME]
        val weightName = preferences[Keys.WEIGHT_UNIT] ?: WeightUnit.KG.name
        val distanceName = preferences[Keys.DISTANCE_UNIT] ?: DistanceUnit.KM.name
        val langCode = resolveSupportedLanguageCode(preferences[Keys.LANGUAGE_CODE])
        val effortRaw = preferences[Keys.EFFORT_METRIC] // null if never set
        val effortMetric: String? = when (effortRaw) {
            "RPE" -> "RPE"
            "RIR" -> "RIR"
            "NONE" -> null
            else -> null // default: hidden
        }
        val autoTimer = preferences[Keys.AUTO_TIMER_ENABLED] ?: true
        val weeklySummaryEnabled = preferences[Keys.WEEKLY_SUMMARY_ENABLED] ?: true

        Log.d(TAG, "Reading settings from DataStore - theme: $themeName, weight: $weightName, distance: $distanceName, language: $langCode, effort: $effortRaw, autoTimer: $autoTimer")

        UserSettings(
            theme = AppTheme.fromStorageValue(themeName),
            weightUnit = runCatching { WeightUnit.valueOf(weightName) }.getOrDefault(WeightUnit.KG),
            distanceUnit = runCatching { DistanceUnit.valueOf(distanceName) }.getOrDefault(DistanceUnit.KM),
            languageCode = langCode,
            effortMetric = effortMetric,
            autoTimerEnabled = autoTimer,
            weeklySummaryEnabled = weeklySummaryEnabled
        )
    }

    suspend fun setLanguageCode(code: String) {
        Log.d(TAG, "Writing language code to DataStore: $code")
        try {
            dataStore.edit { prefs -> prefs[Keys.LANGUAGE_CODE] = code }
            Log.i(TAG, "Language code saved successfully to DataStore")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save language code to DataStore", e)
            throw e
        }
    }

    suspend fun setTheme(theme: AppTheme) {
        Log.d(TAG, "Writing theme to DataStore: ${theme.name}")
        try {
            dataStore.edit { prefs -> prefs[Keys.THEME] = theme.name }
            Log.i(TAG, "Theme saved successfully to DataStore")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save theme to DataStore", e)
            throw e
        }
    }

    suspend fun setWeightUnit(unit: WeightUnit) {
        Log.d(TAG, "Writing weight unit to DataStore: ${unit.name}")
        try {
            dataStore.edit { prefs -> prefs[Keys.WEIGHT_UNIT] = unit.name }
            Log.i(TAG, "Weight unit saved successfully to DataStore")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save weight unit to DataStore", e)
            throw e
        }
    }

    suspend fun setDistanceUnit(unit: DistanceUnit) {
        Log.d(TAG, "Writing distance unit to DataStore: ${unit.name}")
        try {
            dataStore.edit { prefs -> prefs[Keys.DISTANCE_UNIT] = unit.name }
            Log.i(TAG, "Distance unit saved successfully to DataStore")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save distance unit to DataStore", e)
            throw e
        }
    }


    val trackedExerciseIds: Flow<List<String>> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.TRACKED_EXERCISE_IDS] ?: ""
        if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
    }

    suspend fun setTrackedExerciseIds(ids: List<String>) {
        dataStore.edit { prefs -> prefs[Keys.TRACKED_EXERCISE_IDS] = ids.joinToString(",") }
    }


    suspend fun setEffortMetric(metric: String?) {
        dataStore.edit { prefs ->
            prefs[Keys.EFFORT_METRIC] = metric ?: "NONE"
        }
    }

    suspend fun setAutoTimerEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.AUTO_TIMER_ENABLED] = enabled }
    }


    suspend fun setWeeklySummaryEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.WEEKLY_SUMMARY_ENABLED] = enabled }
    }

    val isOnboardingComplete: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETE] ?: false
    }

    suspend fun setOnboardingComplete(done: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.ONBOARDING_COMPLETE] = done }
    }


    val isSwipeHintSeen: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.SWIPE_HINT_SEEN] ?: false
    }

    suspend fun setSwipeHintSeen() {
        dataStore.edit { prefs -> prefs[Keys.SWIPE_HINT_SEEN] = true }
    }

    val isAppTourSeen: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.APP_TOUR_SEEN] ?: false
    }

    suspend fun setAppTourSeen(seen: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.APP_TOUR_SEEN] = seen }
    }

    suspend fun getBackupSnapshot(): com.eugene.lift.data.backup.SettingsBackupSnapshot {
        val prefs = dataStore.data.first()
        val rawTrackedIds = prefs[Keys.TRACKED_EXERCISE_IDS] ?: ""
        return com.eugene.lift.data.backup.SettingsBackupSnapshot(
            theme = prefs[Keys.THEME],
            weightUnit = prefs[Keys.WEIGHT_UNIT],
            distanceUnit = prefs[Keys.DISTANCE_UNIT],
            languageCode = prefs[Keys.LANGUAGE_CODE],
            trackedExerciseIds = if (rawTrackedIds.isBlank()) emptyList() else rawTrackedIds.split(",").filter { it.isNotBlank() },
            onboardingComplete = prefs[Keys.ONBOARDING_COMPLETE] ?: false,
            swipeHintSeen = prefs[Keys.SWIPE_HINT_SEEN] ?: false,
            effortMetric = prefs[Keys.EFFORT_METRIC],
            autoTimerEnabled = prefs[Keys.AUTO_TIMER_ENABLED] ?: true
        )
    }

    suspend fun restoreFromBackupSnapshot(snapshot: com.eugene.lift.data.backup.SettingsBackupSnapshot) {
        dataStore.edit { prefs ->
            snapshot.theme?.let { prefs[Keys.THEME] = it } ?: prefs.remove(Keys.THEME)
            snapshot.weightUnit?.let { prefs[Keys.WEIGHT_UNIT] = it } ?: prefs.remove(Keys.WEIGHT_UNIT)
            snapshot.distanceUnit?.let { prefs[Keys.DISTANCE_UNIT] = it } ?: prefs.remove(Keys.DISTANCE_UNIT)
            snapshot.languageCode?.let { prefs[Keys.LANGUAGE_CODE] = it } ?: prefs.remove(Keys.LANGUAGE_CODE)
            prefs[Keys.TRACKED_EXERCISE_IDS] = snapshot.trackedExerciseIds.joinToString(",")
            prefs[Keys.ONBOARDING_COMPLETE] = snapshot.onboardingComplete
            prefs[Keys.SWIPE_HINT_SEEN] = snapshot.swipeHintSeen
            snapshot.effortMetric?.let { prefs[Keys.EFFORT_METRIC] = it } ?: prefs.remove(Keys.EFFORT_METRIC)
            prefs[Keys.AUTO_TIMER_ENABLED] = snapshot.autoTimerEnabled
        }
    }
}
