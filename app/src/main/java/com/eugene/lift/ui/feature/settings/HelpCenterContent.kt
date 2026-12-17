package com.eugene.lift.ui.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eugene.lift.R

enum class HelpCategory(@get:StringRes val labelRes: Int) {
    ALL(R.string.help_cat_all),
    EFFORT(R.string.help_cat_effort),
    PROGRESS(R.string.help_cat_progress),
    TOOLS(R.string.help_cat_tools),
    TIPS(R.string.help_cat_tips)
}

data class HelpGlossaryEntry(
    val id: String,
    val category: HelpCategory,
    @get:StringRes val titleRes: Int,
    @get:StringRes val badgeRes: Int,
    @get:StringRes val summaryRes: Int,
    @get:StringRes val exampleRes: Int
)

internal val HELP_GLOSSARY_ENTRIES: List<HelpGlossaryEntry> = listOf(
    HelpGlossaryEntry(
        id = "rpe",
        category = HelpCategory.EFFORT,
        titleRes = R.string.help_term_rpe_title,
        badgeRes = R.string.help_badge_effort,
        summaryRes = R.string.help_term_rpe_summary,
        exampleRes = R.string.help_term_rpe_example
    ),
    HelpGlossaryEntry(
        id = "rir",
        category = HelpCategory.EFFORT,
        titleRes = R.string.help_term_rir_title,
        badgeRes = R.string.help_badge_effort,
        summaryRes = R.string.help_term_rir_summary,
        exampleRes = R.string.help_term_rir_example
    ),
    HelpGlossaryEntry(
        id = "e1rm",
        category = HelpCategory.PROGRESS,
        titleRes = R.string.help_term_e1rm_title,
        badgeRes = R.string.help_badge_progress,
        summaryRes = R.string.help_term_e1rm_summary,
        exampleRes = R.string.help_term_e1rm_example
    ),
    HelpGlossaryEntry(
        id = "overload",
        category = HelpCategory.PROGRESS,
        titleRes = R.string.help_term_overload_title,
        badgeRes = R.string.help_badge_progress,
        summaryRes = R.string.help_term_overload_summary,
        exampleRes = R.string.help_term_overload_example
    ),
    HelpGlossaryEntry(
        id = "pr_volume",
        category = HelpCategory.PROGRESS,
        titleRes = R.string.help_term_pr_volume_title,
        badgeRes = R.string.help_badge_progress,
        summaryRes = R.string.help_term_pr_volume_summary,
        exampleRes = R.string.help_term_pr_volume_example
    ),
    HelpGlossaryEntry(
        id = "deload",
        category = HelpCategory.PROGRESS,
        titleRes = R.string.help_term_deload_title,
        badgeRes = R.string.help_badge_progress,
        summaryRes = R.string.help_term_deload_summary,
        exampleRes = R.string.help_term_deload_example
    ),
    HelpGlossaryEntry(
        id = "ffmi",
        category = HelpCategory.TOOLS,
        titleRes = R.string.help_term_ffmi_title,
        badgeRes = R.string.help_badge_tools,
        summaryRes = R.string.help_term_ffmi_summary,
        exampleRes = R.string.help_term_ffmi_example
    ),
    HelpGlossaryEntry(
        id = "plates",
        category = HelpCategory.TOOLS,
        titleRes = R.string.help_term_plates_title,
        badgeRes = R.string.help_badge_tools,
        summaryRes = R.string.help_term_plates_summary,
        exampleRes = R.string.help_term_plates_example
    ),
    HelpGlossaryEntry(
        id = "gestures",
        category = HelpCategory.TIPS,
        titleRes = R.string.help_term_gestures_title,
        badgeRes = R.string.help_badge_tips,
        summaryRes = R.string.help_term_gestures_summary,
        exampleRes = R.string.help_term_gestures_example
    ),
    HelpGlossaryEntry(
        id = "features",
        category = HelpCategory.TIPS,
        titleRes = R.string.help_term_features_title,
        badgeRes = R.string.help_badge_tips,
        summaryRes = R.string.help_term_features_summary,
        exampleRes = R.string.help_term_features_example
    )
)

internal fun filterHelpEntries(
    entries: List<HelpGlossaryEntry>,
    category: HelpCategory,
    query: String,
    resolveString: (Int) -> String
): List<HelpGlossaryEntry> {
    val cleanQuery = query.trim().lowercase()
    return entries.filter { entry ->
        val matchesCategory = category == HelpCategory.ALL || entry.category == category
        if (!matchesCategory) return@filter false
        if (cleanQuery.isEmpty()) return@filter true

        resolveString(entry.titleRes).lowercase().contains(cleanQuery) ||
            resolveString(entry.summaryRes).lowercase().contains(cleanQuery) ||
            resolveString(entry.exampleRes).lowercase().contains(cleanQuery)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HelpSettingsContent(
    onReplayTour: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by rememberSaveable { mutableStateOf(HelpCategory.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredEntries = remember(selectedCategory, searchQuery, context) {
        filterHelpEntries(
            entries = HELP_GLOSSARY_ENTRIES,
            category = selectedCategory,
            query = searchQuery,
            resolveString = { resId -> context.getString(resId) }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ReplayTourCard(onReplayTour = onReplayTour)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.help_search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.help_clear_search_cd)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HelpCategory.entries.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(stringResource(category.labelRes)) }
                )
            }
        }

        if (searchQuery.isBlank() &&
            (selectedCategory == HelpCategory.ALL || selectedCategory == HelpCategory.EFFORT)
        ) {
            RpeRirEquivalenceCard()
        }

        if (filteredEntries.isEmpty()) {
            Text(
                text = stringResource(R.string.help_search_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            filteredEntries.forEach { entry ->
                GlossaryEntryCard(entry = entry)
            }
        }
    }
}

@Composable
private fun ReplayTourCard(onReplayTour: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Explore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.help_tour_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = stringResource(R.string.help_tour_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onReplayTour,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.help_tour_replay_cta))
            }
        }
    }
}

@Composable
private fun RpeRirEquivalenceCard() {
    val rows = listOf(
        Triple("RPE 10", "0 RIR", stringResource(R.string.help_rpe_scale_10)),
        Triple("RPE 9", "1 RIR", stringResource(R.string.help_rpe_scale_9)),
        Triple("RPE 8", "2 RIR", stringResource(R.string.help_rpe_scale_8)),
        Triple("RPE 7", "3 RIR", stringResource(R.string.help_rpe_scale_7))
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.help_rpe_scale_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            rows.forEachIndexed { idx, (rpe, rir, desc) ->
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$rpe = $rir",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(106.dp)
                    )
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlossaryEntryCard(entry: HelpGlossaryEntry) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(entry.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(entry.badgeRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Text(
                text = stringResource(entry.summaryRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = stringResource(entry.exampleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}
