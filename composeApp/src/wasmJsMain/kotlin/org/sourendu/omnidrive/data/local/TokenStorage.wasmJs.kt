package org.sourendu.omnidrive.data.local

import kotlinx.browser.window
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import org.sourendu.omnidrive.domain.model.OAuthToken

actual class TokenStorage {
    private val json = Json { ignoreUnknownKeys = true }

    actual suspend fun saveToken(accountId: String, token: OAuthToken) {
        val tokenJson = json.encodeToString(token)
        window.sessionStorage.setItem("token_$accountId", tokenJson)
        
        // Update account IDs list
        val existingAccountsString = window.sessionStorage.getItem("account_ids") ?: "[]"
        val existingAccounts = json.decodeFromString<MutableSet<String>>(existingAccountsString)
        existingAccounts.add(accountId)
        window.sessionStorage.setItem("account_ids", json.encodeToString(existingAccounts))
    }

    actual suspend fun getToken(accountId: String): OAuthToken? {
        val tokenJson = window.sessionStorage.getItem("token_$accountId") ?: return null
        return try {
            json.decodeFromString<OAuthToken>(tokenJson)
        } catch (e: Exception) {
            null
        }
    }

    actual suspend fun deleteToken(accountId: String) {
        window.sessionStorage.removeItem("token_$accountId")
        
        // Update account IDs list
        val existingAccountsString = window.sessionStorage.getItem("account_ids") ?: "[]"
        val existingAccounts = try {
            json.decodeFromString<MutableSet<String>>(existingAccountsString)
        } catch (e: Exception) {
            mutableSetOf()
        }
        existingAccounts.remove(accountId)
        window.sessionStorage.setItem("account_ids", json.encodeToString(existingAccounts))
    }

    actual suspend fun getAllAccountIds(): List<String> {
        val existingAccountsString = window.sessionStorage.getItem("account_ids") ?: "[]"
        return try {
            json.decodeFromString<List<String>>(existingAccountsString)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
