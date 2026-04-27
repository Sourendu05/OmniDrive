@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.data.auth

import io.github.aakira.napier.Napier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Clock
import org.sourendu.omnidrive.data.local.TokenStorage
import org.sourendu.omnidrive.domain.model.isExpiringSoon
import kotlin.time.Duration.Companion.seconds

class TokenRefreshService(
    private val oAuthManager: OAuthManager,
    private val tokenStorage: TokenStorage
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    fun startRefreshLoop() {
        scope.launch {
            while (isActive) {
                try {
                    val accountIds = tokenStorage.getAllAccountIds()
                    accountIds.forEach { id ->
                        refreshIfNeeded(id)
                    }
                } catch (e: Exception) {
                    Napier.e("Error in token refresh loop", e)
                }
                delay(45L * 60L * 1000L) // check every 45 minutes
            }
        }
    }

    suspend fun refreshIfNeeded(accountId: String): Boolean {
        val token = tokenStorage.getToken(accountId) ?: return false
        val now = org.sourendu.omnidrive.util.getCurrentTime()

        if (!token.isExpiringSoon(now)) return true

        return try {
            val response = oAuthManager.refreshAccessToken(token.refreshToken)
            val newToken = token.copy(
                accessToken = response.access_token,
                expiresAt = now + response.expires_in.seconds
            )
            tokenStorage.saveToken(accountId, newToken)
            true
        } catch (e: Exception) {
            Napier.e("Token refresh failed for account $accountId", e)
            false
        }
    }
}
