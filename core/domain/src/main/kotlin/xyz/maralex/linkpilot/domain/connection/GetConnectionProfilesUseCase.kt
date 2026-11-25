package xyz.maralex.linkpilot.domain.connection

data class ConnectionProfilesSnapshot(
    val profiles: List<ConnectionProfile>,
    val activeProfileId: String?,
)

class GetConnectionProfilesUseCase(
    private val repository: ConnectionProfileRepository,
) {
    suspend operator fun invoke(): ConnectionProfilesSnapshot =
        ConnectionProfilesSnapshot(
            profiles = repository.getProfiles(),
            activeProfileId = repository.getActiveProfileId(),
        )
}
