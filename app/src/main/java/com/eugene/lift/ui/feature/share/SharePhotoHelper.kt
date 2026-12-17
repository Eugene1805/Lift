package com.eugene.lift.ui.feature.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.max

/**
 * Shared helpers for loading camera/gallery photos safely and painting center-cropped
 * Strava-style photo backgrounds behind share cards.
 */
object SharePhotoHelper {

    private const val CAMERA_CACHE_SUBDIR = "camera"

    fun createTempCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, CAMERA_CACHE_SUBDIR).apply { mkdirs() }
        pruneOldCameraFiles(dir)
        val file = File(dir, "share_bg_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun decodeDownsampledBitmap(
        context: Context,
        uri: Uri,
        maxDimPx: Int = 1920
    ): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            while (
                boundsOpts.outWidth / sampleSize > maxDimPx ||
                boundsOpts.outHeight / sampleSize > maxDimPx
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()
    }

    fun drawCenterCropBackground(
        canvas: Canvas,
        photo: Bitmap,
        scrimAlpha: Int = 128
    ) {
        val targetW = canvas.width.toFloat()
        val targetH = canvas.height.toFloat()
        val srcW = photo.width.toFloat()
        val srcH = photo.height.toFloat()
        if (srcW <= 0f || srcH <= 0f) return

        val scale = max(targetW / srcW, targetH / srcH)
        val dx = (targetW - srcW * scale) / 2f
        val dy = (targetH - srcH * scale) / 2f

        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(photo, matrix, paint)

        val scrimPaint = Paint().apply {
            color = Color.argb(scrimAlpha.coerceIn(0, 255), 10, 12, 16)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, targetW, targetH, scrimPaint)
    }

    private fun pruneOldCameraFiles(dir: File) {
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
        files.drop(4).forEach { it.delete() }
    }
}
