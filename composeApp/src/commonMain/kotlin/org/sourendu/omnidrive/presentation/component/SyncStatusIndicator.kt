package org.sourendu.omnidrive.presentation.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import org.sourendu.omnidrive.domain.usecase.SyncEngine

@Composable
fun SyncStatusIndicator(
    syncState: SyncEngine.SyncState,
    modifier: Modifier = Modifier
) {
    val isAnimating = syncState is SyncEngine.SyncState.Syncing
    val rotation by animateFloatAsState(
        targetValue = if (isAnimating) 360f else 0f,
        animationSpec = tween(durationMillis = if (isAnimating) 1500 else 0),
        label = "syncRotation"
    )

    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        when (syncState) {
            is SyncEngine.SyncState.Idle -> {
                Icon(
                    Icons.Default.CloudDone,
                    contentDescription = "Synced",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Synced",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            is SyncEngine.SyncState.Syncing -> {
                Icon(
                    Icons.Default.CloudSync,
                    contentDescription = "Syncing",
                    modifier = Modifier.size(18.dp).rotate(rotation),
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    "Syncing...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            is SyncEngine.SyncState.Error -> {
                Icon(
                    Icons.Default.Error,
                    contentDescription = "Sync error",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    "Error",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is SyncEngine.SyncState.Offline -> {
                Icon(
                    Icons.Default.CloudOff,
                    contentDescription = "Offline",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
