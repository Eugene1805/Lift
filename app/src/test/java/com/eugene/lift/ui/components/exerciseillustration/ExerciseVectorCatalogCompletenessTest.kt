package com.eugene.lift.ui.components.exerciseillustration

import com.eugene.lift.data.local.ExerciseImageMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseVectorCatalogCompletenessTest {

    @Test
    fun `every mapped seed exercise resolves to a vector illustration in ExerciseVectorCatalog`() {
        val seedMappings = ExerciseImageMapper.allMappedSeedKeys()
        assertEquals(
            "Expected all 159 seeded exercises to have image mappings",
            159,
            seedMappings.size
        )

        val missing = seedMappings.entries.filter { (_, drawableKey) ->
            ExerciseVectorCatalog.get(drawableKey) == null
        }
        assertTrue(
            "Seeded keys missing vector illustration: $missing",
            missing.isEmpty()
        )
    }

    @Test
    fun `ExerciseVectorCatalog has no duplicate keys and bounded animation metadata`() {
        val all = ExerciseVectorCatalog.allIllustrations()
        val distinctKeys = all.map { it.key }.distinct()
        assertEquals("Duplicate vector illustration keys found", distinctKeys.size, all.size)

        val testFractions = listOf(-0.5f, 0f, 0.25f, 0.5f, 0.75f, 1f, 1.5f)
        all.forEach { illustration ->
            assertTrue("${illustration.key} cycleDurationMs must be > 0", illustration.cycleDurationMs > 0)
            assertTrue(
                "${illustration.key} thumbnailProgress out of [0,1]: ${illustration.thumbnailProgress}",
                illustration.thumbnailProgress in 0f..1f
            )
            testFractions.forEach { f ->
                val depth = illustration.repDepthForCycleFraction(f)
                assertTrue("${illustration.key} repDepth not finite at $f", depth.isFinite())
                assertTrue("${illustration.key} repDepth out of [0,1] at $f: $depth", depth in 0f..1f)
            }
        }
    }

    @Test
    fun `buildExerciseMediaItems handles all four vector and raster combinations`() {
        val vector = ExerciseVectorCatalog.get("bench_press")
        assertNotNull(vector)
        val raster = "android.resource://com.eugene.lift/123"

        val both = buildExerciseMediaItems(vector, raster)
        assertEquals(2, both.size)
        assertTrue(both[0] is ExerciseMediaItem.AnimatedVector)
        assertTrue(both[1] is ExerciseMediaItem.RasterImage)

        val vectorOnly = buildExerciseMediaItems(vector, null)
        assertEquals(1, vectorOnly.size)
        assertTrue(vectorOnly[0] is ExerciseMediaItem.AnimatedVector)

        val rasterOnly = buildExerciseMediaItems(null, raster)
        assertEquals(1, rasterOnly.size)
        assertTrue(rasterOnly[0] is ExerciseMediaItem.RasterImage)

        val empty = buildExerciseMediaItems(null, null)
        assertTrue(empty.isEmpty())
    }
}
