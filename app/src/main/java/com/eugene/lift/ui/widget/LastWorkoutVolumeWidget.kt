package com.eugene.lift.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.time.format.DateTimeFormatter

class LastWorkoutVolumeWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadWidgetSnapshot(context)
        provideContent {
            GlanceTheme {
                LastWorkoutVolumeContent(snapshot)
            }
        }
    }
}

class LastWorkoutVolumeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LastWorkoutVolumeWidget()
}

@Composable
private fun LastWorkoutVolumeContent(snapshot: WidgetSnapshot) {
    val ctx = snapshot.localizedContext
    val last = snapshot.lastWorkout
    val clickDestination = if (last != null) {
        WidgetLaunchDestination.OpenSession(last.sessionId)
    } else {
        WidgetLaunchDestination.OpenHistory
    }

    val sevenDayVolumeText = formatWidgetVolume(
        context = ctx,
        value = snapshot.sevenDayVolume,
        weightUnit = snapshot.weightUnit,
        locale = snapshot.locale
    )

    LiftWidgetSurface(onClick = actionStartLiftWidget(ctx, clickDestination)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ctx.getString(R.string.widget_last_workout_label),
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
                    text = ctx.getString(R.string.widget_volume_7d_chip, sevenDayVolumeText),
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlanceTheme.colors.onSecondaryContainer
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        if (last == null) {
            Text(
                text = ctx.getString(R.string.widget_last_empty_title),
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlanceTheme.colors.onSurface
                )
            )
            Text(
                text = ctx.getString(R.string.widget_last_empty_subtitle),
                style = TextStyle(
                    fontSize = 12.sp,
                    color = GlanceTheme.colors.onSurfaceVariant
                ),
                modifier = GlanceModifier.padding(top = 2.dp)
            )
        } else {
            val dateText = last.date.format(DateTimeFormatter.ofPattern("MMM d", snapshot.locale))
            val durationText = formatWidgetDuration(ctx, last.durationSeconds)
            val volumeText = formatWidgetVolume(ctx, last.volume, snapshot.weightUnit, snapshot.locale)

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = last.name,
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlanceTheme.colors.onSurface
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "$dateText · $durationText",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = GlanceTheme.colors.onSurfaceVariant
                        ),
                        modifier = GlanceModifier.padding(top = 2.dp),
                        maxLines = 1
                    )
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = volumeText,
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlanceTheme.colors.primary
                        ),
                        maxLines = 1
                    )
                    if (last.prCount > 0) {
                        Text(
                            text = ctx.resources.getQuantityString(
                                R.plurals.widget_pr_count,
                                last.prCount,
                                last.prCount
                            ),
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.tertiary
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
