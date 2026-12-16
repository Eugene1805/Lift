package com.eugene.lift.domain.model

data class ShareLiftHighlight(
    val exerciseName: String,
    val bestSetDisplay: String,
    val isPr: Boolean,
    val completedSets: Int = 0
)
