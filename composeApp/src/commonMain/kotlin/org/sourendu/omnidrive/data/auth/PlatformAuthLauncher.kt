package org.sourendu.omnidrive.data.auth

expect class PlatformAuthLauncher() {
    suspend fun launchAndGetCode(authUrl: String): String
}
