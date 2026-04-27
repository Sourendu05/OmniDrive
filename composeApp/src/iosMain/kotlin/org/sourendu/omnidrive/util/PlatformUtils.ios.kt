package org.sourendu.omnidrive.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_MD5
import platform.CoreCrypto.CC_MD5_DIGEST_LENGTH
import platform.UIKit.UIDevice
import platform.Foundation.NSURL
import platform.Foundation.NSData
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication
import platform.Foundation.NSFileManager
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
actual fun computeMD5(data: ByteArray): String {
    if (data.isEmpty()) return ""
    val digest = UByteArray(CC_MD5_DIGEST_LENGTH)
    data.usePinned { pinnedData ->
        digest.usePinned { pinnedDigest ->
            CC_MD5(pinnedData.addressOf(0), data.size.toUInt(), pinnedDigest.addressOf(0))
        }
    }
    return digest.joinToString("") {
        it.toString(16).padStart(2, '0')
    }
}

actual fun getDeviceId(): String {
    return UIDevice.currentDevice.identifierForVendor?.UUIDString ?: "unknown_ios_device"
}

actual fun openUrl(url: String) {
    val nsUrl = NSURL.URLWithString(url)
    if (nsUrl != null) {
        UIApplication.sharedApplication.openURL(nsUrl)
    }
}

@OptIn(ExperimentalForeignApi::class)
actual suspend fun saveFileToDisk(name: String, bytes: ByteArray) {
    val fileManager = NSFileManager.defaultManager
    val paths = fileManager.URLsForDirectory(NSDocumentDirectory, inDomains = NSUserDomainMask)
    val documentDir = paths.first() as NSURL
    val fileUrl = documentDir.URLByAppendingPathComponent(name)
    
    if (fileUrl != null) {
        val path = fileUrl.path
        if (path != null) {
            bytes.usePinned { pinned ->
                val nsData = NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
                nsData.writeToFile(path, atomically = true)
            }
        }
    }
}
