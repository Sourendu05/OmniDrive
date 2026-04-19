package org.sourendu.omnidrive.data.auth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

actual suspend fun generateCodeVerifier(): String {
    val bytes = ByteArray(32)
    SecureRandom().nextBytes(bytes)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}

actual suspend fun sha256Base64Url(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}
