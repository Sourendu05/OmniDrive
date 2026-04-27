package org.sourendu.omnidrive.data.api

import kotlinx.serialization.Serializable

@Serializable
data class DriveFile(
    val id: String,
    val name: String = "",
    val mimeType: String = "",
    val size: String? = null,
    val md5Checksum: String? = null,
    val modifiedTime: String? = null,
    val createdTime: String? = null,
    val thumbnailLink: String? = null,
    val webViewLink: String? = null,
    val webContentLink: String? = null,
    val parents: List<String>? = null
)

@Serializable
data class DriveFileList(
    val files: List<DriveFile>,
    val nextPageToken: String? = null
)

@Serializable
data class DriveStorageQuota(
    val limit: String? = null,
    val usage: String = "0",
    val usageInDrive: String? = null
)

@Serializable
data class DriveUser(
    val emailAddress: String,
    val displayName: String,
    val photoLink: String? = null
)

@Serializable
data class DriveAboutResponse(
    val storageQuota: DriveStorageQuota,
    val user: DriveUser
)

@Serializable
data class DriveFileCreateRequest(
    val name: String,
    val mimeType: String,
    val parents: List<String>? = null
)

@Serializable
data class DriveFileUpdateRequest(
    val name: String? = null
)

/**
 * Represents a resumable upload session that can be persisted
 * to resume uploads after app kill or crash.
 */
data class UploadSession(
    val uri: String,
    val fileName: String,
    val totalBytes: Long,
    val accountId: String
)
