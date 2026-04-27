package org.sourendu.omnidrive.di

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Creates the centralized HTTP Client used across the application.
 *
 * NOTE: The Ktor Logging plugin has been removed because it causes
 * StackOverflowError on Android when combined with ContentNegotiation.
 * Use Napier for application-level logging instead.
 */
fun createHttpClient(): HttpClient = HttpClient {
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true // Drive API frequently adds new fields
            isLenient = true
        })
    }
}
