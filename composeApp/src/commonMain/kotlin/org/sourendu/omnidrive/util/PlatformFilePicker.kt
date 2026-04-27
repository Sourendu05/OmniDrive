package org.sourendu.omnidrive.util

data class PickedFile(val name: String, val bytes: ByteArray, val mimeType: String)

expect class PlatformFilePicker() {
    suspend fun pickFile(): PickedFile?
}
