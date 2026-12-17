package com.eugene.lift.ui.feature.share

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.eugene.lift.R
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.ui.feature.history.formatDuration
import com.eugene.lift.ui.theme.bodyFontFamily
import com.eugene.lift.ui.theme.displayFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareWorkoutSheet(
    data: ShareWorkoutData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedFormat by rememberSaveable { mutableStateOf(ShareCardFormat.STORY_9_16) }
    var selectedTheme by rememberSaveable { mutableStateOf(ShareCardTheme.DARK) }
    var backgroundPhotoUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var backgroundPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSharing by remember { mutableStateOf(false) }

    val accentArgb = MaterialTheme.colorScheme.primary.toArgb()
    val labels = rememberShareCardLabels(data)
    val typefaces = rememberShareCardTypefaces()
    val activePhoto = if (selectedFormat == ShareCardFormat.TRANSPARENT_STICKER) null else backgroundPhoto

    LaunchedEffect(backgroundPhotoUriString) {
        val uri = backgroundPhotoUriString?.toUri()
        backgroundPhoto = if (uri == null) {
            null
        } else {
            withContext(Dispatchers.IO) { SharePhotoHelper.decodeDownsampledBitmap(context, uri) }
        }
    }

    LaunchedEffect(data, selectedFormat, selectedTheme, accentArgb, labels, typefaces, activePhoto) {
        val rendered = withContext(Dispatchers.Default) {
            WorkoutShareCardRenderer.renderBitmap(
                context = context,
                data = data,
                format = selectedFormat,
                cardTheme = selectedTheme,
                accentColorArgb = accentArgb,
                labels = labels,
                typefaces = typefaces,
                backgroundPhoto = activePhoto
            )
        }
        previewBitmap = rendered
    }

    val chooserTitle = stringResource(R.string.share_workout_chooser_title)
    val shareErrorMsg = stringResource(R.string.share_workout_error)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.share_workout_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            FormatSelectorRow(
                selectedFormat = selectedFormat,
                onSelect = { selectedFormat = it }
            )

            Spacer(modifier = Modifier.height(6.dp))

            ThemeSelectorRow(
                selectedTheme = selectedTheme,
                onSelect = { selectedTheme = it }
            )

            if (selectedFormat != ShareCardFormat.TRANSPARENT_STICKER) {
                Spacer(modifier = Modifier.height(6.dp))
                SharePhotoSelectorRow(
                    hasPhoto = backgroundPhotoUriString != null,
                    onPhotoSelected = { uri -> backgroundPhotoUriString = uri?.toString() }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            ShareCardPreviewBox(
                format = selectedFormat,
                bitmap = previewBitmap
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val currentBitmap = previewBitmap ?: return@Button
                    if (isSharing) return@Button
                    isSharing = true
                    scope.launch {
                        runCatching {
                            val intent = withContext(Dispatchers.IO) {
                                WorkoutShareCardRenderer.saveAndBuildShareIntent(
                                    context = context,
                                    bitmap = currentBitmap,
                                    chooserTitle = chooserTitle
                                )
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(context, shareErrorMsg, Toast.LENGTH_SHORT).show()
                        }
                        isSharing = false
                    }
                },
                enabled = previewBitmap != null && !isSharing,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isSharing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.share_workout_action))
            }
        }
    }
}

@Composable
internal fun FormatSelectorRow(
    selectedFormat: ShareCardFormat,
    onSelect: (ShareCardFormat) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedFormat == ShareCardFormat.STORY_9_16,
            onClick = { onSelect(ShareCardFormat.STORY_9_16) },
            label = { Text(stringResource(R.string.share_format_story)) },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = selectedFormat == ShareCardFormat.SQUARE_1_1,
            onClick = { onSelect(ShareCardFormat.SQUARE_1_1) },
            label = { Text(stringResource(R.string.share_format_square)) },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = selectedFormat == ShareCardFormat.TRANSPARENT_STICKER,
            onClick = { onSelect(ShareCardFormat.TRANSPARENT_STICKER) },
            label = { Text(stringResource(R.string.share_format_sticker)) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun ThemeSelectorRow(
    selectedTheme: ShareCardTheme,
    onSelect: (ShareCardTheme) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedTheme == ShareCardTheme.DARK,
            onClick = { onSelect(ShareCardTheme.DARK) },
            leadingIcon = {
                Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text(stringResource(R.string.share_theme_dark)) }
        )
        FilterChip(
            selected = selectedTheme == ShareCardTheme.LIGHT,
            onClick = { onSelect(ShareCardTheme.LIGHT) },
            leadingIcon = {
                Icon(Icons.Default.LightMode, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text(stringResource(R.string.share_theme_light)) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SharePhotoSelectorRow(
    hasPhoto: Boolean,
    onPhotoSelected: (Uri?) -> Unit
) {
    val context = LocalContext.current
    val cameraDeniedMsg = stringResource(R.string.share_camera_permission_denied)
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            onPhotoSelected(pendingCameraUri)
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = SharePhotoHelper.createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(context, cameraDeniedMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPhotoSelected(uri)
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FilterChip(
            selected = false,
            onClick = {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    val uri = SharePhotoHelper.createTempCameraUri(context)
                    pendingCameraUri = uri
                    takePictureLauncher.launch(uri)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            leadingIcon = {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text(stringResource(R.string.share_photo_camera)) }
        )

        FilterChip(
            selected = false,
            onClick = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            leadingIcon = {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text(stringResource(R.string.share_photo_gallery)) }
        )

        if (hasPhoto) {
            FilterChip(
                selected = true,
                onClick = { onPhotoSelected(null) },
                leadingIcon = {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text(stringResource(R.string.share_photo_remove)) }
            )
        }
    }
}

@Composable
internal fun ShareCardPreviewBox(
    format: ShareCardFormat,
    bitmap: Bitmap?
) {
    val ratio = format.widthPx.toFloat() / format.heightPx.toFloat()
    val isTransparent = format == ShareCardFormat.TRANSPARENT_STICKER

    Surface(
        modifier = Modifier
            .heightIn(max = 360.dp)
            .aspectRatio(ratio),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (isTransparent) {
                CheckerboardBackdrop(modifier = Modifier.fillMaxSize())
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.share_workout_preview_cd),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun CheckerboardBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val tileSize = 18.dp.toPx()
        val lightSquare = Color(0xFFDADDE2)
        val darkSquare = Color(0xFFBFC5CE)
        val cols = (size.width / tileSize).toInt() + 1
        val rows = (size.height / tileSize).toInt() + 1

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val color = if ((r + c) % 2 == 0) lightSquare else darkSquare
                drawRect(
                    color = color,
                    topLeft = Offset(c * tileSize, r * tileSize),
                    size = Size(tileSize, tileSize)
                )
            }
        }
    }
}

@Composable
private fun rememberShareCardLabels(data: ShareWorkoutData): ShareCardLabels {
    val durationLabel = stringResource(R.string.workout_summary_duration)
    val volumeLabel = stringResource(R.string.workout_summary_volume)
    val setsLabel = stringResource(R.string.workout_summary_sets)
    val exercisesLabel = stringResource(R.string.workout_summary_exercises)
    val prBadgeText = if (data.personalRecordCount > 0) {
        pluralStringResource(R.plurals.share_card_pr_badge, data.personalRecordCount, data.personalRecordCount)
    } else {
        ""
    }
    val topLiftsLabel = stringResource(R.string.share_card_top_lifts)
    val moreExercisesPattern = stringResource(R.string.share_card_more_exercises)
    val footerTagline = stringResource(R.string.share_card_footer)
    val unitLabel = stringResource(
        if (data.weightUnit == WeightUnit.LBS) R.string.unit_lbs else R.string.unit_kg
    )
    val formattedDuration = formatDuration(data.durationSeconds)
    val locale = Locale.getDefault()
    val formattedDate = remember(data.date, locale) {
        data.date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", locale))
    }

    return remember(
        durationLabel,
        volumeLabel,
        setsLabel,
        exercisesLabel,
        prBadgeText,
        topLiftsLabel,
        moreExercisesPattern,
        footerTagline,
        unitLabel,
        formattedDuration,
        formattedDate,
        locale
    ) {
        ShareCardLabels(
            durationLabel = durationLabel,
            volumeLabel = volumeLabel,
            setsLabel = setsLabel,
            exercisesLabel = exercisesLabel,
            prBadgeText = prBadgeText,
            topLiftsLabel = topLiftsLabel,
            moreExercisesPattern = moreExercisesPattern,
            footerTagline = footerTagline,
            unitLabel = unitLabel,
            formattedDuration = formattedDuration,
            formattedDate = formattedDate,
            locale = locale
        )
    }
}

@Composable
internal fun rememberShareCardTypefaces(): ShareCardTypefaces {
    val resolver = LocalFontFamilyResolver.current
    val displayBold by remember(resolver) {
        resolver.resolve(fontFamily = displayFontFamily, fontWeight = FontWeight.Bold)
    }
    val displaySemiBold by remember(resolver) {
        resolver.resolve(fontFamily = displayFontFamily, fontWeight = FontWeight.SemiBold)
    }
    val bodyRegular by remember(resolver) {
        resolver.resolve(fontFamily = bodyFontFamily, fontWeight = FontWeight.Normal)
    }
    val bodyBold by remember(resolver) {
        resolver.resolve(fontFamily = bodyFontFamily, fontWeight = FontWeight.Bold)
    }

    return remember(displayBold, displaySemiBold, bodyRegular, bodyBold) {
        val fallbackBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        ShareCardTypefaces(
            displayBold = displayBold as? Typeface ?: fallbackBold,
            displaySemiBold = displaySemiBold as? Typeface ?: fallbackBold,
            bodyRegular = bodyRegular as? Typeface ?: Typeface.SANS_SERIF,
            bodyBold = bodyBold as? Typeface ?: fallbackBold
        )
    }
}
