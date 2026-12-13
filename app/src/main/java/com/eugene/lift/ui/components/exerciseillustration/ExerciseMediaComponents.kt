package com.eugene.lift.ui.components.exerciseillustration

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.eugene.lift.R
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val DEFAULT_HERO_ASPECT_RATIO = 16f / 9f
private const val NANOS_PER_MILLISECOND = 1_000_000L
private const val IMAGE_BG_ANIM_DURATION_MS = 600

internal sealed interface ExerciseMediaItem {
    val stableKey: String

    data class AnimatedVector(val illustration: ExerciseVectorIllustration) : ExerciseMediaItem {
        override val stableKey: String = "vector:${illustration.key}"
    }

    data class RasterImage(val model: Any) : ExerciseMediaItem {
        override val stableKey: String = "raster:$model"
    }
}

internal fun buildExerciseMediaItems(
    vectorIllustration: ExerciseVectorIllustration?,
    rasterModel: Any?
): List<ExerciseMediaItem> = buildList {
    vectorIllustration?.let { add(ExerciseMediaItem.AnimatedVector(it)) }
    rasterModel?.let { add(ExerciseMediaItem.RasterImage(it)) }
}

private fun isRemoteImageUrl(imagePath: String?): Boolean {
    if (imagePath.isNullOrBlank()) return false
    return imagePath.startsWith("http://", ignoreCase = true) ||
        imagePath.startsWith("https://", ignoreCase = true)
}

private fun resolveDrawableModel(context: Context, imagePath: String?): Any? {
    return when {
        imagePath.isNullOrBlank() -> null
        isRemoteImageUrl(imagePath) -> imagePath
        else -> {
            val resId = context.resources.getIdentifier(imagePath, "drawable", context.packageName)
            resId.takeIf { it != 0 }?.let { "android.resource://${context.packageName}/$it" }
        }
    }
}

@Composable
fun ExerciseHeroMedia(
    imagePath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vectorIllustration = remember(imagePath) { ExerciseVectorCatalog.get(imagePath) }
    val imageModel = remember(context, imagePath) { resolveDrawableModel(context, imagePath) }
    val mediaItems = remember(vectorIllustration, imageModel) {
        buildExerciseMediaItems(vectorIllustration, imageModel)
    }

    when {
        mediaItems.isEmpty() -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .aspectRatio(DEFAULT_HERO_ASPECT_RATIO)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.exercise_detail_no_image),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        mediaItems.size == 1 -> {
            when (val single = mediaItems.first()) {
                is ExerciseMediaItem.AnimatedVector -> AnimatedExerciseVectorHero(
                    illustration = single.illustration,
                    contentDescription = contentDescription,
                    isActivePage = true,
                    modifier = modifier
                )
                is ExerciseMediaItem.RasterImage -> DynamicColorImageBox(
                    imageModel = single.model,
                    contentDescription = contentDescription,
                    modifier = modifier
                )
            }
        }
        else -> {
            key(imagePath) {
                MultiReferenceHeroPager(
                    mediaItems = mediaItems,
                    contentDescription = contentDescription,
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
private fun MultiReferenceHeroPager(
    mediaItems: List<ExerciseMediaItem>,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { mediaItems.size })
    val coroutineScope = rememberCoroutineScope()
    val currentItem = mediaItems[pagerState.currentPage]
    val pillLabel = when (currentItem) {
        is ExerciseMediaItem.AnimatedVector -> stringResource(R.string.exercise_media_animated)
        is ExerciseMediaItem.RasterImage -> stringResource(R.string.exercise_media_reference)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(DEFAULT_HERO_ASPECT_RATIO)
    ) {
        HorizontalPager(
            state = pagerState,
            key = { index -> mediaItems[index].stableKey },
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (val item = mediaItems[page]) {
                is ExerciseMediaItem.AnimatedVector -> AnimatedExerciseVectorHero(
                    illustration = item.illustration,
                    contentDescription = contentDescription,
                    isActivePage = pagerState.currentPage == page,
                    modifier = Modifier.fillMaxSize()
                )
                is ExerciseMediaItem.RasterImage -> DynamicColorImageBox(
                    imageModel = item.model,
                    contentDescription = contentDescription,
                    fixedAspectRatio = DEFAULT_HERO_ASPECT_RATIO,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f))
        ) {
            Text(
                text = pillLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                mediaItems.forEachIndexed { index, _ ->
                    val isSelected = pagerState.currentPage == index
                    val indicatorDesc = stringResource(
                        R.string.cd_media_page_indicator,
                        index + 1,
                        mediaItems.size
                    )
                    Box(
                        modifier = Modifier
                            .width(if (isSelected) 16.dp else 5.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                                }
                            )
                            .semantics { this.contentDescription = indicatorDesc }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                    )
                }
            }
        }
    }
}

@Composable
fun ExerciseThumbnail(
    exerciseName: String,
    imagePath: String?,
    size: Dp = 56.dp,
    cornerRadius: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val vectorIllustration = remember(imagePath) { ExerciseVectorCatalog.get(imagePath) }
    if (vectorIllustration != null) {
        val palette = rememberExerciseVectorPalette()
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                with(vectorIllustration) {
                    draw(
                        progress = vectorIllustration.thumbnailProgress,
                        palette = palette,
                        mode = ExerciseVisualMode.THUMBNAIL
                    )
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val imageModel = remember(context, imagePath) {
        when {
            isRemoteImageUrl(imagePath) -> imagePath
            imagePath.isNullOrBlank() -> null
            else -> {
                val resId = context.resources.getIdentifier(imagePath, "drawable", context.packageName)
                resId.takeIf { it != 0 }
            }
        }
    }

    if (imageModel != null) {
        AsyncImage(
            model = imageModel,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = exerciseName.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnimatedExerciseVectorHero(
    illustration: ExerciseVectorIllustration,
    contentDescription: String?,
    isActivePage: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = rememberExerciseVectorPalette()
    var isPlaying by remember(illustration.key) { mutableStateOf(true) }
    var cycleFraction by remember(illustration.key) { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, isActivePage, illustration.key) {
        if (!isPlaying || !isActivePage) return@LaunchedEffect
        val durationNanos = illustration.cycleDurationMs * NANOS_PER_MILLISECOND
        var lastFrameTimeNanos = withFrameNanos { it }
        while (isActive) {
            val frameTimeNanos = withFrameNanos { it }
            val deltaNanos = (frameTimeNanos - lastFrameTimeNanos).coerceAtLeast(0L)
            lastFrameTimeNanos = frameTimeNanos
            cycleFraction = (cycleFraction + deltaNanos.toFloat() / durationNanos.toFloat()) % 1f
        }
    }

    val depthProgress = illustration.repDepthForCycleFraction(cycleFraction)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(DEFAULT_HERO_ASPECT_RATIO)
            .semantics {
                if (!contentDescription.isNullOrBlank()) {
                    this.contentDescription = contentDescription
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { isPlaying = !isPlaying }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            with(illustration) {
                draw(
                    progress = depthProgress,
                    palette = palette,
                    mode = ExerciseVisualMode.HERO_ANIMATED
                )
            }
        }

        AnimationPlaybackToggleButton(
            isPlaying = isPlaying,
            onToggle = { isPlaying = !isPlaying },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        )
    }
}

@Composable
private fun AnimationPlaybackToggleButton(
    isPlaying: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toggleLabel = stringResource(
        if (isPlaying) R.string.cd_pause_animation else R.string.cd_play_animation
    )
    Surface(
        onClick = onToggle,
        modifier = modifier.size(38.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = toggleLabel,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Blends raster exercise diagrams with the surrounding UI by extracting the dominant color
 * from the decoded bitmap via the Palette API and animating the container background.
 */
@Composable
private fun DynamicColorImageBox(
    imageModel: Any,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fixedAspectRatio: Float? = null
) {
    val context = LocalContext.current
    var dominantColor by remember(imageModel) { mutableStateOf(Color.White) }
    var imageAspectRatio by remember(imageModel) { mutableStateOf(DEFAULT_HERO_ASPECT_RATIO) }

    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(context)
            .data(imageModel)
            // Disable hardware bitmaps so Palette can sample pixels on the CPU.
            .allowHardware(false)
            .crossfade(true)
            .build()
    )

    LaunchedEffect(painter.state) {
        val success = painter.state as? AsyncImagePainter.State.Success ?: return@LaunchedEffect
        val bitmap = (success.result.drawable as? BitmapDrawable)?.bitmap ?: return@LaunchedEffect

        if (bitmap.height > 0 && fixedAspectRatio == null) {
            imageAspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        }

        val palette = Palette.from(bitmap).generate()
        val swatch = palette.dominantSwatch
            ?: palette.lightVibrantSwatch
            ?: palette.lightMutedSwatch
        swatch?.let { dominantColor = Color(it.rgb) }
    }

    val animatedBg by animateColorAsState(
        targetValue = dominantColor,
        animationSpec = tween(durationMillis = IMAGE_BG_ANIM_DURATION_MS),
        label = "imageBg"
    )

    Box(
        modifier = modifier
            .aspectRatio(fixedAspectRatio ?: imageAspectRatio)
            .background(animatedBg),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}
