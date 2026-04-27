package org.sourendu.omnidrive.util

import java.security.MessageDigest
import java.util.UUID
import java.io.File
import java.awt.Desktop
import java.net.URI
import javax.swing.JFileChooser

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

actual fun openUrl(url: String) {
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        Desktop.getDesktop().browse(URI(url))
    }
}

actual suspend fun saveFileToDisk(name: String, bytes: ByteArray) {
    val homeDir = System.getProperty("user.home")
    val fileChooser = JFileChooser(homeDir)
    fileChooser.selectedFile = File(name)
    val result = fileChooser.showSaveDialog(null)
    if (result == JFileChooser.APPROVE_OPTION) {
        val fileToSave = fileChooser.selectedFile
        fileToSave.writeBytes(bytes)
    }
}
