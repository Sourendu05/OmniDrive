package org.sourendu.omnidrive.data.local

import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import org.sourendu.omnidrive.data.auth.ActivityProvider
import org.sourendu.omnidrive.domain.model.OAuthToken

actual class TokenStorage {
    private val masterKey by lazy {
        val context = ActivityProvider.currentActivity?.get() 
            ?: throw IllegalStateException("Context required for EncryptedSharedPreferences")
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val sharedPrefs by lazy {
        val context = ActivityProvider.currentActivity?.get() 
            ?: throw IllegalStateException("Context required for EncryptedSharedPreferences")
        EncryptedSharedPreferences.create(
            context,
            "omnidrive_tokens",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val json = Json { ignoreUnknownKeys = true }

    actual suspend fun saveToken(accountId: String, token: OAuthToken) {
        val tokenJson = json.encodeToString(token)
        sharedPrefs.edit()
            .putString("token_$accountId", tokenJson)
            .apply()

        // Update account IDs list
        val existingAccountsString = sharedPrefs.getString("account_ids", "[]") ?: "[]"
        val existingAccounts = json.decodeFromString<MutableSet<String>>(existingAccountsString)
        existingAccounts.add(accountId)
        sharedPrefs.edit()
            .putString("account_ids", json.encodeToString(existingAccounts))
            .apply()
    }

    actual suspend fun getToken(accountId: String): OAuthToken? {
        val tokenJson = sharedPrefs.getString("token_$accountId", null) ?: return null
        return try {
            json.decodeFromString<OAuthToken>(tokenJson)
        } catch (e: Exception) {
            null
        }
    }

    actual suspend fun deleteToken(accountId: String) {
        sharedPrefs.edit().remove("token_$accountId").apply()
        
        // Update account IDs list
        val existingAccountsString = sharedPrefs.getString("account_ids", "[]") ?: "[]"
        val existingAccounts = try {
            json.decodeFromString<MutableSet<String>>(existingAccountsString)
        } catch (e: Exception) {
            mutableSetOf()
        }
        existingAccounts.remove(accountId)
        sharedPrefs.edit()
            .putString("account_ids", json.encodeToString(existingAccounts))
            .apply()
    }

    actual suspend fun getAllAccountIds(): List<String> {
        val existingAccountsString = sharedPrefs.getString("account_ids", "[]") ?: "[]"
        return try {
            json.decodeFromString<List<String>>(existingAccountsString)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
