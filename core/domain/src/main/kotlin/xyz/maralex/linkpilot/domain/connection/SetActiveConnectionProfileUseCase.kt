package xyz.maralex.linkpilot.domain.connection

class SetActiveConnectionProfileUseCase(
    private val repository: ConnectionProfileRepository,
) {
    suspend operator fun invoke(profileId: String?) {
        repository.setActiveProfile(profileId)
    }
}
