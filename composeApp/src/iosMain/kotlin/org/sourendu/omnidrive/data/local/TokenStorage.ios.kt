package org.sourendu.omnidrive.data.local

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.kCFAllocatorDefault
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.NSUTF8StringEncoding
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import org.sourendu.omnidrive.domain.model.OAuthToken

@OptIn(ExperimentalForeignApi::class)
actual class TokenStorage {
    private val json = Json { ignoreUnknownKeys = true }
    private val serviceName = "org.sourendu.omnidrive.tokens"

    actual suspend fun saveToken(accountId: String, token: OAuthToken) {
        val tokenJson = json.encodeToString(token)
        val stringData = (tokenJson as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        
        memScoped {
            val query = CFDictionaryCreateMutable(kCFAllocatorDefault, 0, null, null)
            CFDictionarySetValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionarySetValue(query, kSecAttrService, CFBridgingRetain(serviceName))
            CFDictionarySetValue(query, kSecAttrAccount, CFBridgingRetain(accountId))
            
            // Delete existing first
            SecItemDelete(query)
            
            // Add new
            CFDictionarySetValue(query, kSecValueData, CFBridgingRetain(stringData))
            CFDictionarySetValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
            SecItemAdd(query, null)
        }
        
        // Save to account IDs mapping in NSUserDefaults or another keychain item
        val ids = getAllAccountIds().toMutableList()
        if (!ids.contains(accountId)) {
            ids.add(accountId)
            saveAccountIds(ids)
        }
    }

    actual suspend fun getToken(accountId: String): OAuthToken? {
        var tokenJson: String? = null
        
        memScoped {
            val query = CFDictionaryCreateMutable(kCFAllocatorDefault, 0, null, null)
            CFDictionarySetValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionarySetValue(query, kSecAttrService, CFBridgingRetain(serviceName))
            CFDictionarySetValue(query, kSecAttrAccount, CFBridgingRetain(accountId))
            CFDictionarySetValue(query, kSecReturnData, platform.CoreFoundation.kCFBooleanTrue)
            
            val result = alloc<platform.CoreFoundation.CFTypeRefVar>()
            val status = SecItemCopyMatching(query, result.ptr)
            
            if (status == platform.Security.errSecSuccess) {
                val data = CFBridgingRelease(result.value) as? NSData
                if (data != null) {
                    val nsString = NSString.create(data, NSUTF8StringEncoding)
                    tokenJson = nsString?.toString()
                }
            }
        }
        
        return tokenJson?.let {
            try {
                json.decodeFromString<OAuthToken>(it)
            } catch (e: Exception) {
                null
            }
        }
    }

    actual suspend fun deleteToken(accountId: String) {
        memScoped {
            val query = CFDictionaryCreateMutable(kCFAllocatorDefault, 0, null, null)
            CFDictionarySetValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionarySetValue(query, kSecAttrService, CFBridgingRetain(serviceName))
            CFDictionarySetValue(query, kSecAttrAccount, CFBridgingRetain(accountId))
            SecItemDelete(query)
        }
        
        val ids = getAllAccountIds().toMutableList()
        if (ids.remove(accountId)) {
            saveAccountIds(ids)
        }
    }

    actual suspend fun getAllAccountIds(): List<String> {
        val prefs = platform.Foundation.NSUserDefaults.standardUserDefaults
        val idsString = prefs.stringForKey("omnidrive_account_ids") ?: "[]"
        return try {
            json.decodeFromString<List<String>>(idsString)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    private fun saveAccountIds(ids: List<String>) {
        val prefs = platform.Foundation.NSUserDefaults.standardUserDefaults
        prefs.setObject(json.encodeToString(ids), forKey = "omnidrive_account_ids")
    }
}
