package com.eugene.lift.ui.feature.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eugene.lift.R
import com.eugene.lift.domain.model.AchievementId
import com.eugene.lift.domain.model.AchievementProgress
import com.eugene.lift.domain.model.MascotMood
import com.eugene.lift.ui.components.mascot.LiftCatMascot
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StreakMascotCard(
    mascotMood: MascotMood,
    currentStreak: Int,
    longestStreak: Int,
    activeDaysThisWeek: Set<DayOfWeek>,
    weeklyWorkoutsCount: Int,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LiftCatMascot(
                    mood = mascotMood,
                    size = 84.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (currentStreak > 0) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.history_calendar_streak_weeks, currentStreak),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (longestStreak > currentStreak) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_streak_best, longestStreak),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(mascotPromptRes(mascotMood, weeklyWorkoutsCount)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = pluralStringResource(
                            R.plurals.gamification_week_sessions_count,
                            weeklyWorkoutsCount,
                            weeklyWorkoutsCount
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            WeeklyDayStreakStrip(
                activeDaysThisWeek = activeDaysThisWeek,
                todayDayOfWeek = today.dayOfWeek
            )
        }
    }
}

@Composable
private fun WeeklyDayStreakStrip(
    activeDaysThisWeek: Set<DayOfWeek>,
    todayDayOfWeek: DayOfWeek
) {
    val locale = Locale.getDefault()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DayOfWeek.entries.forEach { day ->
            val isCompleted = day in activeDaysThisWeek
            val isToday = day == todayDayOfWeek
            val shortLabel = remember(day, locale) {
                day.getDisplayName(TextStyle.NARROW, locale).uppercase(locale)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday || isCompleted) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCompleted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )

                val circleBg = when {
                    isCompleted -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                }
                val circleBorder = if (isToday && !isCompleted) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                }

                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = CircleShape,
                    color = circleBg,
                    border = circleBorder
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (isToday) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsSection(
    achievements: List<AchievementProgress>,
    modifier: Modifier = Modifier
) {
    if (achievements.isEmpty()) return

    var showAllSheet by rememberSaveable { mutableStateOf(false) }
    val unlockedCount = remember(achievements) { achievements.count { it.unlocked } }
    val sortedForRow = remember(achievements) {
        achievements.sortedWith(compareByDescending<AchievementProgress> { it.unlocked }.thenByDescending { it.progressFraction })
    }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.achievements_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.achievements_counter, unlockedCount, achievements.size),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                TextButton(onClick = { showAllSheet = true }) {
                    Text(text = stringResource(R.string.achievements_view_all))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sortedForRow, key = { it.id.name }) { achievement ->
                    CompactAchievementTile(
                        achievement = achievement,
                        onClick = { showAllSheet = true }
                    )
                }
            }
        }
    }

    if (showAllSheet) {
        AllAchievementsSheet(
            achievements = achievements,
            unlockedCount = unlockedCount,
            onDismiss = { showAllSheet = false }
        )
    }
}

@Composable
private fun CompactAchievementTile(
    achievement: AchievementProgress,
    onClick: () -> Unit
) {
    val containerColor = if (achievement.unlocked) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = if (achievement.unlocked) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = Modifier
            .width(124.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = if (achievement.unlocked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = achievementIcon(achievement.id),
                        contentDescription = null,
                        tint = if (achievement.unlocked) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = stringResource(achievementTitleRes(achievement.id)),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (achievement.unlocked) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            LinearProgressIndicator(
                progress = { achievement.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = if (achievement.unlocked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                },
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllAchievementsSheet(
    achievements: List<AchievementProgress>,
    unlockedCount: Int,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.achievements_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = stringResource(R.string.achievements_counter, unlockedCount, achievements.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(achievements, key = { it.id.name }) { item ->
                    AchievementDetailRow(item)
                }
            }
        }
    }
}

@Composable
private fun AchievementDetailRow(achievement: AchievementProgress) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (achievement.unlocked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (achievement.unlocked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = if (achievement.unlocked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = achievementIcon(achievement.id),
                        contentDescription = null,
                        tint = if (achievement.unlocked) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(achievementTitleRes(achievement.id)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (achievement.unlocked) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.achievements_unlocked_label),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "${achievement.currentValue}/${achievement.targetValue}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = stringResource(achievementDescRes(achievement.id)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { achievement.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }
    }
}

@StringRes
private fun mascotPromptRes(mood: MascotMood, weeklyWorkoutsCount: Int): Int = when (mood) {
    MascotMood.STRONG_HAPPY -> R.string.mascot_mood_happy_prompt
    MascotMood.CELEBRATING_PR -> R.string.mascot_mood_celebrating_prompt
    MascotMood.STREAK_AT_RISK -> R.string.mascot_mood_at_risk_prompt
    MascotMood.MOTIVATING -> if (weeklyWorkoutsCount == 0) {
        R.string.mascot_mood_motivating_prompt
    } else {
        R.string.mascot_mood_happy_prompt
    }
}

private fun achievementIcon(id: AchievementId): ImageVector = when (id) {
    AchievementId.FIRST_WORKOUT -> Icons.Default.FitnessCenter
    AchievementId.FIRST_PR -> Icons.Default.EmojiEvents
    AchievementId.TEN_WORKOUTS -> Icons.Default.Bolt
    AchievementId.FIFTY_WORKOUTS -> Icons.Default.MilitaryTech
    AchievementId.CENTURY_CLUB -> Icons.Default.WorkspacePremium
    AchievementId.IRON_WARRIOR -> Icons.Default.Scale
    AchievementId.VOLUME_10K -> Icons.Default.Scale
    AchievementId.VOLUME_100K -> Icons.Default.WorkspacePremium
    AchievementId.PERFECT_WEEK -> Icons.Default.CalendarMonth
    AchievementId.STREAK_4_WEEKS -> Icons.Default.LocalFireDepartment
    AchievementId.STREAK_12_WEEKS -> Icons.Default.Verified
}

@StringRes
private fun achievementTitleRes(id: AchievementId): Int = when (id) {
    AchievementId.FIRST_WORKOUT -> R.string.achievement_first_workout_title
    AchievementId.FIRST_PR -> R.string.achievement_first_pr_title
    AchievementId.TEN_WORKOUTS -> R.string.achievement_10_workouts_title
    AchievementId.FIFTY_WORKOUTS -> R.string.achievement_50_workouts_title
    AchievementId.CENTURY_CLUB -> R.string.achievement_100_workouts_title
    AchievementId.IRON_WARRIOR -> R.string.achievement_iron_warrior_title
    AchievementId.VOLUME_10K -> R.string.achievement_volume_10k_title
    AchievementId.VOLUME_100K -> R.string.achievement_volume_100k_title
    AchievementId.PERFECT_WEEK -> R.string.achievement_perfect_week_title
    AchievementId.STREAK_4_WEEKS -> R.string.achievement_streak_4_title
    AchievementId.STREAK_12_WEEKS -> R.string.achievement_streak_12_title
}

@StringRes
private fun achievementDescRes(id: AchievementId): Int = when (id) {
    AchievementId.FIRST_WORKOUT -> R.string.achievement_first_workout_desc
    AchievementId.FIRST_PR -> R.string.achievement_first_pr_desc
    AchievementId.TEN_WORKOUTS -> R.string.achievement_10_workouts_desc
    AchievementId.FIFTY_WORKOUTS -> R.string.achievement_50_workouts_desc
    AchievementId.CENTURY_CLUB -> R.string.achievement_100_workouts_desc
    AchievementId.IRON_WARRIOR -> R.string.achievement_iron_warrior_desc
    AchievementId.VOLUME_10K -> R.string.achievement_volume_10k_desc
    AchievementId.VOLUME_100K -> R.string.achievement_volume_100k_desc
    AchievementId.PERFECT_WEEK -> R.string.achievement_perfect_week_desc
    AchievementId.STREAK_4_WEEKS -> R.string.achievement_streak_4_desc
    AchievementId.STREAK_12_WEEKS -> R.string.achievement_streak_12_desc
}
