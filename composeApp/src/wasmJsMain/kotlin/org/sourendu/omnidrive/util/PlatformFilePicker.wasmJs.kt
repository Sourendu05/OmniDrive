package org.sourendu.omnidrive.util

import kotlinx.browser.document
import kotlinx.coroutines.suspendCancellableCoroutine
import org.w3c.dom.HTMLInputElement
import org.w3c.files.FileReader
import org.w3c.files.get
import kotlin.coroutines.resume

actual class PlatformFilePicker {
    actual suspend fun pickFile(): PickedFile? = suspendCancellableCoroutine { continuation ->
        val input = document.createElement("input") as HTMLInputElement
        input.type = "file"
        
        input.onchange = {
            val file = input.files?.get(0)
            if (file != null) {
                val reader = FileReader()
                reader.onload = { _ ->
                    try {
                        val result = reader.result
                        if (result != null) {
                            // In WasmJS, FileReader.result with readAsArrayBuffer returns an ArrayBuffer
                            // We use readAsDataURL and parse the base64 instead for WasmJS compatibility
                            val dataUrl = result.toString()
                            val base64 = dataUrl.substringAfter(",")
                            val bytes = decodeBase64(base64)
                            continuation.resume(PickedFile(file.name, bytes, file.type))
                        } else {
                            continuation.resume(null)
                        }
                    } catch (e: Exception) {
                        continuation.resume(null)
                    }
                }
                reader.onerror = {
                    continuation.resume(null)
                }
                // Use readAsDataURL for WasmJS compatibility (avoids ArrayBuffer interop issues)
                reader.readAsDataURL(file)
            } else {
                continuation.resume(null)
            }
        }
        
        input.click()
    }

    private fun decodeBase64(input: String): ByteArray {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val cleanInput = input.filter { it in chars || it == '=' }
        val output = mutableListOf<Byte>()
        var i = 0
        while (i < cleanInput.length) {
            val a = chars.indexOf(cleanInput[i])
            val b = if (i + 1 < cleanInput.length) chars.indexOf(cleanInput[i + 1]) else 0
            val c = if (i + 2 < cleanInput.length && cleanInput[i + 2] != '=') chars.indexOf(cleanInput[i + 2]) else -1
            val d = if (i + 3 < cleanInput.length && cleanInput[i + 3] != '=') chars.indexOf(cleanInput[i + 3]) else -1
            
            output.add(((a shl 2) or (b shr 4)).toByte())
            if (c != -1) output.add((((b and 0xF) shl 4) or (c shr 2)).toByte())
            if (d != -1) output.add((((c and 0x3) shl 6) or d).toByte())
            
            i += 4
        }
        return output.toByteArray()
    }
}
