package com.eugene.lift.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DragDropStateTest {

    private val uniformItems = listOf(
        DragItemBounds(domainIndex = 0, offset = 0, size = 100),
        DragItemBounds(domainIndex = 1, offset = 108, size = 100),
        DragItemBounds(domainIndex = 2, offset = 216, size = 100)
    )

    @Test
    fun `findLiveSwapTarget returns null when below neighbor midpoint`() {
        val targetDown = findLiveSwapTarget(
            draggedDomainIndex = 0,
            draggedVisualTop = 50f,
            draggedSize = 100,
            dragDisplacement = 50f,
            visibleDraggableItems = uniformItems
        )
        assertNull(targetDown)

        val targetUp = findLiveSwapTarget(
            draggedDomainIndex = 1,
            draggedVisualTop = 60f,
            draggedSize = 100,
            dragDisplacement = -48f,
            visibleDraggableItems = uniformItems
        )
        assertNull(targetUp)
    }

    @Test
    fun `findLiveSwapTarget swaps downward when bottom crosses neighbor midpoint`() {
        val target = findLiveSwapTarget(
            draggedDomainIndex = 0,
            draggedVisualTop = 60f, // bottom = 160 > 108 + 50 (158)
            draggedSize = 100,
            dragDisplacement = 60f,
            visibleDraggableItems = uniformItems
        )

        assertEquals(1, target?.domainIndex)
    }

    @Test
    fun `findLiveSwapTarget jumps to furthest crossed item during fast downward drag`() {
        val target = findLiveSwapTarget(
            draggedDomainIndex = 0,
            draggedVisualTop = 180f, // bottom = 280 > 216 + 50 (266)
            draggedSize = 100,
            dragDisplacement = 180f,
            visibleDraggableItems = uniformItems
        )

        assertEquals(2, target?.domainIndex)
    }

    @Test
    fun `findLiveSwapTarget swaps upward when top crosses previous neighbor midpoint`() {
        val target = findLiveSwapTarget(
            draggedDomainIndex = 1,
            draggedVisualTop = 45f, // top = 45 < 0 + 50 (50)
            draggedSize = 100,
            dragDisplacement = -63f,
            visibleDraggableItems = uniformItems
        )

        assertEquals(0, target?.domainIndex)
    }

    @Test
    fun `findLiveSwapTarget avoids oscillation with variable height items`() {
        val variableItems = listOf(
            DragItemBounds(domainIndex = 0, offset = 0, size = 300),
            DragItemBounds(domainIndex = 1, offset = 308, size = 100)
        )

        // Small item (size 100) just crossed tall item (size 300, midpoint 150) at visualTop = 160.
        // Its new layout offset is 308, so displacement = 160 - 308 = -148.
        // Since 160 >= 150, it must NOT bounce back to 0.
        val bounceBack = findLiveSwapTarget(
            draggedDomainIndex = 1,
            draggedVisualTop = 160f,
            draggedSize = 100,
            dragDisplacement = -148f,
            visibleDraggableItems = variableItems
        )

        assertNull(bounceBack)
    }

    @Test
    fun `computeAutoScrollDelta returns 0 in middle and clamped speed near edges`() {
        assertEquals(
            0f,
            computeAutoScrollDelta(
                draggedVisualTop = 200f,
                draggedVisualBottom = 300f,
                viewportStart = 0f,
                viewportEnd = 1000f,
                edgeThresholdPx = 100f
            ),
            0.001f
        )

        val topScroll = computeAutoScrollDelta(
            draggedVisualTop = 25f,
            draggedVisualBottom = 125f,
            viewportStart = 0f,
            viewportEnd = 1000f,
            edgeThresholdPx = 100f,
            maxScrollStepPx = 20f
        )
        assertEquals(-15f, topScroll, 0.001f)

        val clampedTopScroll = computeAutoScrollDelta(
            draggedVisualTop = -50f,
            draggedVisualBottom = 50f,
            viewportStart = 0f,
            viewportEnd = 1000f,
            edgeThresholdPx = 100f,
            maxScrollStepPx = 20f
        )
        assertEquals(-20f, clampedTopScroll, 0.001f)

        val bottomScroll = computeAutoScrollDelta(
            draggedVisualTop = 850f,
            draggedVisualBottom = 950f,
            viewportStart = 0f,
            viewportEnd = 1000f,
            edgeThresholdPx = 100f,
            maxScrollStepPx = 20f
        )
        assertTrue(bottomScroll > 0f)
        assertEquals(10f, bottomScroll, 0.001f)
    }
}
