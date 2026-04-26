package org.sourendu.omnidrive

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import org.koin.core.context.startKoin
import org.sourendu.omnidrive.di.allModules
import org.sourendu.omnidrive.di.platformModule

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    startKoin {
        modules(allModules() + platformModule())
    }
    ComposeViewport {
        App()
    }
}