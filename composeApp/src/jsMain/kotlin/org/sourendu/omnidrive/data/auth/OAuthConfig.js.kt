package org.sourendu.omnidrive.data.auth

actual class OAuthConfig actual constructor() {

    actual val clientId: String = WEB_CLIENT_ID

    actual val redirectUri: String = "http://localhost:8080/oauth2callback"

    // Web uses PKCE — client secret is not used in the browser flow
    actual val clientSecret: String? = null

    companion object {
        // TODO: Paste your Web OAuth 2.0 Client ID here.
        // Steps:
        //   1. Go to https://console.cloud.google.com/apis/credentials
        //   2. Create (or select) an OAuth 2.0 client → Application type: Web application
        //   3. Add "http://localhost:8080/oauth2callback" to Authorised redirect URIs
        //   4. Copy the "Client ID" value (ends in .apps.googleusercontent.com)
        //   5. Replace the empty string below with that value.
        private const val WEB_CLIENT_ID = ""
    }
}
