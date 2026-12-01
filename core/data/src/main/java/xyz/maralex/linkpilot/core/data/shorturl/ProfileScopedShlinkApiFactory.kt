package xyz.maralex.linkpilot.core.data.shorturl

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Owns one authenticated Retrofit/OkHttp stack per connection profile.
 * The cache retains only a credential digest; the raw key is captured by the
 * request interceptor and is never stored in the cache entry.
 */
internal class ProfileScopedShlinkApiFactory(
    private val profiles: ConnectionProfileRepository,
) {
    private data class CachedApi(
        val baseUrl: String,
        val credentialFingerprint: String,
        val client: OkHttpClient,
        val service: ShlinkShortUrlApi,
    )

    private val apiCache = mutableMapOf<String, CachedApi>()
    private val profileGenerations = mutableMapOf<String, Long>()

    fun invalidateProfile(profileId: String) {
        val cached = synchronized(apiCache) {
            profileGenerations[profileId] = (profileGenerations[profileId] ?: 0L) + 1L
            apiCache.remove(profileId)
        }
        cached?.client?.let { client ->
            client.dispatcher.cancelAll()
            client.connectionPool.evictAll()
        }
    }

    suspend fun apiFor(profileId: String): ShlinkShortUrlApi {
        val generation = synchronized(apiCache) { profileGenerations[profileId] ?: 0L }
        val profile = profiles.getProfile(profileId)
        if (profile == null) {
            invalidateProfile(profileId)
            throw IllegalArgumentException("Connection profile does not exist.")
        }
        val apiKey = profiles.getApiKey(profileId)?.takeIf(String::isNotBlank)
        if (apiKey == null) {
            invalidateProfile(profileId)
            throw IllegalStateException("Connection credentials are unavailable.")
        }

        val baseUrl = profile.serverUrl.trimEnd('/') + "/"
        val fingerprint = MessageDigest.getInstance("SHA-256")
            .digest(apiKey.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }

        return synchronized(apiCache) {
            if ((profileGenerations[profileId] ?: 0L) != generation) {
                throw IllegalStateException("Connection profile changed during request setup.")
            }
            val cached = apiCache[profileId]
            if (cached != null && cached.baseUrl == baseUrl && cached.credentialFingerprint == fingerprint) {
                cached.service
            } else {
                cached?.client?.let { oldClient ->
                    oldClient.dispatcher.cancelAll()
                    oldClient.connectionPool.evictAll()
                }
                val auth = Interceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("X-Api-Key", apiKey)
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                val client = OkHttpClient.Builder()
                    .addInterceptor(auth)
                    .followRedirects(false)
                    .followSslRedirects(false)
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .callTimeout(30, TimeUnit.SECONDS)
                    .build()
                val service = Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(client)
                    .build()
                    .create(ShlinkShortUrlApi::class.java)
                apiCache[profileId] = CachedApi(baseUrl, fingerprint, client, service)
                service
            }
        }
    }
}
