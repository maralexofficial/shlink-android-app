package xyz.maralex.linkpilot.domain.connection

class TestConnectionUseCase(
    private val profiles: ConnectionProfileRepository,
    private val connectionTester: ShlinkConnectionTester,
) {
    suspend operator fun invoke(profileId: String): ConnectionTestResult {
        val profile = profiles.getProfile(profileId) ?: return ConnectionTestResult.Unreachable
        val apiKey = try {
            profiles.getApiKey(profileId)
        } catch (_: CredentialUnavailableException) {
            return ConnectionTestResult.CredentialUnavailable
        } ?: return ConnectionTestResult.Unauthorized
        return connectionTester.test(profile, apiKey)
    }
}
