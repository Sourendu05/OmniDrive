package org.sourendu.omnidrive.data.local

import org.sourendu.omnidrive.domain.model.OAuthToken

expect class TokenStorage() {
    suspend fun saveToken(accountId: String, token: OAuthToken)
    suspend fun getToken(accountId: String): OAuthToken?
    suspend fun deleteToken(accountId: String)
    suspend fun getAllAccountIds(): List<String>
}
