package xyz.maralex.linkpilot.core.data.shorturl

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

internal const val SHLINK_API_VERSION = "v3"

internal interface ShlinkShortUrlApi {
    @GET("rest/$SHLINK_API_VERSION/short-urls")
    suspend fun list(
        @Query("page") page: Int,
        @Query("itemsPerPage") itemsPerPage: Int,
        @Query("searchTerm") searchTerm: String?,
        @Query("tags[]") tags: List<String>?,
        @Query("tagsMode") tagsMode: String?,
        @Query("domain") domain: String?,
        @Query("orderBy") orderBy: String,
    ): Response<ResponseBody>

    @GET("rest/$SHLINK_API_VERSION/short-urls/{shortCode}")
    suspend fun get(@Path("shortCode") shortCode: String, @Query("domain") domain: String?): Response<ResponseBody>

    @POST("rest/$SHLINK_API_VERSION/short-urls")
    suspend fun create(@Body body: okhttp3.RequestBody): Response<ResponseBody>

    @PATCH("rest/$SHLINK_API_VERSION/short-urls/{shortCode}")
    suspend fun update(
        @Path("shortCode") shortCode: String,
        @Query("domain") domain: String?,
        @Body body: okhttp3.RequestBody,
    ): Response<ResponseBody>

    @DELETE("rest/$SHLINK_API_VERSION/short-urls/{shortCode}")
    suspend fun delete(@Path("shortCode") shortCode: String, @Query("domain") domain: String?): Response<ResponseBody>

    @GET("rest/$SHLINK_API_VERSION/domains")
    suspend fun domains(): Response<ResponseBody>

    @GET("rest/$SHLINK_API_VERSION/tags")
    suspend fun tags(@Query("page") page: Int, @Query("itemsPerPage") itemsPerPage: Int): Response<ResponseBody>
}
