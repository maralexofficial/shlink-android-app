package xyz.maralex.linkpilot.domain.connection

class SaveConnectionProfileUseCase(
    private val repository: ConnectionProfileRepository,
) {
    suspend operator fun invoke(
        name: String,
        serverUrl: String,
        apiKey: String,
        existingProfileId: String? = null,
    ): ConnectionProfile {
        val profile = if (existingProfileId == null) {
            ConnectionProfileValidator.create(name, serverUrl)
        } else {
            val existing = repository.getProfile(existingProfileId)
                ?: throw IllegalArgumentException("Connection profile no longer exists.")
            ConnectionProfileValidator.update(existing, name, serverUrl)
        }
        repository.saveProfile(profile, apiKey.takeIf(String::isNotBlank))
        return profile
    }
}
