package xyz.maralex.linkpilot.core.data.connection

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository

private val Context.connectionProfilesDataStore by preferencesDataStore(name = "connection_profiles")

class DataStoreConnectionProfileRepository(
    context: Context,
) : ConnectionProfileRepository {
    private val dataStore = context.applicationContext.connectionProfilesDataStore
    private val credentialVault = AndroidKeyStoreCredentialVault()

    override suspend fun getProfiles(): List<ConnectionProfile> {
        val preferences = dataStore.data.first()
        return decodeProfiles(preferences[PROFILES_KEY].orEmpty())
    }

    override suspend fun getProfile(profileId: String): ConnectionProfile? =
        getProfiles().firstOrNull { it.id == profileId }

    override suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?) {
        val encryptedApiKey = apiKey?.takeIf(String::isNotBlank)?.let { value -> credentialVault.encrypt(profile.id, value) }

        dataStore.edit { preferences ->
            val profiles = decodeProfiles(preferences[PROFILES_KEY].orEmpty())
            val profileAlreadyExists = profiles.any { it.id == profile.id }
            require(profileAlreadyExists || encryptedApiKey != null) {
                "API key is required for a new connection profile."
            }
            val updated = profiles.filterNot { it.id == profile.id } + profile
            preferences[PROFILES_KEY] = encodeProfiles(updated)
            if (encryptedApiKey != null) {
                preferences[secretKey(profile.id)] = encryptedApiKey
            }
            if (preferences[ACTIVE_PROFILE_KEY].isNullOrBlank()) {
                preferences[ACTIVE_PROFILE_KEY] = profile.id
            }
        }
    }

    override suspend fun deleteProfile(profileId: String) {
        dataStore.edit { preferences ->
            val remaining = decodeProfiles(preferences[PROFILES_KEY].orEmpty())
                .filterNot { it.id == profileId }
            preferences[PROFILES_KEY] = encodeProfiles(remaining)
            preferences.remove(secretKey(profileId))
            if (preferences[ACTIVE_PROFILE_KEY] == profileId) {
                val nextActiveProfileId = remaining.firstOrNull()?.id
                if (nextActiveProfileId == null) {
                    preferences.remove(ACTIVE_PROFILE_KEY)
                } else {
                    preferences[ACTIVE_PROFILE_KEY] = nextActiveProfileId
                }
            }
        }
    }

    override suspend fun getActiveProfileId(): String? =
        dataStore.data.first()[ACTIVE_PROFILE_KEY]

    override suspend fun setActiveProfile(profileId: String?) {
        dataStore.edit { preferences ->
            if (profileId == null) {
                preferences.remove(ACTIVE_PROFILE_KEY)
            } else {
                val exists = decodeProfiles(preferences[PROFILES_KEY].orEmpty())
                    .any { it.id == profileId }
                require(exists) { "Connection profile does not exist." }
                preferences[ACTIVE_PROFILE_KEY] = profileId
            }
        }
    }

    override suspend fun getApiKey(profileId: String): String? {
        val encrypted = dataStore.data.first()[secretKey(profileId)] ?: return null
        return credentialVault.decrypt(profileId, encrypted)
    }

    private fun encodeProfiles(profiles: List<ConnectionProfile>): String =
        JSONArray().apply {
            profiles.forEach { profile ->
                put(
                    JSONObject()
                        .put("id", profile.id)
                        .put("name", profile.name)
                        .put("serverUrl", profile.serverUrl),
                )
            }
        }.toString()

    private fun decodeProfiles(value: String): List<ConnectionProfile> {
        if (value.isBlank()) return emptyList()
        return try {
            val json = JSONArray(value)
            List(json.length()) { index ->
                val item = json.getJSONObject(index)
                ConnectionProfile(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    serverUrl = item.getString("serverUrl"),
                )
            }
        } catch (_: Exception) {
            throw IllegalStateException("Stored connection profiles are invalid.")
        }
    }

    private fun secretKey(profileId: String) = stringPreferencesKey("secret_$profileId")

    companion object {
        private val PROFILES_KEY = stringPreferencesKey("profiles")
        private val ACTIVE_PROFILE_KEY = stringPreferencesKey("active_profile_id")
    }
}
