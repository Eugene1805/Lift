package com.eugene.lift.ui.util

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive

internal data class DragItemBounds(
    val domainIndex: Int,
    val offset: Int,
    val size: Int
)

internal fun findLiveSwapTarget(
    draggedDomainIndex: Int,
    draggedVisualTop: Float,
    draggedSize: Int,
    dragDisplacement: Float,
    visibleDraggableItems: List<DragItemBounds>
): DragItemBounds? {
    if (dragDisplacement > 0f) {
        val draggedBottom = draggedVisualTop + draggedSize
        return visibleDraggableItems
            .asSequence()
            .filter { it.domainIndex > draggedDomainIndex }
            .filter { draggedBottom > it.offset + it.size / 2f }
            .maxByOrNull { it.domainIndex }
    }
    if (dragDisplacement < 0f) {
        return visibleDraggableItems
            .asSequence()
            .filter { it.domainIndex < draggedDomainIndex }
            .filter { draggedVisualTop < it.offset + it.size / 2f }
            .minByOrNull { it.domainIndex }
    }
    return null
}

internal fun computeAutoScrollDelta(
    draggedVisualTop: Float,
    draggedVisualBottom: Float,
    viewportStart: Float,
    viewportEnd: Float,
    edgeThresholdPx: Float,
    maxScrollStepPx: Float = 20f
): Float {
    if (edgeThresholdPx <= 0f) return 0f
    val topDistance = draggedVisualTop - viewportStart
    if (topDistance < edgeThresholdPx) {
        val ratio = ((edgeThresholdPx - topDistance) / edgeThresholdPx).coerceIn(0f, 1f)
        return -maxScrollStepPx * ratio
    }
    val bottomDistance = viewportEnd - draggedVisualBottom
    if (bottomDistance < edgeThresholdPx) {
        val ratio = ((edgeThresholdPx - bottomDistance) / edgeThresholdPx).coerceIn(0f, 1f)
        return maxScrollStepPx * ratio
    }
    return 0f
}

/**
 * Live-swap drag-and-drop coordinator for LazyColumn lists with optional header/footer items.
 */
class DragDropState(
    val lazyListState: LazyListState,
    private val headerCountProvider: () -> Int,
    private val itemCountProvider: () -> Int,
    private val onMoveProvider: () -> ((fromIndex: Int, toIndex: Int) -> Unit),
    private val onDragStoppedProvider: () -> ((startIndex: Int, endIndex: Int) -> Unit)
) {
    var draggingItemKey by mutableStateOf<Any?>(null)
        private set

    var draggingItemIndex by mutableStateOf<Int?>(null)
        private set

    private var initialDomainIndex: Int? = null
    private var pinnedVisualTop by mutableFloatStateOf(0f)

    val isDragging: Boolean
        get() = draggingItemKey != null

    fun onDragStart(key: Any, domainIndex: Int) {
        val itemCount = itemCountProvider()
        if (domainIndex !in 0 until itemCount) return

        val headerCount = headerCountProvider()
        val listIndex = headerCount + domainIndex
        val currentLayoutItem = lazyListState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == key || it.index == listIndex }
            ?: return

        draggingItemKey = key
        draggingItemIndex = domainIndex
        initialDomainIndex = domainIndex
        pinnedVisualTop = currentLayoutItem.offset.toFloat()
    }

    /**
     * Updates the dragged position and performs a live swap when crossing a neighbor midpoint.
     * Returns true when a swap occurred so callers can emit haptic feedback.
     */
    fun onDragBy(deltaY: Float): Boolean {
        val key = draggingItemKey ?: return false
        val currentDomainIndex = draggingItemIndex ?: return false
        val layoutInfo = lazyListState.layoutInfo
        val currentLayoutItem = layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return false

        val viewportStart = layoutInfo.viewportStartOffset.toFloat()
        val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
        val maxTop = (viewportEnd - currentLayoutItem.size).coerceAtLeast(viewportStart)
        pinnedVisualTop = (pinnedVisualTop + deltaY).coerceIn(viewportStart, maxTop)

        val headerCount = headerCountProvider()
        val itemCount = itemCountProvider()
        // Wait until LazyColumn relayouts the previous swap before evaluating the next one.
        if (currentLayoutItem.index - headerCount != currentDomainIndex) {
            return false
        }

        val visibleDraggable = layoutInfo.visibleItemsInfo.mapNotNull { info ->
            val domainIdx = info.index - headerCount
            if (domainIdx in 0 until itemCount) {
                DragItemBounds(domainIdx, info.offset, info.size)
            } else {
                null
            }
        }

        val displacement = pinnedVisualTop - currentLayoutItem.offset.toFloat()
        val target = findLiveSwapTarget(
            draggedDomainIndex = currentDomainIndex,
            draggedVisualTop = pinnedVisualTop,
            draggedSize = currentLayoutItem.size,
            dragDisplacement = displacement,
            visibleDraggableItems = visibleDraggable
        ) ?: return false

        onMoveProvider().invoke(currentDomainIndex, target.domainIndex)
        draggingItemIndex = target.domainIndex
        if (currentDomainIndex == 0 || target.domainIndex == 0) {
            lazyListState.requestScrollToItem(
                lazyListState.firstVisibleItemIndex,
                lazyListState.firstVisibleItemScrollOffset
            )
        }
        return true
    }

    fun translationYFor(key: Any): Float {
        if (draggingItemKey != key) return 0f
        val layoutOffset = lazyListState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == key }
            ?.offset?.toFloat()
            ?: return 0f
        return pinnedVisualTop - layoutOffset
    }

    internal fun computeEdgeScrollDelta(edgeThresholdPx: Float): Float {
        val key = draggingItemKey ?: return 0f
        val layoutInfo = lazyListState.layoutInfo
        val currentLayoutItem = layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        return computeAutoScrollDelta(
            draggedVisualTop = pinnedVisualTop,
            draggedVisualBottom = pinnedVisualTop + currentLayoutItem.size,
            viewportStart = layoutInfo.viewportStartOffset.toFloat(),
            viewportEnd = layoutInfo.viewportEndOffset.toFloat(),
            edgeThresholdPx = edgeThresholdPx
        )
    }

    fun onDragEnd() {
        val start = initialDomainIndex
        val end = draggingItemIndex
        clearState()
        if (start != null && end != null && start != end) {
            onDragStoppedProvider().invoke(start, end)
        }
    }

    fun onDragCancelled() {
        clearState()
    }

    private fun clearState() {
        draggingItemKey = null
        draggingItemIndex = null
        initialDomainIndex = null
        pinnedVisualTop = 0f
    }
}

@Composable
fun rememberDragDropState(
    lazyListState: LazyListState,
    headerCount: Int = 0,
    itemCount: Int,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    onDragStopped: (startIndex: Int, endIndex: Int) -> Unit = { _, _ -> }
): DragDropState {
    val currentHeaderCount by rememberUpdatedState(headerCount)
    val currentItemCount by rememberUpdatedState(itemCount)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnDragStopped by rememberUpdatedState(onDragStopped)

    val state = remember(lazyListState) {
        DragDropState(
            lazyListState = lazyListState,
            headerCountProvider = { currentHeaderCount },
            itemCountProvider = { currentItemCount },
            onMoveProvider = { currentOnMove },
            onDragStoppedProvider = { currentOnDragStopped }
        )
    }

    val edgeThresholdPx = with(LocalDensity.current) { 64.dp.toPx() }
    LaunchedEffect(state.draggingItemKey) {
        if (state.draggingItemKey == null) return@LaunchedEffect
        while (isActive && state.isDragging) {
            withFrameNanos { }
            val scrollDelta = state.computeEdgeScrollDelta(edgeThresholdPx)
            if (scrollDelta != 0f) {
                val scrolled = lazyListState.scrollBy(scrollDelta)
                if (scrolled != 0f) {
                    state.onDragBy(0f)
                }
            }
        }
    }

    return state
}
