package org.sourendu.omnidrive

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.aakira.napier.DebugAntilog
import io.github.aakira.napier.Napier
import org.koin.core.context.startKoin
import org.sourendu.omnidrive.di.allModules
import org.sourendu.omnidrive.di.platformModule

fun main() {
    Napier.base(DebugAntilog())

    startKoin {
        modules(allModules() + platformModule())
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "OmniDrive",
        ) {
            App()
        }
    }
}