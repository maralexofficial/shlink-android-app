package xyz.maralex.linkpilot.ui

import java.io.File

internal object UrlPreviewCachePolicy {
    fun isPersistableUrl(
        hasUserInfo: Boolean,
        hasQuery: Boolean,
        hasFragment: Boolean,
        hasNonRootPath: Boolean,
    ): Boolean = !hasUserInfo && !hasQuery && !hasFragment && !hasNonRootPath

    fun clearCache(directory: File?) {
        directory?.deleteRecursively()
    }

    fun isFresh(lastModifiedMillis: Long, nowMillis: Long, ttlMillis: Long): Boolean =
        lastModifiedMillis > 0L && nowMillis >= lastModifiedMillis &&
            nowMillis - lastModifiedMillis < ttlMillis

    fun filesToPrune(files: List<File>, maxBytes: Long): List<File> {
        if (maxBytes < 0L) return files
        var totalBytes = files.sumOf { it.length() }
        val oldestFirst = files.sortedBy { it.lastModified() }
        val result = mutableListOf<File>()
        for (file in oldestFirst) {
            if (totalBytes <= maxBytes) break
            result += file
            totalBytes -= file.length()
        }
        return result
    }
}
