package xyz.maralex.linkpilot.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedUrlExtractorTest {
    @Test
    fun nullAndBlankTextHasNoUrl() {
        assertNull(SharedUrlExtractor.extractFirstUrl(null))
        assertNull(SharedUrlExtractor.extractFirstUrl(""))
        assertNull(SharedUrlExtractor.extractFirstUrl("   "))
    }

    @Test
    fun textWithoutUrlHasNoUrl() {
        assertNull(SharedUrlExtractor.extractFirstUrl("just some words, no link here"))
        assertNull(SharedUrlExtractor.extractFirstUrl("visit www.example.com some day"))
    }

    @Test
    fun bareUrlIsReturnedAsIs() {
        assertEquals(
            "https://example.com/page?x=1&y=2",
            SharedUrlExtractor.extractFirstUrl("https://example.com/page?x=1&y=2"),
        )
        assertEquals(
            "http://example.com",
            SharedUrlExtractor.extractFirstUrl("http://example.com"),
        )
    }

    @Test
    fun firstUrlIsPickedFromSurroundingText() {
        assertEquals(
            "https://example.com/shared",
            SharedUrlExtractor.extractFirstUrl(
                "Check this out: https://example.com/shared — really worth a look",
            ),
        )
        assertEquals(
            "https://a.example",
            SharedUrlExtractor.extractFirstUrl(
                "See https://a.example and https://b.example",
            ),
        )
    }

    @Test
    fun trailingProsePunctuationIsStripped() {
        assertEquals(
            "https://example.com/page",
            SharedUrlExtractor.extractFirstUrl("Read https://example.com/page."),
        )
        assertEquals(
            "https://example.com/page",
            SharedUrlExtractor.extractFirstUrl("Read https://example.com/page, it is great!"),
        )
        assertEquals(
            "https://example.com/path",
            SharedUrlExtractor.extractFirstUrl("(https://example.com/path)"),
        )
    }

    @Test
    fun bareSchemeWithoutHostIsNotAUrl() {
        assertNull(SharedUrlExtractor.extractFirstUrl("https://"))
        assertNull(SharedUrlExtractor.extractFirstUrl("see https:// for details"))
    }
}
