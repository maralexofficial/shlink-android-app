package xyz.maralex.linkpilot.ui

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    private class FakeFetcher(
        private val body: String? = null,
        private val error: Throwable? = null,
    ) : UpdateFeedFetcher {
        var lastUrl: String? = null
        override fun fetch(url: String): String? {
            lastUrl = url
            error?.let { throw it }
            return body
        }
    }

    private val releaseJson = """
        {
          "url": "https://api.github.com/repos/maralexofficial/shlink-android-app/releases/1",
          "tag_name": "v1.1.0",
          "name": "LinkPilot 1.1.0",
          "draft": false,
          "prerelease": false,
          "html_url": "https://github.com/maralexofficial/shlink-android-app/releases/tag/v1.1.0"
        }
    """.trimIndent()

    // SemanticVersion.parse

    @Test
    fun parseAcceptsPlainVersion() {
        assertEquals(SemanticVersion(1, 2, 3), SemanticVersion.parse("1.2.3"))
    }

    @Test
    fun parseStripsLeadingV() {
        assertEquals(SemanticVersion(1, 2, 3), SemanticVersion.parse("v1.2.3"))
        assertEquals(SemanticVersion(1, 2, 3), SemanticVersion.parse("V1.2.3"))
    }

    @Test
    fun parseToleratesMissingPatch() {
        assertEquals(SemanticVersion(1, 2, 0), SemanticVersion.parse("1.2"))
    }

    @Test
    fun parseRejectsGarbage() {
        assertNull(SemanticVersion.parse(""))
        assertNull(SemanticVersion.parse("abc"))
        assertNull(SemanticVersion.parse("1.2.3-beta"))
        assertNull(SemanticVersion.parse("1.2.3.4"))
        assertNull(SemanticVersion.parse("1.x.3"))
        assertNull(SemanticVersion.parse("-1.2.3"))
    }

    @Test
    fun compareOrdersNumerically() {
        assertTrue(SemanticVersion(1, 0, 0) < SemanticVersion(1, 0, 1))
        assertTrue(SemanticVersion(1, 0, 1) < SemanticVersion(1, 1, 0))
        assertTrue(SemanticVersion(1, 9, 9) < SemanticVersion(2, 0, 0))
        assertTrue(SemanticVersion(1, 10, 0) > SemanticVersion(1, 9, 9))
        assertEquals(0, SemanticVersion(1, 2, 3).compareTo(SemanticVersion(1, 2, 3)))
    }

    @Test
    fun toStringRoundTrips() {
        assertEquals("1.2.3", SemanticVersion(1, 2, 3).toString())
        assertEquals("1.2.0", SemanticVersion.parse("1.2")!!.toString())
    }

    // parseReleaseJson

    @Test
    fun parseReleaseJsonReadsTagAndUrl() {
        assertEquals(
            ReleaseInfo(
                SemanticVersion(1, 1, 0),
                "https://github.com/maralexofficial/shlink-android-app/releases/tag/v1.1.0",
            ),
            parseReleaseJson(releaseJson),
        )
    }

    @Test
    fun parseReleaseJsonReturnsNullWithoutTag() {
        assertNull(parseReleaseJson("""{"html_url": "https://example.invalid/x"}"""))
    }

    @Test
    fun parseReleaseJsonReturnsNullWithoutUrl() {
        assertNull(parseReleaseJson("""{"tag_name": "v1.1.0"}"""))
    }

    @Test
    fun parseReleaseJsonReturnsNullForMalformedJson() {
        assertNull(parseReleaseJson("not json at all"))
        assertNull(parseReleaseJson("""{"tag_name": 42, "html_url": "https://example.invalid/x"}"""))
    }

    @Test
    fun parseReleaseJsonReturnsNullForNonVersionTag() {
        assertNull(parseReleaseJson("""{"tag_name": "nightly", "html_url": "https://example.invalid/x"}"""))
    }

    @Test
    fun parseReleaseJsonUnescapesStrings() {
        val json = """{"tag_name": "v1.1.0", "html_url": "https://example.invalid\/releases\/tag\/v1.1.0"}"""
        assertEquals(
            ReleaseInfo(SemanticVersion(1, 1, 0), "https://example.invalid/releases/tag/v1.1.0"),
            parseReleaseJson(json),
        )
    }

    // UpdateChecker.check with a fake feed

    @Test
    fun checkReportsNewerReleaseAsAvailable() = runTest {
        val checker = UpdateChecker(currentVersion = "1.0.0", fetcher = FakeFetcher(releaseJson))
        assertEquals(
            UpdateCheckResult.Available(
                SemanticVersion(1, 1, 0),
                "https://github.com/maralexofficial/shlink-android-app/releases/tag/v1.1.0",
            ),
            checker.check(),
        )
    }

    @Test
    fun checkReportsNoUpdateForSameVersion() = runTest {
        val checker = UpdateChecker(currentVersion = "1.1.0", fetcher = FakeFetcher(releaseJson))
        assertEquals(UpdateCheckResult.NoUpdate, checker.check())
    }

    @Test
    fun checkReportsNoUpdateForOlderFeed() = runTest {
        val checker = UpdateChecker(currentVersion = "2.0.0", fetcher = FakeFetcher(releaseJson))
        assertEquals(UpdateCheckResult.NoUpdate, checker.check())
    }

    @Test
    fun checkReportsUnavailableWhenFeedIsUnreachable() = runTest {
        val checker = UpdateChecker(currentVersion = "1.0.0", fetcher = FakeFetcher(body = null))
        assertEquals(UpdateCheckResult.Unavailable, checker.check())
    }

    @Test
    fun checkReportsUnavailableWhenFetcherThrows() = runTest {
        val checker = UpdateChecker(
            currentVersion = "1.0.0",
            fetcher = FakeFetcher(error = IllegalStateException("boom")),
        )
        assertEquals(UpdateCheckResult.Unavailable, checker.check())
    }

    @Test
    fun checkReportsUnavailableForMalformedPayload() = runTest {
        val checker = UpdateChecker(currentVersion = "1.0.0", fetcher = FakeFetcher("garbage"))
        assertEquals(UpdateCheckResult.Unavailable, checker.check())
    }

    @Test
    fun checkReportsUnavailableForUnparsableCurrentVersion() = runTest {
        val checker = UpdateChecker(currentVersion = "nonsense", fetcher = FakeFetcher(releaseJson))
        assertEquals(UpdateCheckResult.Unavailable, checker.check())
    }

    @Test
    fun checkUsesTheConfiguredFeedUrl() = runTest {
        val fetcher = FakeFetcher(releaseJson)
        val checker = UpdateChecker(
            feedUrl = "https://example.invalid/updates.json",
            currentVersion = "1.0.0",
            fetcher = fetcher,
        )
        checker.check()
        assertEquals("https://example.invalid/updates.json", fetcher.lastUrl)
    }

    @Test
    fun checkUsesTheDefaultFeedUrl() = runTest {
        val fetcher = FakeFetcher(releaseJson)
        val checker = UpdateChecker(currentVersion = "1.0.0", fetcher = fetcher)
        checker.check()
        assertEquals(UpdateFeed.DEFAULT_URL, fetcher.lastUrl)
        assertEquals(
            "https://api.github.com/repos/maralexofficial/shlink-android-app/releases/latest",
            UpdateFeed.DEFAULT_URL,
        )
    }

    // UpdateCheckOnce

    @Test
    fun onceGuardAllowsOnlyTheFirstCaller() {
        UpdateCheckOnce.resetForTest()
        assertTrue(UpdateCheckOnce.tryMarkChecked())
        assertFalse(UpdateCheckOnce.tryMarkChecked())
        UpdateCheckOnce.resetForTest()
        assertTrue(UpdateCheckOnce.tryMarkChecked())
        UpdateCheckOnce.resetForTest()
    }
}
