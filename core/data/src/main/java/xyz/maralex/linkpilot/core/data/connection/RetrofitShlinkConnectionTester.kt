package xyz.maralex.linkpilot.core.data.connection

import okhttp3.OkHttpClient
import okhttp3.Interceptor
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.Response
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionTestResult
import xyz.maralex.linkpilot.domain.connection.ShlinkConnectionTester
import java.io.IOException
import java.net.UnknownHostException
import java.net.SocketTimeoutException
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

private const val SHLINK_API_VERSION = "v3"

private interface ShlinkConnectionApi {
    @GET("rest/health")
    suspend fun health(): Response<ResponseBody>

    @GET("rest/$SHLINK_API_VERSION/short-urls")
    suspend fun verifyApiKey(
        @Query("itemsPerPage") itemsPerPage: Int = 1,
    ): Response<ResponseBody>
}

class RetrofitShlinkConnectionTester : ShlinkConnectionTester {
    override suspend fun test(
        profile: ConnectionProfile,
        apiKey: String,
    ): ConnectionTestResult {
        require(apiKey.isNotBlank()) { "API key must not be empty." }
        return try {
            val api = createApi(profile.serverUrl, apiKey)
            val health = api.health()
            if (!health.isSuccessful) return ConnectionTestResult.Unreachable
            health.body()?.close()

            val response = api.verifyApiKey()
            when {
                response.isSuccessful -> {
                    response.body()?.close()
                    ConnectionTestResult.Connected
                }
                response.code() == 401 -> {
                    response.errorBody()?.close()
                    ConnectionTestResult.Unauthorized
                }
                response.code() == 403 -> {
                    response.errorBody()?.close()
                    ConnectionTestResult.Forbidden
                }
                else -> response.toApiError(apiKey)
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: SSLException) {
            ConnectionTestResult.TlsError
        } catch (_: UnknownHostException) {
            ConnectionTestResult.DnsError
        } catch (_: SocketTimeoutException) {
            ConnectionTestResult.Timeout
        } catch (_: IOException) {
            ConnectionTestResult.NetworkError
        } catch (_: IllegalArgumentException) {
            ConnectionTestResult.Unreachable
        } catch (_: Exception) {
            ConnectionTestResult.Unreachable
        }
    }

    private fun createApi(serverUrl: String, apiKey: String): ShlinkConnectionApi {
        val authentication = Interceptor { chain ->
            val originalRequest = chain.request()
            val requestBuilder = originalRequest.newBuilder()
                .header("Accept", "application/json")
            if (!originalRequest.url.encodedPath.endsWith("/rest/health")) {
                requestBuilder.header("X-Api-Key", apiKey)
            }
            val request = requestBuilder.build()
            chain.proceed(request)
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(authentication)
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
        val baseUrl = serverUrl.trimEnd('/') + "/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .build()
            .create(ShlinkConnectionApi::class.java)
    }

    private fun Response<ResponseBody>.toApiError(apiKey: String): ConnectionTestResult {
        val status = code()
        val payload = errorBody()?.use { it.string() }.orEmpty()
        val details = try {
            JSONObject(payload).let {
                it.optString("title").takeIf(String::isNotBlank)?.replace(apiKey, "[redacted]") to
                    it.optString("detail").takeIf(String::isNotBlank)?.replace(apiKey, "[redacted]")
            }
        } catch (_: Exception) {
            null to null
        }
        return ConnectionTestResult.ApiError(
            status = status,
            title = details.first,
            detail = details.second,
        )
    }
}
