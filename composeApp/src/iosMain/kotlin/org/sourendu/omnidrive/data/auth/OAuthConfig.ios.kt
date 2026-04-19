package org.sourendu.omnidrive.data.auth

actual class OAuthConfig actual constructor() {

    actual val clientId: String = IOS_CLIENT_ID

    actual val redirectUri: String = run {
        if (IOS_CLIENT_ID.isNotBlank()) {
            // Reverse the client-ID dot segments to form the custom URI scheme
            // e.g. "123-abc.apps.googleusercontent.com"
            //   → "com.googleusercontent.apps.123-abc://oauthredirect"
            IOS_CLIENT_ID.split(".").reversed().joinToString(".") + "://oauthredirect"
        } else {
            "com.googleusercontent.apps.placeholder://oauthredirect"
        }
    }

    // Desktop / PKCE flows do not use a client secret
    actual val clientSecret: String? = null

    companion object {
        // TODO: Paste your iOS OAuth 2.0 Client ID here.
        // Steps:
        //   1. Go to https://console.cloud.google.com/apis/credentials
        //   2. Create (or select) an OAuth 2.0 client → Application type: iOS
        //   3. Copy the "Client ID" value (ends in .apps.googleusercontent.com)
        //   4. Replace the empty string below with that value.
        private const val IOS_CLIENT_ID = ""
    }
}
