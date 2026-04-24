@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.domain.usecase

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
    private val driveApiClient: DriveApiClient
) {
    // In-memory index — the source of truth for the UI
    private val _files = MutableStateFlow<List<VirtualFile>>(emptyList())
    val files: StateFlow<List<VirtualFile>> = _files.asStateFlow()
    
    private val mutex = Mutex() // Prevents concurrent index modifications
    private var currentIndex: OmniDriveIndex? = null

    // Initialize: load index from Drive
    suspend fun initialize(primaryAccount: ConnectedAccount) {
        val index = indexRepository.loadIndex(primaryAccount)
        currentIndex = index
        _files.value = index?.files ?: emptyList()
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
        newPath: String,
        primaryAccount: ConnectedAccount
    ) {
        mutex.withLock {
            val existing = _files.value.toMutableList()
            val index = existing.indexOfFirst { it.id == fileId }
            if (index >= 0) {
                val newName = newPath.substringAfterLast('/')
                existing[index] = existing[index].copy(
                    virtualPath = newPath,
                    name = newName
                )
                _files.value = existing
                persistIndex(primaryAccount, existing)
            }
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
            lastModifiedAt = Clock.System.now(),
            lastModifiedByDeviceId = getDeviceId()
        )
        indexRepository.saveIndex(newIndex, primaryAccount)
        currentIndex = newIndex
    }
}
