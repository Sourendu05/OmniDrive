@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.domain.model

import kotlin.time.Instant
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class SerializationTest {

    @Test
    fun testOmniDriveIndexSerializationRoundtrip() {
        val file1 = VirtualFile(
            id = "file_123",
            name = "resume.pdf",
            virtualPath = "/Documents/resume.pdf",
            driveFileId = "drive_123",
            accountId = "acc_123",
            mimeType = "application/pdf",
            size = 1024L,
            modifiedAt = Instant.parse("2023-01-01T12:00:00Z"),
            createdAt = Instant.parse("2023-01-01T12:00:00Z"),
            md5Checksum = "abc123hash",
            isFolder = false
        )

        val originalIndex = OmniDriveIndex(
            version = 1L,
            schemaVersion = 1,
            files = listOf(file1),
            lastModifiedAt = Instant.parse("2023-01-01T12:05:00Z"),
            lastModifiedByDeviceId = "device_123"
        )

        // Serialize
        val jsonString = Json.encodeToString(originalIndex)
        
        // Deserialize
        val deserializedIndex = Json.decodeFromString<OmniDriveIndex>(jsonString)

        // Verify
        assertEquals(originalIndex, deserializedIndex)
    }
}
