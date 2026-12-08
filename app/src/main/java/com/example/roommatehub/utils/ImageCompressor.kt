package com.example.roommatehub.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Converts new listing photos to lossy WebP. The source is never modified.
 * Run off the main thread; the repository processes one photo at a time.
 */
internal object ImageCompressor {
    const val OUTPUT_MIME_TYPE = "image/webp"
    const val MAX_DIMENSION = 1920
    const val TARGET_BYTES = 500_000
    private const val INITIAL_QUALITY = 85
    private const val MIN_QUALITY = 70
    private const val QUALITY_STEP = 5
    private const val MIN_LONG_SIDE = 320

    @Suppress("DEPRECATION")
    private val outputFormat: Bitmap.CompressFormat
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }

    fun compress(source: ByteArray, sourceMimeType: String): ByteArray {
        require(source.isNotEmpty()) { "Imagem vazia." }
        require(sourceMimeType in setOf("image/jpeg", "image/png", "image/webp")) {
            "Formato de imagem não suportado."
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(source, 0, source.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "Não foi possível identificar as dimensões da imagem."
        }
        require(bounds.outMimeType == sourceMimeType) {
            "O conteúdo não corresponde ao tipo da imagem."
        }

        // Subsample large files before allocating pixels, without unnecessarily
        // decoding below the target resolution.
        val longest = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (longest / sample / 2 >= MAX_DIMENSION) sample *= 2

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var bitmap = requireNotNull(
            BitmapFactory.decodeByteArray(source, 0, source.size, options)
        ) { "Não foi possível decodificar a imagem." }

        try {
            // Resize before rotating to limit the number of allocated pixels.
            bitmap = resize(bitmap, MAX_DIMENSION)
            bitmap = orient(bitmap, readOrientation(source))

            while (true) {
                for (quality in INITIAL_QUALITY downTo MIN_QUALITY step QUALITY_STEP) {
                    val encoded = ByteArrayOutputStream().use { output ->
                        check(bitmap.compress(outputFormat, quality, output)) {
                            "Não foi possível comprimir a imagem."
                        }
                        output.toByteArray()
                    }

                    if (encoded.isNotEmpty() && encoded.size <= TARGET_BYTES) {
                        return encoded
                    }
                }

                // Keep quality >= 70; reduce dimensions only if quality alone
                // cannot reach the target. Do not enlarge a small source.
                val currentLongSide = max(bitmap.width, bitmap.height)
                check(currentLongSide > MIN_LONG_SIDE) {
                    "Não foi possível alcançar o limite de 500 kB."
                }
                val nextLongSide = (currentLongSide * 0.8f).toInt()
                    .coerceAtLeast(MIN_LONG_SIDE)
                bitmap = resize(bitmap, nextLongSide)
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun resize(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toDouble() / longest
        val width = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        val resized = Bitmap.createScaledBitmap(bitmap, width, height, true)
        if (resized !== bitmap) bitmap.recycle()
        return resized
    }

    private fun readOrientation(source: ByteArray): Int =
        try {
            ByteArrayInputStream(source).use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        } catch (_: IOException) {
            // A valid image may not have readable EXIF metadata.
            ExifInterface.ORIENTATION_NORMAL
        }

    private fun orient(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }

        val oriented = Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
        )
        if (oriented !== bitmap) bitmap.recycle()
        return oriented
    }
}
