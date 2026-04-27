@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.domain.usecase

import com.benasher44.uuid.uuid4
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.repository.IndexRepository
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.OmniDriveIndex
import org.sourendu.omnidrive.domain.model.VirtualFile
import org.sourendu.omnidrive.domain.model.extension
import org.sourendu.omnidrive.util.getDeviceId

class VirtualFileSystem(
    private val indexRepository: IndexRepository,
    private val driveApiClient: DriveApiClient,
    private val tokenStorage: org.sourendu.omnidrive.data.local.TokenStorage
) {
    // In-memory index — the source of truth for the UI
    private val _files = MutableStateFlow<List<VirtualFile>>(emptyList())
    val files: StateFlow<List<VirtualFile>> = _files.asStateFlow()

    private val mutex = Mutex() // Prevents concurrent index modifications
    private var currentIndex: OmniDriveIndex? = null
    private var _primaryAccount: ConnectedAccount? = null

    /**
     * Initialize the VFS — loads from local cache first (instant, offline-capable),
     * then pulls from Drive in background.
     */
    suspend fun initialize(primaryAccount: ConnectedAccount) {
        _primaryAccount = primaryAccount

        // 1. Load from local cache first (instant, works offline)
        val cachedIndex = indexRepository.loadCachedIndex()
        if (cachedIndex != null) {
            currentIndex = cachedIndex
            _files.value = cachedIndex.files
            Napier.d("VFS: Loaded ${cachedIndex.files.size} files from local cache")
        }

        // 2. Try to load from Drive (may fail if offline)
        try {
            val driveIndex = indexRepository.loadIndexFromDrive(primaryAccount)
            if (driveIndex != null) {
                // Use whichever is newer
                if (currentIndex == null || driveIndex.version > (currentIndex?.version ?: 0L)) {
                    currentIndex = driveIndex
                    _files.value = driveIndex.files
                    Napier.d("VFS: Updated to Drive index v${driveIndex.version} with ${driveIndex.files.size} files")
                }
            }
        } catch (e: Exception) {
            Napier.w("VFS: Failed to load from Drive (using cache)", e)
        }
    }

    /**
     * Update in-memory state from a remotely-synced index.
     * Called by SyncEngine after successful sync.
     */
    suspend fun updateFromIndex(index: OmniDriveIndex) {
        mutex.withLock {
            if (currentIndex == null || index.version > (currentIndex?.version ?: 0L)) {
                currentIndex = index
                _files.value = index.files
            }
        }
    }

    // List files in a virtual directory
    fun listDirectory(path: String): List<VirtualFile> {
        val normalizedPath = path.trimEnd('/')
        return _files.value.filter { file ->
            val parent = file.virtualPath.substringBeforeLast('/', "")
            parent == normalizedPath
        }
    }

    // Add file to index after successful upload
    suspend fun addFile(file: VirtualFile, primaryAccount: ConnectedAccount) {
        mutex.withLock {
            val existing = _files.value.toMutableList()
            // Avoid duplicates
            existing.removeAll { it.driveFileId == file.driveFileId }
            existing.add(file)
            _files.value = existing
            persistIndex(primaryAccount, existing)
        }
    }

    // Remove file from index after deletion
    suspend fun removeFile(fileId: String, primaryAccount: ConnectedAccount) {
        mutex.withLock {
            val existing = _files.value.toMutableList()
            existing.removeAll { it.id == fileId }
            _files.value = existing
            persistIndex(primaryAccount, existing)
        }
    }

    // Rename/move a virtual path
    suspend fun renameFile(
        fileId: String,
        newName: String,
        primaryAccount: ConnectedAccount
    ) {
        mutex.withLock {
            val existing = _files.value.toMutableList()
            val index = existing.indexOfFirst { it.id == fileId }
            if (index >= 0) {
                val file = existing[index]
                val parentPath = file.virtualPath.substringBeforeLast('/', "")
                val newPath = if (parentPath.isEmpty()) "/$newName" else "$parentPath/$newName"

                // Rename on Drive too
                try {
                    val token = tokenStorage.getToken(file.accountId)
                    if (token != null) {
                        driveApiClient.renameFile(file.driveFileId, newName, token.accessToken)
                    }
                } catch (e: Exception) {
                    Napier.e("Failed to rename file on Drive", e)
                }

                existing[index] = file.copy(
                    virtualPath = newPath,
                    name = newName
                )
                _files.value = existing
                persistIndex(primaryAccount, existing)
            }
        }
    }

    // Create a virtual folder
    suspend fun createFolder(
        folderName: String,
        parentPath: String,
        primaryAccount: ConnectedAccount
    ) {
        mutex.withLock {
            val normalizedParent = parentPath.trimEnd('/')
            val folderPath = if (normalizedParent.isEmpty()) "/$folderName" else "$normalizedParent/$folderName"

            val folder = VirtualFile(
                id = uuid4().toString(),
                name = folderName,
                virtualPath = folderPath,
                driveFileId = "", // Virtual folders don't need a Drive ID
                accountId = primaryAccount.id,
                mimeType = "application/vnd.google-apps.folder",
                size = 0L,
                modifiedAt = org.sourendu.omnidrive.util.getCurrentTime(),
                createdAt = org.sourendu.omnidrive.util.getCurrentTime(),
                isFolder = true
            )

            val existing = _files.value.toMutableList()
            existing.add(folder)
            _files.value = existing
            persistIndex(primaryAccount, existing)
        }
    }

    // Search files by name/extension/path
    fun search(query: String): List<VirtualFile> {
        val q = query.lowercase().trim()
        if (q.isEmpty()) return emptyList()
        return _files.value.filter { file ->
            file.name.lowercase().contains(q) ||
            file.virtualPath.lowercase().contains(q) ||
            file.extension.lowercase().contains(q)
        }
    }

    private suspend fun persistIndex(
        primaryAccount: ConnectedAccount,
        files: List<VirtualFile>
    ) {
        val prev = currentIndex
        val newIndex = OmniDriveIndex(
            version = (prev?.version ?: 0L) + 1L,
            files = files,
            lastModifiedAt = org.sourendu.omnidrive.util.getCurrentTime(),
            lastModifiedByDeviceId = getDeviceId()
        )
        indexRepository.saveIndex(newIndex, primaryAccount)
        currentIndex = newIndex
    }

    fun getFileById(id: String): VirtualFile? {
        return _files.value.find { it.id == id }
    }

    fun getAllFiles(): List<VirtualFile> {
        return _files.value
    }

    suspend fun deleteFileFromDrive(file: VirtualFile, account: ConnectedAccount, primaryAccount: ConnectedAccount) {
        val token = tokenStorage.getToken(account.id)
            ?: throw IllegalStateException("Token not found for account")
        driveApiClient.deleteFile(file.driveFileId, token.accessToken)
        removeFile(file.id, primaryAccount)
    }
}
