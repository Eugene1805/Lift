package com.eugene.lift.ui.feature.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import com.eugene.lift.R
import com.eugene.lift.domain.model.ShareLiftHighlight
import com.eugene.lift.ui.util.WeightFormatters
import java.io.File
import java.io.FileOutputStream

private data class SharePalette(
    val canvasBackground: Int,
    val cardSurface: Int,
    val tileSurface: Int,
    val border: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accent: Int,
    val medallionBg: Int
)

object WorkoutShareCardRenderer {

    private const val SHARE_CACHE_SUBDIR = "share"
    private const val MAX_CACHED_SHARE_FILES = 5

    fun renderBitmap(
        context: Context,
        data: ShareWorkoutData,
        format: ShareCardFormat,
        cardTheme: ShareCardTheme,
        accentColorArgb: Int,
        labels: ShareCardLabels
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(format.widthPx, format.heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = resolvePalette(format, cardTheme, accentColorArgb)

        val mascotRes = if (data.personalRecordCount > 0) {
            R.drawable.mascot_cat_celebrating
        } else {
            R.drawable.mascot_cat_happy
        }
        val mascotBitmap = BitmapFactory.decodeResource(context.resources, mascotRes)

        try {
            when (format) {
                ShareCardFormat.STORY_9_16 -> drawStoryLayout(canvas, data, labels, palette, mascotBitmap)
                ShareCardFormat.SQUARE_1_1 -> drawSquareLayout(canvas, data, labels, palette, mascotBitmap)
                ShareCardFormat.TRANSPARENT_STICKER -> drawStickerLayout(canvas, data, labels, palette, mascotBitmap)
            }
        } finally {
            mascotBitmap?.recycle()
        }

        return bitmap
    }

    fun saveAndBuildShareIntent(
        context: Context,
        bitmap: Bitmap,
        chooserTitle: String
    ): Intent {
        val shareDir = File(context.cacheDir, SHARE_CACHE_SUBDIR).apply { mkdirs() }
        pruneOldShareFiles(shareDir)

        val file = File(shareDir, "lift_workout_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun pruneOldShareFiles(shareDir: File) {
        val files = shareDir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
        files.drop(MAX_CACHED_SHARE_FILES).forEach { it.delete() }
    }

    private fun resolvePalette(
        format: ShareCardFormat,
        theme: ShareCardTheme,
        accentArgb: Int
    ): SharePalette {
        val isTransparent = format == ShareCardFormat.TRANSPARENT_STICKER
        val effectiveAccent = resolveEffectiveAccent(accentArgb, theme)
        return if (theme == ShareCardTheme.DARK) {
            SharePalette(
                canvasBackground = if (isTransparent) Color.TRANSPARENT else Color.parseColor("#0F1114"),
                cardSurface = if (isTransparent) Color.argb(226, 22, 25, 30) else Color.parseColor("#181B20"),
                tileSurface = if (isTransparent) Color.argb(215, 31, 35, 42) else Color.parseColor("#21252C"),
                border = Color.argb(80, 255, 255, 255),
                primaryText = Color.parseColor("#F4F6F8"),
                secondaryText = Color.parseColor("#A3AAB6"),
                accent = effectiveAccent,
                medallionBg = Color.parseColor("#F5F6F8")
            )
        } else {
            SharePalette(
                canvasBackground = if (isTransparent) Color.TRANSPARENT else Color.parseColor("#F4F5F7"),
                cardSurface = if (isTransparent) Color.argb(232, 255, 255, 255) else Color.parseColor("#FFFFFF"),
                tileSurface = if (isTransparent) Color.argb(220, 240, 242, 246) else Color.parseColor("#F1F3F6"),
                border = Color.argb(46, 17, 19, 21),
                primaryText = Color.parseColor("#121417"),
                secondaryText = Color.parseColor("#5B6370"),
                accent = effectiveAccent,
                medallionBg = Color.parseColor("#F5F6F8")
            )
        }
    }

    private fun resolveEffectiveAccent(accentArgb: Int, theme: ShareCardTheme): Int {
        val luminance = ColorUtils.calculateLuminance(accentArgb)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accentArgb, hsl)
        val isMonochrome = hsl[1] < 0.15f

        return when (theme) {
            ShareCardTheme.DARK -> when {
                luminance >= 0.42 -> accentArgb
                isMonochrome -> Color.parseColor("#F5C451")
                else -> ColorUtils.blendARGB(accentArgb, Color.WHITE, 0.55f)
            }
            ShareCardTheme.LIGHT -> when {
                luminance <= 0.45 -> accentArgb
                isMonochrome -> Color.parseColor("#121417")
                else -> ColorUtils.blendARGB(accentArgb, Color.BLACK, 0.40f)
            }
        }
    }

    private fun drawStoryLayout(
        canvas: Canvas,
        data: ShareWorkoutData,
        labels: ShareCardLabels,
        palette: SharePalette,
        mascotBitmap: Bitmap?
    ) {
        canvas.drawColor(palette.canvasBackground)
        drawOuterFrame(canvas, padding = 56f, cornerRadius = 52f, palette = palette)

        drawTopBrandRow(canvas, labels.formattedDate, left = 104f, right = 976f, topY = 148f, palette = palette)

        drawMascotMedallion(
            canvas = canvas,
            mascot = mascotBitmap,
            cx = 540f,
            cy = 430f,
            radius = 152f,
            palette = palette
        )

        var nextY = drawWorkoutHeadline(
            canvas = canvas,
            title = data.workoutName,
            hasPr = data.personalRecordCount > 0,
            prBadgeText = labels.prBadgeText,
            centerX = 540f,
            startY = 665f,
            maxWidth = 840f,
            palette = palette
        )

        nextY += 48f
        nextY = drawStatsGrid(
            canvas = canvas,
            data = data,
            labels = labels,
            left = 104f,
            top = nextY,
            width = 872f,
            rowHeight = 176f,
            gap = 24f,
            palette = palette
        )

        if (data.topHighlights.isNotEmpty()) {
            drawHighlightsSection(
                canvas = canvas,
                highlights = data.topHighlights,
                sectionTitle = labels.topLiftsLabel,
                left = 104f,
                top = nextY + 48f,
                width = 872f,
                rowHeight = 98f,
                palette = palette
            )
        }

        drawFooter(canvas, labels.footerTagline, centerX = 540f, baselineY = 1810f, palette = palette)
    }

    private fun drawSquareLayout(
        canvas: Canvas,
        data: ShareWorkoutData,
        labels: ShareCardLabels,
        palette: SharePalette,
        mascotBitmap: Bitmap?
    ) {
        canvas.drawColor(palette.canvasBackground)
        drawOuterFrame(canvas, padding = 42f, cornerRadius = 42f, palette = palette)

        drawTopBrandRow(canvas, labels.formattedDate, left = 84f, right = 996f, topY = 112f, palette = palette)

        drawMascotMedallion(
            canvas = canvas,
            mascot = mascotBitmap,
            cx = 212f,
            cy = 278f,
            radius = 106f,
            palette = palette
        )

        drawSquareHeadlineBesideMascot(
            canvas = canvas,
            title = data.workoutName,
            hasPr = data.personalRecordCount > 0,
            prBadgeText = labels.prBadgeText,
            left = 354f,
            centerY = 276f,
            maxWidth = 640f,
            palette = palette
        )

        val afterGridY = drawStatsGrid(
            canvas = canvas,
            data = data,
            labels = labels,
            left = 84f,
            top = 426f,
            width = 912f,
            rowHeight = 128f,
            gap = 20f,
            palette = palette
        )

        if (data.topHighlights.isNotEmpty()) {
            drawHighlightsSection(
                canvas = canvas,
                highlights = data.topHighlights.take(2),
                sectionTitle = labels.topLiftsLabel,
                left = 84f,
                top = afterGridY + 26f,
                width = 912f,
                rowHeight = 76f,
                palette = palette
            )
        }

        drawFooter(canvas, labels.footerTagline, centerX = 540f, baselineY = 1006f, palette = palette)
    }

    private fun drawStickerLayout(
        canvas: Canvas,
        data: ShareWorkoutData,
        labels: ShareCardLabels,
        palette: SharePalette,
        mascotBitmap: Bitmap?
    ) {
        canvas.drawColor(Color.TRANSPARENT)

        // Top floating mascot overlapping top-center of translucent sticker card
        val cardTop = 185f
        val cardRect = RectF(72f, cardTop, 1008f, 996f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardSurface
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.border
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, fillPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, strokePaint)

        drawMascotMedallion(
            canvas = canvas,
            mascot = mascotBitmap,
            cx = 540f,
            cy = 185f,
            radius = 122f,
            palette = palette
        )

        val nextY = drawWorkoutHeadline(
            canvas = canvas,
            title = data.workoutName,
            hasPr = data.personalRecordCount > 0,
            prBadgeText = labels.prBadgeText,
            centerX = 540f,
            startY = 368f,
            maxWidth = 820f,
            palette = palette
        )

        val afterGridY = drawStatsGrid(
            canvas = canvas,
            data = data,
            labels = labels,
            left = 114f,
            top = nextY + 26f,
            width = 852f,
            rowHeight = 124f,
            gap = 18f,
            palette = palette
        )

        if (data.topHighlights.isNotEmpty()) {
            drawHighlightsSection(
                canvas = canvas,
                highlights = data.topHighlights.take(2),
                sectionTitle = labels.topLiftsLabel,
                left = 114f,
                top = afterGridY + 22f,
                width = 852f,
                rowHeight = 70f,
                palette = palette
            )
        }

        // Minimal LIFT brand + date stamp inside bottom strip
        val stampPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("LIFT  •  ${labels.formattedDate.uppercase()}", 540f, 962f, stampPaint)
    }

    private fun drawOuterFrame(
        canvas: Canvas,
        padding: Float,
        cornerRadius: Float,
        palette: SharePalette
    ) {
        val rect = RectF(padding, padding, canvas.width - padding, canvas.height - padding)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardSurface
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.border
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
    }

    private fun drawTopBrandRow(
        canvas: Canvas,
        dateText: String,
        left: Float,
        right: Float,
        topY: Float,
        palette: SharePalette
    ) {
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.22f
            textAlign = Paint.Align.LEFT
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("LIFT", left, topY, brandPaint)
        canvas.drawText(dateText, right, topY, datePaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            style = Paint.Style.FILL
        }
        val brandWidth = brandPaint.measureText("LIFT")
        canvas.drawCircle(left + brandWidth + 16f, topY - 12f, 7f, dotPaint)
    }

    private fun drawMascotMedallion(
        canvas: Canvas,
        mascot: Bitmap?,
        cx: Float,
        cy: Float,
        radius: Float,
        palette: SharePalette
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.medallionBg
            style = Paint.Style.FILL
        }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawCircle(cx, cy, radius, fillPaint)
        canvas.drawCircle(cx, cy, radius, ringPaint)

        if (mascot != null) {
            val inset = radius * 0.78f
            val destRect = RectF(cx - inset, cy - inset, cx + inset, cy + inset)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(mascot, Rect(0, 0, mascot.width, mascot.height), destRect, bmpPaint)
        }
    }

    private fun drawWorkoutHeadline(
        canvas: Canvas,
        title: String,
        hasPr: Boolean,
        prBadgeText: String,
        centerX: Float,
        startY: Float,
        maxWidth: Float,
        palette: SharePalette
    ): Float {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = 58f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val ellipsizedTitle = TextUtils.ellipsize(title, titlePaint, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedTitle, centerX, startY, titlePaint)

        var bottomY = startY + 22f
        if (hasPr) {
            val pillTop = startY + 34f
            bottomY = drawPrBadgePill(canvas, prBadgeText, centerX, pillTop, centered = true, palette = palette)
        }
        return bottomY
    }

    private fun drawSquareHeadlineBesideMascot(
        canvas: Canvas,
        title: String,
        hasPr: Boolean,
        prBadgeText: String,
        left: Float,
        centerY: Float,
        maxWidth: Float,
        palette: SharePalette
    ) {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val ellipsized = TextUtils.ellipsize(title, titlePaint, maxWidth, TextUtils.TruncateAt.END).toString()
        val baselineY = if (hasPr) centerY - 12f else centerY + 16f
        canvas.drawText(ellipsized, left, baselineY, titlePaint)

        if (hasPr) {
            drawPrBadgePill(canvas, prBadgeText, left, baselineY + 22f, centered = false, palette = palette)
        }
    }

    private fun drawPrBadgePill(
        canvas: Canvas,
        text: String,
        anchorX: Float,
        topY: Float,
        centered: Boolean,
        palette: SharePalette
    ): Float {
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textWidth = badgePaint.measureText(text)
        val pillWidth = textWidth + 56f
        val pillHeight = 52f
        val left = if (centered) anchorX - pillWidth / 2f else anchorX
        val rect = RectF(left, topY, left + pillWidth, topY + pillHeight)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            alpha = 48
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            alpha = 180
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(rect, pillHeight / 2f, pillHeight / 2f, bgPaint)
        canvas.drawRoundRect(rect, pillHeight / 2f, pillHeight / 2f, borderPaint)

        badgePaint.textAlign = Paint.Align.CENTER
        canvas.drawText(text, rect.centerX(), rect.centerY() + 9f, badgePaint)
        return rect.bottom
    }

    private fun drawStatsGrid(
        canvas: Canvas,
        data: ShareWorkoutData,
        labels: ShareCardLabels,
        left: Float,
        top: Float,
        width: Float,
        rowHeight: Float,
        gap: Float,
        palette: SharePalette
    ): Float {
        val cellWidth = (width - gap) / 2f
        val volumeText = "${WeightFormatters.formatWeight(data.totalVolume, data.weightUnit)} ${labels.unitLabel}"

        val entries = listOf(
            labels.formattedDuration to labels.durationLabel,
            volumeText to labels.volumeLabel,
            data.completedSets.toString() to labels.setsLabel,
            data.completedExercises.toString() to labels.exercisesLabel
        )

        entries.forEachIndexed { index, (value, label) ->
            val col = index % 2
            val row = index / 2
            val x = left + col * (cellWidth + gap)
            val y = top + row * (rowHeight + gap)
            drawStatTile(canvas, RectF(x, y, x + cellWidth, y + rowHeight), value, label, palette)
        }

        return top + 2 * rowHeight + gap
    }

    private fun drawStatTile(
        canvas: Canvas,
        rect: RectF,
        value: String,
        label: String,
        palette: SharePalette
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.tileSurface
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.border
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(rect, 26f, 26f, bgPaint)
        canvas.drawRoundRect(rect, 26f, 26f, borderPaint)

        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = if (rect.height() >= 150f) 48f else 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = if (rect.height() >= 150f) 26f else 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        val textLeft = rect.left + 28f
        val ellipsizedValue = TextUtils.ellipsize(value, valuePaint, rect.width() - 56f, TextUtils.TruncateAt.END).toString()
        val valY = rect.centerY() - 2f
        val lblY = valY + if (rect.height() >= 150f) 38f else 30f
        canvas.drawText(ellipsizedValue, textLeft, valY, valuePaint)
        canvas.drawText(label.uppercase(), textLeft, lblY, labelPaint)
    }

    private fun drawHighlightsSection(
        canvas: Canvas,
        highlights: List<ShareLiftHighlight>,
        sectionTitle: String,
        left: Float,
        top: Float,
        width: Float,
        rowHeight: Float,
        palette: SharePalette
    ) {
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.10f
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(sectionTitle.uppercase(), left, top, headerPaint)

        var y = top + 20f
        highlights.forEach { item ->
            val rect = RectF(left, y, left + width, y + rowHeight)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.tileSurface
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(rect, 20f, 20f, bgPaint)

            val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.primaryText
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
            }
            val bestPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (item.isPr) palette.accent else palette.secondaryText
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val rightLabel = if (item.isPr) "PR • ${item.bestSetDisplay}" else item.bestSetDisplay
            val rightWidth = bestPaint.measureText(rightLabel)
            val maxNameWidth = (width - rightWidth - 72f).coerceAtLeast(160f)
            val ellipsizedName = TextUtils.ellipsize(item.exerciseName, namePaint, maxNameWidth, TextUtils.TruncateAt.END).toString()

            val textBaseline = rect.centerY() + 10f
            canvas.drawText(ellipsizedName, left + 26f, textBaseline, namePaint)
            canvas.drawText(rightLabel, rect.right - 26f, textBaseline, bestPaint)

            y += rowHeight + 14f
        }
    }

    private fun drawFooter(
        canvas: Canvas,
        tagline: String,
        centerX: Float,
        baselineY: Float,
        palette: SharePalette
    ) {
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(tagline, centerX, baselineY, footerPaint)
    }
}
