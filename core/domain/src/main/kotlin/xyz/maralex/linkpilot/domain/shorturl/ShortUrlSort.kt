package xyz.maralex.linkpilot.domain.shorturl

/**
 * Sort orders for the short URL list. Every order maps to exactly one
 * Shlink `orderBy` value, so sorting is server-side: the API returns the
 * page already ordered and pagination stays consistent across pages.
 * The server's valid orderBy values are longUrl, shortCode, dateCreated
 * and visits, each with -ASC / -DESC.
 */
enum class ShortUrlSort(val orderBy: String) {
    NEWEST("dateCreated-DESC"),
    OLDEST("dateCreated-ASC"),
    MOST_VISITED("visits-DESC"),
    LEAST_VISITED("visits-ASC"),
    SHORT_CODE_ASC("shortCode-ASC"),
    SHORT_CODE_DESC("shortCode-DESC");

    companion object {
        fun fromOrderBy(orderBy: String): ShortUrlSort? =
            entries.firstOrNull { it.orderBy == orderBy }
    }
}
