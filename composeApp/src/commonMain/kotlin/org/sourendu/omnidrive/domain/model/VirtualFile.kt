@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.domain.model

import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable

/**
 * Represents a single file or folder in the unified OmniDrive virtual filesystem.
 */
@Serializable
data class VirtualFile(
    val id: String,
    val name: String,
    val virtualPath: String,
    val driveFileId: String,
    val accountId: String,
    val mimeType: String,
    val size: Long,
    val modifiedAt: Instant,
    val createdAt: Instant,
    val md5Checksum: String? = null,
    val isFolder: Boolean = false,
    val thumbnailUrl: String? = null,
    val webViewLink: String? = null
)

val VirtualFile.extension: String
    get() = name.substringAfterLast('.', "")

val VirtualFile.parent: String
    get() = virtualPath.substringBeforeLast('/', "")
