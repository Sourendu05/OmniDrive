package org.sourendu.omnidrive.data.auth

actual class OAuthConfig actual constructor() {

    actual val clientId: String = resolveClientId()

    actual val redirectUri: String = "http://localhost:8080/oauth2callback"

    // Desktop uses PKCE — no client secret needed
    actual val clientSecret: String? = null

    companion object {
        // TODO: Paste your Desktop OAuth 2.0 Client ID here.
        // Steps:
        //   1. Go to https://console.cloud.google.com/apis/credentials
        //   2. Create (or select) an OAuth 2.0 client → Application type: Desktop app
        //   3. Copy the "Client ID" value (ends in .apps.googleusercontent.com)
        //   4. Either set the environment variable below OR replace the fallback constant.
        private const val DESKTOP_CLIENT_ID = ""

        private const val ENV_VAR = "OMNIDRIVE_GOOGLE_CLIENT_ID_DESKTOP"

        fun resolveClientId(): String =
            System.getenv(ENV_VAR)?.takeIf { it.isNotBlank() }
                ?: DESKTOP_CLIENT_ID
    }
}
