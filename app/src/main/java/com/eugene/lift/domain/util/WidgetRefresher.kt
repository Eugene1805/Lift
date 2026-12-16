package com.eugene.lift.domain.util

/**
 * Triggers updates on home screen widgets whenever workout history or routines change.
 */
interface WidgetRefresher {
    suspend fun refreshAll()
}

object NoOpWidgetRefresher : WidgetRefresher {
    override suspend fun refreshAll() = Unit
}
