package org.sourendu.omnidrive.di

import org.koin.core.module.Module
import org.koin.dsl.module
import org.sourendu.omnidrive.data.local.TokenStorage

actual fun platformModule(): Module = module {
    single { TokenStorage() }
}
