package com.example.manager

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import com.example.data.WallpaperPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object WallpaperHelper {

    private const val CUSTOM_WALLPAPER_FILENAME = "best_ios_custom_wallpaper.jpg"

    suspend fun saveCroppedGalleryWallpaper(
        context: Context,
        sourceUri: Uri,
        zoom: Float,
        panXFraction: Float,
        panYFraction: Float
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth.coerceAtLeast(1)
            val srcH = boundsOpts.outHeight.coerceAtLeast(1)

            var sampleSize = 1
            val maxDim = 2160
            while (srcW / sampleSize > maxDim || srcH / sampleSize > maxDim) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return@withContext null

            val targetW = 1080
            val targetH = 2400
            val result = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)

            val baseScale = maxOf(
                targetW.toFloat() / decoded.width.toFloat(),
                targetH.toFloat() / decoded.height.toFloat()
            )
            val totalScale = baseScale * zoom.coerceIn(1f, 3f)
            val scaledW = decoded.width * totalScale
            val scaledH = decoded.height * totalScale

            val maxPanX = ((scaledW - targetW) / 2f).coerceAtLeast(0f)
            val maxPanY = ((scaledH - targetH) / 2f).coerceAtLeast(0f)

            val centerX = targetW / 2f + panXFraction.coerceIn(-1f, 1f) * maxPanX
            val centerY = targetH / 2f + panYFraction.coerceIn(-1f, 1f) * maxPanY

            val destRect = Rect(
                (centerX - scaledW / 2f).toInt(),
                (centerY - scaledH / 2f).toInt(),
                (centerX + scaledW / 2f).toInt(),
                (centerY + scaledH / 2f).toInt()
            )
            canvas.drawBitmap(decoded, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
            decoded.recycle()

            val outFile = File(context.filesDir, CUSTOM_WALLPAPER_FILENAME)
            FileOutputStream(outFile).use { fos ->
                result.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            result.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun applySystemWallpaperFromPreset(
        context: Context,
        preset: WallpaperPreset
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            when (preset) {
                is WallpaperPreset.DrawableWallpaper -> {
                    val bmp = BitmapFactory.decodeResource(context.resources, preset.drawableRes)
                        ?: return@withContext false
                    wm.setBitmap(bmp)
                    bmp.recycle()
                }
                is WallpaperPreset.GradientWallpaper -> {
                    val bmp = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    val paint = Paint().apply {
                        shader = LinearGradient(
                            0f,
                            0f,
                            1080f,
                            2400f,
                            preset.colors.map { it.toArgb() }.toIntArray(),
                            null,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, 1080f, 2400f, paint)
                    wm.setBitmap(bmp)
                    bmp.recycle()
                }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun applySystemWallpaperFromFile(
        context: Context,
        filePath: String
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (!file.exists()) return@withContext false
            val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext false
            WallpaperManager.getInstance(context).setBitmap(bmp)
            bmp.recycle()
            true
        }.getOrDefault(false)
    }
}
