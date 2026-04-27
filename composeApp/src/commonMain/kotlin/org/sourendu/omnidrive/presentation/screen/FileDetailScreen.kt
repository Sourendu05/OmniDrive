package org.sourendu.omnidrive.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import org.sourendu.omnidrive.domain.model.VirtualFile
import org.sourendu.omnidrive.domain.usecase.VirtualFileSystem
import org.sourendu.omnidrive.presentation.component.FileTypeIcon
import org.sourendu.omnidrive.presentation.component.LoadingIndicator
import org.sourendu.omnidrive.presentation.component.RenameDialog
import org.sourendu.omnidrive.presentation.util.FormatUtils

class FileDetailScreen(private val fileId: String) : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val model = getScreenModel<FileDetailScreenModel>()
        val state by model.state.collectAsState()

        LaunchedEffect(fileId) {
            model.loadFile(fileId)
        }

        var showDeleteConfirm by remember { mutableStateOf(false) }
        var showRenameDialog by remember { mutableStateOf(false) }

        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Delete File?") },
                text = { Text("This will permanently delete the file from Google Drive. This action cannot be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        model.deleteFile { navigator.pop() }
                    }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Rename dialog
        val currentState = state
        if (showRenameDialog && currentState is FileDetailState.Success) {
            RenameDialog(
                currentName = currentState.file.name,
                onConfirm = { newName ->
                    model.renameFile(newName)
                    showRenameDialog = false
                },
                onDismiss = { showRenameDialog = false }
            )
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Details") },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (currentState is FileDetailState.Success) {
                            IconButton(onClick = { showRenameDialog = true }) {
                                Icon(Icons.Default.Edit, "Rename")
                            }
                        }
                    }
                )
            }
        ) { padding ->
            when (state) {
                is FileDetailState.Loading -> LoadingIndicator()
                is FileDetailState.Error -> {
                    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                (state as FileDetailState.Error).message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
                is FileDetailState.Success -> {
                    val file = (state as FileDetailState.Success).file
                    val account = (state as FileDetailState.Success).account
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // File icon with background
                        Surface(
                            modifier = Modifier.size(96.dp),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                FileTypeIcon(
                                    mimeType = file.mimeType,
                                    isFolder = file.isFolder,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(24.dp))
                        Text(
                            file.name,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            FormatUtils.formatFileSize(file.size),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(24.dp))

                        // Info card
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                DetailRow("Account", account.email)
                                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                                DetailRow("Type", file.mimeType)
                                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                                DetailRow("Path", file.virtualPath)
                                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                                DetailRow("Modified", FormatUtils.formatRelativeTime(file.modifiedAt, org.sourendu.omnidrive.util.getCurrentTime()))
                                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                                DetailRow("Created", FormatUtils.formatRelativeTime(file.createdAt, org.sourendu.omnidrive.util.getCurrentTime()))
                                if (file.md5Checksum != null) {
                                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                                    DetailRow("MD5", file.md5Checksum)
                                }
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        // Action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { model.shareFile() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.OpenInBrowser, "Open", Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open in Drive")
                            }
                            FilledTonalButton(
                                onClick = { model.downloadFile() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Download, "Download", Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Save")
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Delete, "Delete", Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

sealed class FileDetailState {
    object Loading : FileDetailState()
    data class Success(val file: VirtualFile, val account: ConnectedAccount) : FileDetailState()
    data class Error(val message: String) : FileDetailState()
}

class FileDetailScreenModel(
    private val vfs: VirtualFileSystem,
    private val accountRepository: AccountRepository,
    private val driveApiClient: org.sourendu.omnidrive.data.api.DriveApiClient,
    private val tokenStorage: org.sourendu.omnidrive.data.local.TokenStorage
) : StateScreenModel<FileDetailState>(FileDetailState.Loading) {

    private var currentFileId: String? = null

    fun loadFile(fileId: String) {
        currentFileId = fileId
        screenModelScope.launch {
            val file = vfs.getFileById(fileId)
            if (file != null) {
                val account = accountRepository.getById(file.accountId)
                if (account != null) {
                    mutableState.value = FileDetailState.Success(file, account)
                } else {
                    mutableState.value = FileDetailState.Error("Account not found")
                }
            } else {
                mutableState.value = FileDetailState.Error("File not found")
            }
        }
    }

    fun renameFile(newName: String) {
        val currentState = state.value
        if (currentState is FileDetailState.Success) {
            screenModelScope.launch {
                try {
                    val primary = accountRepository.getPrimary() ?: return@launch
                    vfs.renameFile(currentState.file.id, newName, primary)
                    // Reload to see updated name
                    loadFile(currentState.file.id)
                } catch (e: Exception) {
                    mutableState.value = FileDetailState.Error(e.message ?: "Rename failed")
                }
            }
        }
    }

    fun deleteFile(onSuccess: () -> Unit) {
        val currentState = state.value
        if (currentState is FileDetailState.Success) {
            screenModelScope.launch {
                try {
                    val primary = accountRepository.getPrimary()
                    if (primary != null) {
                        vfs.deleteFileFromDrive(currentState.file, currentState.account, primary)
                        onSuccess()
                    }
                } catch (e: Exception) {
                    mutableState.value = FileDetailState.Error(e.message ?: "Failed to delete file")
                }
            }
        }
    }

    fun shareFile() {
        val currentState = state.value
        if (currentState is FileDetailState.Success) {
            val driveId = currentState.file.driveFileId
            val url = "https://drive.google.com/file/d/$driveId/view"
            org.sourendu.omnidrive.util.openUrl(url)
        }
    }

    fun downloadFile() {
        val currentState = state.value
        if (currentState is FileDetailState.Success) {
            screenModelScope.launch {
                try {
                    val token = tokenStorage.getToken(currentState.account.id)
                    if (token != null) {
                        val bytes = driveApiClient.downloadFileContent(currentState.file.driveFileId, token.accessToken)
                        org.sourendu.omnidrive.util.saveFileToDisk(currentState.file.name, bytes)
                    }
                } catch (e: Exception) {
                    mutableState.value = FileDetailState.Error(e.message ?: "Failed to download file")
                }
            }
        }
    }
}
