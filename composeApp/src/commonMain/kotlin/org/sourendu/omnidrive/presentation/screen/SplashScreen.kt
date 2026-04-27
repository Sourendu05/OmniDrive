package org.sourendu.omnidrive.presentation.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.getScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import omnidrive.composeapp.generated.resources.Res
import omnidrive.composeapp.generated.resources.compose_multiplatform
import org.jetbrains.compose.resources.painterResource
import org.sourendu.omnidrive.data.repository.AccountRepository
import org.sourendu.omnidrive.domain.usecase.SyncEngine
import org.sourendu.omnidrive.domain.usecase.VirtualFileSystem

class SplashScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = getScreenModel<SplashScreenModel>()
        val state by screenModel.state.collectAsState()

        // Animate logo
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            visible = true
        }
        val scale by animateFloatAsState(
            targetValue = if (visible) 1f else 0.6f,
            animationSpec = tween(600),
            label = "splashScale"
        )
        val alpha by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = tween(600),
            label = "splashAlpha"
        )

        LaunchedEffect(state) {
            when (state) {
                is SplashState.NavigateToOnboarding -> navigator.replace(OnboardingScreen())
                is SplashState.NavigateToFileBrowser -> navigator.replace(FileBrowserScreen())
                SplashState.Loading -> { } // Wait
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(Res.drawable.compose_multiplatform),
                contentDescription = "App Logo",
                modifier = Modifier
                    .size(120.dp)
                    .scale(scale)
                    .alpha(alpha)
            )
        }
    }
}

sealed class SplashState {
    object Loading : SplashState()
    object NavigateToOnboarding : SplashState()
    object NavigateToFileBrowser : SplashState()
}

class SplashScreenModel(
    private val accountRepository: AccountRepository,
    private val vfs: VirtualFileSystem,
    private val syncEngine: SyncEngine
) : StateScreenModel<SplashState>(SplashState.Loading) {
    init {
        checkAccounts()
    }

    private fun checkAccounts() {
        screenModelScope.launch {
            val accounts = accountRepository.getAll()
            if (accounts.isEmpty()) {
                mutableState.value = SplashState.NavigateToOnboarding
            } else {
                val primary = accountRepository.getPrimary()
                if (primary != null) {
                    vfs.initialize(primary)
                }
                // Start background sync
                syncEngine.startSyncLoop()
                mutableState.value = SplashState.NavigateToFileBrowser
            }
        }
    }
}
