@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.data.repository

import com.russhwolf.settings.Settings
import com.russhwolf.settings.set
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.sourendu.omnidrive.domain.model.JournalEntry
import org.sourendu.omnidrive.domain.model.JournalStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

class JournalRepository(private val settings: Settings) {
    private val mutex = Mutex()
    private val JOURNAL_KEY = "operation_journal"
    
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun loadAllEntries(): List<JournalEntry> {
        val jsonString = settings.getString(JOURNAL_KEY, "")
        if (jsonString.isEmpty()) return emptyList()
        return try {
            json.decodeFromString(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveAllEntries(entries: List<JournalEntry>) {
        settings[JOURNAL_KEY] = json.encodeToString(entries)
    }

    suspend fun create(entry: JournalEntry) {
        mutex.withLock {
            val entries = loadAllEntries().toMutableList()
            entries.removeAll { it.id == entry.id } // Replace if exists
            entries.add(entry)
            saveAllEntries(entries)
        }
    }

    suspend fun update(id: String, bytesTransferred: Long) {
        mutex.withLock {
            val entries = loadAllEntries().toMutableList()
            val index = entries.indexOfFirst { it.id == id }
            if (index != -1) {
                entries[index] = entries[index].copy(
                    bytesTransferred = bytesTransferred,
                    updatedAt = Clock.System.now()
                )
                saveAllEntries(entries)
            }
        }
    }

    suspend fun succeed(id: String) {
        mutex.withLock {
            val entries = loadAllEntries().toMutableList()
            val index = entries.indexOfFirst { it.id == id }
            if (index != -1) {
                entries[index] = entries[index].copy(
                    status = JournalStatus.SUCCESS,
                    updatedAt = Clock.System.now()
                )
                saveAllEntries(entries)
            }
        }
    }

    suspend fun fail(id: String, errorMessage: String) {
        mutex.withLock {
            val entries = loadAllEntries().toMutableList()
            val index = entries.indexOfFirst { it.id == id }
            if (index != -1) {
                entries[index] = entries[index].copy(
                    status = JournalStatus.FAILED,
                    errorMessage = errorMessage,
                    updatedAt = Clock.System.now()
                )
                saveAllEntries(entries)
            }
        }
    }

    suspend fun getEntry(id: String): JournalEntry? {
        return mutex.withLock {
            loadAllEntries().find { it.id == id }
        }
    }

    suspend fun getPending(): List<JournalEntry> {
        return mutex.withLock {
            loadAllEntries().filter { it.status == JournalStatus.PENDING || it.status == JournalStatus.RETRYING }
        }
    }

    suspend fun deleteOlderThan(age: Duration = 7.days) {
        mutex.withLock {
            val threshold = Clock.System.now() - age
            val entries = loadAllEntries().filter {
                it.updatedAt > threshold || (it.status == JournalStatus.PENDING || it.status == JournalStatus.RETRYING)
            }
            saveAllEntries(entries)
        }
    }
}
