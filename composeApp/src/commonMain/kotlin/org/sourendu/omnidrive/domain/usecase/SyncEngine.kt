@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.domain.usecase

import com.benasher44.uuid.uuid4
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.local.TokenStorage
import org.sourendu.omnidrive.data.repository.AccountRepository
import org.sourendu.omnidrive.data.repository.IndexRepository
import org.sourendu.omnidrive.data.repository.JournalRepository
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.JournalEntry
import org.sourendu.omnidrive.domain.model.JournalStatus
import org.sourendu.omnidrive.domain.model.VirtualFile

/**
 * SyncEngine is the central coordinator for all sync operations.
 *
 * Responsibilities:
 * - Periodic background sync (pull index from Drive every 30 seconds)
 * - Auto-retry failed journal entries with exponential backoff
 * - Detect orphan files during sync and auto-add them
 * - Expose reactive sync state for UI
 */
class SyncEngine(
    private val vfs: VirtualFileSystem,
    private val accountRepository: AccountRepository,
    private val indexRepository: IndexRepository,
    private val driveApiClient: DriveApiClient,
    private val tokenStorage: TokenStorage,
    private val journalRepository: JournalRepository
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val syncMutex = Mutex()

    // ── Reactive state for UI ──
    sealed class SyncState {
        object Idle : SyncState()
        object Syncing : SyncState()
        data class Error(val message: String) : SyncState()
        object Offline : SyncState()
    }

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _pendingOperations = MutableStateFlow(0)
    val pendingOperations: StateFlow<Int> = _pendingOperations.asStateFlow()

    private val _lastSyncTime = MutableStateFlow<kotlin.time.Instant?>(null)
    val lastSyncTime: StateFlow<kotlin.time.Instant?> = _lastSyncTime.asStateFlow()

    companion object {
        private const val SYNC_INTERVAL_MS = 30_000L // 30 seconds
        private const val MAX_RETRIES = 3
    }

    /**
     * Start the background sync loop. Call this once at app startup.
     */
    fun startSyncLoop() {
        scope.launch {
            while (isActive) {
                try {
                    syncNow()
                } catch (e: Exception) {
                    Napier.e("Sync loop error", e)
                }
                delay(SYNC_INTERVAL_MS)
            }
        }

        // Also start retry loop
        scope.launch {
            while (isActive) {
                try {
                    retryFailedOperations()
                } catch (e: Exception) {
                    Napier.e("Retry loop error", e)
                }
                delay(60_000L) // Check every 60 seconds
            }
        }
    }

    /**
     * Trigger a manual sync (e.g., from pull-to-refresh).
     */
    suspend fun syncNow() {
        if (!syncMutex.tryLock()) return // Already syncing
        try {
            _syncState.value = SyncState.Syncing

            val primary = accountRepository.getPrimary()
            if (primary == null) {
                _syncState.value = SyncState.Idle
                return
            }

            // 1. Pull latest index from Drive
            val remoteIndex = indexRepository.syncFromDrive(primary)
            if (remoteIndex != null) {
                // Update VFS with the latest index
                vfs.updateFromIndex(remoteIndex)
            }

            // 2. Detect and auto-add orphan files
            detectAndAddOrphans()

            // 3. Update pending operations count
            val pending = journalRepository.getPending()
            _pendingOperations.value = pending.size

            // 4. Clean up old completed journal entries
            journalRepository.deleteOlderThan()

            _lastSyncTime.value = org.sourendu.omnidrive.util.getCurrentTime()
            _syncState.value = SyncState.Idle
        } catch (e: Exception) {
            Napier.e("Sync failed", e)
            _syncState.value = SyncState.Error(e.message ?: "Sync failed")
            // Revert to idle after showing error briefly
            delay(3000)
            _syncState.value = SyncState.Idle
        } finally {
            syncMutex.unlock()
        }
    }

    /**
     * Detect files on Drive that aren't in the VFS index and auto-add them.
     */
    private suspend fun detectAndAddOrphans() {
        try {
            val accounts = accountRepository.getAll()
            val vfsFileIds = vfs.getAllFiles().map { it.driveFileId }.toSet()
            val primary = accountRepository.getPrimary() ?: return

            for (account in accounts) {
                val token = tokenStorage.getToken(account.id) ?: continue
                try {
                    val driveFiles = driveApiClient.listFiles(
                        parentId = account.omnidriveFolderId,
                        accessToken = token.accessToken
                    )
                    for (driveFile in driveFiles.files) {
                        // Skip folders and the index file
                        if (driveFile.mimeType == "application/vnd.google-apps.folder") continue
                        if (driveFile.name == "_omnidrive_index.json") continue
                        if (vfsFileIds.contains(driveFile.id)) continue

                        // Auto-add orphan to index
                        val virtualFile = VirtualFile(
                            id = uuid4().toString(),
                            driveFileId = driveFile.id,
                            accountId = account.id,
                            name = driveFile.name,
                            virtualPath = "/${driveFile.name}",
                            mimeType = driveFile.mimeType,
                            size = driveFile.size?.toLongOrNull() ?: 0L,
                            modifiedAt = org.sourendu.omnidrive.util.getCurrentTime(),
                            createdAt = org.sourendu.omnidrive.util.getCurrentTime(),
                            thumbnailUrl = driveFile.thumbnailLink
                        )
                        vfs.addFile(virtualFile, primary)
                        Napier.d("Auto-added orphan: ${driveFile.name}")
                    }
                } catch (e: Exception) {
                    Napier.w("Failed to scan account ${account.email} for orphans", e)
                }
            }
        } catch (e: Exception) {
            Napier.w("Orphan detection failed", e)
        }
    }

    /**
     * Retry failed journal operations with exponential backoff.
     */
    private suspend fun retryFailedOperations() {
        val failed = journalRepository.getFailed()
        for (entry in failed) {
            if (entry.retryCount >= MAX_RETRIES) continue

            Napier.d("Retrying operation: ${entry.id} (attempt ${entry.retryCount + 1})")
            journalRepository.retry(entry.id)

            // Exponential backoff: 2s, 4s, 8s
            val backoffMs = 2000L * (1L shl entry.retryCount)
            delay(backoffMs)
        }
    }
}
