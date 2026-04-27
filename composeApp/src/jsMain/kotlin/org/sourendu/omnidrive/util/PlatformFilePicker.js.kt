package org.sourendu.omnidrive.util

import kotlinx.browser.document
import kotlinx.coroutines.suspendCancellableCoroutine
import org.w3c.dom.HTMLInputElement
import org.w3c.files.FileReader
import org.w3c.files.get
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import kotlin.coroutines.resume

actual class PlatformFilePicker {
    actual suspend fun pickFile(): PickedFile? = suspendCancellableCoroutine { continuation ->
        val input = document.createElement("input") as HTMLInputElement
        input.type = "file"
        
        input.onchange = {
            val file = input.files?.get(0)
            if (file != null) {
                val reader = FileReader()
                reader.onload = { event ->
                    val arrayBuffer = event.target.asDynamic().result as ArrayBuffer
                    val int8Array = Int8Array(arrayBuffer)
                    val length = int8Array.length
                    val bytes = ByteArray(length)
                    for (i in 0 until length) {
                        bytes[i] = int8Array.asDynamic()[i] as Byte
                    }
                    continuation.resume(PickedFile(file.name, bytes, file.type))
                }
                reader.onerror = {
                    continuation.resume(null)
                }
                reader.readAsArrayBuffer(file)
            } else {
                continuation.resume(null)
            }
        }
        
        input.click()
    }
}
