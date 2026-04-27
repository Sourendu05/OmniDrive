@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.domain.model

import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable

/**
 * The serializable representation of the entire virtual filesystem.
 */
@Serializable
data class OmniDriveIndex(
    val version: Long,
    val schemaVersion: Int = 1,
    val files: List<VirtualFile>,
    val lastModifiedAt: Instant,
    val lastModifiedByDeviceId: String
)
