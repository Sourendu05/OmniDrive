package org.sourendu.omnidrive.data.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class DriveApiClient(private val httpClient: HttpClient) {
    companion object {
        private const val BASE_URL = "https://www.googleapis.com/drive/v3"
        private const val DEFAULT_FILE_FIELDS = "id,name,mimeType,size,md5Checksum,modifiedTime,createdTime,thumbnailLink,webViewLink,webContentLink,parents"
    }

    private fun HttpRequestBuilder.bearerAuth(token: String) {
        header("Authorization", "Bearer $token")
    }

    private suspend fun HttpResponse.throwIfNotSuccess() {
        if (!status.isSuccess()) {
            val rawBody = try { bodyAsText() } catch (e: Exception) { null }
            when (status.value) {
                401 -> throw DriveUnauthorizedException(rawBody)
                403, 429 -> throw DriveRateLimitException(rawBody)
                404 -> throw DriveNotFoundException(rawBody)
                409 -> throw DriveConflictException(rawBody)
                else -> throw DriveApiException(status.value, "HTTP ${status.value}: Failed to execute Drive API request", rawBody)
            }
        }
    }

    suspend fun getAbout(accessToken: String): DriveAboutResponse {
        val response = httpClient.get("$BASE_URL/about") {
            bearerAuth(accessToken)
            parameter("fields", "storageQuota,user")
        }
        response.throwIfNotSuccess()
        return response.body()
    }

    suspend fun listFiles(parentId: String, pageToken: String? = null, pageSize: Int = 100, accessToken: String): DriveFileList {
        val response = httpClient.get("$BASE_URL/files") {
            bearerAuth(accessToken)
            parameter("q", "'$parentId' in parents and trashed=false")
            parameter("fields", "nextPageToken,files($DEFAULT_FILE_FIELDS)")
            parameter("pageSize", pageSize)
            if (pageToken != null) {
                parameter("pageToken", pageToken)
            }
        }
        response.throwIfNotSuccess()
        return response.body()
    }

    suspend fun findOmniDriveFolder(accessToken: String): DriveFile? {
        val response = httpClient.get("$BASE_URL/files") {
            bearerAuth(accessToken)
            parameter("q", "name='OmniDrive' and mimeType='application/vnd.google-apps.folder' and trashed=false")
            parameter("fields", "files($DEFAULT_FILE_FIELDS)")
        }
        response.throwIfNotSuccess()
        val list: DriveFileList = response.body()
        return list.files.firstOrNull()
    }

    suspend fun createFolder(name: String, parentId: String, accessToken: String): DriveFile {
        val requestBody = DriveFileCreateRequest(
            name = name,
            mimeType = "application/vnd.google-apps.folder",
            parents = listOf(parentId)
        )
        val response = httpClient.post("$BASE_URL/files") {
            bearerAuth(accessToken)
            contentType(ContentType.Application.Json)
            setBody(requestBody)
            parameter("fields", DEFAULT_FILE_FIELDS)
        }
        response.throwIfNotSuccess()
        return response.body()
    }

    suspend fun createOmniDriveFolder(accessToken: String): String {
        // With drive.file scope, findOmniDriveFolder may throw 403 if
        // the folder was created outside this app. Gracefully handle this
        // by just creating a new folder.
        try {
            val existingFolder = findOmniDriveFolder(accessToken)
            if (existingFolder != null) return existingFolder.id
        } catch (e: Exception) {
            // Folder not accessible or search failed — create a new one
        }

        val requestBody = DriveFileCreateRequest(
            name = "OmniDrive",
            mimeType = "application/vnd.google-apps.folder"
        )
        val response = httpClient.post("$BASE_URL/files") {
            bearerAuth(accessToken)
            contentType(ContentType.Application.Json)
            setBody(requestBody)
            parameter("fields", "id")
        }
        response.throwIfNotSuccess()
        val file: DriveFile = response.body()
        return file.id
    }

    suspend fun getFileMetadata(fileId: String, accessToken: String): DriveFile {
        val response = httpClient.get("$BASE_URL/files/$fileId") {
            bearerAuth(accessToken)
            parameter("fields", DEFAULT_FILE_FIELDS)
        }
        response.throwIfNotSuccess()
        return response.body()
    }

    suspend fun renameFile(fileId: String, newName: String, accessToken: String): DriveFile {
        val requestBody = DriveFileUpdateRequest(name = newName)
        val response = httpClient.patch("$BASE_URL/files/$fileId") {
            bearerAuth(accessToken)
            contentType(ContentType.Application.Json)
            setBody(requestBody)
            parameter("fields", DEFAULT_FILE_FIELDS)
        }
        response.throwIfNotSuccess()
        return response.body()
    }

    suspend fun deleteFile(fileId: String, accessToken: String) {
        val response = httpClient.delete("$BASE_URL/files/$fileId") {
            bearerAuth(accessToken)
        }
        // Drive returns 204 No Content on successful delete — that's a 2xx,
        // so throwIfNotSuccess() will correctly pass through.
        response.throwIfNotSuccess()
    }

    suspend fun downloadFileContent(fileId: String, accessToken: String): ByteArray {
        val response = httpClient.get("$BASE_URL/files/$fileId") {
            bearerAuth(accessToken)
            parameter("alt", "media")
        }
        response.throwIfNotSuccess()
        return response.readRawBytes()
    }

    suspend fun searchFiles(folderId: String, query: String, accessToken: String): List<DriveFile> {
        val response = httpClient.get("$BASE_URL/files") {
            bearerAuth(accessToken)
            parameter("q", query)
            parameter("fields", "files($DEFAULT_FILE_FIELDS)")
        }
        response.throwIfNotSuccess()
        val list: DriveFileList = response.body()
        return list.files
    }

    suspend fun downloadFileAsText(fileId: String, accessToken: String): String {
        return downloadFileContent(fileId, accessToken).decodeToString()
    }

    suspend fun updateFileContent(fileId: String, content: ByteArray, mimeType: String, accessToken: String): DriveFile {
        val response = httpClient.patch("https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media") {
            bearerAuth(accessToken)
            contentType(ContentType.parse(mimeType))
            setBody(content)
        }
        response.throwIfNotSuccess()
        return response.body()
    }

    suspend fun uploadFile(fileName: String, content: ByteArray, mimeType: String, parentFolderId: String, accessToken: String): DriveFile {
        val boundary = "omnidrive_boundary_${com.benasher44.uuid.uuid4()}"
        val metadata = Json.encodeToString(DriveFileCreateRequest(name = fileName, mimeType = mimeType, parents = listOf(parentFolderId)))
        
        // Build multipart/related body manually — Google requires this format,
        // NOT multipart/form-data which Ktor's formData() produces.
        val bodyParts = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadata)
            append("\r\n--$boundary\r\n")
            append("Content-Type: $mimeType\r\n\r\n")
        }.encodeToByteArray() + content + "\r\n--$boundary--\r\n".encodeToByteArray()
        
        val response = httpClient.post("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart") {
            bearerAuth(accessToken)
            contentType(ContentType.parse("multipart/related; boundary=$boundary"))
            setBody(bodyParts)
        }
        response.throwIfNotSuccess()
        return response.body()
    }
}
