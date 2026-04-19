package org.sourendu.omnidrive.data.auth

import kotlinx.serialization.Serializable

@Serializable
data class IdTokenPayload(
    val sub: String,
    val email: String,
    val name: String,
    val picture: String? = null
)
