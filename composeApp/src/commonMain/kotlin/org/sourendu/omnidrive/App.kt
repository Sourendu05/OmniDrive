package org.sourendu.omnidrive

import androidx.compose.runtime.Composable
import cafe.adriel.voyager.navigator.Navigator
import org.koin.compose.KoinContext
import org.sourendu.omnidrive.presentation.screen.SplashScreen
import org.sourendu.omnidrive.presentation.theme.OmniDriveTheme

@Composable
fun App() {
    KoinContext {
        OmniDriveTheme {
            Navigator(SplashScreen())
        }
    }
}
