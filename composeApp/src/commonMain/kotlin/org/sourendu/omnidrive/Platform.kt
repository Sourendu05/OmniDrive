package org.sourendu.omnidrive

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
