package com.example.roommatehub

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import androidx.test.platform.app.InstrumentationRegistry
import com.example.roommatehub.utils.ImageCompressor
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ImageCompressorTest {
    private fun encode(bitmap: Bitmap, format: Bitmap.CompressFormat): ByteArray =
        ByteArrayOutputStream().use {
            assertTrue(bitmap.compress(format, 100, it))
            it.toByteArray()
        }

    private fun assertWebp(bytes: ByteArray): BitmapFactory.Options {
        assertTrue(bytes.size in 1..ImageCompressor.TARGET_BYTES)
        assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals("WEBP", String(bytes, 8, 4, Charsets.US_ASCII))
        return BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, this)
            assertEquals("image/webp", outMimeType)
            assertTrue(outWidth > 0 && outHeight > 0)
            assertTrue(maxOf(outWidth, outHeight) <= ImageCompressor.MAX_DIMENSION)
        }
    }

    @Test
    fun largePngBecomesWebpWithCorrectAspectRatio() {
        val bitmap = Bitmap.createBitmap(2600, 1300, Bitmap.Config.ARGB_8888)
        val source = try {
            bitmap.eraseColor(Color.rgb(90, 130, 180))
            encode(bitmap, Bitmap.CompressFormat.PNG)
        } finally {
            bitmap.recycle()
        }
        val result = assertWebp(ImageCompressor.compress(source, "image/png"))
        assertEquals(1920, result.outWidth)
        assertEquals(960, result.outHeight)
    }

    @Test
    fun complexImageStaysUnderTarget() {
        val bitmap = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888)
        val random = Random(42)
        val row = IntArray(bitmap.width)
        val source = try {
            for (y in 0 until bitmap.height) {
                for (x in row.indices) row[x] = random.nextInt() or 0xff000000.toInt()
                bitmap.setPixels(row, 0, row.size, 0, y, row.size, 1)
            }
            encode(bitmap, Bitmap.CompressFormat.JPEG)
        } finally {
            bitmap.recycle()
        }
        val result = assertWebp(ImageCompressor.compress(source, "image/jpeg"))
        assertTrue(result.outWidth <= 1600)
        assertTrue(result.outHeight <= 1200)
        assertEquals(4.0 / 3.0, result.outWidth.toDouble() / result.outHeight, 0.01)
    }

    @Test
    fun smallImageIsNotUpscaledAndExifRotationIsApplied() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("orientation", ".jpg", context.cacheDir)
        val bitmap = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.RED)
            file.writeBytes(encode(bitmap, Bitmap.CompressFormat.JPEG))
            ExifInterface(file.absolutePath).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                saveAttributes()
            }
            val result = assertWebp(ImageCompressor.compress(file.readBytes(), "image/jpeg"))
            assertEquals(200, result.outWidth)
            assertEquals(400, result.outHeight)
        } finally {
            bitmap.recycle()
            file.delete()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidImageBytes() {
        ImageCompressor.compress(byteArrayOf(1, 2, 3), "image/png")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMismatchedMimeType() {
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val source = try {
            encode(bitmap, Bitmap.CompressFormat.PNG)
        } finally {
            bitmap.recycle()
        }
        ImageCompressor.compress(source, "image/jpeg")
    }
}
