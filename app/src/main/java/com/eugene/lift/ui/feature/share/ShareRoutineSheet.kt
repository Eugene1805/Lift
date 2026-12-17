package com.eugene.lift.ui.feature.share

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.eugene.lift.R
import com.eugene.lift.domain.model.WorkoutTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareRoutineSheet(
    template: WorkoutTemplate,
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

    val setsShort = stringResource(R.string.share_routine_sets_short)
    val data = remember(template, setsShort) { template.toShareRoutineData(setsShort) }
    val labels = rememberShareRoutineLabels()
    val typefaces = rememberShareCardTypefaces()
    val accentArgb = MaterialTheme.colorScheme.primary.toArgb()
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
            RoutineShareCardRenderer.renderBitmap(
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

    val chooserTitle = stringResource(R.string.share_routine_sheet_title)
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
                text = stringResource(R.string.share_routine_sheet_title),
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
                Text(text = stringResource(R.string.share_routine_action))
            }

            TextButton(
                onClick = {
                    val text = formatRoutineShareText(template, setsShort)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(intent, chooserTitle))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(R.string.share_routine_as_text))
            }
        }
    }
}

@Composable
private fun rememberShareRoutineLabels(): ShareRoutineLabels {
    val badgeText = stringResource(R.string.share_routine_badge)
    val exercisesLabel = stringResource(R.string.share_routine_exercises_label)
    val setsLabel = stringResource(R.string.share_routine_sets_label)
    val listHeaderLabel = stringResource(R.string.share_routine_list_label)
    val moreExercisesPattern = stringResource(R.string.share_card_more_exercises)
    val footerTagline = stringResource(R.string.share_card_footer)
    val locale = Locale.getDefault()

    return remember(
        badgeText,
        exercisesLabel,
        setsLabel,
        listHeaderLabel,
        moreExercisesPattern,
        footerTagline,
        locale
    ) {
        ShareRoutineLabels(
            badgeText = badgeText,
            exercisesLabel = exercisesLabel,
            setsLabel = setsLabel,
            listHeaderLabel = listHeaderLabel,
            moreExercisesPattern = moreExercisesPattern,
            footerTagline = footerTagline,
            locale = locale
        )
    }
}
