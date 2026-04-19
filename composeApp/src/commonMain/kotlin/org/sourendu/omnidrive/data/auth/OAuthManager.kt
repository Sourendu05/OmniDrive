package org.sourendu.omnidrive.data.auth

import io.github.aakira.napier.Napier
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class OAuthManager(
    private val httpClient: HttpClient,
    private val oAuthConfig: OAuthConfig
) {
    companion object {
        const val AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
        const val TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"
        const val SCOPE = "https://www.googleapis.com/auth/drive.file openid email profile"
    }

    suspend fun startOAuthFlow(): OAuthTokenResponse {
        val pkce = createPkceChallenge()
        val state = generateCodeVerifier().take(16)
        
        val authUrl = URLBuilder(AUTH_ENDPOINT).apply {
            parameters.append("client_id", oAuthConfig.clientId)
            parameters.append("redirect_uri", oAuthConfig.redirectUri)
            parameters.append("response_type", "code")
            parameters.append("scope", SCOPE)
            parameters.append("code_challenge", pkce.codeChallenge)
            parameters.append("code_challenge_method", "S256")
            parameters.append("state", state)
            parameters.append("access_type", "offline")
            parameters.append("prompt", "select_account")
        }.buildString()

        val code = PlatformAuthLauncher().launchAndGetCode(authUrl)
        
        return exchangeCodeForTokens(
            code = code,
            codeVerifier = pkce.codeVerifier,
            clientId = oAuthConfig.clientId,
            redirectUri = oAuthConfig.redirectUri,
            clientSecret = oAuthConfig.clientSecret
        )
    }

    suspend fun refreshAccessToken(refreshToken: String): OAuthTokenResponse {
        val response = httpClient.post(TOKEN_ENDPOINT) {
            setBody(FormDataContent(Parameters.build {
                append("grant_type", "refresh_token")
                append("refresh_token", refreshToken)
                append("client_id", oAuthConfig.clientId)
                oAuthConfig.clientSecret?.let { append("client_secret", it) }
            }))
        }
        
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw Exception("Failed to refresh token: $bodyText")
        }
        
        val json = Json { ignoreUnknownKeys = true }
        return json.decodeFromString(bodyText)
    }

    private suspend fun exchangeCodeForTokens(
        code: String,
        codeVerifier: String,
        clientId: String,
        redirectUri: String,
        clientSecret: String?
    ): OAuthTokenResponse {
        val response = httpClient.post(TOKEN_ENDPOINT) {
            setBody(FormDataContent(Parameters.build {
                append("grant_type", "authorization_code")
                append("code", code)
                append("code_verifier", codeVerifier)
                append("client_id", clientId)
                append("redirect_uri", redirectUri)
                clientSecret?.let { append("client_secret", it) }
            }))
        }
        
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw Exception("Failed to exchange tokens: $bodyText")
        }

        val json = Json { ignoreUnknownKeys = true }
        return json.decodeFromString(bodyText)
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun decodeIdToken(idToken: String): IdTokenPayload {
        try {
            val parts = idToken.split(".")
            if (parts.size < 2) throw IllegalArgumentException("Invalid ID token format")
            
            // Re-pad Base64 if missing
            var base64Payload = parts[1].replace('-', '+').replace('_', '/')
            while (base64Payload.length % 4 != 0) {
                base64Payload += "="
            }
            
            val decodedString = Base64.decode(base64Payload).decodeToString()
            val json = Json { ignoreUnknownKeys = true }
            return json.decodeFromString(decodedString)
        } catch (e: Exception) {
            Napier.e("Failed to decode token", e)
            throw e
        }
    }
}
