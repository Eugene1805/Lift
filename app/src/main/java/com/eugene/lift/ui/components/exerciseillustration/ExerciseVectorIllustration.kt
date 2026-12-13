package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance

private const val LUMINANCE_DARK_THRESHOLD = 0.5f
private const val LIGHT_PAD_HEX = 0xFF6B7280L
private const val DARK_PAD_HEX = 0xFF323A46L
private const val LIGHT_PLATE_HEX = 0xFF4B5563L
private const val DARK_PLATE_HEX = 0xFF454E5CL

enum class ExerciseVisualMode {
    HERO_ANIMATED,
    THUMBNAIL
}

@Immutable
data class ExerciseVectorPalette(
    val canvasBackground: Color,
    val floorLine: Color,
    val machineFrame: Color,
    val machineFrameAccent: Color,
    val machinePad: Color,
    val weightPlate: Color,
    val weightPlateRim: Color,
    val pivotAccent: Color,
    val motionArc: Color,
    val athleteBody: Color,
    val athleteFarLimb: Color,
    val athleteSeam: Color,
    val primaryMuscle: Color,
    val secondaryMuscle: Color
)

@Composable
fun rememberExerciseVectorPalette(): ExerciseVectorPalette {
    val colorScheme = MaterialTheme.colorScheme
    return remember(colorScheme) {
        val isDark = colorScheme.background.luminance() < LUMINANCE_DARK_THRESHOLD
        ExerciseVectorPalette(
            canvasBackground = if (isDark) {
                colorScheme.surfaceContainerLow
            } else {
                colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
            floorLine = colorScheme.outlineVariant.copy(alpha = 0.7f),
            machineFrame = colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.48f else 0.50f),
            machineFrameAccent = colorScheme.outline.copy(alpha = if (isDark) 0.58f else 0.65f),
            machinePad = Color(if (isDark) DARK_PAD_HEX else LIGHT_PAD_HEX),
            weightPlate = Color(if (isDark) DARK_PLATE_HEX else LIGHT_PLATE_HEX),
            weightPlateRim = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.4f),
            pivotAccent = colorScheme.primary,
            motionArc = colorScheme.primary.copy(alpha = if (isDark) 0.42f else 0.34f),
            athleteBody = colorScheme.onSurface,
            athleteFarLimb = colorScheme.onSurface.copy(alpha = if (isDark) 0.38f else 0.36f),
            athleteSeam = colorScheme.surface,
            primaryMuscle = colorScheme.primary,
            secondaryMuscle = colorScheme.tertiary
        )
    }
}

interface ExerciseVectorIllustration {
    val key: String
    val thumbnailProgress: Float
    val cycleDurationMs: Int

    fun repDepthForCycleFraction(cycleFraction: Float): Float =
        defaultRepTempo(cycleFraction)

    fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    )
}
