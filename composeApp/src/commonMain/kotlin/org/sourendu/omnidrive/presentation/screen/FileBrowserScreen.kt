package org.sourendu.omnidrive.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.getScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.sourendu.omnidrive.data.repository.AccountRepository
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.VirtualFile
import org.sourendu.omnidrive.domain.usecase.SyncEngine
import org.sourendu.omnidrive.domain.usecase.UploadFileUseCase
import org.sourendu.omnidrive.domain.usecase.VirtualFileSystem
import org.sourendu.omnidrive.presentation.component.*
import org.sourendu.omnidrive.presentation.theme.AccountColors
import org.sourendu.omnidrive.util.PlatformFilePicker

class FileBrowserScreen(private val path: String = "/") : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val model = getScreenModel<FileBrowserScreenModel>()
        val state by model.state.collectAsState()

        LaunchedEffect(path) {
            model.loadDirectory(path)
        }

        var showCreateFolderDialog by remember { mutableStateOf(false) }
        var showFabMenu by remember { mutableStateOf(false) }
        var fileToRename by remember { mutableStateOf<VirtualFile?>(null) }
        var fileToDelete by remember { mutableStateOf<VirtualFile?>(null) }

        // Create folder dialog
        if (showCreateFolderDialog) {
            CreateFolderDialog(
                onConfirm = { name ->
                    model.createFolder(name, path)
                    showCreateFolderDialog = false
                },
                onDismiss = { showCreateFolderDialog = false }
            )
        }

        // Rename dialog
        if (fileToRename != null) {
            RenameDialog(
                currentName = fileToRename!!.name,
                onConfirm = { newName ->
                    model.renameFile(fileToRename!!.id, newName)
                    fileToRename = null
                },
                onDismiss = { fileToRename = null }
            )
        }

        // Delete confirmation dialog
        if (fileToDelete != null) {
            AlertDialog(
                onDismissRequest = { fileToDelete = null },
                title = { Text("Delete ${if (fileToDelete!!.isFolder) "Folder" else "File"}?") },
                text = { Text("\"${fileToDelete!!.name}\" will be permanently deleted from Google Drive.") },
                confirmButton = {
                    TextButton(onClick = {
                        model.deleteFile(fileToDelete!!)
                        fileToDelete = null
                    }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { fileToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        PathBreadcrumb(
                            path = path,
                            onPathClick = { clickedPath ->
                                navigator.replaceAll(FileBrowserScreen(clickedPath))
                            }
                        )
                    },
                    actions = {
                        // Sync status indicator
                        SyncStatusIndicator(syncState = state.syncState)

                        IconButton(onClick = { navigator.push(SearchScreen()) }) {
                            Icon(Icons.Default.Search, "Search")
                        }
                        IconButton(onClick = { navigator.push(StorageDashboardScreen()) }) {
                            Icon(Icons.Default.Storage, "Storage")
                        }
                    }
                )
            },
            floatingActionButton = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Expanded FAB menu items
                    AnimatedVisibility(visible = showFabMenu) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SmallFloatingActionButton(
                                onClick = {
                                    showCreateFolderDialog = true
                                    showFabMenu = false
                                },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Icon(Icons.Default.CreateNewFolder, "Create Folder")
                            }
                            SmallFloatingActionButton(
                                onClick = {
                                    model.triggerFilePicker(path)
                                    showFabMenu = false
                                },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Icon(Icons.Default.UploadFile, "Upload File")
                            }
                        }
                    }
                    FloatingActionButton(
                        onClick = { showFabMenu = !showFabMenu }
                    ) {
                        Icon(
                            if (showFabMenu) Icons.Default.Close else Icons.Default.Add,
                            "Actions"
                        )
                    }
                }
            },
            bottomBar = {
                Column {
                    // Upload progress
                    UploadProgressBar(activeUploads = state.activeUploads)
                    MainBottomNavigation(navigator)
                }
            }
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { model.refresh() },
                modifier = Modifier.padding(padding)
            ) {
                when {
                    state.isLoading && state.files.isEmpty() -> LoadingIndicator()
                    state.files.isEmpty() -> EmptyStateMessage(
                        icon = Icons.Default.FolderOpen,
                        headline = "Folder is empty",
                        subtitle = "Tap the + button to upload files or create a folder"
                    )
                    else -> {
                        val accountsMap = state.accounts.associateBy { it.id }

                        // Sort files: folders first, then by sort preference
                        val sortedFiles = remember(state.files, state.sortBy) {
                            val folders = state.files.filter { it.isFolder }
                            val files = state.files.filter { !it.isFolder }

                            val sortedFolders = when (state.sortBy) {
                                SortBy.NAME -> folders.sortedBy { it.name.lowercase() }
                                SortBy.DATE -> folders.sortedByDescending { it.modifiedAt }
                                SortBy.SIZE -> folders.sortedBy { it.name.lowercase() }
                            }
                            val sortedFilesList = when (state.sortBy) {
                                SortBy.NAME -> files.sortedBy { it.name.lowercase() }
                                SortBy.DATE -> files.sortedByDescending { it.modifiedAt }
                                SortBy.SIZE -> files.sortedByDescending { it.size }
                            }
                            sortedFolders + sortedFilesList
                        }

                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            // Sort controls
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SortBy.entries.forEach { sort ->
                                        FilterChip(
                                            selected = state.sortBy == sort,
                                            onClick = { model.setSortBy(sort) },
                                            label = { Text(sort.label) },
                                            leadingIcon = if (state.sortBy == sort) {
                                                { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                                            } else null
                                        )
                                    }
                                }
                            }

                            items(
                                items = sortedFiles,
                                key = { it.id }
                            ) { file ->
                                val accountColorHex = accountsMap[file.accountId]?.color ?: "#808080"

                                // File context menu
                                var showContextMenu by remember { mutableStateOf(false) }

                                Box {
                                    FileCard(
                                        file = file,
                                        accountColor = AccountColors.parse(accountColorHex),
                                        onClick = {
                                            if (file.isFolder) {
                                                navigator.push(FileBrowserScreen(file.virtualPath))
                                            } else {
                                                navigator.push(FileDetailScreen(file.id))
                                            }
                                        },
                                        onLongClick = { showContextMenu = true }
                                    )

                                    DropdownMenu(
                                        expanded = showContextMenu,
                                        onDismissRequest = { showContextMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Rename") },
                                            onClick = {
                                                showContextMenu = false
                                                fileToRename = file
                                            },
                                            leadingIcon = { Icon(Icons.Default.Edit, null) }
                                        )
                                        if (!file.isFolder) {
                                            DropdownMenuItem(
                                                text = { Text("Details") },
                                                onClick = {
                                                    showContextMenu = false
                                                    navigator.push(FileDetailScreen(file.id))
                                                },
                                                leadingIcon = { Icon(Icons.Default.Info, null) }
                                            )
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                showContextMenu = false
                                                fileToDelete = file
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                                            }
                                        )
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
}

enum class SortBy(val label: String) {
    NAME("Name"),
    DATE("Date"),
    SIZE("Size")
}

data class FileBrowserUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val files: List<VirtualFile> = emptyList(),
    val accounts: List<ConnectedAccount> = emptyList(),
    val currentPath: String = "/",
    val sortBy: SortBy = SortBy.NAME,
    val syncState: SyncEngine.SyncState = SyncEngine.SyncState.Idle,
    val activeUploads: Int = 0,
    val error: String? = null
)

class FileBrowserScreenModel(
    private val vfs: VirtualFileSystem,
    private val accountRepository: AccountRepository,
    private val filePicker: PlatformFilePicker,
    private val uploadFileUseCase: UploadFileUseCase,
    private val syncEngine: SyncEngine
) : StateScreenModel<FileBrowserUiState>(FileBrowserUiState()) {

    private var currentPath: String = "/"

    init {
        // Subscribe to sync state
        screenModelScope.launch {
            syncEngine.syncState.collectLatest { syncState ->
                mutableState.value = state.value.copy(syncState = syncState)
            }
        }

        // Subscribe to pending operations count
        screenModelScope.launch {
            syncEngine.pendingOperations.collectLatest { pending ->
                mutableState.value = state.value.copy(activeUploads = pending)
            }
        }
    }

    fun loadDirectory(path: String) {
        currentPath = path
        screenModelScope.launch {
            // Subscribe to VFS files reactively
            vfs.files.collectLatest { _ ->
                val accounts = accountRepository.getAll()
                val files = vfs.listDirectory(path)
                mutableState.value = state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    files = files,
                    accounts = accounts,
                    currentPath = path
                )
            }
        }

        // Also subscribe to account changes
        screenModelScope.launch {
            accountRepository.accountsFlow.collectLatest { accounts ->
                mutableState.value = state.value.copy(accounts = accounts)
            }
        }
    }

    fun refresh() {
        screenModelScope.launch {
            mutableState.value = state.value.copy(isRefreshing = true)
            try {
                syncEngine.syncNow()
            } catch (e: Exception) {
                Napier.e("Refresh failed", e)
            }
            mutableState.value = state.value.copy(isRefreshing = false)
        }
    }

    fun setSortBy(sort: SortBy) {
        mutableState.value = state.value.copy(sortBy = sort)
    }

    fun triggerFilePicker(destinationPath: String) {
        screenModelScope.launch {
            try {
                val pickedFile = filePicker.pickFile()
                if (pickedFile != null) {
                    val accounts = accountRepository.getAll()
                    val primary = accountRepository.getPrimary()
                    if (primary != null) {
                        uploadFileUseCase.execute(
                            fileName = pickedFile.name,
                            data = pickedFile.bytes,
                            mimeType = pickedFile.mimeType,
                            virtualDestinationPath = destinationPath,
                            accounts = accounts,
                            primaryAccount = primary
                        ).collect { /* Progress tracked by journal */ }
                    }
                }
            } catch (e: Exception) {
                Napier.e("Upload failed", e)
                mutableState.value = state.value.copy(error = e.message)
            }
        }
    }

    fun createFolder(name: String, parentPath: String) {
        screenModelScope.launch {
            try {
                val primary = accountRepository.getPrimary() ?: return@launch
                vfs.createFolder(name, parentPath, primary)
            } catch (e: Exception) {
                Napier.e("Create folder failed", e)
            }
        }
    }

    fun renameFile(fileId: String, newName: String) {
        screenModelScope.launch {
            try {
                val primary = accountRepository.getPrimary() ?: return@launch
                vfs.renameFile(fileId, newName, primary)
            } catch (e: Exception) {
                Napier.e("Rename failed", e)
            }
        }
    }

    fun deleteFile(file: VirtualFile) {
        screenModelScope.launch {
            try {
                val account = accountRepository.getById(file.accountId) ?: return@launch
                val primary = accountRepository.getPrimary() ?: return@launch
                vfs.deleteFileFromDrive(file, account, primary)
            } catch (e: Exception) {
                Napier.e("Delete failed", e)
            }
        }
    }
}
