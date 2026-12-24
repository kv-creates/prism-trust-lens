package com.prism.quicklens.storage

import android.content.Context
import java.io.File

/**
 * Bounded, temporary media cache. Screenshots and camera captures are never kept
 * in persistent external storage and are pruned on the next app launch.
 */
object PrismCache {
    private const val DIRECTORY_NAME = "prism_media"
    private const val MAX_CACHE_BYTES = 32L * 1024L * 1024L
    private const val MAX_FILE_AGE_MS = 24L * 60L * 60L * 1000L

    private fun mediaDirectory(context: Context): File =
        File(context.cacheDir, DIRECTORY_NAME).apply { mkdirs() }

    fun createCameraFile(context: Context): File =
        File.createTempFile("camera_", ".jpg", mediaDirectory(context))

    fun createScreenCaptureFile(context: Context): File =
        File.createTempFile("screen_", ".jpg", mediaDirectory(context))

    fun cacheSizeBytes(context: Context): Long =
        mediaDirectory(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun clearTemporaryMedia(context: Context): Long {
        val directory = mediaDirectory(context)
        val bytes = directory.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        directory.deleteRecursively()
        directory.mkdirs()
        return bytes
    }

    /** Remove stale files first, then evict oldest files until under the size cap. */
    fun prune(context: Context): Long {
        val directory = mediaDirectory(context)
        val files = directory.walkTopDown().filter { it.isFile }.toList()
        val now = System.currentTimeMillis()
        var removed = 0L

        files.filter { now - it.lastModified() > MAX_FILE_AGE_MS }.forEach { file ->
            removed += file.length()
            file.delete()
        }

        val remaining = directory.walkTopDown()
            .filter { it.isFile }
            .sortedBy { it.lastModified() }
            .toList()
        var currentBytes = remaining.sumOf { it.length() }
        for (file in remaining) {
            if (currentBytes <= MAX_CACHE_BYTES) break
            val size = file.length()
            if (file.delete()) {
                currentBytes -= size
                removed += size
            }
        }
        return removed
    }
}
