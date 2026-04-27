package org.sourendu.omnidrive.data.auth

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import io.github.aakira.napier.Napier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Android OAuth launcher using a loopback HTTP server.
 *
 * Google's OAuth 2.0 policy prohibits custom URI scheme redirects on Android.
 * Instead, we start a loopback server and use http://127.0.0.1:<port> as the
 * redirect URI. Only Desktop-type OAuth client IDs allow this automatically.
 */
actual class PlatformAuthLauncher {

    actual suspend fun launchAndGetCode(authUrl: String, defaultRedirectUri: String): OAuthCodeResult {
        return withContext(Dispatchers.IO) {
            // 1. Start a loopback server on a random available port
            val serverSocket = ServerSocket(0)
            val port = serverSocket.localPort
            val loopbackRedirectUri = "http://127.0.0.1:$port"

            Napier.d("OAuth: Loopback server started on port $port")

            // 2. Replace the redirect_uri in the auth URL.
            // Ktor's URLBuilder percent-encodes the value (http%3A%2F%2F127.0.0.1)
            // so we must match that exact encoding, NOT android.net.Uri.encode()
            // which leaves colons and slashes literal.
            val encodedDefault = URLEncoder.encode(defaultRedirectUri, "UTF-8")
            val encodedLoopback = URLEncoder.encode(loopbackRedirectUri, "UTF-8")
            val modifiedAuthUrl = authUrl.replace(
                "redirect_uri=$encodedDefault",
                "redirect_uri=$encodedLoopback"
            )

            Napier.d("OAuth: Default redirect: $defaultRedirectUri")
            Napier.d("OAuth: Loopback redirect: $loopbackRedirectUri")
            Napier.d("OAuth: URL contains replacement target: ${authUrl.contains("redirect_uri=$encodedDefault")}")

            // 3. Open Chrome Custom Tab on the main thread
            withContext(Dispatchers.Main) {
                val activity = ActivityProvider.currentActivity?.get()
                    ?: throw IllegalStateException("No current activity found for OAuth")
                val customTabsIntent = CustomTabsIntent.Builder().build()
                customTabsIntent.launchUrl(activity, Uri.parse(modifiedAuthUrl))
            }

            // 4. Wait for the redirect (blocking on IO thread)
            try {
                val code = waitForAuthCode(serverSocket)
                Napier.d("OAuth: Received auth code successfully")
                OAuthCodeResult(code = code, redirectUri = loopbackRedirectUri)
            } finally {
                try { serverSocket.close() } catch (_: Exception) {}
            }
        }
    }

    /**
     * Blocks until the browser redirects to our loopback server,
     * then extracts the authorization code from the query parameters.
     */
    private fun waitForAuthCode(serverSocket: ServerSocket): String {
        val socket = serverSocket.accept()
        val reader = BufferedReader(InputStreamReader(socket.getInputStream()))

        // Read the HTTP request line: "GET /?code=XXX&state=YYY HTTP/1.1"
        val requestLine = reader.readLine() ?: throw Exception("Empty request from browser redirect")
        Napier.d("OAuth: Received request: $requestLine")

        // Parse query parameters from the request URI
        val uri = requestLine.split(" ").getOrNull(1) ?: throw Exception("Malformed HTTP request")
        val queryString = uri.substringAfter("?", "")
        val params = parseQueryString(queryString)

        // Check for error
        val error = params["error"]
        if (error != null) {
            sendHtmlResponse(socket, "Authentication failed: $error. You can close this tab.")
            throw Exception("OAuth error: $error")
        }

        val code = params["code"] ?: run {
            sendHtmlResponse(socket, "Authentication failed: no code received. You can close this tab.")
            throw Exception("No authorization code in redirect")
        }

        // Send success response to browser
        sendHtmlResponse(socket, """
            <div style="font-family:sans-serif;text-align:center;padding:48px">
                <h2 style="color:#01696F">&#10003; Authentication Successful</h2>
                <p>You can close this tab and return to OmniDrive.</p>
            </div>
        """.trimIndent())

        return code
    }

    private fun sendHtmlResponse(socket: java.net.Socket, body: String) {
        try {
            val html = "<html><body>$body</body></html>"
            val response = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: ${html.toByteArray().size}\r\n" +
                "Connection: close\r\n" +
                "\r\n" +
                html
            socket.getOutputStream().write(response.toByteArray())
            socket.getOutputStream().flush()
            socket.close()
        } catch (e: Exception) {
            Napier.e("OAuth: Failed to send response to browser", e)
        }
    }

    private fun parseQueryString(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split("&").associate { param ->
            val parts = param.split("=", limit = 2)
            val key = URLDecoder.decode(parts[0], "UTF-8")
            val value = if (parts.size > 1) URLDecoder.decode(parts[1], "UTF-8") else ""
            key to value
        }
    }
}
