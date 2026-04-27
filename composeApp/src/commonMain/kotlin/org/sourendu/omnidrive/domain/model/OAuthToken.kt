@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.domain.model

import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable
import kotlin.time.Duration.Companion.minutes

/**
 * Represents the OAuth 2.0 credentials for a single connected account.
 */
@Serializable
data class OAuthToken(
    val accountId: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Instant,
    val scope: String = "https://www.googleapis.com/auth/drive.file"
)

fun OAuthToken.isExpired(now: Instant): Boolean = now >= expiresAt

fun OAuthToken.isExpiringSoon(now: Instant): Boolean = now >= expiresAt.minus(10.minutes)
