package org.sourendu.omnidrive.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.swing.JFileChooser

actual class PlatformFilePicker {
    actual suspend fun pickFile(): PickedFile? {
        return withContext(Dispatchers.IO) {
            val fileChooser = JFileChooser(System.getProperty("user.home"))
            val result = fileChooser.showOpenDialog(null)
            if (result == JFileChooser.APPROVE_OPTION) {
                val file = fileChooser.selectedFile
                val bytes = file.readBytes()
                val mimeType = java.nio.file.Files.probeContentType(file.toPath()) ?: "application/octet-stream"
                PickedFile(file.name, bytes, mimeType)
            } else {
                null
            }
        }
    }
}
