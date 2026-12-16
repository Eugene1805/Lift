package com.eugene.lift.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.eugene.lift.R
import com.eugene.lift.domain.usecase.workout.SuggestionReason
import java.time.format.TextStyle as JavaTextStyle

class NextRoutineWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadWidgetSnapshot(context)
        provideContent {
            GlanceTheme {
                NextRoutineContent(snapshot)
            }
        }
    }
}

class NextRoutineWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextRoutineWidget()
}

@Composable
private fun NextRoutineContent(snapshot: WidgetSnapshot) {
    val ctx = snapshot.localizedContext
    val suggestion = snapshot.suggestedRoutine

    val launchDestination = if (suggestion != null) {
        WidgetLaunchDestination.StartTemplate(suggestion.template.id)
    } else {
        WidgetLaunchDestination.StartQuickWorkout
    }

    val reasonText = when (val reason = suggestion?.reason) {
        is SuggestionReason.WeekdayHabit -> {
            val dayName = reason.dayOfWeek.getDisplayName(JavaTextStyle.FULL, snapshot.locale)
            ctx.getString(R.string.widget_next_usual_day, dayName)
        }
        is SuggestionReason.NextInRotation -> ctx.getString(R.string.widget_next_in_rotation)
        is SuggestionReason.FirstActive -> ctx.getString(R.string.widget_next_ready)
        null -> ctx.getString(R.string.widget_next_quick_subtitle)
    }

    val titleText = suggestion?.template?.name ?: ctx.getString(R.string.widget_next_quick_title)
    val metaText = if (suggestion != null) {
        val exercisesCount = suggestion.template.exercises.size
        val targetSets = suggestion.template.exercises.sumOf { it.targetSets }
        ctx.getString(R.string.widget_next_meta, exercisesCount, targetSets)
    } else {
        ctx.getString(R.string.widget_next_quick_meta)
    }

    LiftWidgetSurface(onClick = actionStartLiftWidget(ctx, launchDestination)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ctx.getString(R.string.widget_next_label),
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlanceTheme.colors.primary
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .cornerRadius(8.dp)
                    .background(GlanceTheme.colors.secondaryContainer)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = reasonText,
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = GlanceTheme.colors.onSecondaryContainer
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = titleText,
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlanceTheme.colors.onSurface
                    ),
                    maxLines = 1
                )
                Text(
                    text = metaText,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = GlanceTheme.colors.onSurfaceVariant
                    ),
                    modifier = GlanceModifier.padding(top = 2.dp),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Button(
                text = ctx.getString(R.string.widget_next_start_cta),
                onClick = actionStartLiftWidget(ctx, launchDestination),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = GlanceTheme.colors.primary,
                    contentColor = GlanceTheme.colors.onPrimary
                )
            )
        }
    }
}
