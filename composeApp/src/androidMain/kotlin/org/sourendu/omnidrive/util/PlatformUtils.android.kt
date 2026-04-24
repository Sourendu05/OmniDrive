package org.sourendu.omnidrive.util

import com.russhwolf.settings.Settings
import java.security.MessageDigest
import java.util.UUID

actual fun computeMD5(data: ByteArray): String {
    val md = MessageDigest.getInstance("MD5")
    val digest = md.digest(data)
    return digest.joinToString("") { "%02x".format(it) }
}

actual fun getDeviceId(): String {
    // Persist the device ID across app restarts using multiplatform-settings.
    // This ensures the VFS index always records the same device ID for this installation.
    val settings = Settings()
    val key = "omnidrive_device_id"
    val existing = settings.getStringOrNull(key)
    if (existing != null) return existing
    val newId = UUID.randomUUID().toString()
    settings.putString(key, newId)
    return newId
}
