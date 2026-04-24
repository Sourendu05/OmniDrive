package org.sourendu.omnidrive.data.api

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.client.call.body
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class UploadProgress(val bytesUploaded: Long, val totalBytes: Long, val driveFileId: String? = null)

class DriveUploadClient(private val httpClient: HttpClient) {

    companion object {
        private const val UPLOAD_BASE_URL = "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable"
        private const val CHUNK_SIZE = 256 * 1024 // 256 KB — minimum Google allows, must be multiple of 256 KB
    }

    /**
     * Shared error handler — checks status code and throws the appropriate
     * [DriveApiException] subclass. Mirrors DriveApiClient.throwIfNotSuccess().
     */
    private suspend fun HttpResponse.throwIfNotSuccess(context: String) {
        if (!status.isSuccess()) {
            val rawBody = try { bodyAsText() } catch (_: Exception) { null }
            when (status.value) {
                401 -> throw DriveUnauthorizedException(rawBody)
                403, 429 -> throw DriveRateLimitException(rawBody)
                404 -> throw DriveNotFoundException(rawBody)
                409 -> throw DriveConflictException(rawBody)
                else -> throw DriveApiException(
                    status.value,
                    "HTTP ${status.value}: $context",
                    rawBody
                )
            }
        }
    }

    /**
     * Step 1: Initiate a resumable upload session.
     *
     * @return The session upload URI from the `Location` header.
     *         This URI is valid for 1 week and can be persisted for resuming.
     */
    suspend fun initiateResumableUpload(
        fileName: String,
        mimeType: String,
        fileSize: Long,
        parentFolderId: String,
        accessToken: String
    ): String {
        val response = httpClient.post(UPLOAD_BASE_URL) {
            header("Authorization", "Bearer $accessToken")
            header("X-Upload-Content-Type", mimeType)
            header("X-Upload-Content-Length", fileSize.toString())
            contentType(ContentType.Application.Json)
            setBody(
                DriveFileCreateRequest(
                    name = fileName,
                    mimeType = mimeType,
                    parents = listOf(parentFolderId)
                )
            )
        }

        response.throwIfNotSuccess("Failed to initiate resumable upload")

        return response.headers["Location"]
            ?: throw IllegalStateException("No upload URL in response")
    }

    /**
     * Step 2: Upload file data in 256 KB chunks with progress reporting.
     *
     * Each emission reports cumulative bytes uploaded vs total.
     * Google responds 308 (Resume Incomplete) for intermediate chunks
     * and 200/201 for the final chunk.
     */
    fun uploadChunked(
        uploadUrl: String,
        data: ByteArray,
        mimeType: String
    ): Flow<UploadProgress> = flow {
        var offset = 0
        while (offset < data.size) {
            val end = minOf(offset + CHUNK_SIZE - 1, data.size - 1)
            val chunk = data.copyOfRange(offset, end + 1)

            val response = httpClient.put(uploadUrl) {
                header("Content-Range", "bytes $offset-$end/${data.size}")
                contentType(ContentType.parse(mimeType))
                setBody(chunk)
            }

            // 308 = chunk accepted, upload not yet complete — not an error
            if (response.status.value != 308 && !response.status.isSuccess()) {
                response.throwIfNotSuccess("Chunk upload failed at offset $offset")
            }

            offset = end + 1
            
            var driveFileId: String? = null
            if (response.status.value == 200 || response.status.value == 201) {
                val driveFile: DriveFile = response.body()
                driveFileId = driveFile.id
            }

            emit(UploadProgress(offset.toLong(), data.size.toLong(), driveFileId))
        }
    }

    /**
     * Step 3: Query the status of an interrupted upload.
     *
     * @param uploadUrl The session URI obtained from [initiateResumableUpload].
     * @param totalBytes The total file size in bytes (required by Google's Content-Range header).
     * @return The byte offset to resume from, or -1 if the upload is already complete.
     */
    suspend fun queryUploadStatus(uploadUrl: String, totalBytes: Long): Long {
        val response = httpClient.put(uploadUrl) {
            header("Content-Range", "bytes */$totalBytes")
            setBody(ByteArray(0))
        }

        return when (response.status.value) {
            308 -> {
                // Range header format: "bytes=0-42" — after the dash is the last byte received
                response.headers["Range"]
                    ?.substringAfter("-")
                    ?.toLongOrNull()
                    ?.plus(1)
                    ?: 0L
            }
            200, 201 -> -1L // upload already complete
            else -> 0L
        }
    }
}
