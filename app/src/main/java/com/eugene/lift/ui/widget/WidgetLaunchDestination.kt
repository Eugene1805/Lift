package com.eugene.lift.ui.widget

import android.content.Intent

const val EXTRA_WIDGET_ACTION = "com.eugene.lift.widget.ACTION"
const val EXTRA_WIDGET_TEMPLATE_ID = "com.eugene.lift.widget.TEMPLATE_ID"
const val EXTRA_WIDGET_SESSION_ID = "com.eugene.lift.widget.SESSION_ID"

const val ACTION_OPEN_HISTORY = "open_history"
const val ACTION_START_TEMPLATE = "start_template"
const val ACTION_START_QUICK_WORKOUT = "start_quick_workout"
const val ACTION_OPEN_SESSION = "open_session"

sealed interface WidgetLaunchDestination {
    data object OpenHistory : WidgetLaunchDestination
    data class StartTemplate(val templateId: String) : WidgetLaunchDestination
    data object StartQuickWorkout : WidgetLaunchDestination
    data class OpenSession(val sessionId: String) : WidgetLaunchDestination
}

fun parseWidgetLaunchDestination(
    action: String?,
    templateId: String? = null,
    sessionId: String? = null
): WidgetLaunchDestination? {
    return when (action) {
        ACTION_OPEN_HISTORY -> WidgetLaunchDestination.OpenHistory
        ACTION_START_QUICK_WORKOUT -> WidgetLaunchDestination.StartQuickWorkout
        ACTION_START_TEMPLATE -> templateId?.takeIf { it.isNotBlank() }?.let {
            WidgetLaunchDestination.StartTemplate(it)
        }
        ACTION_OPEN_SESSION -> sessionId?.takeIf { it.isNotBlank() }?.let {
            WidgetLaunchDestination.OpenSession(it)
        }
        else -> null
    }
}

fun Intent?.toWidgetLaunchDestination(): WidgetLaunchDestination? {
    if (this == null) return null
    return parseWidgetLaunchDestination(
        action = getStringExtra(EXTRA_WIDGET_ACTION),
        templateId = getStringExtra(EXTRA_WIDGET_TEMPLATE_ID),
        sessionId = getStringExtra(EXTRA_WIDGET_SESSION_ID)
    )
}
