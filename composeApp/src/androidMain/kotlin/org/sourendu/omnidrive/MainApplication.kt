package org.sourendu.omnidrive

import android.app.Application
import io.github.aakira.napier.DebugAntilog
import io.github.aakira.napier.Napier
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.sourendu.omnidrive.di.allModules
import org.sourendu.omnidrive.di.platformModule

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        
        Napier.base(DebugAntilog())

        startKoin {
            androidContext(this@MainApplication)
            modules(allModules() + platformModule())
        }
    }
}
