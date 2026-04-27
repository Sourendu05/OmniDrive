package org.sourendu.omnidrive.domain.usecase

import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.auth.OAuthManager
import org.sourendu.omnidrive.data.local.TokenStorage
import org.sourendu.omnidrive.data.repository.AccountRepository
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.OAuthToken
import io.github.aakira.napier.Napier
import kotlin.time.Duration.Companion.seconds

class AccountSetupUseCase(
    private val oAuthManager: OAuthManager,
    private val driveApiClient: DriveApiClient,
    private val tokenStorage: TokenStorage,
    private val accountRepository: AccountRepository,
    private val vfs: VirtualFileSystem
) {
    suspend fun execute(): Result<ConnectedAccount> = runCatching {
        // 1. Start OAuth Flow
        Napier.d("AccountSetup: Starting OAuth flow...")
        val tokenResponse = oAuthManager.startOAuthFlow()
        Napier.d("AccountSetup: OAuth flow completed")

        // 2. Decode ID Token for user info
        val idToken = tokenResponse.id_token ?: throw IllegalStateException("No ID token returned")
        val payload = oAuthManager.decodeIdToken(idToken)
        val accountId = payload.sub
        Napier.d("AccountSetup: ID token decoded, email=${payload.email}")

        // 3. Save OAuth Token
        val oauthToken = OAuthToken(
            accountId = accountId,
            accessToken = tokenResponse.access_token,
            refreshToken = tokenResponse.refresh_token ?: throw IllegalStateException(
                "No refresh token returned. Revoke access from Google Account settings and try again."
            ),
            expiresAt = org.sourendu.omnidrive.util.getCurrentTime() + tokenResponse.expires_in.seconds
        )
        tokenStorage.saveToken(accountId, oauthToken)
        Napier.d("AccountSetup: Token saved")

        // 4. Create or get OmniDrive folder in Drive
        Napier.d("AccountSetup: Creating/finding OmniDrive folder...")
        val omnidriveFolderId = driveApiClient.createOmniDriveFolder(tokenResponse.access_token)
        Napier.d("AccountSetup: OmniDrive folder ID=$omnidriveFolderId")
        
        // 5. Get Storage Quota
        Napier.d("AccountSetup: Fetching storage quota...")
        val about = driveApiClient.getAbout(tokenResponse.access_token)

        // 6. Assign a color (cycling through predefined palette indices)
        val existingAccountsCount = accountRepository.getAll().size
        val colorHex = getAccountColorHex(existingAccountsCount)

        // 7. Create ConnectedAccount
        val connectedAccount = ConnectedAccount(
            id = accountId,
            email = payload.email,
            displayName = payload.name,
            profilePictureUrl = payload.picture,
            omnidriveFolderId = omnidriveFolderId,
            quotaUsed = about.storageQuota.usageInDrive?.toLongOrNull() ?: about.storageQuota.usage.toLongOrNull() ?: 0L,
            quotaTotal = about.storageQuota.limit?.toLongOrNull() ?: 0L,
            color = colorHex,
            isPrimary = existingAccountsCount == 0
        )

        // 8. Save Account
        accountRepository.save(connectedAccount)
        Napier.d("AccountSetup: Account saved successfully: ${connectedAccount.email}")

        // 9. If first account, initialize VFS
        if (connectedAccount.isPrimary) {
            vfs.initialize(connectedAccount)
        }

        connectedAccount
    }

    private fun getAccountColorHex(index: Int): String {
        val colors = listOf(
            "#D32F2F", // Red
            "#C2185B", // Pink
            "#7B1FA2", // Purple
            "#512DA8", // Deep Purple
            "#303F9F", // Indigo
            "#1976D2", // Blue
            "#0288D1", // Light Blue
            "#0097A7", // Cyan
            "#00796B", // Teal
            "#388E3C", // Green
            "#689F38", // Light Green
            "#AFB42B", // Lime
            "#FBC02D", // Yellow
            "#FFA000", // Amber
            "#F57C00", // Orange
            "#E64A19"  // Deep Orange
        )
        return colors[index % colors.size]
    }
}
