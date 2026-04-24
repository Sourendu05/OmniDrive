package org.sourendu.omnidrive.util

import java.security.MessageDigest
import java.util.UUID
import java.io.File

actual fun computeMD5(data: ByteArray): String {
    val md = MessageDigest.getInstance("MD5")
    val digest = md.digest(data)
    return digest.joinToString("") { "%02x".format(it) }
}

actual fun getDeviceId(): String {
    val deviceIdFile = File(System.getProperty("user.home"), ".omnidrive/device_id")
    if (deviceIdFile.exists()) {
        return deviceIdFile.readText()
    }
    deviceIdFile.parentFile?.mkdirs()
    val newId = UUID.randomUUID().toString()
    deviceIdFile.writeText(newId)
    return newId
}
