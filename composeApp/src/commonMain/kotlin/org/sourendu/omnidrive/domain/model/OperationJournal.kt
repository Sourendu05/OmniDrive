@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.domain.model

import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable

@Serializable
enum class JournalStatus { PENDING, SUCCESS, FAILED, RETRYING }

@Serializable
enum class OperationType {
    UPLOAD, DOWNLOAD, DELETE, RENAME, MOVE, COPY,
    CREATE_FOLDER, SYNC_INDEX, REFRESH_TOKEN
}

/**
 * Represents an operation in the operation journal.
 */
@Serializable
data class JournalEntry(
    val id: String,
    val type: OperationType,
    val status: JournalStatus,
    val virtualPath: String,
    val accountId: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val bytesTotal: Long? = null,
    val bytesTransferred: Long? = null
)

val JournalEntry.progress: Float
    get() = if (bytesTotal == null || bytesTotal == 0L) 0f
    else (bytesTransferred ?: 0L).toFloat() / bytesTotal.toFloat()
