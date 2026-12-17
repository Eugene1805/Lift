package com.eugene.lift.ui.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpCenterFilterTest {

    private fun fakeResolver(resId: Int): String = when (resId) {
        HELP_GLOSSARY_ENTRIES[0].titleRes -> "RPE (Rate of Perceived Exertion)"
        HELP_GLOSSARY_ENTRIES[1].titleRes -> "RIR (Reps in Reserve)"
        HELP_GLOSSARY_ENTRIES[6].titleRes -> "FFMI (Fat-Free Mass Index)"
        HELP_GLOSSARY_ENTRIES[6].summaryRes -> "Normalized muscle mass relative to height using Kouri 1995."
        else -> "entry_$resId"
    }

    @Test
    fun `filterHelpEntries respects category selection`() {
        val effort = filterHelpEntries(HELP_GLOSSARY_ENTRIES, HelpCategory.EFFORT, "") { fakeResolver(it) }
        assertTrue(effort.isNotEmpty())
        assertTrue(effort.all { it.category == HelpCategory.EFFORT })

        val tools = filterHelpEntries(HELP_GLOSSARY_ENTRIES, HelpCategory.TOOLS, "") { fakeResolver(it) }
        assertEquals(2, tools.size)
        assertTrue(tools.all { it.category == HelpCategory.TOOLS })
    }

    @Test
    fun `filterHelpEntries matches case-insensitive search queries across title and summary`() {
        val ffmiMatches = filterHelpEntries(HELP_GLOSSARY_ENTRIES, HelpCategory.ALL, "kouri") { fakeResolver(it) }
        assertEquals(listOf("ffmi"), ffmiMatches.map { it.id })

        val rpeMatches = filterHelpEntries(HELP_GLOSSARY_ENTRIES, HelpCategory.EFFORT, "perCeived") { fakeResolver(it) }
        assertEquals(listOf("rpe"), rpeMatches.map { it.id })

        val noMatches = filterHelpEntries(HELP_GLOSSARY_ENTRIES, HelpCategory.TOOLS, "perceived") { fakeResolver(it) }
        assertTrue(noMatches.isEmpty())
    }
}
