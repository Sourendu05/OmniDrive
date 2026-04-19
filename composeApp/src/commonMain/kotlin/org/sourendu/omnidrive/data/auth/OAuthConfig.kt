package org.sourendu.omnidrive.data.auth

expect class OAuthConfig() {
    val clientId: String
    val redirectUri: String
    val clientSecret: String?
}
