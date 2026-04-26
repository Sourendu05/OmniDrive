package org.sourendu.omnidrive

import androidx.compose.ui.window.ComposeUIViewController
import org.koin.core.context.startKoin
import org.sourendu.omnidrive.di.allModules
import org.sourendu.omnidrive.di.platformModule

private var koinStarted = false

fun initKoin() {
    if (!koinStarted) {
        startKoin {
            modules(allModules() + platformModule())
        }
        koinStarted = true
    }
}

fun MainViewController() = run {
    initKoin()
    ComposeUIViewController { App() }
}