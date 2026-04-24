@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.domain.usecase

import com.benasher44.uuid.uuid4
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock
import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.api.DriveUploadClient
import org.sourendu.omnidrive.data.api.UploadProgress
import org.sourendu.omnidrive.data.auth.TokenRefreshService
import org.sourendu.omnidrive.data.local.TokenStorage
import org.sourendu.omnidrive.data.repository.JournalRepository
import org.sourendu.omnidrive.domain.exception.InsufficientStorageException
import org.sourendu.omnidrive.domain.exception.IntegrityCheckException
import org.sourendu.omnidrive.domain.exception.TokenExpiredException
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.JournalEntry
import org.sourendu.omnidrive.domain.model.JournalStatus
import org.sourendu.omnidrive.domain.model.OperationType
import org.sourendu.omnidrive.domain.model.VirtualFile
import org.sourendu.omnidrive.domain.model.freeSpace
import org.sourendu.omnidrive.util.computeMD5

class UploadFileUseCase(
    private val vfs: VirtualFileSystem,
    private val driveUploadClient: DriveUploadClient,
    private val driveApiClient: DriveApiClient,
    private val tokenStorage: TokenStorage,
    private val tokenRefreshService: TokenRefreshService,
    private val journalRepository: JournalRepository
) {
    suspend fun execute(
        fileName: String,
        data: ByteArray,
        mimeType: String,
        virtualDestinationPath: String,
        accounts: List<ConnectedAccount>,
        primaryAccount: ConnectedAccount
    ): Flow<UploadProgress> = flow {
        // 1. Pre-flight: validate tokens
        accounts.forEach { account ->
            val ok = tokenRefreshService.refreshIfNeeded(account.id)
            if (!ok) throw TokenExpiredException(account.email)
        }

        // 2. Pick best account (most free space first)
        val targetAccount = accounts
            .filter { it.freeSpace > data.size }
            .maxByOrNull { it.freeSpace }
            ?: throw InsufficientStorageException("All accounts full")

        val token = tokenStorage.getToken(targetAccount.id)
            ?: throw TokenExpiredException(targetAccount.email)

        // 3. Create journal entry
        val journalId = uuid4().toString()
        val virtualPath = if (virtualDestinationPath.endsWith("/")) {
            "$virtualDestinationPath$fileName"
        } else {
            "$virtualDestinationPath/$fileName"
        }
        
        journalRepository.create(
            JournalEntry(
                id = journalId,
                type = OperationType.UPLOAD,
                status = JournalStatus.PENDING,
                virtualPath = virtualPath,
                accountId = targetAccount.id,
                createdAt = Clock.System.now(),
                updatedAt = Clock.System.now(),
                bytesTotal = data.size.toLong()
            )
        )

        // 4. Initiate resumable upload session
        val uploadUrl = driveUploadClient.initiateResumableUpload(
            fileName = fileName,
            mimeType = mimeType,
            fileSize = data.size.toLong(),
            parentFolderId = targetAccount.omnidriveFolderId,
            accessToken = token.accessToken
        )

        // 5. Upload with progress
        var lastProgress: UploadProgress? = null
        var uploadedFileId: String? = null
        
        driveUploadClient.uploadChunked(uploadUrl, data, mimeType).collect { progress ->
            lastProgress = progress
            if (progress.driveFileId != null) {
                uploadedFileId = progress.driveFileId
            }
            journalRepository.update(journalId, bytesTransferred = progress.bytesUploaded)
            emit(progress)
        }

        val fileId = uploadedFileId ?: throw IllegalStateException("Upload completed but no file ID returned")

        // 6. Integrity check — compare MD5
        val driveFileMeta = driveApiClient.getFileMetadata(fileId, token.accessToken)
        val localMd5 = computeMD5(data) // expect/actual

        // Skip integrity check if local MD5 is unavailable (JS/WasmJS stubs return "")
        // or if Drive doesn't provide a checksum (e.g. Google Docs native files)
        if (localMd5.isNotEmpty() && driveFileMeta.md5Checksum != null
            && driveFileMeta.md5Checksum != localMd5) {
            journalRepository.fail(journalId, "MD5 checksum mismatch")
            throw IntegrityCheckException("Upload corrupted: MD5 mismatch")
        }

        // 7. Update virtual filesystem index
        val virtualFile = VirtualFile(
            id = uuid4().toString(),
            name = fileName,
            virtualPath = virtualPath,
            driveFileId = driveFileMeta.id,
            accountId = targetAccount.id,
            mimeType = mimeType,
            size = data.size.toLong(),
            modifiedAt = Clock.System.now(),
            createdAt = Clock.System.now(),
            md5Checksum = localMd5
        )

        vfs.addFile(virtualFile, primaryAccount)

        // 8. Mark journal SUCCESS
        journalRepository.succeed(journalId)
    }
}
