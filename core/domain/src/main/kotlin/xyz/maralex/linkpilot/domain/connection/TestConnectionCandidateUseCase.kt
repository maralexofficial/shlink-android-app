package xyz.maralex.linkpilot.domain.connection

class TestConnectionCandidateUseCase(
    private val repository: ConnectionProfileRepository,
    private val tester: ShlinkConnectionTester,
) {
    suspend operator fun invoke(
        name: String,
        serverUrl: String,
        apiKey: String,
        existingProfileId: String? = null,
    ): ConnectionTestResult {
        return try {
            val profile = if (existingProfileId == null) {
                ConnectionProfileValidator.create(name, serverUrl)
            } else {
                val existing = repository.getProfile(existingProfileId)
                    ?: return ConnectionTestResult.Unreachable
                ConnectionProfileValidator.update(existing, name, serverUrl)
            }
            val credential = apiKey.takeIf(String::isNotBlank)
                ?: existingProfileId?.let { repository.getApiKey(it) }
                ?: return ConnectionTestResult.Unauthorized
            tester.test(profile, credential)
        } catch (_: IllegalArgumentException) {
            ConnectionTestResult.Unreachable
        } catch (exception: kotlinx.coroutines.CancellationException) {
            throw exception
        } catch (_: Exception) {
            ConnectionTestResult.NetworkError
        }
    }
}
