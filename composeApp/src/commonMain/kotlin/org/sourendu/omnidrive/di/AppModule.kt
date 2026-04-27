package org.sourendu.omnidrive.di

import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.api.DriveUploadClient
import org.sourendu.omnidrive.data.auth.OAuthConfig
import org.sourendu.omnidrive.data.auth.OAuthManager
import org.sourendu.omnidrive.data.auth.TokenRefreshService
import org.sourendu.omnidrive.data.local.TokenStorage
import org.sourendu.omnidrive.data.repository.AccountRepository
import org.sourendu.omnidrive.data.repository.IndexRepository
import org.sourendu.omnidrive.data.repository.JournalRepository
import org.sourendu.omnidrive.domain.usecase.AccountSetupUseCase
import org.sourendu.omnidrive.domain.usecase.SyncEngine
import org.sourendu.omnidrive.domain.usecase.UploadFileUseCase
import org.sourendu.omnidrive.domain.usecase.VirtualFileSystem
import org.sourendu.omnidrive.presentation.screen.AccountManagerScreenModel
import org.sourendu.omnidrive.presentation.screen.AddAccountScreenModel
import org.sourendu.omnidrive.presentation.screen.FileBrowserScreenModel
import org.sourendu.omnidrive.presentation.screen.FileDetailScreenModel
import org.sourendu.omnidrive.presentation.screen.OnboardingScreenModel
import org.sourendu.omnidrive.presentation.screen.SearchScreenModel
import org.sourendu.omnidrive.presentation.screen.SettingsScreenModel
import org.sourendu.omnidrive.presentation.screen.SplashScreenModel
import org.sourendu.omnidrive.presentation.screen.StorageDashboardScreenModel
import org.sourendu.omnidrive.util.PlatformFilePicker

fun allModules() = listOf(dataModule, domainModule, presentationModule)

val dataModule = module {
    single { Settings() }
    single { OAuthConfig() }
    single { TokenStorage() }
    single { PlatformFilePicker() }
    single { createHttpClient() }
    single { OAuthManager(get(), get()) }
    single { DriveApiClient(get()) }
    single { DriveUploadClient(get()) }
    single { TokenRefreshService(get(), get()) }
    single { AccountRepository(get()) }
    single { IndexRepository(get(), get(), get()) }
    single { JournalRepository(get()) }
}

val domainModule = module {
    single { VirtualFileSystem(get(), get(), get()) }
    factory { AccountSetupUseCase(get(), get(), get(), get(), get()) }
    factory { UploadFileUseCase(get(), get(), get(), get(), get(), get()) }
    single { SyncEngine(get(), get(), get(), get(), get(), get()) }
}

val presentationModule = module {
    factory { SplashScreenModel(get(), get(), get()) }
    factory { OnboardingScreenModel() }
    factory { AddAccountScreenModel(get()) }
    factory { FileBrowserScreenModel(get(), get(), get(), get(), get()) }
    factory { FileDetailScreenModel(get(), get(), get(), get()) }
    factory { SearchScreenModel(get(), get()) }
    factory { StorageDashboardScreenModel(get(), get(), get()) }
    factory { AccountManagerScreenModel(get(), get(), get(), get()) }
    factory { SettingsScreenModel(get(), get(), get()) }
}
