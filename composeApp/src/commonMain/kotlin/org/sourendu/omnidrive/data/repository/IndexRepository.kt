package org.sourendu.omnidrive.data.repository

import com.russhwolf.settings.Settings
import com.russhwolf.settings.set
import io.github.aakira.napier.Napier
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.local.TokenStorage
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.OmniDriveIndex

class IndexRepository(
    private val driveApi: DriveApiClient,
    private val tokenStorage: TokenStorage,
    private val settings: Settings
) {
    private val INDEX_FILENAME = "_omnidrive_index.json"
    private val CACHED_INDEX_KEY = "cached_omnidrive_index"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Load index from local cache first (instant, works offline).
     * Returns null if no cache exists yet.
     */
    fun loadCachedIndex(): OmniDriveIndex? {
        val jsonString = settings.getString(CACHED_INDEX_KEY, "")
        if (jsonString.isEmpty()) return null
        return try {
            json.decodeFromString<OmniDriveIndex>(jsonString)
        } catch (e: Exception) {
            Napier.e("Failed to parse cached index", e)
            null
        }
    }

    /**
     * Save index to local cache (instant, always succeeds).
     */
    fun saveCachedIndex(index: OmniDriveIndex) {
        try {
            settings[CACHED_INDEX_KEY] = json.encodeToString(index)
        } catch (e: Exception) {
            Napier.e("Failed to save cached index", e)
        }
    }

    /**
     * Load index from Drive (network required).
     * Also updates local cache on success.
     */
    suspend fun loadIndexFromDrive(primaryAccount: ConnectedAccount): OmniDriveIndex? {
        val token = tokenStorage.getToken(primaryAccount.id) ?: return null

        try {
            val files = driveApi.searchFiles(
                folderId = primaryAccount.omnidriveFolderId,
                query = "name='$INDEX_FILENAME' and '${primaryAccount.omnidriveFolderId}' in parents and trashed=false",
                accessToken = token.accessToken
            )
            val indexFile = files.firstOrNull() ?: return null

            val content = driveApi.downloadFileAsText(indexFile.id, token.accessToken)
            val index = json.decodeFromString<OmniDriveIndex>(content)

            // Update local cache
            saveCachedIndex(index)

            return index
        } catch (e: Exception) {
            Napier.e("Failed to load index from Drive", e)
            return null
        }
    }

    /**
     * Sync from Drive: Compare remote version with local and return the newer one.
     * Returns the merged/latest index, or null if sync failed.
     */
    suspend fun syncFromDrive(primaryAccount: ConnectedAccount): OmniDriveIndex? {
        val remoteIndex = loadIndexFromDrive(primaryAccount) ?: return null
        val localIndex = loadCachedIndex()

        // If no local index, use remote
        if (localIndex == null) {
            saveCachedIndex(remoteIndex)
            return remoteIndex
        }

        // Use whichever has the higher version
        return if (remoteIndex.version > localIndex.version) {
            saveCachedIndex(remoteIndex)
            remoteIndex
        } else {
            localIndex
        }
    }

    /**
     * Save index to both local cache and Drive.
     */
    suspend fun saveIndex(index: OmniDriveIndex, primaryAccount: ConnectedAccount) {
        // 1. Save to local cache first (instant)
        saveCachedIndex(index)

        // 2. Push to Drive (async, may fail)
        try {
            val token = tokenStorage.getToken(primaryAccount.id)
                ?: throw IllegalStateException("No token for primary account")

            val jsonString = json.encodeToString(index)
            val jsonBytes = jsonString.encodeToByteArray()

            val existing = driveApi.searchFiles(
                folderId = primaryAccount.omnidriveFolderId,
                query = "name='$INDEX_FILENAME' and '${primaryAccount.omnidriveFolderId}' in parents and trashed=false",
                accessToken = token.accessToken
            ).firstOrNull()

            if (existing != null) {
                driveApi.updateFileContent(
                    fileId = existing.id,
                    content = jsonBytes,
                    mimeType = "application/json",
                    accessToken = token.accessToken
                )
            } else {
                driveApi.uploadFile(
                    fileName = INDEX_FILENAME,
                    content = jsonBytes,
                    mimeType = "application/json",
                    parentFolderId = primaryAccount.omnidriveFolderId,
                    accessToken = token.accessToken
                )
            }
        } catch (e: Exception) {
            Napier.e("Failed to save index to Drive (cached locally)", e)
        }
    }

    // Legacy method for backward compat
    suspend fun loadIndex(primaryAccount: ConnectedAccount): OmniDriveIndex? {
        // Try local cache first, then Drive
        return loadCachedIndex() ?: loadIndexFromDrive(primaryAccount)
    }
}
