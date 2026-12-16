package com.eugene.lift.ui.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.eugene.lift.MainActivity
import com.eugene.lift.R
import com.eugene.lift.domain.model.WeightUnit
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.roundToLong

fun buildWidgetLaunchIntent(
    context: Context,
    destination: WidgetLaunchDestination
): Intent {
    return Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        when (destination) {
            is WidgetLaunchDestination.OpenHistory -> {
                putExtra(EXTRA_WIDGET_ACTION, ACTION_OPEN_HISTORY)
            }
            is WidgetLaunchDestination.StartTemplate -> {
                putExtra(EXTRA_WIDGET_ACTION, ACTION_START_TEMPLATE)
                putExtra(EXTRA_WIDGET_TEMPLATE_ID, destination.templateId)
            }
            is WidgetLaunchDestination.StartQuickWorkout -> {
                putExtra(EXTRA_WIDGET_ACTION, ACTION_START_QUICK_WORKOUT)
            }
            is WidgetLaunchDestination.OpenSession -> {
                putExtra(EXTRA_WIDGET_ACTION, ACTION_OPEN_SESSION)
                putExtra(EXTRA_WIDGET_SESSION_ID, destination.sessionId)
            }
        }
    }
}

fun actionStartLiftWidget(
    context: Context,
    destination: WidgetLaunchDestination
): Action = actionStartActivity(buildWidgetLaunchIntent(context, destination))

@Composable
fun LiftWidgetSurface(
    onClick: Action,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(onClick)
            .padding(14.dp),
        content = content
    )
}

@Composable
fun WidgetWeekdayStrip(
    activeDays: Set<DayOfWeek>,
    today: DayOfWeek,
    locale: Locale
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DayOfWeek.entries.forEachIndexed { index, day ->
            if (index > 0) {
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
            val completed = day in activeDays
            val isToday = day == today
            val label = day.getDisplayName(JavaTextStyle.NARROW, locale).uppercase(locale)

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = if (completed || isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (completed) GlanceTheme.colors.primary else GlanceTheme.colors.onSurfaceVariant
                    )
                )
                Box(
                    modifier = GlanceModifier
                        .padding(top = 4.dp)
                        .size(22.dp)
                        .cornerRadius(11.dp)
                        .background(
                            when {
                                completed -> GlanceTheme.colors.primary
                                isToday -> GlanceTheme.colors.primaryContainer
                                else -> GlanceTheme.colors.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (completed) {
                        Text(
                            text = "✓",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.onPrimary
                            )
                        )
                    } else if (isToday) {
                        Text(
                            text = "•",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        }
    }
}

fun formatWidgetVolume(
    context: Context,
    value: Double,
    weightUnit: WeightUnit,
    locale: Locale
): String {
    val unitLabel = context.getString(
        if (weightUnit == WeightUnit.LBS) R.string.unit_lbs else R.string.unit_kg
    )
    if (value <= 0.0) return "0 $unitLabel"
    val rounded = (value * 2.0).roundToLong() / 2.0
    val nf = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = if (rounded % 1.0 == 0.0) 0 else 1
        minimumFractionDigits = 0
    }
    return "${nf.format(rounded)} $unitLabel"
}

fun formatWidgetDuration(context: Context, seconds: Long): String {
    val hoursLabel = context.getString(R.string.unit_hours_short)
    val minutesLabel = context.getString(R.string.unit_minutes_short)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return if (hours > 0) "$hours$hoursLabel $minutes$minutesLabel" else "${minutes.coerceAtLeast(1)}$minutesLabel"
}
