package org.sourendu.omnidrive.di

import com.russhwolf.settings.Settings
import org.koin.dsl.module
import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.api.DriveUploadClient
import org.sourendu.omnidrive.data.auth.OAuthConfig
import org.sourendu.omnidrive.data.auth.OAuthManager
import org.sourendu.omnidrive.data.auth.TokenRefreshService
import org.sourendu.omnidrive.data.repository.IndexRepository
import org.sourendu.omnidrive.data.repository.JournalRepository
import org.sourendu.omnidrive.domain.usecase.UploadFileUseCase
import org.sourendu.omnidrive.domain.usecase.VirtualFileSystem

val networkModule = module {
    single { createHttpClient() }
}

val driveModule = module {
    single { DriveApiClient(get()) }
    single { DriveUploadClient(get()) }
}

val authModule = module {
    single { OAuthConfig() }
    single { OAuthManager(get(), get()) }
    single { TokenRefreshService(get(), get()) }
}

val domainModule = module {
    single { Settings() }
    single { IndexRepository(get(), get()) }
    single { JournalRepository(get()) }
    single { VirtualFileSystem(get(), get()) }
    factory { UploadFileUseCase(get(), get(), get(), get(), get(), get()) }
}

val presentationModule = module {
    // Add ScreenModels here later
}

fun allModules() = listOf(
    networkModule, driveModule, authModule, domainModule, presentationModule
)
