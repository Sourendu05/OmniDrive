package org.sourendu.omnidrive.presentation.theme

import androidx.compose.ui.graphics.Color

object AccountColors {
    fun parse(hex: String): Color {
        return try {
            val colorString = if (hex.startsWith("#")) hex.substring(1) else hex
            val colorLong = colorString.toLong(16)
            Color(colorLong or 0xFF000000) // Ensure fully opaque
        } catch (e: Exception) {
            Color.Gray // Fallback
        }
    }
}
