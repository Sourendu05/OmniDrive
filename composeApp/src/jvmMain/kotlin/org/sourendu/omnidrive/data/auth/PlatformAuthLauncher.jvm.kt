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
    actual suspend fun launchAndGetCode(authUrl: String): String {
        return suspendCancellableCoroutine { continuation ->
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
        }.also {
            // Give the server a tiny bit of time to send the response before stopping
            // Note: In real life we'd launch a coroutine to delay stopping
            Thread.sleep(500)
        }
    }
}
