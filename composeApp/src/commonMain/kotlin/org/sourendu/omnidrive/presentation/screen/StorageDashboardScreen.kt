package org.sourendu.omnidrive.presentation.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.getScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.local.TokenStorage
import org.sourendu.omnidrive.data.repository.AccountRepository
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.usagePercent
import org.sourendu.omnidrive.presentation.component.AccountStorageCard
import org.sourendu.omnidrive.presentation.component.TotalStorageBar
import org.sourendu.omnidrive.presentation.util.FormatUtils

class StorageDashboardScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val model = getScreenModel<StorageDashboardScreenModel>()
        val state by model.state.collectAsState()

        LaunchedEffect(Unit) {
            model.refreshQuotas()
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Storage") },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.Default.ArrowBack, "Back")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                // Pooled storage header
                item {
                    val totalUsed = state.accounts.sumOf { it.quotaUsed }
                    val totalQuota = state.accounts.sumOf { it.quotaTotal }
                    TotalStorageBar(totalUsed, totalQuota)
                }

                // Per-account storage cards
                items(state.accounts) { account ->
                    AccountStorageCard(account)
                }

                if (state.isRefreshing) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "Refreshing quotas...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

data class StorageUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val accounts: List<ConnectedAccount> = emptyList()
)

class StorageDashboardScreenModel(
    private val accountRepository: AccountRepository,
    private val driveApiClient: DriveApiClient,
    private val tokenStorage: TokenStorage
) : StateScreenModel<StorageUiState>(StorageUiState()) {
    init {
        // Reactive subscription
        screenModelScope.launch {
            accountRepository.accountsFlow.collectLatest { accounts ->
                mutableState.value = state.value.copy(
                    isLoading = false,
                    accounts = accounts
                )
            }
        }
    }

    fun refreshQuotas() {
        screenModelScope.launch {
            mutableState.value = state.value.copy(isRefreshing = true)
            val accounts = accountRepository.getAll()
            for (account in accounts) {
                try {
                    val token = tokenStorage.getToken(account.id) ?: continue
                    val about = driveApiClient.getAbout(token.accessToken)
                    val used = about.storageQuota.usageInDrive?.toLongOrNull()
                        ?: about.storageQuota.usage.toLongOrNull() ?: 0L
                    val total = about.storageQuota.limit?.toLongOrNull() ?: 0L
                    accountRepository.updateQuota(account.id, used, total)
                } catch (e: Exception) {
                    // Continue with other accounts
                }
            }
            mutableState.value = state.value.copy(isRefreshing = false)
        }
    }
}
