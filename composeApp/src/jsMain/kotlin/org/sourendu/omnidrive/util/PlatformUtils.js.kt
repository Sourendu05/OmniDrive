package org.sourendu.omnidrive.util

import kotlinx.browser.window
import kotlinx.browser.document
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag
import org.khronos.webgl.Int8Array

actual fun computeMD5(data: ByteArray): String {
    return MD5.compute(data)
}

actual fun getDeviceId(): String {
    val key = "omnidrive_device_id"
    val existing = window.localStorage.getItem(key)
    if (existing != null) return existing
    // Generate a simple UUID-like string
    val chars = "0123456789abcdef"
    val segments = intArrayOf(8, 4, 4, 4, 12)
    val id = segments.joinToString("-") { len ->
        (1..len).map { chars.random() }.joinToString("")
    }
    window.localStorage.setItem(key, id)
    return id
}

actual fun openUrl(url: String) {
    window.open(url, "_blank")
}

actual suspend fun saveFileToDisk(name: String, bytes: ByteArray) {
    val int8Array = Int8Array(bytes.toTypedArray())
    val blob = Blob(arrayOf(int8Array), BlobPropertyBag(type = "application/octet-stream"))
    val url = URL.createObjectURL(blob)
    val a = document.createElement("a") as HTMLAnchorElement
    a.href = url
    a.download = name
    document.body?.appendChild(a)
    a.click()
    document.body?.removeChild(a)
    URL.revokeObjectURL(url)
}
