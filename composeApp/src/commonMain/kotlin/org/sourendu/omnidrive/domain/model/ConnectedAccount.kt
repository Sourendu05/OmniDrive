package org.sourendu.omnidrive.domain.model

import kotlinx.serialization.Serializable

/**
 * Represents a single Google Drive account connected to OmniDrive.
 */
@Serializable
data class ConnectedAccount(
    val id: String,
    val email: String,
    val displayName: String,
    val profilePictureUrl: String? = null,
    val omnidriveFolderId: String,
    val quotaUsed: Long = 0L,
    val quotaTotal: Long = 0L,
    val color: String,
    val isPrimary: Boolean = false,
    val isTokenValid: Boolean = true
)

val ConnectedAccount.freeSpace: Long
    get() = quotaTotal - quotaUsed

val ConnectedAccount.usagePercent: Float
    get() = if (quotaTotal == 0L) 0f else (quotaUsed.toFloat() / quotaTotal.toFloat())
