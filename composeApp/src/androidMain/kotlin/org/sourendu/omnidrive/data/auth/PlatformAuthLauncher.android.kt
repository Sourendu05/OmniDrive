package org.sourendu.omnidrive.data.auth

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resumeWithException

actual class PlatformAuthLauncher {
    actual suspend fun launchAndGetCode(authUrl: String): String {
        return suspendCancellableCoroutine { continuation ->
            val activity = ActivityProvider.currentActivity?.get()
            if (activity == null) {
                continuation.resumeWithException(IllegalStateException("No current activity found"))
                return@suspendCancellableCoroutine
            }
            
            OAuthResultHolder.continuation = continuation
            
            val customTabsIntent = CustomTabsIntent.Builder().build()
            customTabsIntent.launchUrl(activity, Uri.parse(authUrl))
            
            continuation.invokeOnCancellation {
                OAuthResultHolder.continuation = null
            }
        }
    }
}
