package org.sourendu.omnidrive.di

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Creates the centralized HTTP Client used across the application.
 */
fun createHttpClient(): HttpClient = HttpClient {
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true // Drive API frequently adds new fields
            isLenient = true
        })
    }
    
    install(Logging) {
        level = LogLevel.INFO // Using INFO for production, change to BODY for dev debugging
    }
}
