package org.sourendu.omnidrive.util

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.darwin.NSObject
import platform.UIKit.UIApplication
import platform.Foundation.NSURL
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfURL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.posix.memcpy
import kotlin.coroutines.resume

private var activeDelegate: Any? = null

actual class PlatformFilePicker {
    @OptIn(ExperimentalForeignApi::class)
    actual suspend fun pickFile(): PickedFile? = suspendCancellableCoroutine { continuation ->
        val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(
                controller: UIDocumentPickerViewController,
                didPickDocumentsAtURLs: List<*>
            ) {
                val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                if (url != null) {
                    val nsData = NSData.dataWithContentsOfURL(url)
                    if (nsData != null) {
                        val bytes = ByteArray(nsData.length.toInt())
                        bytes.usePinned { pinned ->
                            memcpy(pinned.addressOf(0), nsData.bytes, nsData.length)
                        }
                        val name = url.lastPathComponent ?: "unknown_file"
                        activeDelegate = null
                        continuation.resume(PickedFile(name, bytes, "application/octet-stream"))
                        return
                    }
                }
                activeDelegate = null
                continuation.resume(null)
            }

            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                activeDelegate = null
                continuation.resume(null)
            }
        }
        
        activeDelegate = delegate
        
        val picker = UIDocumentPickerViewController(documentTypes = listOf("public.data"), inMode = platform.UIKit.UIDocumentPickerMode.UIDocumentPickerModeImport)
        picker.delegate = delegate
        
        val rootViewController = UIApplication.sharedApplication.keyWindow?.rootViewController
        rootViewController?.presentViewController(picker, animated = true, completion = null)
        
        continuation.invokeOnCancellation {
            activeDelegate = null
        }
    }
}
