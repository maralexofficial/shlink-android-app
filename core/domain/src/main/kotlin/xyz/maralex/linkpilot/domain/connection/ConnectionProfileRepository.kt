package xyz.maralex.linkpilot.domain.connection

interface ConnectionProfileRepository {
    suspend fun getProfiles(): List<ConnectionProfile>
    suspend fun getProfile(profileId: String): ConnectionProfile?
    suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?)
    suspend fun deleteProfile(profileId: String)
    suspend fun getActiveProfileId(): String?
    suspend fun setActiveProfile(profileId: String?)
    suspend fun getApiKey(profileId: String): String?
}
