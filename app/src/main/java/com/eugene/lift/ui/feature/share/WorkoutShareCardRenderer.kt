package com.eugene.lift.ui.feature.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import com.eugene.lift.R
import com.eugene.lift.domain.model.ShareLiftHighlight
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

internal data class SharePalette(
    val canvasBackground: Int,
    val cardSurface: Int,
    val tileSurface: Int,
    val badgeSurface: Int,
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
        labels: ShareCardLabels,
        typefaces: ShareCardTypefaces = ShareCardTypefaces(),
        backgroundPhoto: Bitmap? = null
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(format.widthPx, format.heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val hasPhoto = backgroundPhoto != null && format != ShareCardFormat.TRANSPARENT_STICKER
        val palette = resolvePalette(format, cardTheme, accentColorArgb, hasPhoto)

        val mascotRes = if (data.personalRecordCount > 0) {
            R.drawable.mascot_cat_celebrating
        } else {
            R.drawable.mascot_cat_happy
        }
        val mascotBitmap = BitmapFactory.decodeResource(context.resources, mascotRes)
        val logoBitmap = decodeAppLogoBitmap(context)

        try {
            when (format) {
                ShareCardFormat.STORY_9_16 -> drawStoryLayout(canvas, data, labels, palette, typefaces, mascotBitmap, logoBitmap, backgroundPhoto)
                ShareCardFormat.SQUARE_1_1 -> drawSquareLayout(canvas, data, labels, palette, typefaces, mascotBitmap, logoBitmap, backgroundPhoto)
                ShareCardFormat.TRANSPARENT_STICKER -> drawStickerLayout(canvas, data, labels, palette, typefaces, mascotBitmap, logoBitmap)
            }
        } finally {
            mascotBitmap?.recycle()
            logoBitmap?.recycle()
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

    internal fun resolvePalette(
        format: ShareCardFormat,
        theme: ShareCardTheme,
        accentArgb: Int,
        hasPhoto: Boolean = false
    ): SharePalette {
        val isTransparent = format == ShareCardFormat.TRANSPARENT_STICKER
        val effectiveAccent = resolveEffectiveAccent(accentArgb, theme)
        return if (theme == ShareCardTheme.DARK) {
            SharePalette(
                canvasBackground = if (isTransparent) Color.TRANSPARENT else Color.parseColor("#0F1114"),
                cardSurface = when {
                    isTransparent -> Color.argb(226, 22, 25, 30)
                    hasPhoto -> Color.argb(198, 18, 21, 26)
                    else -> Color.parseColor("#181B20")
                },
                tileSurface = when {
                    isTransparent -> Color.argb(215, 31, 35, 42)
                    hasPhoto -> Color.argb(188, 29, 33, 40)
                    else -> Color.parseColor("#21252C")
                },
                badgeSurface = Color.argb(255, 42, 47, 56),
                border = Color.argb(if (hasPhoto) 104 else 72, 255, 255, 255),
                primaryText = Color.parseColor("#F4F6F8"),
                secondaryText = Color.parseColor("#A3AAB6"),
                accent = effectiveAccent,
                medallionBg = Color.parseColor("#F5F6F8")
            )
        } else {
            SharePalette(
                canvasBackground = if (isTransparent) Color.TRANSPARENT else Color.parseColor("#F4F5F7"),
                cardSurface = when {
                    isTransparent -> Color.argb(232, 255, 255, 255)
                    hasPhoto -> Color.argb(212, 255, 255, 255)
                    else -> Color.parseColor("#FFFFFF")
                },
                tileSurface = when {
                    isTransparent -> Color.argb(220, 240, 242, 246)
                    hasPhoto -> Color.argb(198, 240, 242, 246)
                    else -> Color.parseColor("#F1F3F6")
                },
                badgeSurface = Color.argb(255, 226, 230, 237),
                border = Color.argb(if (hasPhoto) 72 else 46, 17, 19, 21),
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

    internal fun decodeAppLogoBitmap(context: Context): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round) ?: return null
        val sizePx = 96
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val logoCanvas = Canvas(bmp)
        val clipPath = Path().apply {
            addCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, Path.Direction.CW)
        }
        logoCanvas.clipPath(clipPath)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(logoCanvas)
        return bmp
    }

    private fun drawStoryLayout(
        canvas: Canvas,
        data: ShareWorkoutData,
        labels: ShareCardLabels,
        palette: SharePalette,
        typefaces: ShareCardTypefaces,
        mascotBitmap: Bitmap?,
        logoBitmap: Bitmap?,
        backgroundPhoto: Bitmap?
    ) {
        if (backgroundPhoto != null) {
            SharePhotoHelper.drawCenterCropBackground(canvas, backgroundPhoto)
        } else {
            canvas.drawColor(palette.canvasBackground)
        }
        drawOuterFrame(canvas, padding = 56f, cornerRadius = 52f, palette = palette)

        drawTopBrandRow(
            canvas = canvas,
            dateText = labels.formattedDate,
            left = 104f,
            right = 976f,
            topY = 148f,
            palette = palette,
            typefaces = typefaces
        )

        drawMascotMedallion(
            canvas = canvas,
            mascot = mascotBitmap,
            cx = 540f,
            cy = 390f,
            radius = 136f,
            palette = palette
        )

        var nextY = drawWorkoutHeadline(
            canvas = canvas,
            title = data.workoutName,
            hasPr = data.personalRecordCount > 0,
            prBadgeText = labels.prBadgeText,
            centerX = 540f,
            startY = 602f,
            maxWidth = 840f,
            palette = palette,
            typefaces = typefaces
        )

        nextY += 36f
        nextY = drawStatsGrid(
            canvas = canvas,
            data = data,
            labels = labels,
            left = 104f,
            top = nextY,
            width = 872f,
            rowHeight = 160f,
            gap = 20f,
            palette = palette,
            typefaces = typefaces
        )

        if (data.topHighlights.isNotEmpty()) {
            val rowHeight = when {
                data.topHighlights.size <= 3 -> 90f
                data.topHighlights.size <= 5 -> 74f
                else -> 64f
            }
            val rowGap = if (data.topHighlights.size >= 6) 11f else 13f
            drawHighlightsSection(
                canvas = canvas,
                highlights = data.topHighlights,
                totalCompletedExercises = data.completedExercises,
                sectionTitle = labels.topLiftsLabel,
                morePattern = labels.moreExercisesPattern,
                left = 104f,
                top = nextY + 46f,
                width = 872f,
                rowHeight = rowHeight,
                rowGap = rowGap,
                palette = palette,
                typefaces = typefaces,
                locale = labels.locale
            )
        }

        drawFooter(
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
        data: ShareWorkoutData,
        labels: ShareCardLabels,
        palette: SharePalette,
        typefaces: ShareCardTypefaces,
        mascotBitmap: Bitmap?,
        logoBitmap: Bitmap?,
        backgroundPhoto: Bitmap?
    ) {
        if (backgroundPhoto != null) {
            SharePhotoHelper.drawCenterCropBackground(canvas, backgroundPhoto)
        } else {
            canvas.drawColor(palette.canvasBackground)
        }
        drawOuterFrame(canvas, padding = 42f, cornerRadius = 42f, palette = palette)

        drawTopBrandRow(
            canvas = canvas,
            dateText = labels.formattedDate,
            left = 84f,
            right = 996f,
            topY = 108f,
            palette = palette,
            typefaces = typefaces
        )

        drawMascotMedallion(
            canvas = canvas,
            mascot = mascotBitmap,
            cx = 192f,
            cy = 248f,
            radius = 90f,
            palette = palette
        )

        drawSquareHeadlineBesideMascot(
            canvas = canvas,
            title = data.workoutName,
            hasPr = data.personalRecordCount > 0,
            prBadgeText = labels.prBadgeText,
            left = 314f,
            centerY = 246f,
            maxWidth = 682f,
            palette = palette,
            typefaces = typefaces
        )

        val afterGridY = drawStatsGrid(
            canvas = canvas,
            data = data,
            labels = labels,
            left = 84f,
            top = 374f,
            width = 912f,
            rowHeight = 108f,
            gap = 16f,
            palette = palette,
            typefaces = typefaces
        )

        if (data.topHighlights.isNotEmpty()) {
            val maxSquareRows = if (data.completedExercises > 4) 3 else 4
            drawHighlightsSection(
                canvas = canvas,
                highlights = data.topHighlights.take(maxSquareRows),
                totalCompletedExercises = data.completedExercises,
                sectionTitle = labels.topLiftsLabel,
                morePattern = labels.moreExercisesPattern,
                left = 84f,
                top = afterGridY + 38f,
                width = 912f,
                rowHeight = 58f,
                rowGap = 10f,
                palette = palette,
                typefaces = typefaces,
                locale = labels.locale
            )
        }

        drawFooter(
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
        data: ShareWorkoutData,
        labels: ShareCardLabels,
        palette: SharePalette,
        typefaces: ShareCardTypefaces,
        mascotBitmap: Bitmap?,
        logoBitmap: Bitmap?
    ) {
        canvas.drawColor(Color.TRANSPARENT)

        val cardTop = 158f
        val cardRect = RectF(72f, cardTop, 1008f, 1006f)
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
            cy = 158f,
            radius = 104f,
            palette = palette
        )

        val nextY = drawWorkoutHeadline(
            canvas = canvas,
            title = data.workoutName,
            hasPr = data.personalRecordCount > 0,
            prBadgeText = labels.prBadgeText,
            centerX = 540f,
            startY = 318f,
            maxWidth = 820f,
            palette = palette,
            typefaces = typefaces
        )

        val afterGridY = drawStatsGrid(
            canvas = canvas,
            data = data,
            labels = labels,
            left = 114f,
            top = nextY + 22f,
            width = 852f,
            rowHeight = 104f,
            gap = 14f,
            palette = palette,
            typefaces = typefaces
        )

        if (data.topHighlights.isNotEmpty()) {
            val maxStickerRows = if (data.completedExercises > 3) 2 else 3
            drawHighlightsSection(
                canvas = canvas,
                highlights = data.topHighlights.take(maxStickerRows),
                totalCompletedExercises = data.completedExercises,
                sectionTitle = labels.topLiftsLabel,
                morePattern = labels.moreExercisesPattern,
                left = 114f,
                top = afterGridY + 34f,
                width = 852f,
                rowHeight = 56f,
                rowGap = 10f,
                palette = palette,
                typefaces = typefaces,
                locale = labels.locale
            )
        }

        val stampPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 26f
            typeface = typefaces.displaySemiBold
            letterSpacing = 0.03f
            textAlign = Paint.Align.LEFT
        }
        drawCenteredLogoWithText(
            canvas = canvas,
            text = "Lift  ·  ${labels.formattedDate}",
            textPaint = stampPaint,
            centerX = 540f,
            baselineY = 974f,
            logoSize = 30f,
            logoBitmap = logoBitmap,
            borderColor = palette.border
        )
    }

    internal fun drawOuterFrame(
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

    internal fun drawTopBrandRow(
        canvas: Canvas,
        dateText: String,
        left: Float,
        right: Float,
        topY: Float,
        palette: SharePalette,
        typefaces: ShareCardTypefaces
    ) {
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = 40f
            typeface = typefaces.displayBold
            letterSpacing = 0.01f
            textAlign = Paint.Align.LEFT
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 27f
            typeface = typefaces.bodyRegular
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Lift", left, topY, brandPaint)
        canvas.drawText(dateText, right, topY, datePaint)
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
        palette: SharePalette,
        typefaces: ShareCardTypefaces
    ): Float {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = 54f
            typeface = typefaces.displayBold
            textAlign = Paint.Align.CENTER
        }
        val ellipsizedTitle = TextUtils.ellipsize(title, titlePaint, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedTitle, centerX, startY, titlePaint)

        var bottomY = startY + 20f
        if (hasPr) {
            val pillTop = startY + 30f
            bottomY = drawPrBadgePill(canvas, prBadgeText, centerX, pillTop, centered = true, palette = palette, typefaces = typefaces)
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
        palette: SharePalette,
        typefaces: ShareCardTypefaces
    ) {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = 44f
            typeface = typefaces.displayBold
            textAlign = Paint.Align.LEFT
        }
        val ellipsized = TextUtils.ellipsize(title, titlePaint, maxWidth, TextUtils.TruncateAt.END).toString()
        val baselineY = if (hasPr) centerY - 12f else centerY + 14f
        canvas.drawText(ellipsized, left, baselineY, titlePaint)

        if (hasPr) {
            drawPrBadgePill(canvas, prBadgeText, left, baselineY + 20f, centered = false, palette = palette, typefaces = typefaces)
        }
    }

    private fun drawPrBadgePill(
        canvas: Canvas,
        text: String,
        anchorX: Float,
        topY: Float,
        centered: Boolean,
        palette: SharePalette,
        typefaces: ShareCardTypefaces
    ): Float {
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            textSize = 25f
            typeface = typefaces.displayBold
        }
        val textWidth = badgePaint.measureText(text)
        val pillWidth = textWidth + 52f
        val pillHeight = 48f
        val left = if (centered) anchorX - pillWidth / 2f else anchorX
        val rect = RectF(left, topY, left + pillWidth, topY + pillHeight)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            alpha = 46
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
        palette: SharePalette,
        typefaces: ShareCardTypefaces
    ): Float {
        val cellWidth = (width - gap) / 2f
        val volumeText = "${formatVolumeNumber(data.totalVolume, labels.locale)} ${labels.unitLabel}"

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
            drawStatTile(canvas, RectF(x, y, x + cellWidth, y + rowHeight), value, label, palette, typefaces)
        }

        return top + 2 * rowHeight + gap
    }

    private fun formatVolumeNumber(value: Double, locale: Locale): String {
        if (value <= 0.0) return "0"
        val rounded = (value * 2.0).roundToLong() / 2.0
        val nf = NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = if (rounded % 1.0 == 0.0) 0 else 1
            minimumFractionDigits = 0
        }
        return nf.format(rounded)
    }

    internal fun drawStatTile(
        canvas: Canvas,
        rect: RectF,
        value: String,
        label: String,
        palette: SharePalette,
        typefaces: ShareCardTypefaces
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
        canvas.drawRoundRect(rect, 24f, 24f, bgPaint)
        canvas.drawRoundRect(rect, 24f, 24f, borderPaint)

        val large = rect.height() >= 140f
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = if (large) 46f else 34f
            typeface = typefaces.displayBold
            textAlign = Paint.Align.LEFT
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = if (large) 25f else 21f
            typeface = typefaces.bodyRegular
            textAlign = Paint.Align.LEFT
        }
        val textLeft = rect.left + 26f
        val ellipsizedValue = TextUtils.ellipsize(value, valuePaint, rect.width() - 52f, TextUtils.TruncateAt.END).toString()
        val valY = rect.centerY() - 2f
        val lblY = valY + if (large) 36f else 28f
        canvas.drawText(ellipsizedValue, textLeft, valY, valuePaint)
        canvas.drawText(label.uppercase(), textLeft, lblY, labelPaint)
    }

    private fun drawHighlightsSection(
        canvas: Canvas,
        highlights: List<ShareLiftHighlight>,
        totalCompletedExercises: Int,
        sectionTitle: String,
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
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 22f
            typeface = typefaces.displaySemiBold
            letterSpacing = 0.08f
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(sectionTitle.uppercase(locale), left, top, headerPaint)

        var y = top + 16f
        val compact = rowHeight < 70f
        val fontSize = if (compact) 24f else 27f

        highlights.forEach { item ->
            val rect = RectF(left, y, left + width, y + rowHeight)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.tileSurface
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(rect, 18f, 18f, bgPaint)

            var nameStartX = left + 20f
            if (item.completedSets > 0) {
                val badgeWidth = if (compact) 52f else 58f
                val badgeHeight = rowHeight * 0.58f
                val badgeTop = rect.centerY() - badgeHeight / 2f
                val badgeRect = RectF(nameStartX, badgeTop, nameStartX + badgeWidth, badgeTop + badgeHeight)
                val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.badgeSurface
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(badgeRect, badgeHeight / 2f, badgeHeight / 2f, badgeBg)

                val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.primaryText
                    textSize = if (compact) 21f else 23f
                    typeface = typefaces.displayBold
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("${item.completedSets}×", badgeRect.centerX(), rect.centerY() + (fontSize * 0.30f), badgeTextPaint)
                nameStartX = badgeRect.right + 14f
            }

            val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.primaryText
                textSize = fontSize
                typeface = typefaces.bodyBold
                textAlign = Paint.Align.LEFT
            }
            val bestPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (item.isPr) palette.accent else palette.secondaryText
                textSize = fontSize
                typeface = typefaces.displaySemiBold
                textAlign = Paint.Align.RIGHT
            }
            val rightLabel = if (item.isPr) "PR · ${item.bestSetDisplay}" else item.bestSetDisplay
            val rightWidth = bestPaint.measureText(rightLabel)
            val maxNameWidth = (rect.right - 22f - rightWidth - 20f - nameStartX).coerceAtLeast(140f)
            val ellipsizedName = TextUtils.ellipsize(item.exerciseName, namePaint, maxNameWidth, TextUtils.TruncateAt.END).toString()

            val textBaseline = rect.centerY() + (fontSize * 0.34f)
            canvas.drawText(ellipsizedName, nameStartX, textBaseline, namePaint)
            canvas.drawText(rightLabel, rect.right - 22f, textBaseline, bestPaint)

            y += rowHeight + rowGap
        }

        val remaining = totalCompletedExercises - highlights.size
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

    internal fun drawFooter(
        canvas: Canvas,
        tagline: String,
        centerX: Float,
        baselineY: Float,
        palette: SharePalette,
        typefaces: ShareCardTypefaces,
        logoBitmap: Bitmap?
    ) {
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 25f
            typeface = typefaces.bodyRegular
            letterSpacing = 0.04f
            textAlign = Paint.Align.LEFT
        }
        drawCenteredLogoWithText(
            canvas = canvas,
            text = tagline,
            textPaint = footerPaint,
            centerX = centerX,
            baselineY = baselineY,
            logoSize = 34f,
            logoBitmap = logoBitmap,
            borderColor = palette.border
        )
    }

    internal fun drawCenteredLogoWithText(
        canvas: Canvas,
        text: String,
        textPaint: TextPaint,
        centerX: Float,
        baselineY: Float,
        logoSize: Float,
        logoBitmap: Bitmap?,
        borderColor: Int
    ) {
        val textWidth = textPaint.measureText(text)
        val gap = if (logoBitmap != null) 12f else 0f
        val totalWidth = (if (logoBitmap != null) logoSize else 0f) + gap + textWidth
        var cursorX = centerX - totalWidth / 2f

        if (logoBitmap != null) {
            val topY = baselineY - logoSize * 0.78f
            val destRect = RectF(cursorX, topY, cursorX + logoSize, topY + logoSize)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(logoBitmap, Rect(0, 0, logoBitmap.width, logoBitmap.height), destRect, bmpPaint)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderColor
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            canvas.drawCircle(destRect.centerX(), destRect.centerY(), logoSize / 2f, ringPaint)
            cursorX += logoSize + gap
        }

        canvas.drawText(text, cursorX, baselineY, textPaint)
    }
}
