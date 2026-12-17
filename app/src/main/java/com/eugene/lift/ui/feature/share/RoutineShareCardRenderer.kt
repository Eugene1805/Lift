package com.eugene.lift.ui.feature.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.runtime.Immutable
import com.eugene.lift.domain.model.WorkoutTemplate
import java.util.Locale

@Immutable
data class ShareRoutineExerciseItem(
    val name: String,
    val planText: String
)

@Immutable
data class ShareRoutineData(
    val name: String,
    val notes: String,
    val totalExercises: Int,
    val totalPlannedSets: Int,
    val items: List<ShareRoutineExerciseItem>
)

@Immutable
data class ShareRoutineLabels(
    val badgeText: String,
    val exercisesLabel: String,
    val setsLabel: String,
    val listHeaderLabel: String,
    val moreExercisesPattern: String,
    val footerTagline: String,
    val locale: Locale = Locale.getDefault()
)

fun WorkoutTemplate.toShareRoutineData(setsLabel: String): ShareRoutineData {
    val items = exercises.map { te ->
        val cleanReps = te.targetReps.trim()
        val plan = if (cleanReps.isNotEmpty()) {
            "${te.targetSets} × $cleanReps"
        } else {
            "${te.targetSets} $setsLabel"
        }
        ShareRoutineExerciseItem(
            name = te.exercise.name,
            planText = plan
        )
    }
    return ShareRoutineData(
        name = name,
        notes = notes.trim(),
        totalExercises = exercises.size,
        totalPlannedSets = exercises.sumOf { it.targetSets },
        items = items
    )
}

fun formatRoutineShareText(
    template: WorkoutTemplate,
    setsLabel: String
): String {
    val data = template.toShareRoutineData(setsLabel)
    return buildString {
        appendLine(data.name)
        data.items.forEachIndexed { idx, item ->
            appendLine("${idx + 1}. ${item.name} — ${item.planText}")
        }
        if (data.notes.isNotBlank()) {
            appendLine()
            append(data.notes)
        }
    }.trim()
}

object RoutineShareCardRenderer {

    fun renderBitmap(
        context: Context,
        data: ShareRoutineData,
        format: ShareCardFormat,
        cardTheme: ShareCardTheme,
        accentColorArgb: Int,
        labels: ShareRoutineLabels,
        typefaces: ShareCardTypefaces = ShareCardTypefaces(),
        backgroundPhoto: Bitmap? = null
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(format.widthPx, format.heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val hasPhoto = backgroundPhoto != null && format != ShareCardFormat.TRANSPARENT_STICKER
        val palette = WorkoutShareCardRenderer.resolvePalette(format, cardTheme, accentColorArgb, hasPhoto)
        val logoBitmap = WorkoutShareCardRenderer.decodeAppLogoBitmap(context)

        try {
            when (format) {
                ShareCardFormat.STORY_9_16 -> drawStoryLayout(
                    canvas, data, labels, palette, typefaces, logoBitmap, backgroundPhoto
                )
                ShareCardFormat.SQUARE_1_1 -> drawSquareLayout(
                    canvas, data, labels, palette, typefaces, logoBitmap, backgroundPhoto
                )
                ShareCardFormat.TRANSPARENT_STICKER -> drawStickerLayout(
                    canvas, data, labels, palette, typefaces, logoBitmap
                )
            }
        } finally {
            logoBitmap?.recycle()
        }

        return bitmap
    }

    private fun drawStoryLayout(
        canvas: Canvas,
        data: ShareRoutineData,
        labels: ShareRoutineLabels,
        palette: SharePalette,
        typefaces: ShareCardTypefaces,
        logoBitmap: Bitmap?,
        backgroundPhoto: Bitmap?
    ) {
        if (backgroundPhoto != null) {
            SharePhotoHelper.drawCenterCropBackground(canvas, backgroundPhoto)
        } else {
            canvas.drawColor(palette.canvasBackground)
        }
        WorkoutShareCardRenderer.drawOuterFrame(canvas, padding = 56f, cornerRadius = 52f, palette = palette)

        WorkoutShareCardRenderer.drawTopBrandRow(
            canvas = canvas,
            dateText = labels.badgeText.uppercase(labels.locale),
            left = 104f,
            right = 976f,
            topY = 148f,
            palette = palette,
            typefaces = typefaces
        )

        var y = drawTitleAndNotes(
            canvas = canvas,
            title = data.name,
            notes = data.notes,
            left = 104f,
            topY = 264f,
            maxWidth = 872f,
            titleSize = 58f,
            palette = palette,
            typefaces = typefaces
        )

        y += 28f
        y = drawTwoStatRow(
            canvas = canvas,
            data = data,
            labels = labels,
            left = 104f,
            top = y,
            width = 872f,
            height = 144f,
            gap = 20f,
            palette = palette,
            typefaces = typefaces
        )

        drawExercisePlanList(
            canvas = canvas,
            items = data.items.take(8),
            totalExercises = data.totalExercises,
            header = labels.listHeaderLabel,
            morePattern = labels.moreExercisesPattern,
            left = 104f,
            top = y + 48f,
            width = 872f,
            rowHeight = 96f,
            rowGap = 14f,
            palette = palette,
            typefaces = typefaces,
            locale = labels.locale
        )

        WorkoutShareCardRenderer.drawFooter(
            canvas = canvas,
            tagline = labels.footerTagline,
            centerX = 540f,
            baselineY = 1816f,
            palette = palette,
            typefaces = typefaces,
            logoBitmap = logoBitmap
        )
    }

    private fun drawSquareLayout(
        canvas: Canvas,
        data: ShareRoutineData,
        labels: ShareRoutineLabels,
        palette: SharePalette,
        typefaces: ShareCardTypefaces,
        logoBitmap: Bitmap?,
        backgroundPhoto: Bitmap?
    ) {
        if (backgroundPhoto != null) {
            SharePhotoHelper.drawCenterCropBackground(canvas, backgroundPhoto)
        } else {
            canvas.drawColor(palette.canvasBackground)
        }
        WorkoutShareCardRenderer.drawOuterFrame(canvas, padding = 42f, cornerRadius = 42f, palette = palette)

        WorkoutShareCardRenderer.drawTopBrandRow(
            canvas = canvas,
            dateText = labels.badgeText.uppercase(labels.locale),
            left = 84f,
            right = 996f,
            topY = 108f,
            palette = palette,
            typefaces = typefaces
        )

        var y = drawTitleAndNotes(
            canvas = canvas,
            title = data.name,
            notes = "",
            left = 84f,
            topY = 198f,
            maxWidth = 912f,
            titleSize = 48f,
            palette = palette,
            typefaces = typefaces
        )

        y += 18f
        y = drawTwoStatRow(
            canvas = canvas,
            data = data,
            labels = labels,
            left = 84f,
            top = y,
            width = 912f,
            height = 104f,
            gap = 16f,
            palette = palette,
            typefaces = typefaces
        )

        val maxRows = if (data.totalExercises > 5) 4 else 5
        drawExercisePlanList(
            canvas = canvas,
            items = data.items.take(maxRows),
            totalExercises = data.totalExercises,
            header = labels.listHeaderLabel,
            morePattern = labels.moreExercisesPattern,
            left = 84f,
            top = y + 36f,
            width = 912f,
            rowHeight = 76f,
            rowGap = 10f,
            palette = palette,
            typefaces = typefaces,
            locale = labels.locale
        )

        WorkoutShareCardRenderer.drawFooter(
            canvas = canvas,
            tagline = labels.footerTagline,
            centerX = 540f,
            baselineY = 1012f,
            palette = palette,
            typefaces = typefaces,
            logoBitmap = logoBitmap
        )
    }

    private fun drawStickerLayout(
        canvas: Canvas,
        data: ShareRoutineData,
        labels: ShareRoutineLabels,
        palette: SharePalette,
        typefaces: ShareCardTypefaces,
        logoBitmap: Bitmap?
    ) {
        canvas.drawColor(Color.TRANSPARENT)
        WorkoutShareCardRenderer.drawOuterFrame(canvas, padding = 72f, cornerRadius = 52f, palette = palette)

        var y = drawTitleAndNotes(
            canvas = canvas,
            title = data.name,
            notes = "",
            left = 114f,
            topY = 164f,
            maxWidth = 852f,
            titleSize = 46f,
            palette = palette,
            typefaces = typefaces
        )

        y += 18f
        y = drawTwoStatRow(
            canvas = canvas,
            data = data,
            labels = labels,
            left = 114f,
            top = y,
            width = 852f,
            height = 100f,
            gap = 14f,
            palette = palette,
            typefaces = typefaces
        )

        val maxRows = if (data.totalExercises > 4) 3 else 4
        drawExercisePlanList(
            canvas = canvas,
            items = data.items.take(maxRows),
            totalExercises = data.totalExercises,
            header = labels.listHeaderLabel,
            morePattern = labels.moreExercisesPattern,
            left = 114f,
            top = y + 34f,
            width = 852f,
            rowHeight = 72f,
            rowGap = 10f,
            palette = palette,
            typefaces = typefaces,
            locale = labels.locale
        )

        val stampPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 26f
            typeface = typefaces.displaySemiBold
            letterSpacing = 0.03f
            textAlign = Paint.Align.LEFT
        }
        WorkoutShareCardRenderer.drawCenteredLogoWithText(
            canvas = canvas,
            text = "Lift  ·  ${labels.badgeText}",
            textPaint = stampPaint,
            centerX = 540f,
            baselineY = 974f,
            logoSize = 30f,
            logoBitmap = logoBitmap,
            borderColor = palette.border
        )
    }

    private fun drawTitleAndNotes(
        canvas: Canvas,
        title: String,
        notes: String,
        left: Float,
        topY: Float,
        maxWidth: Float,
        titleSize: Float,
        palette: SharePalette,
        typefaces: ShareCardTypefaces
    ): Float {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = titleSize
            typeface = typefaces.displayBold
            textAlign = Paint.Align.LEFT
        }
        val ellipsizedTitle = TextUtils.ellipsize(title, titlePaint, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedTitle, left, topY, titlePaint)

        if (notes.isBlank()) return topY + 20f

        val notesPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 26f
            typeface = typefaces.bodyRegular
            textAlign = Paint.Align.LEFT
        }
        val ellipsizedNotes = TextUtils.ellipsize(notes, notesPaint, maxWidth, TextUtils.TruncateAt.END).toString()
        val notesY = topY + 42f
        canvas.drawText(ellipsizedNotes, left, notesY, notesPaint)
        return notesY + 18f
    }

    private fun drawTwoStatRow(
        canvas: Canvas,
        data: ShareRoutineData,
        labels: ShareRoutineLabels,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        gap: Float,
        palette: SharePalette,
        typefaces: ShareCardTypefaces
    ): Float {
        val tileW = (width - gap) / 2f
        WorkoutShareCardRenderer.drawStatTile(
            canvas = canvas,
            rect = RectF(left, top, left + tileW, top + height),
            value = data.totalExercises.toString(),
            label = labels.exercisesLabel,
            palette = palette,
            typefaces = typefaces
        )
        WorkoutShareCardRenderer.drawStatTile(
            canvas = canvas,
            rect = RectF(left + tileW + gap, top, left + width, top + height),
            value = data.totalPlannedSets.toString(),
            label = labels.setsLabel,
            palette = palette,
            typefaces = typefaces
        )
        return top + height
    }

    private fun drawExercisePlanList(
        canvas: Canvas,
        items: List<ShareRoutineExerciseItem>,
        totalExercises: Int,
        header: String,
        morePattern: String,
        left: Float,
        top: Float,
        width: Float,
        rowHeight: Float,
        rowGap: Float,
        palette: SharePalette,
        typefaces: ShareCardTypefaces,
        locale: Locale
    ) {
        if (items.isEmpty()) return

        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 22f
            typeface = typefaces.displaySemiBold
            letterSpacing = 0.08f
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(header.uppercase(locale), left, top, headerPaint)

        var y = top + 16f
        val fontSize = if (rowHeight < 80f) 24f else 28f

        items.forEachIndexed { idx, item ->
            val rect = RectF(left, y, left + width, y + rowHeight)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.tileSurface
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(rect, 18f, 18f, bgPaint)

            val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent
                textSize = fontSize - 2f
                typeface = typefaces.displayBold
                textAlign = Paint.Align.LEFT
            }
            val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.primaryText
                textSize = fontSize
                typeface = typefaces.bodyBold
                textAlign = Paint.Align.LEFT
            }
            val planPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.secondaryText
                textSize = fontSize - 1f
                typeface = typefaces.displaySemiBold
                textAlign = Paint.Align.RIGHT
            }

            val baseline = rect.centerY() + (fontSize * 0.34f)
            val indexLabel = "${idx + 1}."
            canvas.drawText(indexLabel, left + 22f, baseline, numPaint)

            val nameLeft = left + 68f
            val planWidth = planPaint.measureText(item.planText)
            val maxNameW = (rect.right - 22f - planWidth - 18f - nameLeft).coerceAtLeast(120f)
            val ellipsizedName = TextUtils.ellipsize(item.name, namePaint, maxNameW, TextUtils.TruncateAt.END).toString()

            canvas.drawText(ellipsizedName, nameLeft, baseline, namePaint)
            canvas.drawText(item.planText, rect.right - 22f, baseline, planPaint)

            y += rowHeight + rowGap
        }

        val remaining = totalExercises - items.size
        if (remaining > 0) {
            val morePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.secondaryText
                textSize = 22f
                typeface = typefaces.bodyRegular
                textAlign = Paint.Align.CENTER
            }
            val moreText = String.format(locale, morePattern, remaining)
            canvas.drawText(moreText, left + width / 2f, y + 20f, morePaint)
        }
    }
}
