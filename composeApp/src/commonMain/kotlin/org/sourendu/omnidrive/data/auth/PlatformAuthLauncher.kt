package org.sourendu.omnidrive.data.auth

data class OAuthCodeResult(val code: String, val redirectUri: String)

expect class PlatformAuthLauncher() {
    suspend fun launchAndGetCode(authUrl: String, defaultRedirectUri: String): OAuthCodeResult
}
