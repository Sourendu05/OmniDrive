package org.sourendu.omnidrive.data.repository

import io.github.aakira.napier.Napier
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.local.TokenStorage
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.OmniDriveIndex

class IndexRepository(
    private val driveApi: DriveApiClient,
    private val tokenStorage: TokenStorage
) {
    private val INDEX_FILENAME = "_omnidrive_index.json"
    
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Load index from primary account's Drive
    suspend fun loadIndex(primaryAccount: ConnectedAccount): OmniDriveIndex? {
        val token = tokenStorage.getToken(primaryAccount.id) ?: return null
        
        try {
            // Find the index file in OmniDrive/ folder
            val files = driveApi.searchFiles(
                folderId = primaryAccount.omnidriveFolderId,
                query = "name='$INDEX_FILENAME' and '${primaryAccount.omnidriveFolderId}' in parents and trashed=false",
                accessToken = token.accessToken
            )
            val indexFile = files.firstOrNull() ?: return null
            
            val content = driveApi.downloadFileAsText(indexFile.id, token.accessToken)
            return json.decodeFromString<OmniDriveIndex>(content)
        } catch (e: Exception) {
            Napier.e("Failed to load index file", e)
            return null
        }
    }

    // Save index to primary account's Drive
    suspend fun saveIndex(index: OmniDriveIndex, primaryAccount: ConnectedAccount) {
        val token = tokenStorage.getToken(primaryAccount.id)
            ?: throw IllegalStateException("No token for primary account")
            
        val jsonString = json.encodeToString(index)
        val jsonBytes = jsonString.encodeToByteArray()
        
        // Check if index file already exists
        val existing = driveApi.searchFiles(
            folderId = primaryAccount.omnidriveFolderId,
            query = "name='$INDEX_FILENAME' and '${primaryAccount.omnidriveFolderId}' in parents and trashed=false",
            accessToken = token.accessToken
        ).firstOrNull()
        
        if (existing != null) {
            // Update existing file
            driveApi.updateFileContent(
                fileId = existing.id,
                content = jsonBytes,
                mimeType = "application/json",
                accessToken = token.accessToken
            )
        } else {
            // Create new index file
            driveApi.uploadFile(
                fileName = INDEX_FILENAME,
                content = jsonBytes,
                mimeType = "application/json",
                parentFolderId = primaryAccount.omnidriveFolderId,
                accessToken = token.accessToken
            )
        }
    }
}
