package com.eugene.lift.ui.feature.share

import android.graphics.Typeface
import androidx.compose.runtime.Immutable
import com.eugene.lift.domain.model.ShareLiftHighlight
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutCompletionSummary
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.util.ShareHighlightExtractor
import java.time.LocalDate
import java.util.Locale

enum class ShareCardFormat(val widthPx: Int, val heightPx: Int) {
    STORY_9_16(1080, 1920),
    SQUARE_1_1(1080, 1080),
    TRANSPARENT_STICKER(1080, 1080)
}

enum class ShareCardTheme {
    DARK,
    LIGHT
}

@Immutable
data class ShareCardTypefaces(
    val displayBold: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
    val displaySemiBold: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
    val bodyRegular: Typeface = Typeface.SANS_SERIF,
    val bodyBold: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
)

@Immutable
data class ShareWorkoutData(
    val workoutName: String,
    val date: LocalDate,
    val durationSeconds: Long,
    val completedExercises: Int,
    val completedSets: Int,
    val totalVolume: Double,
    val weightUnit: WeightUnit,
    val personalRecordCount: Int,
    val topHighlights: List<ShareLiftHighlight>
)

@Immutable
data class ShareCardLabels(
    val durationLabel: String,
    val volumeLabel: String,
    val setsLabel: String,
    val exercisesLabel: String,
    val prBadgeText: String,
    val topLiftsLabel: String,
    val moreExercisesPattern: String,
    val footerTagline: String,
    val unitLabel: String,
    val formattedDuration: String,
    val formattedDate: String,
    val locale: Locale = Locale.getDefault()
)

fun WorkoutCompletionSummary.toShareWorkoutData(): ShareWorkoutData = ShareWorkoutData(
    workoutName = workoutName,
    date = completedDate,
    durationSeconds = durationSeconds,
    completedExercises = completedExerciseCount,
    completedSets = completedSetCount,
    totalVolume = totalVolume,
    weightUnit = weightUnit,
    personalRecordCount = personalRecordCount,
    topHighlights = topHighlights
)

fun WorkoutSession.toShareWorkoutData(weightUnit: WeightUnit): ShareWorkoutData {
    val completedSetsList = exercises.flatMap { it.sets }.filter { it.completed }
    val completedExercisesCount = exercises.count { ex -> ex.sets.any { it.completed } }
    val prCount = exercises.count { ex -> ex.sets.any { it.completed && it.isPr } }
    val totalVolume = completedSetsList.sumOf { it.weight * it.reps }

    return ShareWorkoutData(
        workoutName = name,
        date = date.toLocalDate(),
        durationSeconds = durationSeconds,
        completedExercises = completedExercisesCount,
        completedSets = completedSetsList.size,
        totalVolume = totalVolume,
        weightUnit = weightUnit,
        personalRecordCount = prCount,
        topHighlights = ShareHighlightExtractor.extractTopHighlights(exercises, weightUnit)
    )
}
