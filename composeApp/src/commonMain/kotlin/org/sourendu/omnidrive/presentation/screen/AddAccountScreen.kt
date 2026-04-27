package org.sourendu.omnidrive.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.getScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import org.sourendu.omnidrive.data.repository.AccountRepository
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.usecase.AccountSetupUseCase

class AddAccountScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = getScreenModel<AddAccountScreenModel>()
        val state by screenModel.state.collectAsState()

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Add Account") },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (state) {
                    is AddAccountState.Idle -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Connect Google Account",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "We can only see the OmniDrive/ folder. Your other files stay private.",
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(Modifier.height(32.dp))
                            Button(onClick = { screenModel.startSetup() }) {
                                Text("Connect")
                            }
                        }
                    }
                    is AddAccountState.Loading -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(16.dp))
                            Text("Setting up account...")
                        }
                    }
                    is AddAccountState.Success -> {
                        val account = (state as AddAccountState.Success).account
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Success",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(16.dp))
                            Text("Successfully added ${account.email}")
                            Spacer(Modifier.height(32.dp))
                            Button(onClick = {
                                if (account.isPrimary) {
                                    navigator.replaceAll(FileBrowserScreen())
                                } else {
                                    navigator.pop()
                                }
                            }) {
                                Text("Continue")
                            }
                        }
                    }
                    is AddAccountState.Error -> {
                        val error = (state as AddAccountState.Error).message
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = "Error",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(error, color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(32.dp))
                            Button(onClick = { screenModel.startSetup() }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
    }
}

sealed class AddAccountState {
    object Idle : AddAccountState()
    object Loading : AddAccountState()
    data class Success(val account: ConnectedAccount) : AddAccountState()
    data class Error(val message: String) : AddAccountState()
}

class AddAccountScreenModel(
    private val accountSetupUseCase: AccountSetupUseCase
) : StateScreenModel<AddAccountState>(AddAccountState.Idle) {

    fun startSetup() {
        mutableState.value = AddAccountState.Loading
        screenModelScope.launch {
            val result = accountSetupUseCase.execute()
            result.onSuccess { account ->
                mutableState.value = AddAccountState.Success(account)
            }.onFailure { e ->
                mutableState.value = AddAccountState.Error(e.message ?: "Failed to add account")
            }
        }
    }
}
