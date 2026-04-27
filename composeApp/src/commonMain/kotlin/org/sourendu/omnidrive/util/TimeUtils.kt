@file:OptIn(kotlin.time.ExperimentalTime::class)

package org.sourendu.omnidrive.util

import kotlin.time.Clock

fun getCurrentTime(): kotlin.time.Instant {
    return Clock.System.now()
}
