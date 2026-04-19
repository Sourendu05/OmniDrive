package org.sourendu.omnidrive.data.auth

import org.sourendu.omnidrive.BuildConfig

actual class OAuthConfig actual constructor() {

    actual val clientId: String = BuildConfig.GOOGLE_CLIENT_ID

    actual val redirectUri: String = run {
        val id = BuildConfig.GOOGLE_CLIENT_ID
        if (id.isNotBlank()) {
            // Reverse the client-ID dot segments to form the custom URI scheme
            // e.g. "123-abc.apps.googleusercontent.com"
            //   → "com.googleusercontent.apps.123-abc://oauth2redirect"
            id.split(".").reversed().joinToString(".") + "://oauth2redirect"
        } else {
            "com.googleusercontent.apps.placeholder://oauth2redirect"
        }
    }

    // Desktop / PKCE flows do not use a client secret
    actual val clientSecret: String? = null
}
