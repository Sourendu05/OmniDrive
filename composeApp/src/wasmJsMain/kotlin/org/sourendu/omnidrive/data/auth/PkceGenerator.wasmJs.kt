package org.sourendu.omnidrive.data.auth

actual suspend fun generateCodeVerifier(): String {
    throw UnsupportedOperationException("OAuth not yet supported on Web")
}

actual suspend fun sha256Base64Url(input: String): String {
    throw UnsupportedOperationException("OAuth not yet supported on Web")
}
