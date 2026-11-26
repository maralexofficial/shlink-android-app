package xyz.maralex.linkpilot.core.data.connection
internal interface CredentialVault {
    fun encrypt(profileId: String, value: String): String
    fun decrypt(profileId: String, value: String): String
}
