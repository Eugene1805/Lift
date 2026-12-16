package com.eugene.lift.ui.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eugene.lift.domain.model.AchievementProgress
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseProgression
import com.eugene.lift.domain.model.MascotMood
import com.eugene.lift.domain.model.TrainingInsight
import com.eugene.lift.domain.model.UserProfile
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.repository.SettingsRepository
import com.eugene.lift.domain.repository.WorkoutRepository
import com.eugene.lift.domain.usecase.exercise.GetExerciseProgressionUseCase
import com.eugene.lift.domain.usecase.exercise.GetExercisesUseCase
import com.eugene.lift.domain.usecase.profile.AchievementEvaluator
import com.eugene.lift.domain.usecase.profile.BodyPartFrequency
import com.eugene.lift.domain.usecase.profile.BodyPartFrequencyCalculator
import com.eugene.lift.domain.usecase.profile.GetCurrentProfileUseCase
import com.eugene.lift.domain.usecase.profile.HeatmapWindow
import com.eugene.lift.domain.usecase.profile.MascotMoodResolver
import com.eugene.lift.domain.usecase.profile.TrainingInsightsAnalyzer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

/**
 * Time range for histogram data
 */
enum class TimeRange {
    WEEK, MONTH, THREE_MONTHS, SIX_MONTHS, YEAR, ALL_TIME
}

/**
 * Data point for histogram charts
 */
data class HistogramDataPoint(
    val label: String,
    val value: Double
)

/**
 * Stats data for the dashboard
 */
data class ProfileStats(
    val durationData: List<HistogramDataPoint> = emptyList(),
    val volumeData: List<HistogramDataPoint> = emptyList(),
    val repsData: List<HistogramDataPoint> = emptyList(),
    val workoutsPerWeek: List<HistogramDataPoint> = emptyList(),
    val averageWorkoutsPerWeek: Double = 0.0
)

/**
 * UI state for the profile screen
 */
data class ProfileUiState(
    val profile: UserProfile? = null,
    val isLoading: Boolean = true,
    val selectedTimeRange: TimeRange = TimeRange.MONTH,
    val stats: ProfileStats = ProfileStats(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalWorkouts: Int = 0,
    val mascotMood: MascotMood = MascotMood.MOTIVATING,
    val activeDaysThisWeek: Set<DayOfWeek> = emptySet(),
    val weeklyWorkoutsCount: Int = 0,
    val achievements: List<AchievementProgress> = emptyList(),
    val insights: List<TrainingInsight> = emptyList(),
    val heatmapWindow: HeatmapWindow = HeatmapWindow.THIRTY_DAYS,
    val bodyPartFrequencies: List<BodyPartFrequency> = emptyList(),
    // Exercise progression
    val progressions: List<ExerciseProgression> = emptyList(),
    val allExercises: List<Exercise> = emptyList(),
    val isProgressionLoading: Boolean = false,
    val showExercisePickerDialog: Boolean = false,
    val weightUnit: WeightUnit = WeightUnit.KG
)

private data class ComputedProfileStats(
    val stats: ProfileStats,
    val currentStreak: Int,
    val longestStreak: Int,
    val totalWorkouts: Int,
    val mascotMood: MascotMood,
    val activeDaysThisWeek: Set<DayOfWeek>,
    val weeklyWorkoutsCount: Int,
    val achievements: List<AchievementProgress>,
    val insights: List<TrainingInsight>,
    val bodyPartFrequencies: List<BodyPartFrequency>
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val getCurrentProfileUseCase: GetCurrentProfileUseCase,
    private val workoutRepository: WorkoutRepository,
    private val getExercisesUseCase: GetExercisesUseCase,
    private val getExerciseProgressionUseCase: GetExerciseProgressionUseCase,
    private val settingsRepository: SettingsRepository,
    private val statsCalculator: ProfileStatsCalculator,
    private val mascotMoodResolver: MascotMoodResolver,
    private val achievementEvaluator: AchievementEvaluator,
    private val insightsAnalyzer: TrainingInsightsAnalyzer,
    private val bodyPartFrequencyCalculator: BodyPartFrequencyCalculator
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private var allSessions: List<WorkoutSession> = emptyList()

    // Active progression observation jobs, keyed by exerciseId
    private val progressionJobs = mutableMapOf<String, Job>()
    private var statsCalculationJob: Job? = null

    init {
        loadSettings()
        loadProfile()
        loadWorkoutHistory()
        loadExercises()
        observeTrackedExercises()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            settingsRepository.getSettings()
                .map { it.weightUnit }
                .distinctUntilChanged()
                .collect { unit ->
                    _uiState.update { it.copy(weightUnit = unit) }
                    calculateStats()
                }
        }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            val profile = getCurrentProfileUseCase.getOrCreate()
            _uiState.update { it.copy(profile = profile, isLoading = false) }

            getCurrentProfileUseCase().collect { updatedProfile ->
                if (updatedProfile != null) {
                    _uiState.update { it.copy(profile = updatedProfile, isLoading = false) }
                }
            }
        }
    }

    private fun loadWorkoutHistory() {
        viewModelScope.launch {
            workoutRepository.getHistory(from = null, to = null).collect { sessions ->
                allSessions = sessions
                calculateStats()
            }
        }
    }

    private fun loadExercises() {
        viewModelScope.launch {
            getExercisesUseCase(com.eugene.lift.domain.usecase.exercise.ExerciseFilter())
                .collect { exercises ->
                    _uiState.update { it.copy(allExercises = exercises) }
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeTrackedExercises() {
        viewModelScope.launch {
            settingsRepository.getTrackedExerciseIds().collect { trackedIds ->
                refreshProgressionObservers(trackedIds)
            }
        }
    }

    /**
     * Starts/stops flow-collection jobs so only exercises that are currently
     * tracked are being observed. Cancelled jobs clean up automatically.
     */
    private fun refreshProgressionObservers(trackedIds: List<String>) {
        val toRemove = progressionJobs.keys - trackedIds.toSet()
        toRemove.forEach { id ->
            progressionJobs.remove(id)?.cancel()
        }
        if (toRemove.isNotEmpty()) {
            _uiState.update { state ->
                state.copy(progressions = state.progressions.filter { it.exerciseId in trackedIds })
            }
        }

        trackedIds.forEach { exerciseId ->
            if (progressionJobs.containsKey(exerciseId)) return@forEach
            progressionJobs[exerciseId] = viewModelScope.launch {
                val exercises = _uiState.value.allExercises.ifEmpty {
                    getExercisesUseCase(com.eugene.lift.domain.usecase.exercise.ExerciseFilter()).first()
                }
                val exercise = exercises.firstOrNull { it.id == exerciseId } ?: return@launch

                getExerciseProgressionUseCase(
                    exerciseId = exerciseId,
                    exerciseName = exercise.name,
                    measureType = exercise.measureType
                ).collect { progression ->
                    _uiState.update { state ->
                        val current = state.progressions.toMutableList()
                        val existingIndex = current.indexOfFirst { it.exerciseId == exerciseId }
                        if (existingIndex >= 0) {
                            current[existingIndex] = progression
                        } else {
                            current.add(progression)
                        }
                        state.copy(progressions = current.toList())
                    }
                }
            }
        }
    }

    // ── Public events ────────────────────────────────────────────────────────

    fun setTimeRange(range: TimeRange) {
        _uiState.update { it.copy(selectedTimeRange = range) }
        calculateStats()
    }

    fun setHeatmapWindow(window: HeatmapWindow) {
        _uiState.update { it.copy(heatmapWindow = window) }
        val sessionsSnapshot = allSessions
        viewModelScope.launch {
            val computed = withContext(Dispatchers.Default) {
                bodyPartFrequencyCalculator.calculate(sessionsSnapshot, window, LocalDate.now())
            }
            _uiState.update { it.copy(bodyPartFrequencies = computed) }
        }
    }

    fun showExercisePicker() {
        _uiState.update { it.copy(showExercisePickerDialog = true) }
    }

    fun hideExercisePicker() {
        _uiState.update { it.copy(showExercisePickerDialog = false) }
    }

    fun toggleTrackedExercise(exerciseId: String) {
        viewModelScope.launch {
            val current = settingsRepository.getTrackedExerciseIds().first().toMutableList()
            if (exerciseId in current) {
                current.remove(exerciseId)
            } else if (current.size < GetExerciseProgressionUseCase.MAX_TRACKED) {
                current.add(exerciseId)
            }
            settingsRepository.setTrackedExerciseIds(current)
        }
    }

    fun removeTrackedExercise(exerciseId: String) {
        viewModelScope.launch {
            val current = settingsRepository.getTrackedExerciseIds().first().toMutableList()
            current.remove(exerciseId)
            settingsRepository.setTrackedExerciseIds(current)
        }
    }

    // ── Stats calculation ────────────────────────────────────────────────────

    private fun calculateStats() {
        val snapshot = allSessions
        val currentState = _uiState.value
        val range = currentState.selectedTimeRange
        val heatmapWindow = currentState.heatmapWindow
        val weightUnit = currentState.weightUnit

        statsCalculationJob?.cancel()
        statsCalculationJob = viewModelScope.launch {
            val computed = withContext(Dispatchers.Default) {
                val now = LocalDate.now()
                val workoutDays = snapshot.map { it.date.toLocalDate() }.toSet()
                val weekStart = statsCalculator.weekStartOf(now)
                val weekEnd = weekStart.plusDays(6)
                val sessionsThisWeek = snapshot.filter { session ->
                    val date = session.date.toLocalDate()
                    !date.isBefore(weekStart) && !date.isAfter(weekEnd)
                }
                val currentStreak = statsCalculator.calculateCurrentWeekStreak(workoutDays, now)
                val longestStreak = statsCalculator.calculateLongestWeekStreak(workoutDays)
                val activeDays = sessionsThisWeek.map { it.date.toLocalDate().dayOfWeek }.toSet()

                ComputedProfileStats(
                    stats = statsCalculator.calculateStats(snapshot, range, now),
                    currentStreak = currentStreak,
                    longestStreak = longestStreak,
                    totalWorkouts = snapshot.size,
                    mascotMood = mascotMoodResolver.resolve(
                        currentStreak = currentStreak,
                        workedOutThisWeek = sessionsThisWeek.isNotEmpty(),
                        today = now
                    ),
                    activeDaysThisWeek = activeDays,
                    weeklyWorkoutsCount = sessionsThisWeek.size,
                    achievements = achievementEvaluator.evaluate(snapshot, weightUnit),
                    insights = insightsAnalyzer.analyze(snapshot, now),
                    bodyPartFrequencies = bodyPartFrequencyCalculator.calculate(
                        sessions = snapshot,
                        window = heatmapWindow,
                        today = now
                    )
                )
            }

            _uiState.update { state ->
                state.copy(
                    stats = computed.stats,
                    currentStreak = computed.currentStreak,
                    longestStreak = computed.longestStreak,
                    totalWorkouts = computed.totalWorkouts,
                    mascotMood = computed.mascotMood,
                    activeDaysThisWeek = computed.activeDaysThisWeek,
                    weeklyWorkoutsCount = computed.weeklyWorkoutsCount,
                    achievements = computed.achievements,
                    insights = computed.insights,
                    bodyPartFrequencies = computed.bodyPartFrequencies
                )
            }
        }
    }
}
