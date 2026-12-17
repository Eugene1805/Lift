package com.eugene.lift.ui.feature.settings

import androidx.compose.ui.graphics.Color
import com.eugene.lift.domain.model.DistanceUnit
import com.eugene.lift.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSubmenuTest {

    @Test
    fun `SettingsSubmenu entries preserve expected menu order`() {
        assertEquals(
            listOf(
                SettingsSubmenu.APPEARANCE,
                SettingsSubmenu.UNITS,
                SettingsSubmenu.WORKOUT,
                SettingsSubmenu.DATA,
                SettingsSubmenu.HELP,
                SettingsSubmenu.ABOUT
            ),
            SettingsSubmenu.entries
        )
    }

    @Test
    fun `formatAppearanceSummary joins theme and language`() {
        assertEquals(
            "Mako · English",
            formatAppearanceSummary(themeName = "Mako", languageName = "English")
        )
    }

    @Test
    fun `formatUnitsSummary handles KG and LBS with KM and MILES`() {
        assertEquals(
            "KG · km",
            formatUnitsSummary(WeightUnit.KG, DistanceUnit.KM, kmLabel = "km", milesLabel = "mi")
        )
        assertEquals(
            "LBS · mi",
            formatUnitsSummary(WeightUnit.LBS, DistanceUnit.MILES, kmLabel = "km", milesLabel = "mi")
        )
    }

    @Test
    fun `formatWorkoutSummary formats effort metric and timer flag`() {
        assertEquals(
            "RPE · Auto-timer on",
            formatWorkoutSummary("RPE", true, "RPE", "RIR", "Hide", "Auto-timer on", "Auto-timer off")
        )
        assertEquals(
            "RIR · Auto-timer off",
            formatWorkoutSummary("RIR", false, "RPE", "RIR", "Hide", "Auto-timer on", "Auto-timer off")
        )
        assertEquals(
            "Hide · Auto-timer on",
            formatWorkoutSummary(null, true, "RPE", "RIR", "Hide", "Auto-timer on", "Auto-timer off")
        )
    }

    @Test
    fun `resolveQuadSwatchColors normalizes short exact and long color lists to 4 items`() {
        val exact = listOf(Color.Red, Color.Green, Color.Blue, Color.Yellow)
        assertEquals(exact, resolveQuadSwatchColors(exact, fallback = Color.Black))

        val tooShort = listOf(Color.Red, Color.Blue)
        assertEquals(
            listOf(Color.Red, Color.Blue, Color.Blue, Color.Blue),
            resolveQuadSwatchColors(tooShort, fallback = Color.Black)
        )

        val empty = emptyList<Color>()
        assertEquals(
            listOf(Color.Black, Color.Black, Color.Black, Color.Black),
            resolveQuadSwatchColors(empty, fallback = Color.Black)
        )

        val tooLong = listOf(Color.Red, Color.Green, Color.Blue, Color.Yellow, Color.Cyan)
        assertEquals(exact, resolveQuadSwatchColors(tooLong, fallback = Color.Black))
    }
}
