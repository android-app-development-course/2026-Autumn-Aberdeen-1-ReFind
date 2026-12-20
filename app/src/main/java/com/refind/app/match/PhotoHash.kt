package com.refind.app.match

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * Perceptual photo fingerprint: a 64-bit average hash (8x8 grayscale grid,
 * thresholded at the grid mean). No new dependency — just BitmapFactory and
 * bit twiddling — so two photos of the same item land within a few bits.
 * [averageHash] is pure Kotlin and unit-testable; [hashContentUri] does the
 * Android decode and returns null for missing or undecodable images.
 */
object PhotoHash {

    const val GRID = 8

    /**
     * Pure hashing step: 64 grayscale values (row-major, 0..255) -> one Long,
     * bit (row*8+col) set when the pixel is brighter than the grid mean.
     */
    fun averageHash(gray: IntArray): Long {
        require(gray.size == GRID * GRID) { "expected ${GRID * GRID} grayscale values" }
        val mean = gray.average()
        var hash = 0L
        gray.forEachIndexed { index, value ->
            if (value > mean) hash = hash or (1L shl index)
        }
        return hash
    }

    private fun hashBitmap(decoded: Bitmap?): Long? {
        decoded ?: return null
        val small = Bitmap.createScaledBitmap(decoded, GRID, GRID, true)
        val gray = IntArray(GRID * GRID)
        val pixels = IntArray(GRID * GRID)
        small.getPixels(pixels, 0, GRID, 0, 0, GRID, GRID)
        pixels.forEachIndexed { index, pixel ->
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            gray[index] = (r * 299 + g * 587 + b * 114) / 1000
        }
        return averageHash(gray)
    }

    /**
     * Decodes a report photo (content:// or file path) with a coarse
     * downsample and returns its average hash; null when it cannot be read.
     */
    fun hashContentUri(resolver: ContentResolver, uriString: String): Long? = runCatching {
        val uri = android.net.Uri.parse(uriString)
        // First pass: measure, so the real decode is a tiny square.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= GRID * 4) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use {
            hashBitmap(BitmapFactory.decodeStream(it, null, opts))
        }
    }.getOrNull()
}
