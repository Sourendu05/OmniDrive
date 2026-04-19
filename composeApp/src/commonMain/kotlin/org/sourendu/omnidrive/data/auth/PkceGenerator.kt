package org.sourendu.omnidrive.data.auth

expect suspend fun generateCodeVerifier(): String

expect suspend fun sha256Base64Url(input: String): String

data class PkceChallenge(
    val codeVerifier: String,
    val codeChallenge: String,
    val codeChallengeMethod: String = "S256"
)

suspend fun createPkceChallenge(): PkceChallenge {
    val verifier = generateCodeVerifier()
    val challenge = sha256Base64Url(verifier)
    return PkceChallenge(verifier, challenge)
}
