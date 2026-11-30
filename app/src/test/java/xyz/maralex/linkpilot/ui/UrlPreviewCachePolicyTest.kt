package xyz.maralex.linkpilot.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlPreviewCachePolicyTest {
    @Test
    fun clearCacheRemovesPreviewDirectoryAndItsContents() {
        val directory = createTempDir(prefix = "linkpilot-preview-clear")
        File(directory, "snapshot.webp").writeBytes(byteArrayOf(1, 2, 3))

        UrlPreviewCachePolicy.clearCache(directory)

        assertFalse(directory.exists())
    }

    @Test
    fun URLsWithCredentialQueryOrFragmentAreNotPersisted() {
        assertTrue(UrlPreviewCachePolicy.isPersistableUrl(false, false, false, false))
        assertFalse(UrlPreviewCachePolicy.isPersistableUrl(true, false, false, false))
        assertFalse(UrlPreviewCachePolicy.isPersistableUrl(false, true, false, false))
        assertFalse(UrlPreviewCachePolicy.isPersistableUrl(false, false, true, false))
        assertFalse(UrlPreviewCachePolicy.isPersistableUrl(false, false, false, true))
    }

    @Test
    fun cacheEntryIsFreshOnlyWithinTtlAndNotFromFuture() {
        val now = 10_000L
        assertTrue(UrlPreviewCachePolicy.isFresh(9_000L, now, 2_000L))
        assertFalse(UrlPreviewCachePolicy.isFresh(7_000L, now, 2_000L))
        assertFalse(UrlPreviewCachePolicy.isFresh(11_000L, now, 2_000L))
        assertFalse(UrlPreviewCachePolicy.isFresh(0L, now, 2_000L))
    }

    @Test
    fun pruningRemovesOldestFilesOnlyUntilCacheFitsLimit() {
        val directory = createTempDir(prefix = "linkpilot-preview-policy")
        try {
            val oldest = File(directory, "old.webp").apply {
                writeBytes(ByteArray(4))
                setLastModified(1_000L)
            }
            val middle = File(directory, "middle.webp").apply {
                writeBytes(ByteArray(3))
                setLastModified(2_000L)
            }
            val newest = File(directory, "new.webp").apply {
                writeBytes(ByteArray(2))
                setLastModified(3_000L)
            }

            val toDelete = UrlPreviewCachePolicy.filesToPrune(
                listOf(newest, oldest, middle),
                maxBytes = 5L,
            )

            assertEquals(listOf(oldest), toDelete)
            assertTrue(middle.exists())
            assertTrue(newest.exists())
        } finally {
            directory.deleteRecursively()
        }
    }
}
