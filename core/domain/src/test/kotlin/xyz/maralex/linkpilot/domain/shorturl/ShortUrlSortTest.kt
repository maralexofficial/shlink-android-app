package xyz.maralex.linkpilot.domain.shorturl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShortUrlSortTest {

    @Test
    fun everySortOrderMapsToAServerOrderByValue() {
        assertEquals("dateCreated-DESC", ShortUrlSort.NEWEST.orderBy)
        assertEquals("dateCreated-ASC", ShortUrlSort.OLDEST.orderBy)
        assertEquals("visits-DESC", ShortUrlSort.MOST_VISITED.orderBy)
        assertEquals("visits-ASC", ShortUrlSort.LEAST_VISITED.orderBy)
        assertEquals("shortCode-ASC", ShortUrlSort.SHORT_CODE_ASC.orderBy)
        assertEquals("shortCode-DESC", ShortUrlSort.SHORT_CODE_DESC.orderBy)
    }

    @Test
    fun fromOrderByRoundTripsEverySortOrder() {
        ShortUrlSort.entries.forEach { sort ->
            assertEquals(sort, ShortUrlSort.fromOrderBy(sort.orderBy))
        }
    }

    @Test
    fun fromOrderByReturnsNullForUnknownValues() {
        assertNull(ShortUrlSort.fromOrderBy("title-ASC"))
        assertNull(ShortUrlSort.fromOrderBy(""))
        assertNull(ShortUrlSort.fromOrderBy("dateCreated"))
    }
}
