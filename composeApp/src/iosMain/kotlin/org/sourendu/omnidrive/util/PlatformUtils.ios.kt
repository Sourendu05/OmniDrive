package org.sourendu.omnidrive.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_MD5
import platform.CoreCrypto.CC_MD5_DIGEST_LENGTH
import platform.UIKit.UIDevice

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
