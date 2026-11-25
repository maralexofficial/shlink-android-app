package xyz.maralex.linkpilot.domain.connection

class DeleteConnectionProfileUseCase(
    private val repository: ConnectionProfileRepository,
) {
    suspend operator fun invoke(profileId: String) {
        repository.deleteProfile(profileId)
    }
}
