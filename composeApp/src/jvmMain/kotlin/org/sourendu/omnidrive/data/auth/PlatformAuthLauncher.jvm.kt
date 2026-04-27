package org.sourendu.omnidrive.data.auth

import io.ktor.server.application.call
import io.ktor.server.engine.embeddedServer
import io.ktor.server.cio.CIO
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.suspendCancellableCoroutine
import java.awt.Desktop
import java.net.URI
import kotlin.coroutines.resume

actual class PlatformAuthLauncher {
    actual suspend fun launchAndGetCode(authUrl: String, defaultRedirectUri: String): OAuthCodeResult {
        val code = suspendCancellableCoroutine { continuation ->
            val server = embeddedServer(CIO, port = 8080) {
                routing {
                    get("/oauth2callback") {
                        val code = call.request.queryParameters["code"] ?: ""
                        call.respondText("Authentication successful! You can safely close this tab and return to OmniDrive.")
                        continuation.resume(code)
                    }
                }
            }.start(wait = false)
            
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI(authUrl))
            } else {
                println("Please manually open this URL in your browser to log in:\n$authUrl")
            }
            
            continuation.invokeOnCancellation {
                server.stop(0, 0)
            }
        }
        Thread.sleep(500)
        return OAuthCodeResult(code = code, redirectUri = defaultRedirectUri)
    }
}
