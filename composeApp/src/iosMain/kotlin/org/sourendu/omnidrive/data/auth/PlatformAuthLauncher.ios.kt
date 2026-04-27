package org.sourendu.omnidrive.data.auth

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.Foundation.NSURL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import platform.UIKit.UIApplication
import platform.UIKit.UIWindowScene
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.darwin.NSObject

import platform.UIKit.UIWindow

var authSession: platform.AuthenticationServices.ASWebAuthenticationSession? = null

actual class PlatformAuthLauncher {
    actual suspend fun launchAndGetCode(authUrl: String, defaultRedirectUri: String): OAuthCodeResult {
        val code = suspendCancellableCoroutine { continuation ->
            val nsUrl = NSURL(string = authUrl)!!
            val callbackScheme = defaultRedirectUri.substringBefore(":")

            val session = platform.AuthenticationServices.ASWebAuthenticationSession(
                uRL = nsUrl,
                callbackURLScheme = callbackScheme
            ) { callbackUrl, error ->
                authSession = null
                if (error != null) {
                    continuation.resumeWithException(Exception(error.localizedDescription))
                    return@ASWebAuthenticationSession
                }
                
                val code = callbackUrl?.query
                    ?.split("&")
                    ?.firstOrNull { it.startsWith("code=") }
                    ?.removePrefix("code=") ?: ""
                    
                continuation.resume(code)
            }
            
            val presentationContextProvider = object : NSObject(), ASWebAuthenticationPresentationContextProvidingProtocol {
                override fun presentationAnchorForWebAuthenticationSession(
                    session: platform.AuthenticationServices.ASWebAuthenticationSession
                ): platform.UIKit.UIWindow {
                    return UIApplication.sharedApplication.windows.firstOrNull() as? UIWindow ?: UIWindow()
                }
            }
            
            session.presentationContextProvider = presentationContextProvider
            session.prefersEphemeralWebBrowserSession = false
            
            authSession = session
            session.start()
            
            continuation.invokeOnCancellation {
                authSession?.cancel()
                authSession = null
            }
        }
        return OAuthCodeResult(code = code, redirectUri = defaultRedirectUri)
    }
}
