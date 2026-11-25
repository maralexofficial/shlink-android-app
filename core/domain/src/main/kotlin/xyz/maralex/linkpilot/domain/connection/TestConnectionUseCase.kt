package xyz.maralex.linkpilot.domain.connection

class TestConnectionUseCase(
    private val profiles: ConnectionProfileRepository,
    private val connectionTester: ShlinkConnectionTester,
) {
    suspend operator fun invoke(profileId: String): ConnectionTestResult {
        val profile = profiles.getProfile(profileId) ?: return ConnectionTestResult.Unreachable
        val apiKey = profiles.getApiKey(profileId) ?: return ConnectionTestResult.Unauthorized
        return connectionTester.test(profile, apiKey)
    }
}
