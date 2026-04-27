@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.presentation.util

import kotlin.math.ln
import kotlin.math.pow
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.Instant

object FormatUtils {
    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val exp = (ln(bytes.toDouble()) / ln(1024.0)).toInt()
        val pre = "KMGTPE"[exp - 1] + "B"
        val value = bytes / 1024.0.pow(exp.toDouble())
        
        // Format to 1 decimal place without formatting library
        val rounded = (value * 10.0).toInt() / 10.0
        val str = if (rounded == rounded.toInt().toDouble()) {
            rounded.toInt().toString()
        } else {
            rounded.toString()
        }
        return "$str $pre"
    }

    fun formatRelativeTime(instant: Instant, now: Instant): String {
        val diff = now - instant
        return when {
            diff < 1.days -> "Today"
            diff < 2.days -> "Yesterday"
            else -> "${diff.inWholeDays} days ago"
        }
    }
}
