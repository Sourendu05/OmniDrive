package org.sourendu.omnidrive.util

expect fun computeMD5(data: ByteArray): String

expect fun getDeviceId(): String

expect fun openUrl(url: String)
expect suspend fun saveFileToDisk(name: String, bytes: ByteArray)
