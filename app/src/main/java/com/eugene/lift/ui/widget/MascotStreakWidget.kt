package com.eugene.lift.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.eugene.lift.R
import com.eugene.lift.domain.model.MascotMood
import com.eugene.lift.ui.components.mascot.contentDescriptionRes
import com.eugene.lift.ui.components.mascot.drawableRes

class MascotStreakWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadWidgetSnapshot(context)
        provideContent {
            GlanceTheme {
                MascotStreakContent(snapshot)
            }
        }
    }
}

class MascotStreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MascotStreakWidget()
}

@Composable
private fun MascotStreakContent(snapshot: WidgetSnapshot) {
    val ctx = snapshot.localizedContext
    val medallionBg = ColorProvider(day = Color(0xFFF5F6F8), night = Color(0xFFF5F6F8))
    val moodStatus = when (snapshot.mascotMood) {
        MascotMood.STRONG_HAPPY -> ctx.getString(R.string.widget_mascot_status_happy)
        MascotMood.CELEBRATING_PR -> ctx.getString(R.string.widget_mascot_status_celebrating)
        MascotMood.MOTIVATING -> ctx.getString(R.string.widget_mascot_status_motivating)
        MascotMood.STREAK_AT_RISK -> ctx.getString(R.string.widget_mascot_status_at_risk)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartLiftWidget(ctx, WidgetLaunchDestination.OpenHistory))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .size(66.dp)
                .cornerRadius(33.dp)
                .background(medallionBg)
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(snapshot.mascotMood.drawableRes()),
                contentDescription = ctx.getString(snapshot.mascotMood.contentDescriptionRes()),
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.fillMaxSize()
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Text(
            text = ctx.getString(R.string.widget_streak_value, snapshot.currentStreak),
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = GlanceTheme.colors.onSurface
            ),
            maxLines = 1
        )
        Text(
            text = moodStatus,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (snapshot.mascotMood == MascotMood.STREAK_AT_RISK) {
                    GlanceTheme.colors.error
                } else {
                    GlanceTheme.colors.primary
                }
            ),
            maxLines = 1
        )
    }
}
