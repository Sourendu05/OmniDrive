package org.sourendu.omnidrive.di

import com.russhwolf.settings.Settings
import org.koin.dsl.module
import org.sourendu.omnidrive.data.api.DriveApiClient
import org.sourendu.omnidrive.data.api.DriveUploadClient
import org.sourendu.omnidrive.data.auth.OAuthManager
import org.sourendu.omnidrive.data.auth.TokenRefreshService
import org.sourendu.omnidrive.data.local.TokenStorage
import org.sourendu.omnidrive.data.repository.IndexRepository
import org.sourendu.omnidrive.data.repository.JournalRepository
import org.sourendu.omnidrive.domain.usecase.UploadFileUseCase
import org.sourendu.omnidrive.domain.usecase.VirtualFileSystem

val appModule = module {
    single { createHttpClient() }
    single { Settings() }
    single { TokenStorage() }
    
    single { DriveApiClient(get()) }
    single { DriveUploadClient(get()) }
    
    // Auth needs OAuthConfig which should be provided by platform-specific module, 
    // assuming it will be provided before or alongside appModule
    single { OAuthManager(get(), get()) }
    single { TokenRefreshService(get(), get()) }
    
    single { IndexRepository(get(), get()) }
    single { JournalRepository(get()) }
    
    single { VirtualFileSystem(get(), get()) }
    
    factory { UploadFileUseCase(get(), get(), get(), get(), get(), get()) }
}
