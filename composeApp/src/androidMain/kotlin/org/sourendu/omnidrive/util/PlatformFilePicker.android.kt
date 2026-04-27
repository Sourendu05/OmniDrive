package org.sourendu.omnidrive.util

import android.content.Intent
import kotlinx.coroutines.suspendCancellableCoroutine
import org.sourendu.omnidrive.data.auth.ActivityProvider
import kotlin.coroutines.resumeWithException

actual class PlatformFilePicker {
    actual suspend fun pickFile(): PickedFile? {
        return suspendCancellableCoroutine { continuation ->
            val activity = ActivityProvider.currentActivity?.get()
            if (activity == null) {
                continuation.resumeWithException(IllegalStateException("No activity context available"))
                return@suspendCancellableCoroutine
            }
            
            FilePickerResultHolder.continuation = continuation
            val intent = Intent(activity, FilePickerActivity::class.java)
            activity.startActivity(intent)
            
            continuation.invokeOnCancellation {
                FilePickerResultHolder.continuation = null
            }
        }
    }
}
