package com.eugene.lift.domain.model

import java.time.LocalDateTime

data class ExerciseHistoryEntry(
    val sessionId: String,
    val sessionName: String,
    val date: LocalDateTime,
    val completedSets: List<WorkoutSet>,
    val note: String? = null,
    val totalVolume: Double = 0.0,
    val bestSet: WorkoutSet? = null,
    val hasPr: Boolean = false
)
