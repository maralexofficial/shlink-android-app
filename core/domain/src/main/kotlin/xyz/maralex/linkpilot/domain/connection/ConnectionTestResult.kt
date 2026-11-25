package xyz.maralex.linkpilot.domain.connection

sealed interface ConnectionTestResult {
    data object Connected : ConnectionTestResult
    data object Unauthorized : ConnectionTestResult
    data object CredentialUnavailable : ConnectionTestResult
    data object Forbidden : ConnectionTestResult
    data object Unreachable : ConnectionTestResult
    data object NetworkError : ConnectionTestResult
    data object DnsError : ConnectionTestResult
    data object TlsError : ConnectionTestResult
    data object Timeout : ConnectionTestResult
    data class ApiError(
        val status: Int,
        val title: String?,
        val detail: String?,
    ) : ConnectionTestResult
}

fun interface ShlinkConnectionTester {
    suspend fun test(profile: ConnectionProfile, apiKey: String): ConnectionTestResult
}
