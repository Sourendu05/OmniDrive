package org.sourendu.omnidrive.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.getScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.sourendu.omnidrive.data.repository.JournalRepository
import org.sourendu.omnidrive.domain.usecase.SyncEngine
import org.sourendu.omnidrive.presentation.component.MainBottomNavigation

class SettingsScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val model = getScreenModel<SettingsScreenModel>()
        val state by model.state.collectAsState()

        Scaffold(
            topBar = { TopAppBar(title = { Text("Settings") }) },
            bottomBar = { MainBottomNavigation(navigator) }
        ) { padding ->
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                item {
                    SettingsGroupHeader("Sync")
                    SettingsItem(
                        title = "Sync Status",
                        subtitle = when (state.syncState) {
                            is SyncEngine.SyncState.Idle -> "Last synced: ${state.lastSyncInfo}"
                            is SyncEngine.SyncState.Syncing -> "Syncing now..."
                            is SyncEngine.SyncState.Error -> "Sync error"
                            is SyncEngine.SyncState.Offline -> "Offline"
                        },
                        icon = Icons.Default.Sync,
                        onClick = { model.triggerSync() }
                    )
                    SettingsItem(
                        title = "Sync Now",
                        subtitle = "Force sync files with Google Drive",
                        icon = Icons.Default.CloudSync,
                        onClick = { model.triggerSync() }
                    )
                    HorizontalDivider()
                }

                item {
                    SettingsGroupHeader("Storage")
                    SettingsItem(
                        title = "Storage Dashboard",
                        subtitle = "View storage usage across accounts",
                        icon = Icons.Default.Storage,
                        onClick = { navigator.push(StorageDashboardScreen()) }
                    )
                    SettingsItem(
                        title = "Clear Operation History",
                        subtitle = "Remove completed upload/download records",
                        icon = Icons.Default.CleaningServices,
                        onClick = { model.clearJournalHistory() }
                    )
                    HorizontalDivider()
                }

                item {
                    SettingsGroupHeader("Privacy & Security")
                    SettingsItem(
                        title = "Google Drive Access",
                        subtitle = "OmniDrive only uses the drive.file scope and can only see files it created.",
                        icon = Icons.Default.Security,
                        onClick = null
                    )
                    HorizontalDivider()
                }

                item {
                    SettingsGroupHeader("About")
                    SettingsItem(
                        title = "Version",
                        subtitle = "1.0.0",
                        icon = Icons.Default.Info,
                        onClick = null
                    )
                    SettingsItem(
                        title = "Open Source Licenses",
                        subtitle = "View third-party software notices",
                        icon = Icons.Default.Description,
                        onClick = { /* TODO show licenses */ }
                    )
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsItem(
    title: String,
    subtitle: String? = null,
    icon: ImageVector = Icons.Default.ChevronRight,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null, onClick = onClick ?: {})
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (onClick != null) {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

data class SettingsUiState(
    val syncState: SyncEngine.SyncState = SyncEngine.SyncState.Idle,
    val lastSyncInfo: String = "Never"
)

class SettingsScreenModel(
    private val settings: Settings,
    private val syncEngine: SyncEngine,
    private val journalRepository: JournalRepository
) : StateScreenModel<SettingsUiState>(SettingsUiState()) {

    init {
        screenModelScope.launch {
            syncEngine.syncState.collectLatest { syncState ->
                mutableState.value = state.value.copy(syncState = syncState)
            }
        }
        screenModelScope.launch {
            syncEngine.lastSyncTime.collectLatest { time ->
                val info = if (time != null) {
                    val diff = org.sourendu.omnidrive.util.getCurrentTime() - time
                    when {
                        diff.inWholeSeconds < 60 -> "Just now"
                        diff.inWholeMinutes < 60 -> "${diff.inWholeMinutes}m ago"
                        else -> "${diff.inWholeHours}h ago"
                    }
                } else "Never"
                mutableState.value = state.value.copy(lastSyncInfo = info)
            }
        }
    }

    fun triggerSync() {
        screenModelScope.launch {
            syncEngine.syncNow()
        }
    }

    fun clearJournalHistory() {
        screenModelScope.launch {
            journalRepository.clearCompleted()
        }
    }
}
