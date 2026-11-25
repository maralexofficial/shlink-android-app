package xyz.maralex.linkpilot.domain.connection

class CredentialUnavailableException : IllegalStateException(
    "The saved API key cannot be decrypted. Please enter the API key again.",
)
