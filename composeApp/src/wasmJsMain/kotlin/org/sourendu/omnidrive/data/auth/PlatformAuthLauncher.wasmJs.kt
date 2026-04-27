package org.sourendu.omnidrive.data.auth

actual class PlatformAuthLauncher {
    actual suspend fun launchAndGetCode(authUrl: String, defaultRedirectUri: String): OAuthCodeResult {
        throw UnsupportedOperationException("OAuth browser launch not yet implemented for WasmJS browser target")
    }
}
