package org.sourendu.omnidrive.data.auth

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.refTo
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSData
import platform.Foundation.base64EncodedStringWithOptions
import platform.Foundation.create
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
actual suspend fun generateCodeVerifier(): String {
    val bytes = ByteArray(32)
    var nsString = ""
    bytes.usePinned { pinned ->
        SecRandomCopyBytes(kSecRandomDefault, bytes.size.convert(), pinned.addressOf(0))
        val data = NSData.create(bytes = pinned.addressOf(0), length = bytes.size.convert())
        nsString = data.base64EncodedStringWithOptions(0u)
            .replace("+", "-")
            .replace("/", "_")
            .replace("=", "")
    }
    return nsString
}

@OptIn(ExperimentalForeignApi::class)
actual suspend fun sha256Base64Url(input: String): String {
    val bytes = input.encodeToByteArray()
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
    
    var nsString = ""
    bytes.usePinned { inputPinned ->
        digest.usePinned { digestPinned ->
            CC_SHA256(inputPinned.addressOf(0), bytes.size.convert(), digestPinned.addressOf(0))
            
            val data = NSData.create(bytes = digestPinned.addressOf(0), length = digest.size.convert())
            nsString = data.base64EncodedStringWithOptions(0u)
                .replace("+", "-")
                .replace("/", "_")
                .replace("=", "")
        }
    }
    
    return nsString
}
