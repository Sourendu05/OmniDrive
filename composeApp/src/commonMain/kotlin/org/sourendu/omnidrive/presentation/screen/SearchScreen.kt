package org.sourendu.omnidrive.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import org.sourendu.omnidrive.data.repository.AccountRepository
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.VirtualFile
import org.sourendu.omnidrive.domain.usecase.VirtualFileSystem
import org.sourendu.omnidrive.presentation.component.EmptyStateMessage
import org.sourendu.omnidrive.presentation.component.FileCard
import org.sourendu.omnidrive.presentation.theme.AccountColors

class SearchScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val model = getScreenModel<SearchScreenModel>()
        val state by model.state.collectAsState()

        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = { model.setQuery(it) },
                            modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                            placeholder = { Text("Search files...") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, "Search") },
                            trailingIcon = {
                                if (state.query.isNotEmpty()) {
                                    IconButton(onClick = { model.setQuery("") }) {
                                        Icon(Icons.Default.Clear, "Clear")
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }
                )
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when {
                    state.query.isEmpty() -> {
                        EmptyStateMessage(
                            icon = Icons.Default.Search,
                            headline = "Search OmniDrive",
                            subtitle = "Find files by name, path, or extension across all accounts."
                        )
                    }
                    state.isSearching -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    state.results.isEmpty() -> {
                        EmptyStateMessage(
                            icon = Icons.Default.SearchOff,
                            headline = "No results found",
                            subtitle = "Try different keywords or check the file name."
                        )
                    }
                    else -> {
                        val accountsMap = state.accounts.associateBy { it.id }
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                Text(
                                    "${state.results.size} results",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            items(
                                items = state.results,
                                key = { it.id }
                            ) { file ->
                                val accountColorHex = accountsMap[file.accountId]?.color ?: "#808080"
                                FileCard(
                                    file = file,
                                    accountColor = AccountColors.parse(accountColorHex),
                                    onClick = {
                                        if (file.isFolder) {
                                            navigator.push(FileBrowserScreen(file.virtualPath))
                                        } else {
                                            navigator.push(FileDetailScreen(file.id))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

data class SearchUiState(
    val query: String = "",
    val results: List<VirtualFile> = emptyList(),
    val accounts: List<ConnectedAccount> = emptyList(),
    val isSearching: Boolean = false
)

@OptIn(FlowPreview::class)
class SearchScreenModel(
    private val vfs: VirtualFileSystem,
    private val accountRepository: AccountRepository
) : StateScreenModel<SearchUiState>(SearchUiState()) {

    private val queryFlow = MutableStateFlow("")

    init {
        screenModelScope.launch {
            accountRepository.accountsFlow.collectLatest { accounts ->
                mutableState.value = state.value.copy(accounts = accounts)
            }
        }

        screenModelScope.launch {
            queryFlow.debounce(300).collectLatest { q ->
                if (q.isBlank()) {
                    mutableState.value = state.value.copy(query = q, results = emptyList(), isSearching = false)
                } else {
                    mutableState.value = state.value.copy(query = q, isSearching = true)
                    val results = vfs.search(q)
                    mutableState.value = state.value.copy(results = results, isSearching = false)
                }
            }
        }
    }

    fun setQuery(q: String) {
        mutableState.value = state.value.copy(query = q)
        queryFlow.value = q
    }
}
