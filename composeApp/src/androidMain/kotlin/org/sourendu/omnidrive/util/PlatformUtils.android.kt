package org.sourendu.omnidrive.util

import com.russhwolf.settings.Settings
import java.security.MessageDigest
import java.util.UUID
import android.content.Intent
import android.net.Uri
import android.os.Environment
import org.sourendu.omnidrive.data.auth.ActivityProvider
import java.io.File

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

actual fun openUrl(url: String) {
    val activity = ActivityProvider.currentActivity?.get() ?: return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    activity.startActivity(intent)
}

actual suspend fun saveFileToDisk(name: String, bytes: ByteArray) {
    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    val file = File(downloadsDir, name)
    file.writeBytes(bytes)
}
