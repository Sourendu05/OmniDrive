package org.sourendu.omnidrive.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import org.sourendu.omnidrive.domain.usecase.AccountSetupUseCase
import org.sourendu.omnidrive.presentation.component.LoadingIndicator
import org.sourendu.omnidrive.presentation.component.MainBottomNavigation
import org.sourendu.omnidrive.presentation.theme.AccountColors
import org.sourendu.omnidrive.presentation.util.FormatUtils

class AccountManagerScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val model = getScreenModel<AccountManagerScreenModel>()
        val state by model.state.collectAsState()

        var showDeleteConfirm by remember { mutableStateOf<String?>(null) }

        if (showDeleteConfirm != null) {
            val accountId = showDeleteConfirm!!
            val account = state.accounts.find { it.id == accountId }
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = null },
                title = { Text("Remove Account?") },
                text = { Text("Are you sure you want to remove ${account?.email}? Files will remain on Google Drive but won't be accessible here.") },
                confirmButton = {
                    TextButton(onClick = {
                        model.removeAccount(accountId)
                        showDeleteConfirm = null
                    }) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        Scaffold(
            topBar = {
                TopAppBar(title = { Text("Accounts") })
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { navigator.push(AddAccountScreen()) }) {
                    Icon(Icons.Default.Add, "Add Account")
                }
            },
            bottomBar = { MainBottomNavigation(navigator) }
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { model.refreshQuotas() },
                modifier = Modifier.padding(padding)
            ) {
                if (state.isLoading) {
                    LoadingIndicator()
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.accounts) { account ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Account color dot
                                        Surface(
                                            modifier = Modifier.size(40.dp),
                                            shape = MaterialTheme.shapes.medium,
                                            color = AccountColors.parse(account.color)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }

                                        Spacer(Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    account.displayName,
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                if (account.isPrimary) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                    ) {
                                                        Text("Primary")
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                account.email,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        // More options
                                        var showMenu by remember { mutableStateOf(false) }
                                        Box {
                                            IconButton(onClick = { showMenu = true }) {
                                                Icon(Icons.Default.MoreVert, "Options")
                                            }
                                            DropdownMenu(
                                                expanded = showMenu,
                                                onDismissRequest = { showMenu = false }
                                            ) {
                                                if (!account.isPrimary) {
                                                    DropdownMenuItem(
                                                        text = { Text("Set as Primary") },
                                                        onClick = {
                                                            showMenu = false
                                                            model.setPrimary(account.id)
                                                        },
                                                        leadingIcon = { Icon(Icons.Default.Star, null) }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text("Remove", color = MaterialTheme.colorScheme.error) },
                                                    onClick = {
                                                        showMenu = false
                                                        showDeleteConfirm = account.id
                                                    },
                                                    leadingIcon = {
                                                        Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // Storage usage bar
                                    if (account.quotaTotal > 0) {
                                        Spacer(Modifier.height(12.dp))
                                        val percent = account.usagePercent
                                        LinearProgressIndicator(
                                            progress = { percent },
                                            modifier = Modifier.fillMaxWidth().height(6.dp),
                                            color = if (percent > 0.8f)
                                                MaterialTheme.colorScheme.error
                                            else
                                                AccountColors.parse(account.color),
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "${FormatUtils.formatFileSize(account.quotaUsed)} of ${FormatUtils.formatFileSize(account.quotaTotal)} used",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Token status
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (account.isTokenValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = if (account.isTokenValid) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (account.isTokenValid) "Connected" else "Needs Re-auth",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (!account.isTokenValid) {
                                        Spacer(Modifier.height(12.dp))
                                        FilledTonalButton(
                                            onClick = { model.reAuthenticate(account.id) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Re-authenticate")
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom spacing for FAB
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }
}

data class AccountUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val accounts: List<ConnectedAccount> = emptyList()
)

class AccountManagerScreenModel(
    private val accountRepository: AccountRepository,
    private val tokenStorage: TokenStorage,
    private val accountSetupUseCase: AccountSetupUseCase,
    private val driveApiClient: DriveApiClient
) : StateScreenModel<AccountUiState>(AccountUiState()) {

    init {
        // Reactive subscription to accounts
        screenModelScope.launch {
            accountRepository.accountsFlow.collectLatest { accounts ->
                mutableState.value = state.value.copy(
                    isLoading = false,
                    accounts = accounts
                )
            }
        }
    }

    fun loadAccounts() {
        screenModelScope.launch {
            val accounts = accountRepository.getAll()
            mutableState.value = AccountUiState(isLoading = false, accounts = accounts)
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

    fun removeAccount(id: String) {
        screenModelScope.launch {
            tokenStorage.deleteToken(id)
            accountRepository.remove(id)
        }
    }

    fun setPrimary(id: String) {
        screenModelScope.launch {
            accountRepository.setPrimary(id)
        }
    }

    fun reAuthenticate(id: String) {
        screenModelScope.launch {
            accountSetupUseCase.execute()
        }
    }
}
