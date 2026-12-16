package com.eugene.lift.ui.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.eugene.lift.domain.util.WidgetRefresher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GlanceWidgetRefresher @Inject constructor(
    @ApplicationContext private val context: Context
) : WidgetRefresher {

    override suspend fun refreshAll() {
        runCatching { StreakWeeklyWidget().updateAll(context) }
        runCatching { NextRoutineWidget().updateAll(context) }
        runCatching { LastWorkoutVolumeWidget().updateAll(context) }
        runCatching { MascotStreakWidget().updateAll(context) }
    }
}
