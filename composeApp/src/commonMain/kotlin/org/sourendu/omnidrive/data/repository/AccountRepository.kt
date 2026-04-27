package org.sourendu.omnidrive.data.repository

import com.russhwolf.settings.Settings
import com.russhwolf.settings.set
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.sourendu.omnidrive.domain.model.ConnectedAccount

class AccountRepository(private val settings: Settings) {
    private val mutex = Mutex()
    private val ACCOUNTS_KEY = "connected_accounts"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Reactive state for UI
    private val _accountsFlow = MutableStateFlow<List<ConnectedAccount>>(emptyList())
    val accountsFlow: StateFlow<List<ConnectedAccount>> = _accountsFlow.asStateFlow()

    init {
        _accountsFlow.value = loadAllAccounts()
    }

    private fun loadAllAccounts(): List<ConnectedAccount> {
        val jsonString = settings.getString(ACCOUNTS_KEY, "")
        if (jsonString.isEmpty()) return emptyList()
        return try {
            json.decodeFromString(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveAllAccounts(accounts: List<ConnectedAccount>) {
        settings[ACCOUNTS_KEY] = json.encodeToString(accounts)
        _accountsFlow.value = accounts
    }

    suspend fun getAll(): List<ConnectedAccount> {
        return mutex.withLock {
            loadAllAccounts()
        }
    }

    suspend fun getById(id: String): ConnectedAccount? {
        return mutex.withLock {
            loadAllAccounts().find { it.id == id }
        }
    }

    suspend fun getPrimary(): ConnectedAccount? {
        return mutex.withLock {
            loadAllAccounts().find { it.isPrimary } ?: loadAllAccounts().firstOrNull()
        }
    }

    suspend fun save(account: ConnectedAccount) {
        mutex.withLock {
            val existing = loadAllAccounts().filter { it.id != account.id }

            val result = if (existing.isEmpty() || account.isPrimary) {
                val cleared = existing.map { it.copy(isPrimary = false) }
                cleared + account.copy(isPrimary = true)
            } else {
                existing + account.copy(isPrimary = false)
            }
            saveAllAccounts(result)
        }
    }

    suspend fun remove(id: String) {
        mutex.withLock {
            val accounts = loadAllAccounts().toMutableList()
            val wasPrimary = accounts.find { it.id == id }?.isPrimary == true
            accounts.removeAll { it.id == id }

            if (wasPrimary && accounts.isNotEmpty()) {
                val first = accounts.removeAt(0)
                accounts.add(0, first.copy(isPrimary = true))
            }
            saveAllAccounts(accounts)
        }
    }

    suspend fun setPrimary(id: String) {
        mutex.withLock {
            val accounts = loadAllAccounts()
            if (accounts.any { it.id == id }) {
                val updated = accounts.map { it.copy(isPrimary = it.id == id) }
                saveAllAccounts(updated)
            }
        }
    }

    suspend fun updateQuota(id: String, used: Long, total: Long) {
        mutex.withLock {
            val accounts = loadAllAccounts().toMutableList()
            val index = accounts.indexOfFirst { it.id == id }
            if (index != -1) {
                accounts[index] = accounts[index].copy(quotaUsed = used, quotaTotal = total)
                saveAllAccounts(accounts)
            }
        }
    }

    /**
     * Force refresh the reactive flow from settings.
     */
    suspend fun refreshFlow() {
        mutex.withLock {
            _accountsFlow.value = loadAllAccounts()
        }
    }
}
