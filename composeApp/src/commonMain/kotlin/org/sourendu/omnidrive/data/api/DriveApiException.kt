package org.sourendu.omnidrive.data.api

open class DriveApiException(
    val statusCode: Int,
    message: String,
    val rawBody: String?
) : Exception(message)

class DriveUnauthorizedException(rawBody: String?) : DriveApiException(
    statusCode = 401,
    message = "Unauthorized (401). Token might be expired or invalid.",
    rawBody = rawBody
)

class DriveRateLimitException(rawBody: String?) : DriveApiException(
    statusCode = 429,
    message = "Rate limit exceeded (403/429). Backoff required.",
    rawBody = rawBody
)

class DriveNotFoundException(rawBody: String?) : DriveApiException(
    statusCode = 404,
    message = "Resource not found (404).",
    rawBody = rawBody
)

class DriveConflictException(rawBody: String?) : DriveApiException(
    statusCode = 409,
    message = "Conflict (409).",
    rawBody = rawBody
)
