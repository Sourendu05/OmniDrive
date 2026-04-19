package org.sourendu.omnidrive.data.local

import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import org.sourendu.omnidrive.domain.model.OAuthToken
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import java.util.prefs.Preferences

actual class TokenStorage {
    private val json = Json { ignoreUnknownKeys = true }
    private val prefs = Preferences.userNodeForPackage(TokenStorage::class.java)
    
    // Instead of raw file IO, we use java.util.prefs combined with AES-GCM for Desktop
    private val secretKey: SecretKey by lazy {
        val storedKey = prefs.get("omnidrive_master_key", null)
        if (storedKey == null) {
            val keyGen = KeyGenerator.getInstance("AES")
            keyGen.init(256)
            val newKey = keyGen.generateKey()
            @OptIn(ExperimentalEncodingApi::class)
            prefs.put("omnidrive_master_key", Base64.encode(newKey.encoded))
            newKey
        } else {
            @OptIn(ExperimentalEncodingApi::class)
            SecretKeySpec(Base64.decode(storedKey), "AES")
        }
    }

    actual suspend fun saveToken(accountId: String, token: OAuthToken) {
        val tokenJson = json.encodeToString(token)
        val encrypted = encrypt(tokenJson)
        prefs.put("token_$accountId", encrypted)
        
        val existingAccountsString = prefs.get("account_ids", "[]")
        val existingAccounts = try {
            json.decodeFromString<MutableSet<String>>(existingAccountsString)
        } catch (e: Exception) {
            mutableSetOf()
        }
        existingAccounts.add(accountId)
        prefs.put("account_ids", json.encodeToString(existingAccounts))
        prefs.flush()
    }

    actual suspend fun getToken(accountId: String): OAuthToken? {
        val encrypted = prefs.get("token_$accountId", null) ?: return null
        return try {
            val decrypted = decrypt(encrypted)
            json.decodeFromString<OAuthToken>(decrypted)
        } catch (e: Exception) {
            null
        }
    }

    actual suspend fun deleteToken(accountId: String) {
        prefs.remove("token_$accountId")
        
        val existingAccountsString = prefs.get("account_ids", "[]")
        val existingAccounts = try {
            json.decodeFromString<MutableSet<String>>(existingAccountsString)
        } catch (e: Exception) {
            mutableSetOf()
        }
        existingAccounts.remove(accountId)
        prefs.put("account_ids", json.encodeToString(existingAccounts))
        prefs.flush()
    }

    actual suspend fun getAllAccountIds(): List<String> {
        val existingAccountsString = prefs.get("account_ids", "[]")
        return try {
            json.decodeFromString<List<String>>(existingAccountsString)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    @OptIn(ExperimentalEncodingApi::class)
    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = ByteArray(12)
        SecureRandom().nextBytes(iv)
        val parameterSpec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec)
        
        val encryptedText = cipher.doFinal(plainText.toByteArray())
        return Base64.encode(iv) + ":" + Base64.encode(encryptedText)
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun decrypt(encryptedString: String): String {
        val parts = encryptedString.split(":")
        if (parts.size != 2) throw IllegalArgumentException("Invalid encrypted string format")
        
        val iv = Base64.decode(parts[0])
        val encryptedText = Base64.decode(parts[1])
        
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val parameterSpec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec)
        
        return String(cipher.doFinal(encryptedText))
    }
}
