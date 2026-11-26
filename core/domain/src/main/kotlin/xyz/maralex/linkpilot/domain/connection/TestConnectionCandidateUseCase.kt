package xyz.maralex.linkpilot.domain.connection

class TestConnectionCandidateUseCase(
    private val repository: ConnectionProfileRepository,
    private val tester: ShlinkConnectionTester,
) {
    suspend operator fun invoke(name: String, serverUrl: String, apiKey: String, existingProfileId: String? = null): ConnectionTestResult {
        try {
            val profile = if (existingProfileId == null) ConnectionProfileValidator.create(name, serverUrl)
            else {
                val existing = repository.getProfile(existingProfileId) ?: return ConnectionTestResult.Unreachable
                ConnectionProfileValidator.update(existing, name, serverUrl)
            }
            val credential = apiKey.takeIf(String::isNotBlank)
                ?: existingProfileId?.let { repository.getApiKey(it) }
                ?: return ConnectionTestResult.Unauthorized
            return tester.test(profile, credential)
        } catch (exception: kotlinx.coroutines.CancellationException) {
            throw exception
        } catch (_: IllegalArgumentException) {
            return ConnectionTestResult.Unreachable
        } catch (_: Exception) {
            return ConnectionTestResult.NetworkError
        }
    }
}
