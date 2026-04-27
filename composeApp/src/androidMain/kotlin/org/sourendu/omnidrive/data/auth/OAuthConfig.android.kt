package org.sourendu.omnidrive.data.auth

import org.sourendu.omnidrive.BuildConfig

/**
 * Android OAuth config using a **Desktop** type client ID.
 *
 * We use a Desktop client ID because:
 * - Google blocks custom URI scheme redirects on Android
 * - We use a loopback HTTP server (http://127.0.0.1:<port>) as redirect
 * - Only Desktop-type clients automatically allow loopback redirects
 *   on any port without pre-registration in Google Cloud Console
 * - Desktop clients require a client_secret for the token exchange
 */
actual class OAuthConfig actual constructor() {

    actual val clientId: String = BuildConfig.GOOGLE_CLIENT_ID

    // Placeholder — the actual redirect URI (with dynamic port) is set by
    // PlatformAuthLauncher at runtime. OAuthManager uses the returned
    // OAuthCodeResult.redirectUri for the token exchange.
    actual val redirectUri: String = "http://127.0.0.1"

    // Desktop clients require a client_secret for the token exchange
    actual val clientSecret: String? = BuildConfig.GOOGLE_CLIENT_SECRET.takeIf { it.isNotBlank() }
}
